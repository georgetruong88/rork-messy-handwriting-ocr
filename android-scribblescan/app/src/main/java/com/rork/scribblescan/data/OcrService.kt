package com.rork.scribblescan.data

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Calls the Rork Toolkit chat-completions proxy with a vision model tuned to read
 * messy, corrected, scribbled, or poorly-lit handwriting in English, Vietnamese,
 * and Chinese. Returns a structured [OcrResponse].
 */
class OcrService {

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = HttpClient(Android) {
        install(ContentNegotiation) { json(lenientJson) }
        install(HttpTimeout) {
            requestTimeoutMillis = 120_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 120_000
        }
    }

    suspend fun transcribe(base64Jpeg: String, language: Language): Result<OcrResponse> =
        withContext(Dispatchers.IO) {
            if (!AppConfig.hasCredentials) {
                return@withContext Result.failure(
                    IllegalStateException("AI credentials are not configured.")
                )
            }

            try {
                val body = buildRequestBody(base64Jpeg, language)
                val response: HttpResponse = client.post(
                    "${AppConfig.toolkitUrl}/v2/vercel/v1/chat/completions"
                ) {
                    header(HttpHeaders.Authorization, "Bearer ${AppConfig.toolkitSecretKey}")
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }

                val raw = response.bodyAsText()
                if (!response.status.isSuccess()) {
                    Log.e(TAG, "OCR request failed: ${response.status}")
                    return@withContext Result.failure(
                        OcrException(mapHttpError(response.status.value))
                    )
                }

                parseResponse(raw)
            } catch (e: Exception) {
                Log.e(TAG, "OCR request error: ${e.message}")
                Result.failure(OcrException("Couldn't reach the scanner. Check your connection and try again."))
            }
        }

    private fun buildRequestBody(base64Jpeg: String, language: Language): JsonObject =
        buildJsonObject {
            put("model", PRIMARY_MODEL)
            put("temperature", 0.1)
            putJsonObject("providerOptions") {
                putJsonObject("gateway") {
                    putJsonArray("models") {
                        FALLBACK_MODELS.forEach { add(it) }
                    }
                }
            }
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "system")
                    put("content", systemPrompt())
                }
                addJsonObject {
                    put("role", "user")
                    putJsonArray("content") {
                        addJsonObject {
                            put("type", "text")
                            put("content", userPrompt(language))
                            put("text", userPrompt(language))
                        }
                        addJsonObject {
                            put("type", "image_url")
                            putJsonObject("image_url") {
                                put("url", "data:image/jpeg;base64,$base64Jpeg")
                            }
                        }
                    }
                }
            }
        }

    private fun systemPrompt(): String = """
        You are an expert paleographer and OCR specialist who excels at deciphering
        extremely messy, hard-to-read handwriting. You reliably read:
        - careless, rushed, or near-illegible scrawl
        - heavily corrected text with cross-outs, insertions, carets, and overwrites
        - faint, blurry, low-contrast, or poorly-lit photos
        - mixed English, Vietnamese (with full diacritics), and Chinese characters

        Rules:
        - Transcribe the author's FINAL intended text. When something is crossed out and
          replaced, output only the replacement, not the deleted words.
        - Use surrounding context to resolve ambiguous letters or characters.
        - Preserve original line breaks and paragraph structure.
        - For Vietnamese, restore correct diacritical marks. For Chinese, output exact characters.
        - If a word is truly unrecoverable, write it as [illegible].
        - Never invent content that is not on the page.

        Respond with ONLY a compact JSON object, no markdown fences, in this exact shape:
        {"text": string, "language": string, "confidence": number between 0 and 1, "notes": string}
        - "language": the language you detected (e.g. "English", "Vietnamese", "Chinese").
        - "confidence": your overall legibility confidence.
        - "notes": one short sentence about legibility, corrections, or lighting (may be empty).
    """.trimIndent()

    private fun userPrompt(language: Language): String =
        "Transcribe the handwriting in this image. ${language.promptHint} " +
            "Return only the JSON object."

    private fun parseResponse(raw: String): Result<OcrResponse> {
        return try {
            val root = lenientJson.parseToJsonElement(raw).jsonObject
            val choices = root["choices"]?.jsonArray
            val message = choices?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
            val content = message?.get("content")?.jsonPrimitive?.content?.trim().orEmpty()

            if (content.isEmpty()) {
                return Result.failure(OcrException("The scanner returned an empty result. Try a clearer photo."))
            }

            val jsonText = extractJsonObject(content)
            if (jsonText != null) {
                val parsed = lenientJson.decodeFromString(OcrResponse.serializer(), jsonText)
                Result.success(parsed.copy(confidence = parsed.confidence.coerceIn(0f, 1f)))
            } else {
                // Model returned plain text instead of JSON — still usable.
                Result.success(
                    OcrResponse(
                        text = content,
                        language = "Unknown",
                        confidence = 0.5f,
                        notes = "",
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Parse error: ${e.message}")
            Result.failure(OcrException("Couldn't read the scanner's response. Please try again."))
        }
    }

    /** Pull the first balanced {...} block out of a possibly fenced/markdown reply. */
    private fun extractJsonObject(text: String): String? {
        val start = text.indexOf('{')
        if (start == -1) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            when {
                escaped -> escaped = false
                c == '\\' && inString -> escaped = true
                c == '"' -> inString = !inString
                !inString && c == '{' -> depth++
                !inString && c == '}' -> {
                    depth--
                    if (depth == 0) return text.substring(start, i + 1)
                }
            }
        }
        return null
    }

    private fun mapHttpError(code: Int): String = when (code) {
        401, 403 -> "The scanner isn't authorized. Please try again later."
        413 -> "That image is too large. Try a smaller or cropped photo."
        429 -> "The scanner is busy right now. Please wait a moment and retry."
        in 500..599 -> "The scanner had a hiccup. Please try again."
        else -> "Scanning failed (error $code). Please try again."
    }

    companion object {
        private const val TAG = "OcrService"
        private const val PRIMARY_MODEL = "google/gemini-3-flash"
        private val FALLBACK_MODELS = listOf(
            "alibaba/qwen3-vl-instruct",
            "anthropic/claude-haiku-4.5",
        )
    }
}

class OcrException(message: String) : Exception(message)
