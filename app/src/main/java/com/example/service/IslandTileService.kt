package com.example.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.IslandApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class IslandTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        val app = applicationContext as? IslandApplication ?: return
        syncTile(app.stateCoordinator.settingsState.value.islandEnabled)
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as? IslandApplication ?: return
        val next = !app.stateCoordinator.settingsState.value.islandEnabled
        scope.launch {
            app.settingsRepository.setIslandEnabled(next)
            syncTile(next)
        }
    }

    private fun syncTile(enabled: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (enabled) "Active" else "Paused"
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
