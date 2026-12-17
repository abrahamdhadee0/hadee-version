package com.nursingexam.mcq

import com.nursingexam.mcq.data.AuthRepository
import com.nursingexam.mcq.data.AuthResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    @Before
    fun setup() {
        AuthRepository.clearForTesting()
    }

    @Test
    fun register_thenLoginWithPhoneOrGmail_andLogout() {
        val reg = AuthRepository.register(
            context = null,
            name = "Adnan Nazir",
            phone = "9876543210",
            email = "aadnannazir18@gmail.com",
            password = "secret123"
        )
        assertTrue(reg is AuthResult.Success)
        assertNotNull(AuthRepository.getActiveSession(null))

        AuthRepository.logout(null)
        assertNull(AuthRepository.getActiveSession(null))

        // Login with phone + password
        val phoneLogin = AuthRepository.loginWithPassword(null, "9876543210", "secret123")
        assertTrue(phoneLogin is AuthResult.Success)
        assertEquals("Adnan Nazir", (phoneLogin as AuthResult.Success).profile.name)

        // Wrong password rejected
        val badPass = AuthRepository.loginWithPassword(null, "aadnannazir18@gmail.com", "wrong")
        assertTrue(badPass is AuthResult.Error)

        // Login with Gmail + password
        val gmailLogin = AuthRepository.loginWithPassword(null, "aadnannazir18@gmail.com", "secret123")
        assertTrue(gmailLogin is AuthResult.Success)
    }

    @Test
    fun otpFlow_requiresRegistration_andVerifiesValidOtp() {
        val unregistered = AuthRepository.sendOtp(null, "9998887776")
        assertFalse(unregistered.sent)

        AuthRepository.register(
            context = null,
            name = "Test Nurse",
            phone = "9998887776",
            email = "",
            password = "pass1234"
        )
        AuthRepository.logout(null)

        val dispatched = AuthRepository.sendOtp(null, "9998887776")
        assertTrue(dispatched.sent)
        assertNotNull(dispatched.devOtp)

        val badOtp = AuthRepository.loginWithOtp(null, "9998887776", "000000")
        assertTrue(badOtp is AuthResult.Error)

        val goodOtp = AuthRepository.loginWithOtp(null, "9998887776", dispatched.devOtp!!)
        assertTrue(goodOtp is AuthResult.Success)
        assertNotNull(AuthRepository.getActiveSession(null))
    }

    @Test
    fun singleDeviceEnforcement_blocksSecondDeviceUntilFirstLogsOut() {
        AuthRepository.setTestDeviceId("device-A")
        val reg = AuthRepository.register(
            context = null,
            name = "Single Device User",
            phone = "9123456789",
            email = "single@gmail.com",
            password = "pass1234"
        )
        assertTrue(reg is AuthResult.Success)

        // Second device tries to log in while device-A is still logged in -> must fail
        AuthRepository.setTestDeviceId("device-B")
        val secondAttempt = AuthRepository.loginWithPassword(null, "9123456789", "pass1234")
        assertTrue(secondAttempt is AuthResult.Error)
        assertTrue((secondAttempt as AuthResult.Error).message.contains("another device"))

        // First device logs out -> unlocks the account
        AuthRepository.setTestDeviceId("device-A")
        AuthRepository.logout(null, phoneOverride = "9123456789")

        // Now second device can log in
        AuthRepository.setTestDeviceId("device-B")
        val afterLogout = AuthRepository.loginWithPassword(null, "single@gmail.com", "pass1234")
        assertTrue(afterLogout is AuthResult.Success)
    }
}
