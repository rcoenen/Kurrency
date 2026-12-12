package com.kurrency.app.update

import com.kurrency.app.BuildConfig
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks the latest published GitHub release for rcoenen/Kurrency and compares it
 * against [BuildConfig.VERSION_NAME]. Uses no token, no third-party HTTP library,
 * and never downloads an APK automatically — tapping Update opens the release page.
 */
object UpdateChecker {
    const val ENDPOINT = "https://api.github.com/repos/rcoenen/Kurrency/releases/latest"

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

    /** Blocking; call from a background thread. */
    fun fetch(installed: String = BuildConfig.VERSION_NAME): UpdateStatus =
        try {
            val (code, body) = get()
            interpret(code, body, installed)
        } catch (_: Exception) {
            UpdateStatus.Unknown("Couldn't reach GitHub")
        }

    fun interpret(code: Int, body: String, installed: String): UpdateStatus {
        if (code !in 200..299) return UpdateStatus.Unknown("Couldn't reach GitHub")
        return try {
            val obj = JSONObject(body)
            val tag = obj.optString("tag_name").trim()
            val url = obj.optString("html_url").trim()
            if (tag.isEmpty() || url.isEmpty()) {
                UpdateStatus.Unknown("Couldn't read latest release")
            } else {
                evaluate(tag, url, installed)
            }
        } catch (_: Exception) {
            UpdateStatus.Unknown("Couldn't read latest release")
        }
    }

    fun evaluate(tagName: String, htmlUrl: String, installed: String): UpdateStatus {
        val latest = normalize(tagName)
        val here = normalize(installed)
        return if (compare(latest, here) > 0) {
            UpdateStatus.Available(latest, htmlUrl)
        } else {
            UpdateStatus.Current(here)
        }
    }

    fun visibleBanner(status: UpdateStatus, dismissed: String?): UpdateStatus.Available? {
        val available = status as? UpdateStatus.Available ?: return null
        return if (dismissed != null && compare(available.version, dismissed) == 0) null else available
    }

    fun normalize(tag: String): String {
        val trimmed = tag.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) trimmed.substring(1) else trimmed
    }

    fun compare(a: String, b: String): Int {
        val left = parse(a)
        val right = parse(b)
        val n = maxOf(left.core.size, right.core.size)
        for (i in 0 until n) {
            val l = if (i < left.core.size) left.core[i] else 0
            val r = if (i < right.core.size) right.core[i] else 0
            when {
                l != null && r != null -> {
                    val c = l.compareTo(r)
                    if (c != 0) return c
                }
                l == null && r == null -> continue
                l == null -> return -1
                else -> return 1
            }
        }
        return when {
            left.pre == null && right.pre == null -> 0
            left.pre == null -> 1
            right.pre == null -> -1
            else -> left.pre.compareTo(right.pre)
        }
    }

    private data class Parsed(val core: List<Int?>, val pre: String?)

    private fun parse(raw: String): Parsed {
        val name = normalize(raw)
        val dash = name.indexOf('-')
        val corePart = if (dash >= 0) name.substring(0, dash) else name
        val pre = if (dash >= 0) name.substring(dash + 1).ifEmpty { null } else null
        return Parsed(corePart.split('.').map { if (it.isEmpty()) 0 else it.toIntOrNull() }, pre)
    }

    private fun get(): Pair<Int, String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Kurrency/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            code to text
        } finally {
            conn?.disconnect()
        }
    }
}
