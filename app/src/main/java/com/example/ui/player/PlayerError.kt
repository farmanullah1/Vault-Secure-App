package com.example.ui.player

import androidx.media3.common.PlaybackException

data class PlayerError(
    val category: String,
    val message: String,
    val canTrySoftware: Boolean,
    val canRetry: Boolean = true,
    val canOpenExternally: Boolean = true
)

object PlayerErrorMapper {
    fun mapError(e: PlaybackException?, offline: Boolean = false): PlayerError = when {
        offline -> PlayerError("storage", "SD card not available", false)
        e == null -> PlayerError("unknown", "Playback stopped unexpectedly.", true)
        e.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
            PlayerError("missing", "File not found. It may have been moved or deleted.", false)
        e.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
            PlayerError("permission", "No access to this file. Choose the folder again.", false)
        e.errorCode in setOf(
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
        ) -> PlayerError("decoder", "This device can't decode this video in hardware.", canTrySoftware = true)
        e.errorCode in setOf(
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
        ) -> PlayerError("format", "Can't play this file. It may be damaged or use an unsupported format.", canTrySoftware = true)
        else -> PlayerError("unknown", "Playback stopped unexpectedly.", canTrySoftware = true)
    }
}
