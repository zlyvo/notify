package com.zlyvo.notify.server

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class InboxEvent(
    val id: String,
    val route: String,
    val event: String?,
    val payload: String,
    val source: String?,
    val createdAt: Long
)

/**
 * Client for the secure-signed webhook inbox API:
 * GET  {base}/api/inbox?route=<route>&limit=20
 * POST {base}/api/inbox/ack  { "route": "<route>", "ids": [ ... ] }
 */
object InboxClient {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

    private fun endpoints(raw: String): Pair<String, String> {
        val base = raw.trim().trimEnd('/')
        return when {
            base.isEmpty() -> "" to ""
            base.endsWith("/api/inbox") -> base to "$base/ack"
            base.endsWith("/inbox") -> base to "$base/ack"
            else -> "$base/api/inbox" to "$base/api/inbox/ack"
        }
    }

    fun webhookUrl(raw: String): String? {
        val base = raw.trim().trimEnd('/')
        if (base.isEmpty()) return null
        val root = when {
            base.endsWith("/api/inbox") -> base.removeSuffix("/api/inbox")
            base.endsWith("/inbox") -> base.removeSuffix("/inbox")
            else -> base
        }
        return "$root/api/webhook"
    }

    fun fetchEvents(
        baseUrl: String,
        token: String,
        route: String,
        limit: Int = 20
    ): List<InboxEvent> {
        val (poll, _) = endpoints(baseUrl)
        if (poll.isEmpty()) return emptyList()
        val effectiveRoute = route.trim().ifBlank { "default" }
        val separator = if (poll.contains("?")) "&" else "?"
        val url = buildString {
            append(poll).append(separator)
            append("route=").append(URLEncoder.encode(effectiveRoute, "UTF-8"))
            append("&limit=").append(limit.coerceIn(1, 100))
        }

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Inbox-Token", token)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("User-Agent", "Notify-Android")
        }

        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(text).optString("msg") }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: text.take(160)
                throw IOException("HTTP $code${if (detail.isNotBlank()) ": $detail" else ""}")
            }
            val root = JSONObject(text)
            val array = root.optJSONArray("events") ?: JSONArray()
            val result = ArrayList<InboxEvent>(array.length())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                if (id.isBlank()) continue
                result += InboxEvent(
                    id = id,
                    route = item.optString("route", effectiveRoute),
                    event = item.optString("event").ifBlank { null },
                    payload = item.optString("payload"),
                    source = item.optString("source_ip").ifBlank { null },
                    createdAt = item.optLong("created_at", 0L)
                )
            }
            return result
        } finally {
            connection.disconnect()
        }
    }

    fun ack(baseUrl: String, token: String, route: String, ids: List<String>): Int {
        if (ids.isEmpty()) return 0
        val (_, ackUrl) = endpoints(baseUrl)
        if (ackUrl.isEmpty()) return 0
        val effectiveRoute = route.trim().ifBlank { "default" }
        val body = JSONObject()
            .put("route", effectiveRoute)
            .put("ids", JSONArray(ids))
            .toString()
            .toByteArray(Charsets.UTF_8)

        val connection = (URL(ackUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Inbox-Token", token)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("User-Agent", "Notify-Android")
        }

        try {
            connection.outputStream.use { it.write(body) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                throw IOException("Ack HTTP $code: ${text.take(160)}")
            }
            return runCatching { JSONObject(text).optInt("acked", 0) }.getOrDefault(0)
        } finally {
            connection.disconnect()
        }
    }
}
