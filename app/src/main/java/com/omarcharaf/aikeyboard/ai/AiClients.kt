package com.omarcharaf.aikeyboard.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AiClients {
    private val client = OkHttpClient.Builder()
        .callTimeout(35, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun gemini(text: String, apiKey: String, model: String, operation: String): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Add your Gemini API key in keyboard settings." }
        require(text.isNotBlank()) { "Type some text first." }
        val instruction = when (operation) {
            "grammar" -> "Correct grammar, spelling and punctuation. Preserve meaning and original language. Return only the corrected text."
            "shorter" -> "Make this text shorter. Preserve meaning and original language. Return only the result."
            "longer" -> "Expand this text naturally. Preserve meaning and original language. Return only the result."
            "natural" -> "Rewrite this to sound natural and fluent. Preserve original language and meaning. Return only the result."
            "professional" -> "Rewrite this in a professional tone. Preserve original language and meaning. Return only the result."
            "simplify" -> "Simplify this text while preserving its meaning and original language. Return only the result."
            "summarize" -> "Summarize this text in its original language. Return only the summary."
            "spelling" -> "Fix spelling only. Preserve wording, meaning and original language. Return only the corrected text."
            else -> "Improve this text while preserving meaning and original language. Return only the result."
        }
        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "$instruction\n\nTEXT:\n$text")))))
            .put("generationConfig", JSONObject().put("temperature", 0.2).put("maxOutputTokens", 2048))
        val url = "https://generativelanguage.googleapis.com/v1beta/models/${model.trim()}:generateContent?key=$apiKey"
        val request = Request.Builder().url(url).post(body.toString().toRequestBody(jsonType)).build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException(apiError(raw, "Gemini request failed (${response.code})."))
            val root = JSONObject(raw)
            root.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                ?.optJSONObject(0)?.optString("text")?.trim()?.takeIf { it.isNotEmpty() }
                ?: throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    suspend fun translate(text: String, apiKey: String, target: String, source: String?): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Add your DeepL API key in keyboard settings." }
        require(text.isNotBlank()) { "Type some text first." }
        val body = JSONObject().put("text", JSONArray().put(text)).put("target_lang", target.uppercase())
        if (!source.isNullOrBlank() && source != "AUTO") body.put("source_lang", source.uppercase())
        val request = Request.Builder().url("https://api-free.deepl.com/v2/translate")
            .addHeader("Authorization", "DeepL-Auth-Key $apiKey")
            .post(body.toString().toRequestBody(jsonType)).build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException(apiError(raw, "DeepL request failed (${response.code})."))
            JSONObject(raw).optJSONArray("translations")?.optJSONObject(0)?.optString("text")
                ?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("DeepL returned an empty response.")
        }
    }

    private fun apiError(raw: String, fallback: String): String = runCatching {
        JSONObject(raw).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: JSONObject(raw).optString("message").takeIf { it.isNotBlank() } ?: fallback
    }.getOrDefault(fallback).take(220)
}
