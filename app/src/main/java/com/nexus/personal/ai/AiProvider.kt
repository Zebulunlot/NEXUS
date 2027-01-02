package com.nexus.personal.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.HttpsURLConnection

interface AiProvider {
    suspend fun generate(request: AiRequest, config: AiConfig): AiResult
}

/**
 * Concrete HTTPS adapter supporting any OpenAI-compatible `/v1/chat/completions` endpoint.
 *
 * Security & reliability invariants:
 * - Enforces HTTPS only (rejects cleartext http://).
 * - Uses connect/read timeouts, cooperative cancellation, and bounded retries (transient errors only).
 * - Enforces max request size to control cost and unintended data exfiltration.
 * - Never logs prompts, API keys, notes, transactions, or raw responses.
 */
class HttpsOpenAiCompatibleProvider(
    private val secretStore: AiSecretStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AiProvider {

    override suspend fun generate(request: AiRequest, config: AiConfig): AiResult =
        withContext(ioDispatcher) {
            val apiKey = secretStore.getApiKey()?.takeIf { it.isNotBlank() }
                ?: return@withContext AiResult.MissingApiKey

            if (!config.endpointUrl.startsWith("https://", ignoreCase = true)) {
                return@withContext AiResult.InvalidResponse("AI endpoint must use HTTPS.")
            }

            val combinedUserContent = buildString {
                if (request.contextPayload.isNotBlank()) {
                    append("<data_context>\n")
                    append(request.contextPayload)
                    append("\n</data_context>\n\n")
                }
                append(request.userPrompt)
            }
            if (combinedUserContent.length > config.maxRequestChars) {
                return@withContext AiResult.InvalidResponse(
                    "Request context exceeds the ${config.maxRequestChars}-character limit. Narrow the scope and retry."
                )
            }

            val body = buildRequestJson(
                model = config.modelName,
                systemPrompt = request.systemPrompt,
                userContent = combinedUserContent,
                expectsJson = request.expectsJsonProposal,
                maxTokens = request.maxOutputTokens
            )

            val maxAttempts = (config.maxRetries + 1).coerceIn(1, 3)
            var lastError: AiResult = AiResult.Offline()

            for (attempt in 1..maxAttempts) {
                coroutineContext.ensureActive()
                val attemptResult = executeOnce(config, apiKey, body)
                when (attemptResult) {
                    is AiResult.Success,
                    AiResult.MissingApiKey,
                    is AiResult.Unauthorized,
                    is AiResult.QuotaExceeded,
                    is AiResult.InvalidResponse,
                    AiResult.Cancelled -> return@withContext attemptResult
                    is AiResult.Timeout,
                    is AiResult.Offline,
                    is AiResult.HttpError -> {
                        lastError = attemptResult
                        val retryable = attemptResult is AiResult.Timeout ||
                            (attemptResult is AiResult.HttpError && attemptResult.code in 500..599)
                        if (!retryable || attempt == maxAttempts) {
                            return@withContext attemptResult
                        }
                        delay(400L * attempt)
                    }
                }
            }
            lastError
        }

    private fun executeOnce(config: AiConfig, apiKey: String, jsonBody: String): AiResult {
        var conn: HttpsURLConnection? = null
        return try {
            val url = URL(config.endpointUrl)
            conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = config.connectTimeoutMs
                readTimeout = config.readTimeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }

            conn.outputStream.use { out ->
                out.write(jsonBody.toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawResponse = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            when (code) {
                in 200..299 -> parseCompletionResponse(rawResponse, config.modelName)
                401, 403 -> AiResult.Unauthorized()
                429 -> AiResult.QuotaExceeded()
                else -> AiResult.HttpError(code, "Provider returned HTTP $code.")
            }
        } catch (_: CancellationException) {
            AiResult.Cancelled
        } catch (_: SocketTimeoutException) {
            AiResult.Timeout()
        } catch (_: UnknownHostException) {
            AiResult.Offline("Could not reach AI provider. Check your internet connection.")
        } catch (_: IOException) {
            AiResult.Offline("Network error while contacting AI provider.")
        } catch (_: Exception) {
            AiResult.InvalidResponse("Unexpected error parsing provider response.")
        } finally {
            conn?.disconnect()
        }
    }

    private fun buildRequestJson(
        model: String,
        systemPrompt: String,
        userContent: String,
        expectsJson: Boolean,
        maxTokens: Int
    ): String {
        val responseFormat = if (expectsJson) ""","response_format":{"type":"json_object"}""" else ""
        return """{"model":${SimpleJson.escapeString(model)},"max_tokens":$maxTokens$responseFormat,"messages":[{"role":"system","content":${SimpleJson.escapeString(systemPrompt)}},{"role":"user","content":${SimpleJson.escapeString(userContent)}}]}"""
    }

    private fun parseCompletionResponse(raw: String, fallbackModel: String): AiResult {
        val root = SimpleJson.parseObject(raw)
            ?: return AiResult.InvalidResponse("Provider returned invalid JSON.")
        @Suppress("UNCHECKED_CAST")
        val choices = root["choices"] as? List<Map<String, Any?>>
            ?: return AiResult.InvalidResponse("Provider response missing choices.")
        val first = choices.firstOrNull()
            ?: return AiResult.InvalidResponse("Provider response contained no choices.")
        @Suppress("UNCHECKED_CAST")
        val message = first["message"] as? Map<String, Any?>
            ?: return AiResult.InvalidResponse("Provider response missing message.")
        val content = message["content"] as? String
            ?: return AiResult.InvalidResponse("Provider response missing content.")
        val model = (root["model"] as? String) ?: fallbackModel
        return AiResult.Success(rawText = content, modelUsed = model)
    }
}
