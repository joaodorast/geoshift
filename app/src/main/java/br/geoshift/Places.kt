package br.geoshift

import android.content.Context
import android.location.Geocoder
import org.json.JSONArray
import java.util.Locale
import java.util.concurrent.Executors

class Places(context: Context) {
    val prefs = context.getSharedPreferences("places",0)
    private val app = context.applicationContext
    val worker = Executors.newSingleThreadExecutor()
    // Uma consulta pendente por tipo. Nunca bloquear a fila de arquivos com o geocodificador.
    private fun geocoderQueue() = java.util.concurrent.ThreadPoolExecutor(
        1, 1, 30L, java.util.concurrent.TimeUnit.SECONDS,
        java.util.concurrent.ArrayBlockingQueue<Runnable>(1),
        java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy()
    ).apply { allowCoreThreadTimeOut(true) }
    val reverse = geocoderQueue()
    val online = geocoderQueue()
    fun close() {
        reverse.shutdownNow()
        online.shutdownNow()
        worker.shutdownNow()
    }
    private val cache = android.util.LruCache<String,List<Point>>(60)
    fun decode(raw: String): List<Point> {
        val a = JSONArray(raw)
        require(a.length() <= 5000)
        return List(a.length()) {
            val row = a.getJSONArray(it)
            Point(row.getDouble(0),row.getDouble(1),row.getString(2).take(240))
        }
    }
    fun read(k: String) = decode(prefs.getString(k,"[]")!!)
    fun write(k: String, list: List<Point>) {
        val a = JSONArray()
        list.distinctBy { it.coords }.take(if(k=="history") 30 else 5000).forEach {
            a.put(JSONArray().put(it.lat).put(it.lon).put(it.label))
        }
        prefs.edit().putString(k,a.toString()).apply()
    }
    fun find(q: String, p: Point?, lang: String): List<Point> {
        val key = lang + (p?.coords ?: q)
        cache.get(key)?.let { return it }
        val geo = Geocoder(app,Locale.forLanguageTag(lang))
        val rows = if (p==null) geo.getFromLocationName(q,8) else geo.getFromLocation(p.lat,p.lon,1)
        return rows.orEmpty().map {
            Point(p?.lat ?: it.latitude,p?.lon ?: it.longitude,it.getAddressLine(0).orEmpty())
        }.also { if(it.isNotEmpty()) cache.put(key,it) }
    }
}
