package com.example.viewmodel

enum class CameraCaptureMode {
    PHOTO,
    SCAN_PDF,
    QR_2FA
}

sealed class Screen {
    object SimCover : Screen()
    object CalculatorCover : Screen()
    object NotesCover : Screen()
    object WeatherCover : Screen()
    object ClockCover : Screen()
    object PinEntry : Screen()
    object FirstTimePermissions : Screen()
    object VaultMain : Screen()
    data class PhotoViewer(val mediaId: Long) : Screen()
    data class PhotoSlideshow(val mediaId: Long) : Screen()
    data class VideoPlayer(val mediaId: Long) : Screen()
    data class AudioPlayer(val mediaId: Long) : Screen()
    data class NoteViewer(val mediaId: Long) : Screen()
    data class PdfViewer(val mediaId: Long) : Screen()
    data class PhotoMarkup(val mediaId: Long) : Screen()
    object GalleryChecklist : Screen()
    object IntruderLogs : Screen()
    object Duplicates : Screen()
    object Diagnostics : Screen()
    object SecretWallet : Screen()
    data class PrivateCamera(val initialMode: CameraCaptureMode = CameraCaptureMode.PHOTO) : Screen()
    object PrivateBrowser : Screen()
    object FileManager : Screen()
    data class TextFileEditor(val mediaId: Long) : Screen()
    data class ZipArchiveViewer(val mediaId: Long) : Screen()
    object StorageAnalyzer : Screen()
    object FarGallery : Screen()
}

enum class FileManagerCategory {
    DOCS,
    IMAGES,
    VIDEOS,
    AUDIO,
    ARCHIVES,
    APKS,
    LARGE_FILES,
    HIDDEN_FILES,
    RECENTLY_DELETED,
    EXTERNAL_SOURCES,
    FAR_GALLERY
}

enum class VaultTab {
    ALL,
    PHOTOS,
    VIDEOS,
    FILES,
    AUDIO,
    DOCS_NOTES,
    ALBUMS,
    TRASH,
    SETTINGS
}

enum class SortOption {
    DATE_DESC,
    DATE_ASC,
    NAME_ASC,
    SIZE_DESC,
    DURATION_DESC,
    DURATION_ASC
}

enum class GallerySubView {
    ALL,
    RECENTLY_ADDED,
    RECENTLY_VIEWED,
    RECENTLY_PLAYED,
    CONTINUE_PLAYING,
    FAVORITES,
    FAR_GALLERY,
    HIDDEN_ALBUMS
}

enum class TimelineGroupingMode {
    DAY,
    MONTH,
    YEAR
}
