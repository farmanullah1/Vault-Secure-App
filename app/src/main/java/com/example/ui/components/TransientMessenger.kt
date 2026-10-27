package com.example.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class Popup(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val isError: Boolean = false
)

class TransientMessenger {
    private val _events = MutableSharedFlow<Popup>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events = _events.asSharedFlow()

    fun show(text: String, isError: Boolean = false) {
        _events.tryEmit(Popup(text = text, isError = isError))
    }

    fun show(text: String, actionLabel: String, onAction: () -> Unit) {
        _events.tryEmit(Popup(text = text, actionLabel = actionLabel, onAction = onAction))
    }
}

val LocalTransientMessenger = staticCompositionLocalOf { TransientMessenger() }
