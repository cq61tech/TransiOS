package io.github.cq61tech.transios.ui

import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cq61tech.transios.data.BatteryPercentMode
import io.github.cq61tech.transios.data.ClockPosition
import io.github.cq61tech.transios.data.CutoutPosition
import io.github.cq61tech.transios.data.StatusBarEra
import io.github.cq61tech.transios.data.TransiOSConfig
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatusBarLivePreview(
    config: TransiOSConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(config.clockShowSeconds) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val waitMs = if (config.clockShowSeconds) {
                (1000L - (nowMillis % 1000L)).coerceAtLeast(100L)
            } else {
                15_000L
            }
            delay(waitMs)
        }
    }

    val batteryLevel = remember(nowMillis / 30_000L) {
        val raw = runCatching {
            context.getSystemService(BatteryManager::class.java)
                ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrNull() ?: 84
        if (raw in 1..100) raw else 84
    }

    val clockText = remember(nowMillis, config.clockShowSeconds, config.statusBarEra) {
        val use24h = DateFormat.is24HourFormat(context)
        val basePattern = if (use24h) {
            if (config.clockShowSeconds) "HH:mm:ss" else "HH:mm"
        } else {
            if (config.clockShowSeconds) "h:mm:ss" else "h:mm"
        }
        val pattern = if (config.statusBarEra == StatusBarEra.IPADOS) {
            "$basePattern  EEE, MMM d"
        } else {
            basePattern
        }
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMillis))
    }

    val previewAlpha = if (config.statusBarEnabled && config.masterEnabled) 1f else 0.45f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A1A1E), Color(0xFF0E0E10))
                )
            )
            .border(0.9.dp, Color(0x28FFFFFF), RoundedCornerShape(24.dp))
            .padding(top = 12.dp, bottom = 18.dp)
            .alpha(previewAlpha)
    ) {
        val cutoutStartExtra = if (config.cutoutPosition == CutoutPosition.LEFT) config.cutoutMarginDp.dp else 0.dp
        val cutoutEndExtra = if (config.cutoutPosition == CutoutPosition.RIGHT) config.cutoutMarginDp.dp else 0.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(
                    start = config.padStartDp.dp + cutoutStartExtra,
                    end = config.padEndDp.dp + cutoutEndExtra
                )
        ) {
            if (config.cutoutPosition == CutoutPosition.CENTER || config.cutoutPosition == CutoutPosition.AUTO) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(74.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black)
                        .border(0.5.dp, Color(0x22FFFFFF), RoundedCornerShape(999.dp))
                )
            } else if (config.cutoutPosition == CutoutPosition.LEFT) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                )
            } else if (config.cutoutPosition == CutoutPosition.RIGHT) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                )
            }

            if (config.clockPosition != ClockPosition.RIGHT) {
                val clockAlignment = when (config.clockPosition) {
                    ClockPosition.LEFT -> Alignment.CenterStart
                    ClockPosition.CENTER -> Alignment.Center
                    ClockPosition.RIGHT -> Alignment.CenterEnd
                }
                val clockPaddingStart = if (config.clockPosition == ClockPosition.LEFT && config.cutoutPosition == CutoutPosition.LEFT) 22.dp else 0.dp
                ClockChip(
                    clockText = clockText,
                    config = config,
                    modifier = Modifier
                        .align(clockAlignment)
                        .padding(start = clockPaddingStart)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = if (config.cutoutPosition == CutoutPosition.RIGHT) 22.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SignalIcon(era = config.statusBarEra)
                WifiIcon(era = config.statusBarEra)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    if (config.batteryPercentMode == BatteryPercentMode.BESIDE) {
                        Text(
                            text = "$batteryLevel%",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                    BatteryIcon(
                        era = config.statusBarEra,
                        percentMode = config.batteryPercentMode,
                        level = batteryLevel
                    )
                }
                if (config.clockPosition == ClockPosition.RIGHT) {
                    ClockChip(clockText = clockText, config = config)
                }
            }
        }
    }
}

@Composable
private fun ClockChip(
    clockText: String,
    config: TransiOSConfig,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.then(
            if (config.clockBluePill) {
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(IosColors.SystemBlue)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            } else {
                Modifier
            }
        )
    ) {
        Text(
            text = clockText,
            color = Color.White,
            fontSize = config.clockSizeSp.coerceIn(11f, 20f).sp,
            fontWeight = if (config.clockBold) FontWeight.SemiBold else FontWeight.Normal,
            letterSpacing = (-0.3).sp
        )
    }
}

@Composable
private fun SignalIcon(era: StatusBarEra) {
    val iconWidth = when (era) {
        StatusBarEra.IOS_10 -> 20.5.dp
        StatusBarEra.IOS_6 -> 17.5.dp
        else -> 17.dp
    }
    Canvas(modifier = Modifier.size(width = iconWidth, height = 11.5.dp)) {
        if (era == StatusBarEra.IOS_10) {
            val count = 5
            val gap = 1.05.dp.toPx()
            val diameter = ((size.width - gap * (count - 1)) / count).coerceAtMost(size.height * 0.56f)
            val totalW = diameter * count + gap * (count - 1)
            val startX = (size.width - totalW) / 2f
            val radius = diameter / 2f
            val strokePx = 0.85.dp.toPx()
            val cy = size.height / 2f
            for (i in 0 until count) {
                val cx = startX + i * (diameter + gap) + radius
                if (i < 4) {
                    drawCircle(
                        color = Color.White,
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                } else {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.80f),
                        radius = radius - strokePx / 2f,
                        center = Offset(cx, cy),
                        style = Stroke(width = strokePx)
                    )
                }
            }
        } else if (era == StatusBarEra.IOS_6) {
            val ratios = floatArrayOf(0.28f, 0.45f, 0.63f, 0.81f, 1.00f)
            val gap = 1.20.dp.toPx()
            val barW = (size.width - gap * (ratios.size - 1)) / ratios.size
            val r = 0.25.dp.toPx()
            for (i in ratios.indices) {
                val h = size.height * ratios[i]
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(r, r)
                )
            }
        } else {
            val ratios = floatArrayOf(0.36f, 0.55f, 0.77f, 1.00f)
            val gap = 1.65.dp.toPx()
            val barW = (size.width - gap * (ratios.size - 1)) / ratios.size
            val radius = if (era == StatusBarEra.IOS_27) barW / 2f else 0.95.dp.toPx()
            for (i in ratios.indices) {
                val h = size.height * ratios[i]
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
        }
    }
}

@Composable
private fun WifiIcon(era: StatusBarEra) {
    Canvas(modifier = Modifier.size(width = 15.5.dp, height = 11.5.dp)) {
        val cx = size.width / 2f
        val apexY = size.height * 0.91f

        if (era == StatusBarEra.IOS_27) {
            val stroke = (1.92.dp.toPx()).coerceAtMost(size.height * 0.18f)
            val outerR = size.height * 0.80f
            drawArc(
                color = Color.White,
                startAngle = 229f,
                sweepAngle = 82f,
                useCenter = false,
                topLeft = Offset(cx - outerR, apexY - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val midR = size.height * 0.50f
            drawArc(
                color = Color.White,
                startAngle = 231f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(cx - midR, apexY - midR),
                size = Size(midR * 2f, midR * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val dotR = 1.52.dp.toPx().coerceAtMost(size.height * 0.145f)
            drawCircle(
                color = Color.White,
                radius = dotR,
                center = Offset(cx, apexY - dotR * 0.85f)
            )
            return@Canvas
        }

        val ios6 = era == StatusBarEra.IOS_6
        val ios10 = era == StatusBarEra.IOS_10
        val bandThickness = when {
            ios6 -> 1.85.dp.toPx()
            ios10 -> 1.22.dp.toPx()
            else -> 1.60.dp.toPx()
        }
        val startDeg = when {
            ios6 -> 222f
            ios10 -> 228f
            else -> 226f
        }
        val sweepDeg = when {
            ios6 -> 96f
            ios10 -> 84f
            else -> 88f
        }

        fun buildSector(outerR: Float, innerR: Float): Path = Path().apply {
            arcTo(
                rect = Rect(cx - outerR, apexY - outerR, cx + outerR, apexY + outerR),
                startAngleDegrees = startDeg,
                sweepAngleDegrees = sweepDeg,
                forceMoveTo = true
            )
            arcTo(
                rect = Rect(cx - innerR, apexY - innerR, cx + innerR, apexY + innerR),
                startAngleDegrees = startDeg + sweepDeg,
                sweepAngleDegrees = -sweepDeg,
                forceMoveTo = false
            )
            close()
        }

        val outerR = size.height * (if (ios10) 0.91f else 0.89f)
        val midR = size.height * (if (ios10) 0.61f else 0.59f)
        drawPath(path = buildSector(outerR, outerR - bandThickness), color = Color.White)
        drawPath(path = buildSector(midR, midR - bandThickness), color = Color.White)
        val dotR = (if (ios10) 1.15.dp else 1.40.dp).toPx()
        drawCircle(
            color = Color.White,
            radius = dotR,
            center = Offset(cx, apexY - dotR * 0.96f)
        )
    }
}

@Composable
private fun BatteryIcon(
    era: StatusBarEra,
    percentMode: BatteryPercentMode,
    level: Int
) {
    val textMeasurer = rememberTextMeasurer()
    val clamped = level.coerceIn(0, 100)
    val ios6 = era == StatusBarEra.IOS_6
    val ios10 = era == StatusBarEra.IOS_10
    val pillEra = era == StatusBarEra.IOS_27
    val insideMode = percentMode == BatteryPercentMode.INSIDE

    val iconWidth = when {
        ios10 -> 26.5.dp
        insideMode -> 25.5.dp
        else -> 24.5.dp
    }
    val iconHeight = if (ios10) 11.dp else 12.dp

    Canvas(modifier = Modifier.size(width = iconWidth, height = iconHeight)) {
        val capW = (if (ios6) 1.6.dp else if (pillEra) 1.5.dp else 1.35.dp).toPx()
        val capGap = (if (ios6) 0.65.dp else 0.95.dp).toPx()
        val bodyW = size.width - capW - capGap
        val bodyH = size.height
        val corner = when {
            ios6 -> 1.5.dp.toPx()
            pillEra -> bodyH / 2f
            ios10 -> 2.0.dp.toPx()
            insideMode -> 3.8.dp.toPx()
            else -> 3.4.dp.toPx()
        }

        val capH = bodyH * (if (ios6) 0.44f else if (pillEra) 0.32f else 0.36f)
        val capTop = (bodyH - capH) / 2f
        val leftCapR = if (pillEra) capW / 2f else 0.3.dp.toPx()
        val capPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(bodyW + capGap, capTop, bodyW + capGap + capW, capTop + capH),
                    topLeft = CornerRadius(leftCapR),
                    bottomLeft = CornerRadius(leftCapR),
                    topRight = CornerRadius(capW),
                    bottomRight = CornerRadius(capW)
                )
            )
        }
        val fillColor = if (clamped <= 20) Color(0xFFFF3B30) else Color.White
        val fullPill = (insideMode || pillEra) && clamped >= 99
        drawPath(path = capPath, color = if (fullPill) fillColor else Color.White.copy(alpha = 0.42f))

        fun drawInsideDigits(fillRightX: Float) {
            val label = clamped.toString()
            val style = TextStyle(
                fontSize = if (clamped >= 100) 8.3.sp else 9.1.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.35).sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
            val layout = textMeasurer.measure(text = label, style = style)
            val textTopLeft = Offset(
                x = (bodyW - layout.size.width) / 2f,
                y = (bodyH - layout.size.height) / 2f
            )
            val onFill = if (clamped <= 20) Color.White else Color.Black
            clipRect(left = 0f, top = 0f, right = fillRightX.coerceIn(0f, bodyW), bottom = bodyH) {
                drawText(
                    textLayoutResult = layout,
                    color = onFill,
                    topLeft = textTopLeft
                )
            }
            clipRect(left = fillRightX.coerceIn(0f, bodyW), top = 0f, right = bodyW, bottom = bodyH) {
                drawText(
                    textLayoutResult = layout,
                    color = Color.White,
                    topLeft = textTopLeft
                )
            }
        }

        if ((insideMode && !ios10) || pillEra) {
            val bodyPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, bodyW, bodyH),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                )
            }
            drawPath(path = bodyPath, color = Color.White.copy(alpha = 0.36f))
            val fillW = bodyW * (clamped / 100f)
            clipPath(bodyPath) {
                drawRect(
                    color = fillColor,
                    topLeft = Offset.Zero,
                    size = Size(fillW, bodyH)
                )
                if (ios6) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.16f),
                        topLeft = Offset.Zero,
                        size = Size(fillW, bodyH * 0.46f)
                    )
                }
            }
            if (ios6) {
                val sw = 0.95.dp.toPx()
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f),
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(bodyW - sw, bodyH - sw),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = sw)
                )
            }
            if (insideMode) {
                drawInsideDigits(fillW)
            }
        } else {
            val strokeW = (if (ios10) 0.90.dp else if (ios6) 1.20.dp else 1.10.dp).toPx()
            val halfStroke = strokeW / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = if (ios10) 0.52f else 0.42f),
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(bodyW - strokeW, bodyH - strokeW),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = strokeW)
            )
            val pad = (if (ios10) 1.55.dp else 1.85.dp).toPx()
            val maxInnerW = (bodyW - pad * 2f).coerceAtLeast(0f)
            val fillW = (maxInnerW * (clamped / 100f)).coerceAtLeast(if (clamped > 0) 1.5.dp.toPx() else 0f)
            val innerCorner = (corner - pad * 0.55f).coerceAtLeast(0.8.dp.toPx())
            if (fillW > 0f) {
                val innerRect = Rect(pad, pad, pad + fillW, bodyH - pad)
                val innerPath = Path().apply {
                    addRoundRect(RoundRect(innerRect, CornerRadius(innerCorner, innerCorner)))
                }
                drawPath(path = innerPath, color = fillColor)
                if (ios6) {
                    clipPath(innerPath) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.18f),
                            topLeft = Offset(innerRect.left, innerRect.top),
                            size = Size(innerRect.width, innerRect.height * 0.48f)
                        )
                    }
                }
            }
            if (insideMode) {
                drawInsideDigits(pad + fillW)
            }
        }
    }
}
