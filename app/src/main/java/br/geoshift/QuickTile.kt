package br.geoshift

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class QuickTile : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val en = getSharedPreferences("places",0).getBoolean("en",false)
        val live = Simulation.current != null
        qsTile?.apply {
            state = if(live) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitle = if(live) {
                if(en) "Stop GPS" else "Parar GPS"
            } else if(en) "Open map" else "Abrir mapa"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if(Simulation.current != null) {
            stopService(Intent(this,Simulation::class.java))
            qsTile?.apply { state=Tile.STATE_INACTIVE; subtitle="GeoShift"; updateTile() }
        } else {
            val launch=Intent(this,Main::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if(Build.VERSION.SDK_INT>=34) startActivityAndCollapse(
                PendingIntent.getActivity(this,7,launch,PendingIntent.FLAG_IMMUTABLE))
            else openLegacy(launch)
        }
    }
    // A sobrecarga com PendingIntent só existe a partir da API 34.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openLegacy(launch: Intent) = startActivityAndCollapse(launch)
}
