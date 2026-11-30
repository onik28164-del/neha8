package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.CosmicCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LocalUriImage(
    model: Uri?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDimensionPx: Int = 960
) {
    val context = LocalContext.current
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, model, maxDimensionPx) {
        value = if (model == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val bmp: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(context.contentResolver, model)
                        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            val w = info.size.width
                            val h = info.size.height
                            val maxSide = maxOf(w, h)
                            if (maxSide > maxDimensionPx && maxSide > 0) {
                                val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
                                decoder.setTargetSize(
                                    (w * scale).toInt().coerceAtLeast(1),
                                    (h * scale).toInt().coerceAtLeast(1)
                                )
                            }
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        }
                    } else {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(model)?.use {
                            BitmapFactory.decodeStream(it, null, bounds)
                        }
                        var sampleSize = 1
                        while (
                            (bounds.outWidth / sampleSize) > maxDimensionPx ||
                            (bounds.outHeight / sampleSize) > maxDimensionPx
                        ) {
                            sampleSize *= 2
                        }
                        val opts = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize.coerceAtLeast(1)
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        context.contentResolver.openInputStream(model)?.use {
                            BitmapFactory.decodeStream(it, null, opts)
                        }
                    }
                    bmp?.asImageBitmap()
                }.getOrNull()
            }
        }
    }

    val loaded = imageBitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(CosmicCard))
    }
}
