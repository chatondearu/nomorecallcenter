package fr.chatondearu.nmcc.network

import okhttp3.Cookie
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Cookies by host, written to [file] at each change. Expired ones are never returned. */
internal class SessionCookies(private val file: File?) {
    private val byHost: MutableMap<String, List<Cookie>> = read()

    @Synchronized
    fun of(host: String): List<Cookie> =
        byHost[host].orEmpty().filter { it.expiresAt > System.currentTimeMillis() }

    @Synchronized
    fun save(host: String, incoming: List<Cookie>) {
        val names = incoming.map { it.name }.toSet()
        byHost[host] = byHost[host].orEmpty().filterNot { it.name in names } + incoming
        write()
    }

    @Synchronized
    fun drop(host: String) {
        if (byHost.remove(host) != null) write()
    }

    @Synchronized
    fun clear() {
        byHost.clear()
        file?.delete()
        // Left behind by a process killed mid-write.
        next?.delete()
    }

    private val next get() = file?.let { File(it.path + ".tmp") }

    /** An unreadable file only means signing in again. */
    private fun read(): MutableMap<String, List<Cookie>> = runCatching {
        val root = JSONObject(file!!.readText())
        root.keys().asSequence().associateWith { host ->
            val url = HttpUrl.Builder().scheme("https").host(host).build()
            val headers = root.getJSONArray(host)
            (0 until headers.length()).mapNotNull { Cookie.parse(url, headers.getString(it)) }
        }.toMutableMap()
    }.getOrDefault(mutableMapOf())

    private fun write() {
        val target = file ?: return
        val root = JSONObject()
        byHost.forEach { (host, list) -> root.put(host, JSONArray(list.map { it.toString() })) }
        // Through a second file, so a killed process leaves the old session or the new one.
        runCatching {
            val written = next!!
            written.writeText(root.toString())
            written.renameTo(target)
        }
    }
}
