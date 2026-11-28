package com.maniramesh.aichat.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException

/** Either the data we asked for, or a message that's safe to show to the user. */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>
}

/**
 * Runs an API call and turns every kind of failure into an [ApiResult.Error],
 * so screens never have to catch exceptions themselves.
 */
suspend fun <T> safeApiCall(call: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(call())
} catch (e: CancellationException) {
    throw e // never swallow coroutine cancellation
} catch (e: HttpException) {
    val body = e.response()?.errorBody()?.string()
    ApiResult.Error(ErrorParser.messageFor(e.code(), body), e.code())
} catch (e: IOException) {
    ApiResult.Error("Can't reach the server. Check your connection and the backend URL.")
} catch (e: SerializationException) {
    ApiResult.Error("The server sent a response the app didn't understand.")
}

/**
 * FastAPI errors look like `{"detail": "Some message"}`, or for validation errors
 * `{"detail": [{"loc": [...], "msg": "..."}]}`. This pulls a readable message out of either.
 */
object ErrorParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun messageFor(code: Int, body: String?): String {
        val detail = body?.let(::detailFrom)
        if (!detail.isNullOrBlank()) return detail
        return when (code) {
            401 -> "Your session has expired. Please log in again."
            404 -> "Not found."
            in 500..599 -> "The server had a problem. Please try again."
            else -> "Something went wrong (HTTP $code)."
        }
    }

    private fun detailFrom(body: String): String? = try {
        when (val detail = json.parseToJsonElement(body).jsonObject["detail"]) {
            is JsonPrimitive -> detail.contentOrNull
            is JsonArray -> detail.mapNotNull { item ->
                (item as? JsonObject)?.get("msg")?.jsonPrimitive?.contentOrNull
            }.joinToString("\n").ifBlank { null }
            else -> null
        }
    } catch (e: Exception) {
        null // not JSON, e.g. an HTML error page from a proxy
    }
}
