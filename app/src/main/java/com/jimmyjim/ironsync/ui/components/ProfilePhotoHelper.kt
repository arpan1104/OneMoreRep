package com.jimmyjim.ironsync.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Loads a gallery image downsampled up to 1024px and normalized for EXIF orientation
 * so interactive crop & pan feels crisp without excessive memory usage.
 */
suspend fun loadCropPreviewBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1024 && bounds.outHeight / sampleSize > 1024) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null

        val rotationDeg = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        if (rotationDeg == 0f) return@runCatching decoded
        val matrix = Matrix().apply { postRotate(rotationDeg) }
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
            if (it !== decoded) decoded.recycle()
        }
    }.getOrNull()
}

/**
 * Renders the user-framed crop region into a crisp 128x128 JPEG data URI (~4-8 KB).
 */
fun cropAndEncodeProfilePhoto(
    source: Bitmap,
    rotationSteps: Int,
    zoom: Float,
    panXNorm: Float,
    panYNorm: Float,
    outputPx: Int = 128
): String {
    val out = Bitmap.createBitmap(outputPx, outputPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val deg = ((rotationSteps % 4) + 4) % 4 * 90f
    val rotatedW = if (rotationSteps % 2 != 0) source.height.toFloat() else source.width.toFloat()
    val rotatedH = if (rotationSteps % 2 != 0) source.width.toFloat() else source.height.toFloat()

    // Base scale fills the square crop box cleanly (ContentScale.Crop equivalent) before user zoom
    val baseScale = max(outputPx / rotatedW, outputPx / rotatedH) * zoom

    val matrix = Matrix().apply {
        postTranslate(-source.width / 2f, -source.height / 2f)
        postRotate(deg)
        postScale(baseScale, baseScale)
        postTranslate(outputPx / 2f + panXNorm * outputPx, outputPx / 2f + panYNorm * outputPx)
    }
    canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

    val baos = ByteArrayOutputStream()
    out.compress(Bitmap.CompressFormat.JPEG, 78, baos)
    out.recycle()
    return "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
}

@Composable
fun ProfilePhotoCropDialog(
    sourceBitmap: Bitmap,
    onCancel: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var zoom by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var panOffset by remember(sourceBitmap) { mutableStateOf(Offset.Zero) }
    var rotationSteps by remember(sourceBitmap) { mutableIntStateOf(0) }

    val boxDp = 248.dp
    val boxPx = with(LocalDensity.current) { boxDp.toPx() }
    val previewPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val drawMatrix = remember { Matrix() }

    fun clampPan(raw: Offset, currentZoom: Float, rotSteps: Int): Offset {
        val rotW = if (rotSteps % 2 != 0) sourceBitmap.height.toFloat() else sourceBitmap.width.toFloat()
        val rotH = if (rotSteps % 2 != 0) sourceBitmap.width.toFloat() else sourceBitmap.height.toFloat()
        val cropScale = max(boxPx / rotW, boxPx / rotH) * currentZoom
        val maxDx = ((rotW * cropScale - boxPx) / 2f).coerceAtLeast(0f)
        val maxDy = ((rotH * cropScale - boxPx) / 2f).coerceAtLeast(0f)
        return Offset(
            x = raw.x.coerceIn(-maxDx, maxDx),
            y = raw.y.coerceIn(-maxDy, maxDy)
        )
    }

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = GymManeColors.BgRaised,
        titleContentColor = GymManeColors.Text,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel("Adjust Photo", color = GymManeColors.Accent)
                Text("Crop Profile Photo", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(boxDp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .border(1.dp, GymManeColors.Border, RoundedCornerShape(18.dp))
                        .pointerInput(rotationSteps) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                zoom = nextZoom
                                panOffset = clampPan(panOffset + pan, nextZoom, rotationSteps)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rotW = if (rotationSteps % 2 != 0) sourceBitmap.height.toFloat() else sourceBitmap.width.toFloat()
                        val rotH = if (rotationSteps % 2 != 0) sourceBitmap.width.toFloat() else sourceBitmap.height.toFloat()
                        val cropScale = max(size.width / rotW, size.height / rotH) * zoom
                        drawMatrix.reset()
                        drawMatrix.postTranslate(-sourceBitmap.width / 2f, -sourceBitmap.height / 2f)
                        drawMatrix.postRotate(((rotationSteps % 4) + 4) % 4 * 90f)
                        drawMatrix.postScale(cropScale, cropScale)
                        drawMatrix.postTranslate(size.width / 2f + panOffset.x, size.height / 2f + panOffset.y)
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawBitmap(sourceBitmap, drawMatrix, previewPaint)
                        }
                    }

                    // Circular crop guide overlay
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    ) {
                        drawRect(color = Color.Black.copy(alpha = 0.56f))
                        val radius = min(size.width, size.height) * 0.46f
                        drawCircle(
                            color = Color.Transparent,
                            radius = radius,
                            center = center,
                            blendMode = BlendMode.Clear
                        )
                        drawCircle(
                            color = GymManeColors.Accent.copy(alpha = 0.9f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Drag or pinch to frame", color = GymManeColors.TextSecondary, fontSize = 11.5.sp)
                        Text("${"%.1f".format(zoom)}x", color = GymManeColors.Accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { z ->
                            zoom = z
                            panOffset = clampPan(panOffset, z, rotationSteps)
                        },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(
                            thumbColor = GymManeColors.Accent,
                            activeTrackColor = GymManeColors.Accent,
                            inactiveTrackColor = GymManeColors.BgRaised2
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GhostPillButton(
                        label = "Rotate",
                        icon = Icons.AutoMirrored.Filled.RotateRight,
                        compact = true,
                        onClick = {
                            val nextRot = (rotationSteps + 1) % 4
                            rotationSteps = nextRot
                            panOffset = clampPan(panOffset, zoom, nextRot)
                        }
                    )
                    GhostPillButton(
                        label = "Reset",
                        icon = Icons.Default.RestartAlt,
                        compact = true,
                        onClick = {
                            zoom = 1f
                            panOffset = Offset.Zero
                            rotationSteps = 0
                        }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel", color = GymManeColors.TextSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val encoded = cropAndEncodeProfilePhoto(
                    source = sourceBitmap,
                    rotationSteps = rotationSteps,
                    zoom = zoom,
                    panXNorm = panOffset.x / boxPx,
                    panYNorm = panOffset.y / boxPx
                )
                onConfirm(encoded)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = GymManeColors.Accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Save Photo", color = GymManeColors.Accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

internal object AvatarPhotoCache {
    private val cache = LruCache<Int, ImageBitmap>(48)

    fun decode(dataUri: String?): ImageBitmap? {
        if (dataUri.isNullOrBlank()) return null
        val key = dataUri.hashCode()
        cache.get(key)?.let { return it }
        val base64Part = dataUri.substringAfter("base64,", dataUri)
        val bytes = runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull() ?: return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return bmp.asImageBitmap().also { cache.put(key, it) }
    }
}
