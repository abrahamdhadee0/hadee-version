package com.nursingexam.mcq.data

import com.nursingexam.mcq.model.Question
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

/**
 * Lightweight, high-concurrency HTTP client for the Nursing Exam backend.
 * Supports GZIP compression, ETag (304 Not Modified) caching, idempotent
 * exam submissions, and fast-fail timeouts so offline fallback is seamless.
 */
object BackendClient {

    @Volatile
    var baseUrl: String = "http://10.0.2.2:8080"

    private data class CachedExamPayload(
        val etag: String?,
        val questions: List<Question>
    )

    private val etagCache = ConcurrentHashMap<String, CachedExamPayload>()

    fun fetchExamQuestions(examId: String): List<Question>? {
        val url = URL("${baseUrl.trimEnd('/')}/api/v1/exams/$examId/questions")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 2500
            readTimeout = 4000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Encoding", "gzip")
            etagCache[examId]?.etag?.let { setRequestProperty("If-None-Match", it) }
        }

        return try {
            val status = conn.responseCode
            if (status == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return etagCache[examId]?.questions
            }
            if (status !in 200..299) {
                return null
            }

            val rawStream = if ("gzip".equals(conn.contentEncoding, ignoreCase = true)) {
                GZIPInputStream(conn.inputStream)
            } else {
                conn.inputStream
            }

            val body = BufferedReader(InputStreamReader(rawStream, Charsets.UTF_8)).use { it.readText() }
            val json = JSONObject(body)
            val arr = json.getJSONArray("questions")
            val parsed = parseQuestionArray(arr)
            val etag = conn.getHeaderField("ETag")
            etagCache[examId] = CachedExamPayload(etag = etag, questions = parsed)
            parsed
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    fun submitExamAttempt(
        examId: String,
        selectedAnswers: Map<Int, Int>,
        durationSeconds: Int,
        marksPerCorrect: Double,
        negativeMarks: Double,
        userId: String = "android-user",
        idempotencyKey: String = UUID.randomUUID().toString()
    ): Boolean {
        val payload = JSONObject().apply {
            put("userId", userId)
            put("durationSeconds", durationSeconds)
            put("marksPerCorrect", marksPerCorrect)
            put("negativeMarks", negativeMarks)
            val answersObj = JSONObject()
            for ((qIndex, optIndex) in selectedAnswers) {
                answersObj.put(qIndex.toString(), optIndex)
            }
            put("selectedAnswers", answersObj)
        }.toString()

        var attempt = 0
        while (attempt < 3) {
            val url = URL("${baseUrl.trimEnd('/')}/api/v1/exams/$examId/submissions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 2500
                readTimeout = 4000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("X-Idempotency-Key", idempotencyKey)
            }

            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (code in 200..299) return true
                if (code != 429 && code < 500) return false
            } catch (_: Exception) {
                // Retry on transient network errors
            } finally {
                conn.disconnect()
            }

            attempt++
            if (attempt < 3) {
                Thread.sleep(150L * attempt)
            }
        }
        return false
    }

    data class HttpJsonResponse(
        val statusCode: Int,
        val body: JSONObject
    )

    fun postAuthJson(path: String, payload: JSONObject): HttpJsonResponse? {
        val url = URL("${baseUrl.trimEnd('/')}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 2500
            readTimeout = 4000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        return try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()
            val json = if (text.isNotBlank()) JSONObject(text) else JSONObject()
            HttpJsonResponse(statusCode = code, body = json)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    fun getAiJson(
        path: String,
        sessionToken: String,
        userPhone: String,
        deviceId: String
    ): HttpJsonResponse? {
        val url = URL("${baseUrl.trimEnd('/')}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $sessionToken")
            setRequestProperty("X-User-Phone", userPhone)
            setRequestProperty("X-Device-Id", deviceId)
        }

        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()
            val json = if (text.isNotBlank()) JSONObject(text) else JSONObject()
            HttpJsonResponse(statusCode = code, body = json)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    fun postAiJson(
        path: String,
        payload: JSONObject,
        sessionToken: String,
        userPhone: String,
        deviceId: String,
        readTimeoutMs: Int = 45000
    ): HttpJsonResponse? {
        val url = URL("${baseUrl.trimEnd('/')}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5000
            readTimeout = readTimeoutMs
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $sessionToken")
            setRequestProperty("X-User-Phone", userPhone)
            setRequestProperty("X-Device-Id", deviceId)
        }

        return try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()
            val json = if (text.isNotBlank()) JSONObject(text) else JSONObject()
            HttpJsonResponse(statusCode = code, body = json)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseQuestionArray(array: JSONArray): List<Question> {
        return List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            val tagsJson = obj.getJSONArray("examTags")
            val optsJson = obj.getJSONArray("options")
            Question(
                id = obj.getInt("id"),
                examTags = List(tagsJson.length()) { tagsJson.getString(it) },
                subject = obj.getString("subject"),
                text = obj.getString("text"),
                options = List(optsJson.length()) { optsJson.getString(it) },
                correctOptionIndex = obj.getInt("correctOptionIndex"),
                rationale = obj.optString("rationale", "")
            )
        }
    }
}
