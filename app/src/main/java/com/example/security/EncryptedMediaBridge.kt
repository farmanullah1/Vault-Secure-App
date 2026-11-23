package com.example.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import coil.ImageLoader
import coil.decode.DataSource as CoilDataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.size.pxOrElse
import java.io.File
import java.io.IOException

/**
 * Media3 DataSource.Factory that transparently streams random-access decrypted
 * slices from vblob:// internal encrypted vault blobs while delegating all
 * standard URIs (content://, file://) to DefaultDataSource.
 */
@UnstableApi
class VaultMediaDataSourceFactory(private val context: Context) : DataSource.Factory {
    override fun createDataSource(): DataSource = VaultMediaDataSource(context)
}

@UnstableApi
class VaultMediaDataSource(private val context: Context) : BaseDataSource(/* isNetwork = */ false) {
    private val delegate = DefaultDataSource.Factory(context).createDataSource()
    private var activeBlobFile: File? = null
    private var activeUri: Uri? = null
    private var currentPos: Long = 0L
    private var bytesRemaining: Long = 0L
    private var usingBlob = false
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        activeUri = dataSpec.uri
        if (VaultBlobUri.isVaultBlob(dataSpec.uri.toString())) {
            transferInitializing(dataSpec)
            val blobFile = VaultBlobUri.resolveFile(context, dataSpec.uri.toString())
                ?: throw IOException("Invalid encrypted vault URI: ${dataSpec.uri}")
            val header = MasterVaultCipher.readHeader(blobFile)
                ?: throw IOException("Encrypted vault blob missing or corrupted: ${blobFile.name}")

            if (dataSpec.position > header.plaintextLength) {
                throw IOException("Seek position beyond EOF")
            }

            usingBlob = true
            activeBlobFile = blobFile
            currentPos = dataSpec.position
            val available = header.plaintextLength - currentPos
            bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                minOf(dataSpec.length, available)
            } else {
                available
            }
            opened = true
            transferStarted(dataSpec)
            return bytesRemaining
        }

        usingBlob = false
        return delegate.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (!usingBlob) return delegate.read(buffer, offset, length)
        if (length == 0) return 0
        if (bytesRemaining <= 0L) return C.RESULT_END_OF_INPUT

        val file = activeBlobFile ?: return C.RESULT_END_OF_INPUT
        val toRead = minOf(length.toLong(), bytesRemaining).toInt()
        val bytesRead = MasterVaultCipher.readSlice(file, currentPos, buffer, offset, toRead)
        if (bytesRead <= 0) return C.RESULT_END_OF_INPUT

        currentPos += bytesRead
        bytesRemaining -= bytesRead
        bytesTransferred(bytesRead)
        return bytesRead
    }

    override fun getUri(): Uri? = if (usingBlob) activeUri else delegate.uri

    override fun close() {
        if (usingBlob) {
            activeUri = null
            activeBlobFile = null
            if (opened) {
                opened = false
                transferEnded()
            }
            usingBlob = false
        } else {
            delegate.close()
        }
    }
}

/**
 * Coil Fetcher that decodes vblob:// encrypted photos strictly in memory with
 * sample-size downscaling (no plaintext temp files on flash).
 */
class VaultBlobCoilFetcher(
    private val context: Context,
    private val uri: Uri,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val file = VaultBlobUri.resolveFile(context, uri.toString()) ?: return null
        if (!file.exists()) return null
        val bytes = MasterVaultCipher.decryptToBytes(file)
        if (bytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        val reqW = options.size.width.pxOrElse { 1080 }
        val reqH = options.size.height.pxOrElse { 1080 }
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            ?: return null

        return DrawableResult(
            drawable = BitmapDrawable(context.resources, bitmap),
            isSampled = sampleSize > 1,
            dataSource = CoilDataSource.DISK
        )
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (!VaultBlobUri.isVaultBlob(data.toString())) return null
            return VaultBlobCoilFetcher(context.applicationContext, data, options)
        }
    }
}
