package com.finsmart.app.data

import com.finsmart.app.data.remote.ApiService
import kotlinx.serialization.json.Json
import retrofit2.Response

class ApiException(message: String) : Exception(message)

private inline val errorJson get() = Json { ignoreUnknownKeys = true }

fun parseError(response: Response<*>): String? = try {
    val raw = response.errorBody()?.string() ?: return null
    (errorJson.parseToJsonElement(raw) as? kotlinx.serialization.json.JsonObject)
        ?.get("detail")
        ?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
} catch (_: Exception) {
    null
}

fun <T> checkSuccess(response: Response<T>, fallback: String): T? {
    if (response.isSuccessful) return response.body()
    val message = parseError(response) ?: "$fallback (код ${response.code()})"
    throw ApiException(message)
}

fun <T> requireBody(response: Response<T>, fallback: String): T {
    if (response.isSuccessful) {
        return response.body() ?: throw ApiException(fallback)
    }
    val message = parseError(response) ?: "$fallback (код ${response.code()})"
    throw ApiException(message)
}

suspend fun <T> runCatchingApi(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: ApiException) {
    Result.failure(e)
} catch (e: java.io.IOException) {
    Result.failure(ApiException("Сервер недоступен, проверьте подключение"))
} catch (e: Exception) {
    Result.failure(ApiException(e.message ?: "Неизвестная ошибка"))
}
