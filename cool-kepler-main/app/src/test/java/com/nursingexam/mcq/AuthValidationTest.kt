package com.nursingexam.mcq

import com.nursingexam.mcq.auth.AuthValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {
    @Test fun acceptsNormalEmails() {
        assertNull(AuthValidation.email("nurse.one+test@example.co.in"))
    }

    @Test fun rejectsEmptyAndMalformedEmails() {
        assertNotNull(AuthValidation.email(""))
        assertNotNull(AuthValidation.email("nurse"))
        assertNotNull(AuthValidation.email("nurse@"))
        assertNotNull(AuthValidation.email("nurse@example"))
        assertNotNull(AuthValidation.email("a b@example.com"))
    }

    @Test fun passwordMustBeLongEnoughAndMatch() {
        assertNotNull(AuthValidation.newPassword("short", "short"))
        assertEquals("The two passwords do not match.", AuthValidation.newPassword("longenough1", "longenough2"))
        assertNull(AuthValidation.newPassword("longenough1", "longenough1"))
    }
}