package com.nursingexam.mcq

import com.nursingexam.mcq.data.BackendClient
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress

class BackendClientTest {

    @Test
    fun fetchExamQuestions_supportsEtag304_and_submitExamAttempt_sendsIdempotencyKey() {
        var getCalls = 0
        var lastIdempotencyKey: String? = null

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/v1/exams/NCLEX_1/questions") { exchange ->
            getCalls++
            val ifNoneMatch = exchange.requestHeaders.getFirst("If-None-Match")
            if (ifNoneMatch == "\"v1\"") {
                exchange.sendResponseHeaders(304, -1)
                exchange.close()
                return@createContext
            }

            val body = """
                {
                  "examId": "NCLEX_1",
                  "count": 1,
                  "questions": [
                    {
                      "id": 7387,
                      "examTags": ["NCLEX_1"],
                      "subject": "Foundations of Nursing",
                      "text": "Sample question?",
                      "options": ["A", "B", "C", "D"],
                      "correctOptionIndex": 1,
                      "rationale": "Option B is correct because of standard nursing care."
                    }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)

            exchange.responseHeaders.add("ETag", "\"v1\"")
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }

        server.createContext("/api/v1/exams/NCLEX_1/submissions") { exchange ->
            lastIdempotencyKey = exchange.requestHeaders.getFirst("X-Idempotency-Key")
            val resp = """{"deduplicated":false,"result":{"submissionId":"abc"}}""".toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(201, resp.size.toLong())
            exchange.responseBody.use { it.write(resp) }
        }

        server.start()
        val prevUrl = BackendClient.baseUrl
        try {
            BackendClient.baseUrl = "http://127.0.0.1:${server.address.port}"

            // First fetch -> 200 OK
            val first = BackendClient.fetchExamQuestions("NCLEX_1")
            assertNotNull(first)
            assertEquals(1, first!!.size)
            assertEquals(7387, first[0].id)
            assertEquals("Option B is correct because of standard nursing care.", first[0].rationale)

            // Second fetch -> 304 Not Modified served from ETag cache
            val second = BackendClient.fetchExamQuestions("NCLEX_1")
            assertNotNull(second)
            assertEquals(1, second!!.size)
            assertEquals(2, getCalls)

            // Idempotent submission
            val submitted = BackendClient.submitExamAttempt(
                examId = "NCLEX_1",
                selectedAnswers = mapOf(0 to 1),
                durationSeconds = 45,
                marksPerCorrect = 1.0,
                negativeMarks = 0.0,
                idempotencyKey = "idem-android-123"
            )
            assertTrue(submitted)
            assertEquals("idem-android-123", lastIdempotencyKey)
        } finally {
            BackendClient.baseUrl = prevUrl
            server.stop(0)
        }
    }

    @Test
    fun fetchExamQuestions_returnsNullWhenBackendUnreachable() {
        val prevUrl = BackendClient.baseUrl
        try {
            BackendClient.baseUrl = "http://127.0.0.1:1"
            val result = BackendClient.fetchExamQuestions("NCLEX_1")
            assertNull(result)
        } finally {
            BackendClient.baseUrl = prevUrl
        }
    }
}
