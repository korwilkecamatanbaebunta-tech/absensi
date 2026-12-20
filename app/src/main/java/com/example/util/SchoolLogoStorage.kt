package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object SchoolLogoStorage {
    private const val LOGO_FILE_NAME = "custom_school_logo.png"

    private fun logoFile(context: Context): File = File(context.filesDir, LOGO_FILE_NAME)

    fun hasCustomLogo(context: Context): Boolean {
        val file = logoFile(context)
        return file.exists() && file.length() > 0L
    }

    suspend fun saveLogoFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

            val maxDim = 512
            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= maxDim &&
                bounds.outHeight / (sampleSize * 2) >= maxDim
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching false

            val scale = minOf(
                maxDim.toFloat() / rawBitmap.width.toFloat(),
                maxDim.toFloat() / rawBitmap.height.toFloat(),
                1f
            )
            val finalBitmap = if (scale < 1f) {
                val targetW = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
                val targetH = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true).also {
                    if (it != rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val dest = logoFile(context)
            FileOutputStream(dest).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            finalBitmap.recycle()
            true
        }.getOrDefault(false)
    }

    suspend fun resetToDefault(context: Context): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = logoFile(context)
            if (file.exists()) file.delete() else true
        }.getOrDefault(false)
    }

    suspend fun loadCustomLogoBitmap(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val file = logoFile(context)
            if (!file.exists() || file.length() <= 0L) return@runCatching null
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }
}

class SchoolLogoState(
    val imageBitmap: ImageBitmap?,
    val hasCustomLogo: Boolean,
    val refresh: () -> Unit
)

@Composable
fun rememberSchoolLogoState(context: Context, versionKey: Int = 0): SchoolLogoState {
    var localVersion by remember { mutableIntStateOf(0) }
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(context, versionKey, localVersion) {
        val loaded = SchoolLogoStorage.loadCustomLogoBitmap(context)
        bitmap = loaded?.asImageBitmap()
    }

    return remember(bitmap, localVersion, versionKey) {
        SchoolLogoState(
            imageBitmap = bitmap,
            hasCustomLogo = bitmap != null,
            refresh = { localVersion++ }
        )
    }
}
