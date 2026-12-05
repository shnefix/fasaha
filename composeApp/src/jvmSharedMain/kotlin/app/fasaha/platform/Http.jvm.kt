package app.fasaha.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

actual suspend fun httpGet(url: String): ByteArray =
    withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = true
        conn.connectTimeout = 10_000
        conn.readTimeout = 20_000
        // raw.githubusercontent.com caches for a few minutes; ask for a fresh copy of the list.
        conn.setRequestProperty("Cache-Control", "no-cache")
        try {
            check(conn.responseCode == 200) { "GitHub answered ${conn.responseCode}" }
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }
