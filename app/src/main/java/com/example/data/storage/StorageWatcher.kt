package com.example.data.storage

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.core.DiagLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class StorageState {
    OK,
    OFFLINE,
    READ_ONLY
}

/**
 * StorageWatcher conforming to Master Spec 04 §X-C.
 * Monitors SD card / external storage availability via Media broadcasts and TreeUri accessibility checks.
 */
class StorageWatcher(
    private val context: Context,
    private val scope: CoroutineScope,
    private val ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO,
    private val roots: () -> List<Uri>
) {
    private val _state = MutableStateFlow(StorageState.OK)
    val state = _state.asStateFlow()
    private var receiver: BroadcastReceiver? = null

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                refresh()
            }
        }
        try {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        } catch (_: Exception) {
            // Receiver registration fallback
        }
        refresh()
    }

    fun stop() {
        receiver?.let { runCatching { context.unregisterReceiver(it) } }
        receiver = null
    }

    fun refresh() = scope.launch(ioDispatcher) {
        val list = roots()
        if (list.isEmpty()) {
            _state.value = StorageState.OK
            return@launch
        }
        val readable = list.count { uri ->
            runCatching {
                DocumentFile.fromTreeUri(context, uri)?.let { d -> d.exists() && d.canRead() } == true
            }.getOrDefault(false)
        }
        _state.value = if (readable == 0) StorageState.OFFLINE else StorageState.OK
        DiagLog.i("storage", "state=${_state.value} roots=${list.size} readable=$readable")
    }
}
