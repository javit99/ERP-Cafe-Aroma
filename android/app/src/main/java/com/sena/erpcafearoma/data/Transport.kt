package com.sena.erpcafearoma.data

import java.io.IOException
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URI
import java.net.URLEncoder
import java.util.Locale

data class Reply(val code: Int, val body: String)

interface Transport {
    @Throws(IOException::class)
    fun request(method: String, path: String, body: String? = null, type: String? = null,
                headers: Map<String, String> = emptyMap()): Reply
    fun clearSession()
}

fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

object ServerAddress {
    const val EMULATOR = "http://10.0.2.2:8080"

    fun normalize(raw: String): URI {
        val uri = runCatching { URI(raw.trim()) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT)
        require(uri != null && host != null && uri.rawUserInfo == null && uri.query == null &&
            uri.fragment == null && uri.path in listOf("", "/") && (uri.port == -1 || uri.port in 1..65535)) {
            "Indique la dirección del servidor, por ejemplo $EMULATOR."
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "https" || (scheme == "http" && isLocal(host))) {
            "Use HTTPS para un servidor externo o HTTP para una dirección local privada."
        }
        return URI(scheme, null, uri.host, uri.port, null, null, null)
    }

    private fun isLocal(host: String): Boolean {
        if (host == "localhost" || host == "[::1]") return true
        val parts = host.split('.').map { it.toIntOrNull() ?: return false }
        return parts.size == 4 && parts.all { it in 0..255 } && (parts[0] == 127 || parts[0] == 10 ||
            (parts[0] == 192 && parts[1] == 168) || (parts[0] == 172 && parts[1] in 16..31))
    }
}

/** Each instance belongs to one server and one session. The activity serializes its calls. */
class HttpTransport(server: String) : Transport {
    private val address = ServerAddress.normalize(server)
    private val cookies = CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER)

    override fun request(method: String, path: String, body: String?, type: String?,
                         headers: Map<String, String>): Reply {
        require(path.startsWith('/') && !path.startsWith("//"))
        val target = address.resolve(path)
        val connection = target.toURL().openConnection(Proxy.NO_PROXY) as HttpURLConnection
        return try {
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 7_000
            connection.readTimeout = 12_000
            connection.setRequestProperty("Accept", "application/json")
            cookies.get(target, emptyMap()).forEach { (name, values) ->
                connection.setRequestProperty(name, values.joinToString("; "))
            }
            headers.forEach(connection::setRequestProperty)
            if (body != null) {
                val bytes = body.toByteArray(Charsets.UTF_8)
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", type ?: "application/json; charset=UTF-8")
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val code = connection.responseCode
            cookies.put(target, connection.headerFields.filterKeys { it != null })
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            Reply(code, stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty())
        } finally {
            connection.disconnect()
        }
    }

    override fun clearSession() { cookies.cookieStore.removeAll() }
}
