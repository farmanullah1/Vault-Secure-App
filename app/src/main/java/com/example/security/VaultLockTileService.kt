package com.example.security

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.R

/**
 * Android Quick Settings Tile that lets the user scrub any sensitive clipboard secret
 * and trigger an immediate Vault Panic Lock back to the active disguise cover from anywhere.
 */
class VaultLockTileService : TileService() {

    companion object {
        const val ACTION_PANIC_LOCK = "com.example.ACTION_PANIC_LOCK"
    }

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(R.string.qs_tile_lock_label)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = if (SensitiveClipboardManager.remainingClearSeconds.value > 0) {
                    getString(R.string.qs_tile_clipboard_active)
                } else {
                    getString(R.string.qs_tile_lock_subtitle)
                }
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        // Scrub clipboard immediately even if MainActivity is backgrounded
        SensitiveClipboardManager.clearNow(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            action = ACTION_PANIC_LOCK
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                applicationContext,
                9901,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            startLegacyActivityAndCollapse(intent)
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startLegacyActivityAndCollapse(intent: Intent) {
        startActivityAndCollapse(intent)
    }
}
