package com.example.ui.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import com.example.ui.components.TransientMessenger

/**
 * Headphone and device audio output guards per Spec v5 Appendix C.9.
 */
class HeadphoneGuard(
    private val ctx: Context,
    private val playerProvider: () -> Player?,
    private val messenger: TransientMessenger,
    private val enabled: () -> Boolean,
    private val onResetBoost: () -> Unit = {}
) {
    constructor(
        ctx: Context,
        player: Player,
        messenger: TransientMessenger,
        enabled: () -> Boolean,
        onResetBoost: () -> Unit = {}
    ) : this(ctx, { player }, messenger, enabled, onResetBoost)

    private val am = ctx.getSystemService(AudioManager::class.java)
    private var hadExternal = hasExternalOutput()

    private val cb = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removed: Array<AudioDeviceInfo>) {
            if (enabled() && removed.any(::isExternal) && !hasExternalOutput()) {
                silence()
            }
            hadExternal = hasExternalOutput()
        }

        override fun onAudioDevicesAdded(added: Array<AudioDeviceInfo>) {
            hadExternal = hasExternalOutput()
        }
    }

    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (enabled() && i.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                silence()
            }
        }
    }

    fun start() {
        am?.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
        runCatching {
            ContextCompat.registerReceiver(
                ctx,
                noisy,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
    }

    fun stop() {
        am?.unregisterAudioDeviceCallback(cb)
        runCatching { ctx.unregisterReceiver(noisy) }
    }

    private fun silence() {
        playerProvider()?.let { p ->
            p.pause()
            p.volume = 0f
        }
        runCatching {
            am?.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        }
        onResetBoost()
        messenger.show("Headphones disconnected. Playback paused and volume set to 0.")
    }

    private fun isExternal(d: AudioDeviceInfo): Boolean = d.type in setOf(
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO
    )

    private fun hasExternalOutput(): Boolean =
        am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.any(::isExternal) ?: false
}

/**
 * Phone lock guard per Spec v5 Appendix C.10.
 */
class PhoneLockGuard(
    private val ctx: Context,
    private val onLockDetected: () -> Unit
) {
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                onLockDetected()
            }
        }
    }

    fun start() {
        runCatching {
            ContextCompat.registerReceiver(
                ctx,
                receiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
    }

    fun stop() {
        runCatching {
            ctx.unregisterReceiver(receiver)
        }
    }
}
