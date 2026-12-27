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
    object ErrorLog : Screen()
    data class PdfStudio(
        val initialMode: String = "MERGE",
        val preselectedIds: List<Long> = emptyList()
    ) : Screen()
    data class PersonalHub(val initialSection: String? = null) : Screen()
    object SecurityAudit : Screen()

    fun safeBreadcrumbLabel(): String = when (this) {
        is SimCover, is CalculatorCover, is NotesCover, is WeatherCover, is ClockCover -> "Cover Screen"
        is PinEntry -> "PIN Entry"
        is FirstTimePermissions -> "Onboarding Permissions"
        is VaultMain -> "Vault Home"
        is PhotoViewer -> "Photo Viewer"
        is PhotoSlideshow -> "Slideshow"
        is VideoPlayer -> "Video Player"
        is AudioPlayer -> "Audio Player"
        is NoteViewer -> "Note Viewer"
        is PdfViewer -> "PDF Viewer"
        is PhotoMarkup -> "Photo Markup"
        is GalleryChecklist -> "Gallery Checklist"
        is IntruderLogs -> "Intruder Logs"
        is Duplicates -> "Duplicate Finder"
        is Diagnostics -> "Health & Diagnostics"
        is SecretWallet -> "Secret Wallet"
        is PrivateCamera -> "Private Camera"
        is PrivateBrowser -> "Private Browser"
        is FileManager -> "File Manager"
        is TextFileEditor -> "Text File Editor"
        is ZipArchiveViewer -> "ZIP Archive Viewer"
        is StorageAnalyzer -> "Storage Analyzer"
        is FarGallery -> "Far-Gallery"
        is ErrorLog -> "Error Log"
        is PdfStudio -> "PDF Studio"
        is PersonalHub -> "Personal Hub"
        is SecurityAudit -> "Security Audit"
    }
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
