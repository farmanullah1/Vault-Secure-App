package com.example.security

import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import com.example.core.DiagLog
import java.io.File
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.RandomAccessFile

/**
 * Centralized scratch-file hardening for plaintext PDF renders and backup staging ZIPs.
 * Overwrites temporary bytes with zeros before unlinking, sweeps orphaned files on boot,
 * and prefers anonymous RAM-backed file descriptors (`memfd_create`) on Android 11+ (API 30+).
 */
object SecureTempFiles {

    val SCRATCH_PREFIXES: List<String> = listOf(
        "pdf_mem_",
        "vbk3_dryrun_",
        "vbk3_stage_",
        "vbk3_restore_"
    )

    private const val ZERO_CHUNK_BYTES = 64 * 1024
    const val DEFAULT_MAX_OVERWRITE_BYTES: Long = 64L * 1024L * 1024L

    /**
     * Best-effort zero-overwrite up to [maxOverwriteBytes] followed by deletion.
     * Never throws; safe inside `finally` blocks and Robolectric unit tests.
     */
    fun shredAndDelete(
        file: File?,
        maxOverwriteBytes: Long = DEFAULT_MAX_OVERWRITE_BYTES
    ): Boolean {
        if (file == null) return false
        return runCatching {
            if (!file.exists()) return@runCatching true
            if (file.isFile) {
                val len = file.length()
                val toOverwrite = len.coerceAtLeast(0L).coerceAtMost(maxOverwriteBytes)
                if (toOverwrite > 0L) {
                    val zeros = ByteArray(ZERO_CHUNK_BYTES)
                    runCatching {
                        RandomAccessFile(file, "rw").use { raf ->
                            raf.seek(0L)
                            var remaining = toOverwrite
                            while (remaining > 0L) {
                                val chunk = minOf(zeros.size.toLong(), remaining).toInt()
                                raf.write(zeros, 0, chunk)
                                remaining -= chunk
                            }
                            runCatching { raf.fd.sync() }
                        }
                    }
                }
            }
            val deleted = file.delete()
            if (!deleted && file.exists()) {
                file.deleteOnExit()
            }
            deleted
        }.getOrDefault(false)
    }

    /**
     * Scans [cacheDir] and shreds/removes any leftover scratch files from interrupted sessions.
     * Unrelated cache entries are left untouched.
     */
    fun purgeOrphanedScratchFiles(cacheDir: File?): Int {
        if (cacheDir == null || !cacheDir.exists() || !cacheDir.isDirectory) return 0
        val children = cacheDir.listFiles() ?: return 0
        var purged = 0
        for (child in children) {
            if (child.isFile && SCRATCH_PREFIXES.any { child.name.startsWith(it) }) {
                if (shredAndDelete(child)) {
                    purged++
                }
            }
        }
        if (purged > 0) {
            DiagLog.i("SecureTempFiles", "Purged $purged orphaned scratch file(s) from cache")
        }
        return purged
    }

    /**
     * Opens a seekable read-only [ParcelFileDescriptor] containing [plainBytes] for `PdfRenderer`.
     * Uses anonymous RAM-backed `memfd_create` on API 30+; falls back to a temporary file inside
     * [cacheDir] whose handle is returned in `second` so the caller can shred and delete it once
     * the descriptor is opened/unlinked or closed.
     */
    fun openPdfDescriptorFromBytes(
        cacheDir: File,
        plainBytes: ByteArray
    ): Pair<ParcelFileDescriptor, File?> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val memFd = runCatching { createMemFdDescriptor(plainBytes) }.getOrNull()
            if (memFd != null) {
                return memFd to null
            }
        }
        val tmp = File.createTempFile("pdf_mem_", ".pdf", cacheDir)
        return try {
            FileOutputStream(tmp).use { fos ->
                fos.write(plainBytes)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            val pfd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd to tmp
        } catch (t: Throwable) {
            shredAndDelete(tmp)
            throw t
        }
    }

    private fun createMemFdDescriptor(plainBytes: ByteArray): ParcelFileDescriptor {
        var rawFd: FileDescriptor? = null
        return try {
            rawFd = Os.memfd_create("pdf_mem", OsConstants.MFD_CLOEXEC)
            var offset = 0
            while (offset < plainBytes.size) {
                val written = Os.write(rawFd, plainBytes, offset, plainBytes.size - offset)
                if (written <= 0) error("Short write to memfd")
                offset += written
            }
            Os.lseek(rawFd, 0L, OsConstants.SEEK_SET)
            val duplicated = ParcelFileDescriptor.dup(rawFd)
            runCatching { Os.close(rawFd) }
            rawFd = null
            duplicated
        } catch (t: Throwable) {
            if (rawFd != null) {
                runCatching { Os.close(rawFd) }
            }
            throw t
        }
    }
}
