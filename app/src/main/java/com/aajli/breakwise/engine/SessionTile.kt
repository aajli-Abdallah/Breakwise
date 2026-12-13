package com.aajli.breakwise.engine

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.text.format.DateFormat
import android.util.Log
import com.aajli.breakwise.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Date

/** Quick Settings tile. Tap: start the session; while running, pause; while paused, resume. */
class SessionTile : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onStartListening() {
        refresh()
    }

    override fun onClick() {
        val p = AppPrefs.get(this)
        val app = applicationContext
        scope.launch {
            try {
                when {
                    p.sessionStart.value == 0L -> BreakEngine.startSession(app)
                    p.pausedAt.value > 0L -> BreakEngine.resume(app)
                    else -> BreakEngine.pause(app)
                }
            } catch (e: Exception) {
                Log.w("SessionTile", "Tile action failed", e)
            }
            refresh()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val p = AppPrefs.get(this)
        val s = Locales.localized(this)
        val active = p.sessionStart.value > 0L
        val paused = p.pausedAt.value > 0L
        val next = p.nextBreakAt.value
        tile.label = s.getString(R.string.app_name)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = when {
                !active -> s.getString(R.string.tile_idle)
                paused -> s.getString(R.string.tile_paused)
                next > 0L -> s.getString(R.string.tile_running, DateFormat.getTimeFormat(this).format(Date(next)))
                else -> s.getString(R.string.tile_idle)
            }
        }
        tile.updateTile()
    }
}
