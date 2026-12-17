package com.nursingexam.mcq.data

import android.content.Context
import android.content.SharedPreferences
import com.nursingexam.mcq.model.RegisteredUser
import com.nursingexam.mcq.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import kotlin.random.Random

sealed class AuthResult {
    data class Success(val profile: UserProfile) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class OtpDispatchResult(
    val sent: Boolean,
    val message: String,
    val devOtp: String? = null
)

/**
 * Manages user registration, Phone/Gmail + Password login, OTP generation & verification,
 * and strict single-device session locking (one account = one active device at a time).
 * Syncs with BackendClient when reachable and falls back to local SharedPreferences offline.
 */
object AuthRepository {
    private const val PREFS_NAME = "nursing_exam_auth_prefs"
    private const val KEY_USERS = "registered_users_json"
    private const val KEY_ACTIVE_PHONE = "active_user_phone"
    private const val KEY_DEVICE_ID = "device_unique_id"
    private const val KEY_SESSION_TOKEN = "active_session_token"

    private val inMemoryUsers = mutableListOf<RegisteredUser>()
    private val activeDeviceByPhone = mutableMapOf<String, String>()
    private val pendingOtps = mutableMapOf<String, Pair<String, Long>>() // normalizedIdentifier -> (otp, expiresAtMs)
    private var activeUserInMemory: RegisteredUser? = null
    private var inMemoryDeviceId: String = "device-default"
    private var inMemorySessionToken: String? = null

    private fun prefs(context: Context?): SharedPreferences? =
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun clearForTesting(deviceId: String = "device-default") {
        inMemoryUsers.clear()
        activeDeviceByPhone.clear()
        pendingOtps.clear()
        activeUserInMemory = null
        inMemoryDeviceId = deviceId
        inMemorySessionToken = null
    }

    fun setTestDeviceId(deviceId: String) {
        inMemoryDeviceId = deviceId
    }

    fun getDeviceId(context: Context?): String {
        val p = prefs(context) ?: return inMemoryDeviceId
        val existing = p.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        p.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    fun register(
        context: Context?,
        name: String,
        phone: String,
        email: String,
        password: String
    ): AuthResult {
        val cleanName = name.trim()
        val cleanPhone = normalizePhone(phone)
        val cleanEmail = email.trim().lowercase()
        val deviceId = getDeviceId(context)

        if (cleanName.isEmpty()) return AuthResult.Error("Please enter your name")
        if (cleanPhone.length < 7) return AuthResult.Error("Please enter a valid phone number")
        if (cleanEmail.isNotEmpty() && !cleanEmail.contains("@")) {
            return AuthResult.Error("Please enter a valid Gmail / email address")
        }
        if (password.length < 4) {
            return AuthResult.Error("Password must be at least 4 characters")
        }

        val remote = BackendClient.postAuthJson(
            "/api/v1/auth/register",
            JSONObject().apply {
                put("name", cleanName)
                put("phone", cleanPhone)
                put("email", cleanEmail)
                put("password", password)
                put("deviceId", deviceId)
            }
        )
        if (remote != null) {
            if (remote.statusCode !in 200..299) {
                return AuthResult.Error(remote.body.optString("error", "Registration failed"))
            }
            saveSessionToken(context, remote.body.optString("sessionToken", ""))
        } else {
            val users = loadUsers(context)
            if (users.any { normalizePhone(it.phone) == cleanPhone }) {
                return AuthResult.Error("An account with this phone number is already registered")
            }
            if (cleanEmail.isNotEmpty() && users.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
                return AuthResult.Error("An account with this email is already registered")
            }
        }

        val users = loadUsers(context).toMutableList()
        users.removeAll { normalizePhone(it.phone) == cleanPhone }
        val newUser = RegisteredUser(
            name = cleanName,
            phone = cleanPhone,
            email = cleanEmail,
            password = hashPassword(password)
        )
        users.add(newUser)
        saveUsers(context, users)
        activeDeviceByPhone[cleanPhone] = deviceId
        setActiveUser(context, newUser)
        return AuthResult.Success(newUser.toProfile())
    }

    fun loginWithPassword(
        context: Context?,
        identifier: String,
        password: String
    ): AuthResult {
        val deviceId = getDeviceId(context)
        val remote = BackendClient.postAuthJson(
            "/api/v1/auth/login",
            JSONObject().apply {
                put("identifier", identifier.trim())
                put("password", password)
                put("deviceId", deviceId)
            }
        )
        if (remote != null) {
            if (remote.statusCode !in 200..299) {
                return AuthResult.Error(remote.body.optString("error", "Login failed"))
            }
            val u = remote.body.optJSONObject("user")
            if (u != null) {
                val syncedUser = RegisteredUser(
                    name = u.optString("name", "Nursing Aspirant"),
                    phone = normalizePhone(u.optString("phone", "")),
                    email = u.optString("email", ""),
                    password = hashPassword(password)
                )
                upsertLocalUser(context, syncedUser)
                activeDeviceByPhone[syncedUser.phone] = deviceId
                saveSessionToken(context, remote.body.optString("sessionToken", ""))
                setActiveUser(context, syncedUser)
                return AuthResult.Success(syncedUser.toProfile())
            }
        }

        val user = findUserByIdentifier(context, identifier)
            ?: return AuthResult.Error("No registered account found for that phone number or Gmail")

        if (user.password != hashPassword(password)) {
            return AuthResult.Error("Incorrect password")
        }

        val lockedDevice = activeDeviceByPhone[normalizePhone(user.phone)]
        if (lockedDevice != null && lockedDevice != deviceId) {
            return AuthResult.Error(
                "This account is already logged in on another device. Please log out from that device first."
            )
        }

        activeDeviceByPhone[normalizePhone(user.phone)] = deviceId
        setActiveUser(context, user)
        return AuthResult.Success(user.toProfile())
    }

    fun sendOtp(context: Context?, identifier: String): OtpDispatchResult {
        val remote = BackendClient.postAuthJson(
            "/api/v1/auth/otp/send",
            JSONObject().apply { put("identifier", identifier.trim()) }
        )
        if (remote != null) {
            val sent = remote.statusCode in 200..299
            return OtpDispatchResult(
                sent = sent,
                message = remote.body.optString(
                    "message",
                    remote.body.optString("error", "Unable to send OTP")
                ),
                devOtp = remote.body.optString("devOtp", "").ifBlank { null }
            )
        }

        val user = findUserByIdentifier(context, identifier)
            ?: return OtpDispatchResult(
                sent = false,
                message = "Please register first before requesting an OTP"
            )

        val otp = (100000 + Random.nextInt(900000)).toString()
        val expiresAt = System.currentTimeMillis() + 5 * 60 * 1000L
        val key = normalizeIdentifier(identifier)
        pendingOtps[key] = otp to expiresAt

        val targetDesc = if (identifier.contains("@")) user.email else user.phone
        return OtpDispatchResult(
            sent = true,
            message = "OTP sent to $targetDesc (Demo OTP: $otp)",
            devOtp = otp
        )
    }

    fun loginWithOtp(
        context: Context?,
        identifier: String,
        otpInput: String
    ): AuthResult {
        val deviceId = getDeviceId(context)
        val remote = BackendClient.postAuthJson(
            "/api/v1/auth/otp/verify",
            JSONObject().apply {
                put("identifier", identifier.trim())
                put("otp", otpInput.trim())
                put("deviceId", deviceId)
            }
        )
        if (remote != null) {
            if (remote.statusCode !in 200..299) {
                return AuthResult.Error(remote.body.optString("error", "OTP verification failed"))
            }
            val u = remote.body.optJSONObject("user")
            if (u != null) {
                val syncedUser = RegisteredUser(
                    name = u.optString("name", "Nursing Aspirant"),
                    phone = normalizePhone(u.optString("phone", "")),
                    email = u.optString("email", ""),
                    password = ""
                )
                activeDeviceByPhone[syncedUser.phone] = deviceId
                saveSessionToken(context, remote.body.optString("sessionToken", ""))
                setActiveUser(context, syncedUser)
                return AuthResult.Success(syncedUser.toProfile())
            }
        }

        val user = findUserByIdentifier(context, identifier)
            ?: return AuthResult.Error("No registered account found for that phone number or Gmail")

        val key = normalizeIdentifier(identifier)
        val entry = pendingOtps[key]
            ?: return AuthResult.Error("Please request an OTP first")

        if (System.currentTimeMillis() > entry.second) {
            pendingOtps.remove(key)
            return AuthResult.Error("OTP expired. Please request a new one")
        }
        if (entry.first != otpInput.trim()) {
            return AuthResult.Error("Invalid OTP code")
        }

        val lockedDevice = activeDeviceByPhone[normalizePhone(user.phone)]
        if (lockedDevice != null && lockedDevice != deviceId) {
            return AuthResult.Error(
                "This account is already logged in on another device. Please log out from that device first."
            )
        }

        pendingOtps.remove(key)
        activeDeviceByPhone[normalizePhone(user.phone)] = deviceId
        setActiveUser(context, user)
        return AuthResult.Success(user.toProfile())
    }

    fun getActiveSession(context: Context?): UserProfile? {
        val p = prefs(context)
        if (p != null) {
            val activePhone = p.getString(KEY_ACTIVE_PHONE, null) ?: return null
            return loadUsers(context).firstOrNull { normalizePhone(it.phone) == activePhone }?.toProfile()
        }
        return activeUserInMemory?.toProfile()
    }

    fun logout(context: Context?, phoneOverride: String? = null) {
        val phone = phoneOverride ?: getActiveSession(context)?.phone
        val deviceId = getDeviceId(context)
        if (!phone.isNullOrBlank()) {
            val norm = normalizePhone(phone)
            if (activeDeviceByPhone[norm] == deviceId) {
                activeDeviceByPhone.remove(norm)
            }
            BackendClient.postAuthJson(
                "/api/v1/auth/logout",
                JSONObject().apply {
                    put("phone", norm)
                    put("deviceId", deviceId)
                }
            )
        }
        prefs(context)?.edit()?.remove(KEY_ACTIVE_PHONE)?.remove(KEY_SESSION_TOKEN)?.apply()
        activeUserInMemory = null
        inMemorySessionToken = null
    }

    fun getSessionToken(context: Context?): String {
        val p = prefs(context)
        if (p != null) {
            return p.getString(KEY_SESSION_TOKEN, "") ?: ""
        }
        return inMemorySessionToken ?: ""
    }

    private fun saveSessionToken(context: Context?, token: String) {
        if (token.isBlank()) return
        inMemorySessionToken = token
        prefs(context)?.edit()?.putString(KEY_SESSION_TOKEN, token)?.apply()
    }

    private fun upsertLocalUser(context: Context?, user: RegisteredUser) {
        val users = loadUsers(context).toMutableList()
        users.removeAll { normalizePhone(it.phone) == normalizePhone(user.phone) }
        users.add(user)
        saveUsers(context, users)
    }

    private fun findUserByIdentifier(context: Context?, identifier: String): RegisteredUser? {
        val raw = identifier.trim()
        if (raw.isEmpty()) return null
        val users = loadUsers(context)
        return if (raw.contains("@")) {
            users.firstOrNull { it.email.equals(raw, ignoreCase = true) }
        } else {
            val phone = normalizePhone(raw)
            users.firstOrNull { normalizePhone(it.phone) == phone }
        }
    }

    private fun normalizeIdentifier(identifier: String): String {
        val raw = identifier.trim()
        return if (raw.contains("@")) raw.lowercase() else normalizePhone(raw)
    }

    private fun normalizePhone(phone: String): String =
        phone.filter { it.isDigit() || it == '+' }

    private fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun loadUsers(context: Context?): List<RegisteredUser> {
        val p = prefs(context) ?: return inMemoryUsers
        val raw = p.getString(KEY_USERS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                RegisteredUser(
                    name = o.getString("name"),
                    phone = o.getString("phone"),
                    email = o.optString("email", ""),
                    password = o.getString("password")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveUsers(context: Context?, users: List<RegisteredUser>) {
        val p = prefs(context)
        if (p == null) {
            inMemoryUsers.clear()
            inMemoryUsers.addAll(users)
            return
        }
        val arr = JSONArray()
        for (u in users) {
            arr.put(
                JSONObject().apply {
                    put("name", u.name)
                    put("phone", u.phone)
                    put("email", u.email)
                    put("password", u.password)
                }
            )
        }
        p.edit().putString(KEY_USERS, arr.toString()).apply()
    }

    private fun setActiveUser(context: Context?, user: RegisteredUser) {
        val p = prefs(context)
        if (p == null) {
            activeUserInMemory = user
        } else {
            p.edit().putString(KEY_ACTIVE_PHONE, normalizePhone(user.phone)).apply()
        }
    }

    private fun RegisteredUser.toProfile(): UserProfile = UserProfile(
        name = name,
        email = email,
        phone = phone
    )
}
