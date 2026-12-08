package com.dado.prezzicarburante.data.mimit

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.accept
import io.ktor.client.request.prepareGet
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpStatement
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.http.contentType
import io.ktor.utils.io.readBuffer
import java.io.IOException
import kotlinx.io.readByteArray

internal object OspzHttpsTransport : OspzTransport {
    const val AREA_URL = "https://carburanti.mise.gov.it/ospzApi/search/area"
    private const val STATION_URL = "https://carburanti.mise.gov.it/ospzApi/registry/servicearea"
    private const val MAX_RESPONSE_BYTES = 4L * 1024 * 1024

    private val client = HttpClient(Android) {
        followRedirects = false
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 15_000
            requestTimeoutMillis = 30_000
        }
    }

    override suspend fun postJson(url: String, body: String): OspzHttpResponse {
        require(url == AREA_URL) { "Unexpected municipality search endpoint" }
        return client.preparePost(url) {
            contentType(ContentType.Application.Json)
            accept(ContentType.Application.Json)
            setBody(body)
        }.readJsonResponse()
    }

    suspend fun getStation(id: Long): OspzHttpResponse {
        require(id > 0) { "Expected a positive station ID" }
        return client.prepareGet("$STATION_URL/$id") {
            accept(ContentType.Application.Json)
        }.readJsonResponse()
    }

    private suspend fun HttpStatement.readJsonResponse(): OspzHttpResponse =
        execute { response ->
            val status = response.status.value
            if (response.status != HttpStatusCode.OK) {
                return@execute OspzHttpResponse(status, "")
            }
            if (response.contentType()?.match(ContentType.Application.Json) != true) {
                throw IOException("Expected a JSON response")
            }
            val length = response.contentLength()
            if (length != null && length > MAX_RESPONSE_BYTES) {
                throw IOException("Response is too large")
            }
            val bytes = response.bodyAsChannel().readBuffer(MAX_RESPONSE_BYTES + 1).readByteArray()
            if (bytes.size > MAX_RESPONSE_BYTES) throw IOException("Response is too large")
            if (length != null && length != bytes.size.toLong()) {
                throw IOException("Incomplete response")
            }
            OspzHttpResponse(status, bytes.decodeToString(throwOnInvalidSequence = true))
        }
}
