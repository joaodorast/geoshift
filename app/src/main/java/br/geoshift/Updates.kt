package br.geoshift

import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

object Updates {
    const val releases = "https://github.com/joaodorast/geoshift/releases/latest"
    private val format = Regex("""v?([0-9]{1,6})\.([0-9]{1,6})\.([0-9]{1,6})""")
    private fun parts(s:String) = format.matchEntire(s)?.destructured?.let { (a,b,c) ->
        listOf(a.toInt(),b.toInt(),c.toInt())
    }
    fun newer(candidate:String, installed:String):Boolean {
        val next=parts(candidate) ?: return false
        val current=parts(installed) ?: return false
        for(i in 0..2) if(next[i]!=current[i]) return next[i]>current[i]
        return false
    }
    fun latest():String {
        val connection=URL("https://api.github.com/repos/joaodorast/geoshift/releases/latest").openConnection() as HttpsURLConnection
        return try {
            connection.connectTimeout=5000
            connection.readTimeout=6000
            connection.setRequestProperty("User-Agent","GeoShift-Android")
            connection.setRequestProperty("Accept","application/vnd.github+json")
            check(connection.responseCode==200)
            val json=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag=json.getString("tag_name")
            require(parts(tag)!=null && !json.getBoolean("draft") && !json.getBoolean("prerelease"))
            val assets=json.getJSONArray("assets")
            require((0 until assets.length()).any {
                val file=assets.getJSONObject(it)
                file.optString("name")=="GeoShift-$tag.apk" && file.optString("state")=="uploaded"
            })
            tag.removePrefix("v")
        } finally { connection.disconnect() }
    }
}
