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
    data class Release(val version:String, val size:Long, val digest:String) {
        val url get()="https://github.com/joaodorast/geoshift/releases/download/v$version/GeoShift-v$version.apk"
    }
    fun latest():Release {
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
            val file=(0 until assets.length()).map { assets.getJSONObject(it) }.first {
                it.optString("name")=="GeoShift-$tag.apk" && it.optString("state")=="uploaded"
            }
            val hash=file.getString("digest").removePrefix("sha256:")
            val size=file.getLong("size")
            require(hash.matches(Regex("[0-9a-f]{64}")) && size in 1L..150000000L)
            Release(tag.removePrefix("v"),size,hash)
        } finally { connection.disconnect() }
    }
    @Synchronized
    fun download(context:android.content.Context,release:Release,progress:(Int)->Unit):java.io.File {
        val directory=java.io.File(context.cacheDir,"updates").apply { mkdirs() }
        val file=java.io.File.createTempFile("update-",".apk",directory)
        val c=URL(release.url).openConnection() as HttpsURLConnection
        try {
            c.connectTimeout=15000
            c.readTimeout=30000
            c.setRequestProperty("User-Agent","GeoShift-Android")
            check(c.responseCode==200)
            val digest=java.security.MessageDigest.getInstance("SHA-256")
            var bytes=0L
            var percent=-1
            c.inputStream.use { input ->
                file.outputStream().buffered().use { output ->
                    val block=ByteArray(32768)
                    while(true) {
                        if(Thread.currentThread().isInterrupted) throw InterruptedException()
                        val n=input.read(block)
                        if(n<0) break
                        bytes+=n
                        check(bytes<=release.size)
                        output.write(block,0,n)
                        digest.update(block,0,n)
                        val next=(bytes*100/release.size).toInt()
                        if(next!=percent) { progress(next); percent=next }
                    }
                }
            }
            check(bytes==release.size && digest.digest().joinToString(""){"%02x".format(it)}==release.digest)
            val pm=context.packageManager
            val flags=android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
            val local=pm.getPackageInfo(context.packageName,flags)
            val remote=checkNotNull(pm.getPackageArchiveInfo(file.absolutePath,flags))
            check(remote.packageName==context.packageName && remote.longVersionCode>local.longVersionCode)
            check(remote.versionName==release.version)
            val signers=checkNotNull(local.signingInfo).apkContentsSigners
            check(signers.isNotEmpty() && signers.contentEquals(checkNotNull(remote.signingInfo).apkContentsSigners))
            directory.listFiles()?.filter { it!=file && it.lastModified()<System.currentTimeMillis()-86400000 }?.forEach { it.delete() }
            return file
        } catch(e:Exception) {
            file.delete()
            throw e
        } finally { c.disconnect() }
    }
}
