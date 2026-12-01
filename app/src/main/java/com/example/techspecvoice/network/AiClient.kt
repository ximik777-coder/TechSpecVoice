package com.example.techspecvoice.network

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ChatMessage(
    val role: String,
    val content: String
)

data class WebResult(
    val title: String,
    val snippet: String,
    val url: String
)

object AiClient {

    private const val CONNECT_TIMEOUT = 20_000
    private const val READ_TIMEOUT = 120_000

    fun chatCompletion(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<ChatMessage>
    ): String {
        val endpoint = baseUrl.trimEnd('/') + "/chat/completions"
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = CONNECT_TIMEOUT
            connection.readTimeout = READ_TIMEOUT
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $apiKey")

            val body = JSONObject().apply {
                put("model", model)
                put("temperature", 0.7)
                put(
                    "messages",
                    JSONArray().apply {
                        messages.forEach { message ->
                            put(
                                JSONObject()
                                    .put("role", message.role)
                                    .put("content", message.content)
                            )
                        }
                    }
                )
            }
            connection.outputStream.use { output ->
                output.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val payload = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("HTTP $code: ${payload.take(400)}")
            }
            return JSONObject(payload)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
        } finally {
            connection.disconnect()
        }
    }

    fun searchWeb(query: String): List<WebResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val endpoint = "https://ru.wikipedia.org/w/api.php" +
            "?action=query&list=search&srsearch=$encoded&format=json&utf8=1&srlimit=3"
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT
            connection.readTimeout = CONNECT_TIMEOUT
            connection.setRequestProperty("User-Agent", "GhostFoxTechSpecPro/2.0")
            val code = connection.responseCode
            val payload = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val search = JSONObject(payload)
                .getJSONObject("query")
                .getJSONArray("search")
            val results = mutableListOf<WebResult>()
            for (i in 0 until search.length()) {
                val item = search.getJSONObject(i)
                val title = item.getString("title")
                val snippet = item.optString("snippet", "")
                    .replace(Regex("<[^>]*>"), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                results.add(
                    WebResult(
                        title = title,
                        snippet = snippet,
                        url = "https://ru.wikipedia.org/wiki/" +
                            URLEncoder.encode(title, "UTF-8").replace("+", "_")
                    )
                )
            }
            return results
        } finally {
            connection.disconnect()
        }
    }
}
