package br.geoshift

import android.app.*
import android.content.Intent
import android.location.*
import android.os.*
import android.widget.Toast

class Simulation : Service() {
    companion object {
        var current: Point? = null
        var destination: Point? = null
        var paused = false
        var speed = 1.5f
        var precision = 5f
        var error = ""
    }
    private val main = Handler(Looper.getMainLooper())
    private val manager by lazy { getSystemService(LocationManager::class.java) }
    private val owned = mutableListOf<String>()
    private var previous = 0L
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop" || intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val channel = "gps"
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channel,"GPS virtual",NotificationManager.IMPORTANCE_LOW))
            val stop = PendingIntent.getService(this,1,Intent(this,Simulation::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
            startForeground(42,Notification.Builder(this,channel).setSmallIcon(R.drawable.mono)
                .setContentTitle("GeoShift • GPS virtual").setContentText("Localização simulada")
                .setContentIntent(PendingIntent.getActivity(this,0,Intent(this,Main::class.java),PendingIntent.FLAG_IMMUTABLE))
                .addAction(android.R.drawable.ic_delete,"Parar / Stop",stop).setOngoing(true).build())
            error = ""
            if (owned.isEmpty()) {
                val available = manager.allProviders
                for (name in listOf("gps","network","fused")) {
                    if (name != "gps" && name !in available) continue
                    try {
                        manager.addTestProvider(name,false,false,false,false,true,true,true,
                            android.location.provider.ProviderProperties.POWER_USAGE_LOW,
                            android.location.provider.ProviderProperties.ACCURACY_FINE)
                        owned.add(name)
                        manager.setTestProviderEnabled(name,true)
                    } catch (e:Exception) {
                        if(name=="gps") throw e
                        if(name in owned) {
                            manager.removeTestProvider(name)
                            owned.remove(name)
                        }
                    }
                }
            }
            current = Point.parse(intent.getStringExtra("point").orEmpty()) ?: error("GPS")
            destination = null
            paused = false
            previous = SystemClock.elapsedRealtime()
            main.removeCallbacksAndMessages(null)
            tick()
        } catch (e: Exception) { fail(e) }
        return START_NOT_STICKY
    }
    private fun tick() {
        try {
            var p = current ?: return
            val now = SystemClock.elapsedRealtime()
            val target = destination
            var velocity = 0f
            if (target != null && !paused) {
                val r = FloatArray(2)
                Location.distanceBetween(p.lat,p.lon,target.lat,target.lon,r)
                val step = speed * (now-previous) / 1000.0
                if (r[0] <= step+0.5) { p = target; destination = null }
                else { p = p.move(r[1].toDouble(),step); velocity = speed }
            }
            previous = now
            for (name in owned.toList()) try { manager.setTestProviderLocation(name,Location(name).apply {
                latitude = p.lat
                longitude = p.lon
                accuracy = precision
                speed = velocity
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            }) } catch(e:Exception) {
                if(name=="gps") throw e
                manager.removeTestProvider(name)
                owned.remove(name)
            }
            current = p
            main.postDelayed({ tick() },1000)
        } catch (e: Exception) { fail(e) }
    }
    private fun fail(e: Exception) {
        error = e.javaClass.simpleName
        Toast.makeText(this,"GPS • $error",Toast.LENGTH_LONG).show()
        stopSelf()
    }
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (getSharedPreferences("places",0).getBoolean("stopOnRemove",false)) stopSelf()
        super.onTaskRemoved(rootIntent)
    }
    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        owned.forEach { runCatching { manager.removeTestProvider(it) }.onFailure { error = it.javaClass.simpleName } }
        owned.clear()
        current = null
        destination = null
        super.onDestroy()
    }
}
