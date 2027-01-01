package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream

/**
 * Strictly isolated, offline starter pack for the Decoy vault.
 * Uses dedicated preferences and filesDir/decoy_starter/ so ZERO real Room tables,
 * backups, duplicate scans, or orphan audits ever touch or leak decoy items.
 */
object DecoyStarterVaultStore {
    private const val PREFS_NAME = "decoy_starter_vault_prefs"
    private const val KEY_ENABLED = "starter_pack_enabled"
    private const val DIR_NAME = "decoy_starter"

    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _items = MutableStateFlow<List<VaultMediaItem>>(emptyList())
    val items: StateFlow<List<VaultMediaItem>> = _items.asStateFlow()

    fun install(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val on = sp.getBoolean(KEY_ENABLED, false)
        _enabled.value = on
        if (on) {
            _items.value = buildStarterItems(ctx)
        } else {
            _items.value = emptyList()
        }
    }

    fun setEnabled(enable: Boolean) {
        _enabled.value = enable
        prefs?.edit()?.putBoolean(KEY_ENABLED, enable)?.apply()
        val ctx = appContext
        if (enable && ctx != null) {
            _items.value = buildStarterItems(ctx)
        } else {
            _items.value = emptyList()
            ctx?.let { clearGeneratedFiles(it) }
        }
    }

    private fun clearGeneratedFiles(context: Context) {
        runCatching {
            val dir = File(context.filesDir, DIR_NAME)
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    private fun buildStarterItems(context: Context): List<VaultMediaItem> {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val notes = listOf(
            starterNote(
                id = -9001L,
                title = "Weekly Grocery List.txt",
                folder = "Everyday",
                body = "# Groceries\n- [x] Milk & eggs\n- [x] Whole wheat bread\n- [ ] Fresh tomatoes\n- [ ] Green tea\n- [ ] Cooking oil\n- [ ] Apples & bananas",
                addedAt = now - 2 * dayMs,
                favorite = true
            ),
            starterNote(
                id = -9002L,
                title = "Car Maintenance Log.txt",
                folder = "Everyday",
                body = "# Car Service\n- Oil change: 48,200 km (Next: 53,200 km)\n- Tire pressure: 32 PSI front / 30 PSI rear\n- Battery replaced: 8 months ago\n- Annual inspection due next month",
                addedAt = now - 6 * dayMs,
                favorite = false
            ),
            starterNote(
                id = -9003L,
                title = "Home Wi-Fi & Utility Info.txt",
                folder = "Home",
                body = "# Home Notes\n- Guest Wi-Fi: HomeGuest_24\n- Electricity meter reading reminder: 1st of month\n- Plumber contact: local market hardware desk\n- Filter replacement: every 3 months",
                addedAt = now - 11 * dayMs,
                favorite = false
            ),
            starterNote(
                id = -9004L,
                title = "Weekend Trip Checklist.txt",
                folder = "Everyday",
                body = "# Packing List\n- [ ] Phone charger & power bank\n- [ ] Water bottle\n- [ ] Sunglasses\n- [ ] Light jacket\n- [ ] Travel snacks",
                addedAt = now - 15 * dayMs,
                favorite = true
            ),
            starterNote(
                id = -9005L,
                title = "Books & Movies To Check.txt",
                folder = "Home",
                body = "# Watch & Read\n- Atomic Habits (finish chapter 8)\n- Classic documentary series on nature\n- Ask cousin for recipe notebook",
                addedAt = now - 21 * dayMs,
                favorite = false
            )
        )

        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        val receipts = listOf(
            generateCardImage(
                file = File(dir, "grocery_receipt.png"),
                id = -9101L,
                folder = "Receipts",
                title = "CORNER MARKET",
                lines = listOf(
                    "Milk 1L               $2.40",
                    "Bread Loaf            $1.80",
                    "Eggs (12)             $3.50",
                    "Vegetables            $4.90",
                    "----------------------------",
                    "TOTAL                $12.60",
                    "PAID · CARD ****4021"
                ),
                bgHex = 0xFFF8F9F5.toInt(),
                accentHex = 0xFF334155.toInt(),
                addedAt = now - 3 * dayMs
            ),
            generateCardImage(
                file = File(dir, "parking_pass.png"),
                id = -9102L,
                folder = "Receipts",
                title = "CITY PARKING PASS",
                lines = listOf(
                    "ZONE: B-14 NORTH DECK",
                    "ENTRY: 09:45 AM",
                    "EXIT:  12:15 PM",
                    "DURATION: 2h 30m",
                    "----------------------------",
                    "FEE PAID              $4.00",
                    "REF: PK-88241"
                ),
                bgHex = 0xFFEFF6FF.toInt(),
                accentHex = 0xFF1D4ED8.toInt(),
                addedAt = now - 9 * dayMs
            )
        )
        return (notes + receipts).sortedByDescending { it.dateAdded }
    }

    private fun starterNote(
        id: Long,
        title: String,
        folder: String,
        body: String,
        addedAt: Long,
        favorite: Boolean
    ): VaultMediaItem = VaultMediaItem(
        id = id,
        uriString = "vdecoy://note/${-id}",
        fileName = title,
        mimeType = "text/plain",
        mediaType = MediaType.NOTE.name,
        fileSizeBytes = body.toByteArray(Charsets.UTF_8).size.toLong(),
        dateAdded = addedAt,
        isFavorite = favorite,
        folderName = folder,
        noteContent = MasterVaultCipher.sealText(body),
        sourceId = "decoy_starter",
        tagsCsv = "notes",
        isEncryptedInternal = true
    )

    private fun generateCardImage(
        file: File,
        id: Long,
        folder: String,
        title: String,
        lines: List<String>,
        bgHex: Int,
        accentHex: Int,
        addedAt: Long
    ): VaultMediaItem {
        val w = 720
        val h = 960
        if (!file.exists()) {
            runCatching {
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(bgHex)
                val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
                canvas.drawRoundRect(RectF(48f, 64f, w - 48f, h - 64f), 28f, 28f, cardPaint)
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentHex }
                canvas.drawRoundRect(RectF(48f, 64f, w - 48f, 168f), 28f, 28f, barPaint)
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    textSize = 40f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                canvas.drawText(title, 88f, 132f, titlePaint)
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF1E293B.toInt()
                    textSize = 30f
                    typeface = Typeface.MONOSPACE
                }
                lines.forEachIndexed { idx, txt ->
                    canvas.drawText(txt, 84f, 260f + idx * 66f, linePaint)
                }
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                }
                bmp.recycle()
            }
        }
        return VaultMediaItem(
            id = id,
            uriString = Uri.fromFile(file).toString(),
            fileName = file.name,
            mimeType = "image/png",
            mediaType = MediaType.PHOTO.name,
            fileSizeBytes = file.length().coerceAtLeast(1L),
            dateAdded = addedAt,
            width = w,
            height = h,
            folderName = folder,
            sourceId = "decoy_starter",
            tagsCsv = "receipt",
            isEncryptedInternal = false
        )
    }
}
