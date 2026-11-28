package com.maniramesh.aichat.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorParserTest {

    @Test
    fun `reads a plain FastAPI detail message`() {
        val body = """{"detail": "Incorrect email or password"}"""
        assertEquals("Incorrect email or password", ErrorParser.messageFor(401, body))
    }

    @Test
    fun `joins validation error messages`() {
        val body = """
            {"detail": [
              {"loc": ["body", "email"], "msg": "value is not a valid email address", "type": "value_error"},
              {"loc": ["body", "password"], "msg": "String should have at least 8 characters", "type": "string_too_short"}
            ]}
        """.trimIndent()

        assertEquals(
            "value is not a valid email address\nString should have at least 8 characters",
            ErrorParser.messageFor(422, body),
        )
    }

    @Test
    fun `falls back to a friendly message when the body isn't JSON`() {
        assertEquals(
            "The server had a problem. Please try again.",
            ErrorParser.messageFor(502, "<html>Bad Gateway</html>"),
        )
    }

    @Test
    fun `explains an expired session`() {
        assertEquals("Your session has expired. Please log in again.", ErrorParser.messageFor(401, null))
    }
}
