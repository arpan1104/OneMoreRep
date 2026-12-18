package com.jimmyjim.ironsync.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.ui.theme.AccentThemePreset
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeSelectorSection(
    selectedPreset: AccentThemePreset,
    customColorArgb: Long,
    onSelectPreset: (AccentThemePreset) -> Unit,
    onCustomColorChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showWheel by remember(selectedPreset) { mutableStateOf(selectedPreset == AccentThemePreset.CUSTOM) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Theme Accent")
            Text(
                text = selectedPreset.label,
                color = GymManeColors.Accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AccentThemePreset.entries.forEach { preset ->
                val isSelected = selectedPreset == preset
                val swatchColor = Color(
                    if (preset == AccentThemePreset.CUSTOM) customColorArgb else preset.primaryArgb
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isSelected) GymManeColors.AccentSoft else GymManeColors.BgRaised2)
                        .border(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) GymManeColors.Accent else GymManeColors.Border,
                            shape = RoundedCornerShape(100.dp)
                        )
                        .clickable {
                            if (preset == AccentThemePreset.CUSTOM) {
                                showWheel = true
                                onSelectPreset(AccentThemePreset.CUSTOM)
                            } else {
                                showWheel = false
                                onSelectPreset(preset)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(0.8.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    )
                    Text(
                        text = preset.label,
                        color = if (isSelected) GymManeColors.Accent else GymManeColors.Text,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    )
                }
            }
        }

        if (showWheel) {
            CircularColorWheelPicker(
                initialArgb = customColorArgb,
                onColorChanged = onCustomColorChange
            )
        }
    }
}

@Composable
fun CircularColorWheelPicker(
    initialArgb: Long,
    onColorChanged: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialHsv = remember(initialArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialArgb.toInt(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.42f, 1f)) }

    // Keep state synced when initialArgb is changed externally (e.g. from cloud sync)
    LaunchedEffect(initialArgb) {
        val curArgb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)).toLong() and 0xFFFFFFFFL
        if (curArgb != (initialArgb and 0xFFFFFFFFL)) {
            val nextHsv = FloatArray(3)
            AndroidColor.colorToHSV(initialArgb.toInt(), nextHsv)
            hue = nextHsv[0]
            saturation = nextHsv[1]
            brightness = nextHsv[2].coerceIn(0.42f, 1f)
        }
    }

    fun emitColor(h: Float, s: Float, v: Float) {
        val packed = (AndroidColor.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0x00FFFFFFL) or 0xFF000000L
        onColorChanged(packed)
    }

    val previewColor = remember(hue, saturation, brightness) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    }

    val hueSpectrum = remember {
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red
        )
    }

    SoftCard(
        modifier = modifier.fillMaxWidth(),
        padding = 14.dp,
        containerColor = GymManeColors.BgRaised2
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(188.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(188.dp)
                        .pointerInput(Unit) {
                            fun pickAt(pos: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = min(cx, cy) - 10f
                                if (maxR <= 0f) return
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(maxR)
                                val sat = (dist / maxR).coerceIn(0f, 1f)
                                val angleDeg = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                                hue = angleDeg.toFloat()
                                saturation = sat
                                emitColor(hue, saturation, brightness)
                            }
                            detectTapGestures { pickAt(it) }
                        }
                        .pointerInput(Unit) {
                            fun pickAt(pos: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = min(cx, cy) - 10f
                                if (maxR <= 0f) return
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(maxR)
                                val sat = (dist / maxR).coerceIn(0f, 1f)
                                val angleDeg = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                                hue = angleDeg.toFloat()
                                saturation = sat
                                emitColor(hue, saturation, brightness)
                            }
                            detectDragGestures { change, _ ->
                                change.consume()
                                pickAt(change.position)
                            }
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = min(cx, cy) - 10f

                    // Outer hue ring + radial saturation gradient
                    drawCircle(
                        brush = Brush.sweepGradient(hueSpectrum, center = Offset(cx, cy)),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                            center = Offset(cx, cy),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                    if (brightness < 0.99f) {
                        drawCircle(
                            color = Color.Black.copy(alpha = (1f - brightness).coerceIn(0f, 0.7f)),
                            radius = radius,
                            center = Offset(cx, cy)
                        )
                    }
                    drawCircle(
                        color = GymManeColors.Border,
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Thumb indicator at current (hue, saturation)
                    val rad = (hue * PI / 180.0)
                    val thumbX = cx + (saturation * radius * cos(rad)).toFloat()
                    val thumbY = cy + (saturation * radius * sin(rad)).toFloat()
                    drawCircle(
                        color = previewColor,
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, thumbY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, thumbY),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.5f),
                        radius = 11.5.dp.toPx(),
                        center = Offset(thumbX, thumbY),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(previewColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Brightness", color = GymManeColors.TextSecondary, fontSize = 11.5.sp)
                        Text(
                            text = "${(brightness * 100).toInt()}%",
                            color = GymManeColors.Text,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    Slider(
                        value = brightness,
                        onValueChange = { next ->
                            brightness = next.coerceIn(0.42f, 1f)
                            emitColor(hue, saturation, brightness)
                        },
                        valueRange = 0.42f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = previewColor,
                            activeTrackColor = previewColor,
                            inactiveTrackColor = GymManeColors.Border
                        ),
                        modifier = Modifier.height(28.dp)
                    )
                }
            }
        }
    }
}
