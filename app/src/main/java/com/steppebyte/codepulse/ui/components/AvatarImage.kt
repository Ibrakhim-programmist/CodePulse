package com.steppebyte.codepulse.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.roundToInt

private object AvatarMemoryCache {
    private val cache = LruCache<String, ImageBitmap>(30)

    fun get(url: String): ImageBitmap? = cache.get(url)

    fun put(url: String, bitmap: ImageBitmap) {
        cache.put(url, bitmap)
    }
}

private suspend fun loadAvatarBitmap(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    AvatarMemoryCache.get(url)?.let { return@withContext it }
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 8000
            readTimeout = 8000
        }
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
        val bitmap = connection.inputStream.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return@withContext null
        val imageBitmap = bitmap.asImageBitmap()
        AvatarMemoryCache.put(url, imageBitmap)
        imageBitmap
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}

fun compressAvatarUri(
    context: Context,
    uri: Uri,
    maxSizePx: Int = 512,
    jpegQuality: Int = 85
): ByteArray? {
    return try {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val largest = max(width, height)
                if (largest > maxSizePx) {
                    val scale = maxSizePx.toFloat() / largest
                    decoder.setTargetSize(
                        (width * scale).roundToInt().coerceAtLeast(1),
                        (height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > maxSizePx * 2) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null
            val largest = max(decoded.width, decoded.height)
            if (largest > maxSizePx) {
                val scale = maxSizePx.toFloat() / largest
                val scaled = Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).roundToInt().coerceAtLeast(1),
                    (decoded.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }
        }

        val output = ByteArrayOutputStream()
        rawBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, output)
        rawBitmap.recycle()
        output.toByteArray()
    } catch (_: Exception) {
        null
    }
}

@Composable
fun AvatarImage(
    avatarUrl: String?,
    username: String,
    size: Dp,
    backgroundColor: Color,
    textColor: Color,
    textStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(avatarUrl) {
        mutableStateOf(avatarUrl?.let { AvatarMemoryCache.get(it) })
    }

    LaunchedEffect(avatarUrl) {
        if (!avatarUrl.isNullOrBlank() && bitmap == null) {
            bitmap = loadAvatarBitmap(avatarUrl)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = username,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = username.ifBlank { "?" }.take(1).uppercase(),
                style = textStyle,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}