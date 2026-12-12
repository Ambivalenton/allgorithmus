package de.tomczyk.quiz

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class Problem(message: String) : IOException(message)
data class Plan(val id: String, val topic: String, val count: Int, val channels: List<String>, val expires: Long)

class Gateway(val origin: String, private val token: String) {
    companion object {
        fun address(input: String): String {
            val url = runCatching { URI(input.trim()) }.getOrNull()
            val host = url?.host?.lowercase()
            if (url == null || host == null || !host.endsWith(".ts.net") ||
                url.scheme.lowercase() != "https" || url.rawUserInfo != null || url.rawQuery != null ||
                url.rawFragment != null || url.rawPath !in listOf("", "/") ||
                url.port == 0 || url.port > 65535) throw Problem("Nutze die HTTPS-Adresse des Gateways unter .ts.net.")
            return "https://$host" + if (url.port in listOf(-1,443)) "" else ":${url.port}"
        }
    }

    init {
        require(address(origin) == origin)
        if (!token.matches(Regex("[A-Za-z0-9._~-]{32,128}"))) throw Problem("Prüfe den Zugangsschlüssel.")
    }

    private fun request(route: String, body: JSONObject? = null): JSONObject {
        val connection = URL("$origin/api/v1/$route").openConnection() as HttpsURLConnection
        try {
            connection.apply {
                connectTimeout = 12_000
                readTimeout = if (route == "actions/apply") 85_000 else 25_000
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Authorization","Bearer $token")
                setRequestProperty("Accept","application/json")
                if (body != null) {
                    val bytes = body.toString().toByteArray()
                    requestMethod = "POST"
                    doOutput = true
                    setFixedLengthStreamingMode(bytes.size)
                    setRequestProperty("Content-Type","application/json")
                    outputStream.use { it.write(bytes) }
                }
            }
            when (val code = connection.responseCode) {
                401,403 -> throw Problem("Zugriff verweigert. Prüfe den Schlüssel und seine Rechte.")
                409 -> throw Problem("Versionskonflikt oder abgelaufener Auftrag. Bitte aktualisieren.")
                422 -> throw Problem("Der Quizbot oder seine Kanäle sind noch nicht konfiguriert.")
                !in 200..299 -> throw Problem("Das Gateway meldet HTTP $code.")
            }
            val buffer = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val bytes = ByteArray(16384)
                while (true) {
                    val length = input.read(bytes)
                    if (length < 0) break
                    if (buffer.size() + length > 6 * 1024 * 1024) throw Problem("Das Paket ist zu groß.")
                    buffer.write(bytes,0,length)
                }
            }
            return JSONObject(buffer.toString("UTF-8"))
        } finally { connection.disconnect() }
    }

    fun download(): JSONObject = request("study/pack")
    fun sync(store: Progress): Int {
        var count = 0
        while (true) {
            val events = store.events(origin)
            if (events.isEmpty()) return count
            val result = request("study/progress",JSONObject().put("events",JSONArray(events)))
            require(result.getInt("total") >= events.size && result.getInt("correct") >= 0)
            store.acknowledge(events)
            count += events.size
        }
    }

    fun prepare(topic: String, count: Int): Plan {
        require(topic.length <= 100 && count in 1..30)
        val p = request("actions/plan",JSONObject().put("action","QUIZ").put("topic",topic).put("count",count))
        require(p.getString("action") == "QUIZ" && p.getInt("count") == count && p.getString("topic") == topic)
        val channels = p.getJSONArray("channels").strings()
        require(channels.isNotEmpty())
        return Plan(p.getString("id"), topic, count, channels, p.getLong("expires"))
    }

    fun send(plan: Plan): String {
        if (System.currentTimeMillis() / 1000 >= plan.expires) throw Problem("Die Vorschau ist abgelaufen.")
        return try {
            val result = request("actions/apply",JSONObject().put("id",plan.id).put("confirm",true))
            require(result.getString("id") == plan.id)
            result.getString("result")
        } catch (_: Exception) {
            throw Problem("Versandstatus unklar. Prüfe zuerst die Zielkanäle, bevor du erneut sendest.")
        }
    }
}
