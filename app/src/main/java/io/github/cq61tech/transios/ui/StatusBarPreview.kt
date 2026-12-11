package io.github.cq61tech.transios.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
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

@Composable
fun StatusBarLivePreview(
    config: TransiOSConfig,
    modifier: Modifier = Modifier
) {
    val clockText = when {
        config.statusBarEra == StatusBarEra.IPADOS && config.clockShowSeconds -> "9:41:12  Thu, Dec 10"
        config.statusBarEra == StatusBarEra.IPADOS -> "9:41  Thu, Dec 10"
        config.clockShowSeconds -> "9:41:12"
        else -> "9:41"
    }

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

            val clockAlignment = when (config.clockPosition) {
                ClockPosition.LEFT -> Alignment.CenterStart
                ClockPosition.CENTER -> Alignment.Center
                ClockPosition.RIGHT -> Alignment.CenterEnd
            }

            val clockPaddingStart = if (config.clockPosition == ClockPosition.LEFT && config.cutoutPosition == CutoutPosition.LEFT) 22.dp else 0.dp
            val clockPaddingEnd = if (config.clockPosition == ClockPosition.RIGHT && config.cutoutPosition == CutoutPosition.RIGHT) 22.dp else 0.dp

            Box(
                modifier = Modifier
                    .align(clockAlignment)
                    .padding(start = clockPaddingStart, end = clockPaddingEnd)
                    .then(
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

            if (config.clockPosition != ClockPosition.RIGHT) {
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
                                text = "84%",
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
                            level = 84
                        )
                    }
                }
            }
        }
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
            val gap = 1.1.dp.toPx()
            val diameter = (size.width - gap * (count - 1)) / count
            val radius = diameter / 2f
            val strokePx = 0.85.dp.toPx()
            val cy = size.height / 2f
            for (i in 0 until count) {
                val cx = i * (diameter + gap) + radius
                if (i < 4) {
                    drawCircle(
                        color = Color.White,
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                } else {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = radius - strokePx / 2f,
                        center = Offset(cx, cy),
                        style = Stroke(width = strokePx)
                    )
                }
            }
        } else if (era == StatusBarEra.IOS_6) {
            val ratios = floatArrayOf(0.28f, 0.45f, 0.63f, 0.81f, 1.00f)
            val gap = 1.25.dp.toPx()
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
        val bandThickness = (if (era == StatusBarEra.IOS_27) 1.85.dp else 1.62.dp).toPx()
        val startDeg = 226f
        val sweepDeg = 88f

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

        val outerR = size.height * 0.89f
        val midR = size.height * 0.59f
        drawPath(path = buildSector(outerR, outerR - bandThickness), color = Color.White)
        drawPath(path = buildSector(midR, midR - bandThickness), color = Color.White)
        drawCircle(
            color = Color.White,
            radius = 1.38.dp.toPx(),
            center = Offset(cx, apexY - 1.35.dp.toPx())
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
    Canvas(modifier = Modifier.size(width = 25.dp, height = 12.dp)) {
        val capW = 1.35.dp.toPx()
        val capGap = 0.95.dp.toPx()
        val bodyW = size.width - capW - capGap
        val bodyH = size.height
        val corner = when {
            era == StatusBarEra.IOS_6 -> 1.8.dp.toPx()
            era == StatusBarEra.IOS_27 -> 4.2.dp.toPx()
            percentMode == BatteryPercentMode.INSIDE -> 3.8.dp.toPx()
            era == StatusBarEra.IOS_10 -> 2.6.dp.toPx()
            else -> 3.4.dp.toPx()
        }

        val capH = bodyH * 0.36f
        val capTop = (bodyH - capH) / 2f
        val capPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(bodyW + capGap, capTop, bodyW + capGap + capW, capTop + capH),
                    topLeft = CornerRadius(0.3.dp.toPx()),
                    bottomLeft = CornerRadius(0.3.dp.toPx()),
                    topRight = CornerRadius(capW),
                    bottomRight = CornerRadius(capW)
                )
            )
        }
        drawPath(path = capPath, color = Color.White.copy(alpha = 0.42f))

        if (percentMode == BatteryPercentMode.INSIDE || era == StatusBarEra.IOS_27) {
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
                    color = Color.White,
                    topLeft = Offset.Zero,
                    size = Size(fillW, bodyH)
                )
            }

            if (percentMode == BatteryPercentMode.INSIDE) {
                val label = clamped.toString()
                val style = TextStyle(
                    fontSize = 9.2.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.35).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
                val layout = textMeasurer.measure(text = label, style = style)
                val textTopLeft = Offset(
                    x = (bodyW - layout.size.width) / 2f,
                    y = (bodyH - layout.size.height) / 2f
                )
                clipRect(left = 0f, top = 0f, right = fillW, bottom = bodyH) {
                    drawText(
                        textLayoutResult = layout,
                        color = Color.Black,
                        topLeft = textTopLeft
                    )
                }
                clipRect(left = fillW, top = 0f, right = bodyW, bottom = bodyH) {
                    drawText(
                        textLayoutResult = layout,
                        color = Color.White,
                        topLeft = textTopLeft
                    )
                }
            }
        } else {
            val strokeW = 1.1.dp.toPx()
            val halfStroke = strokeW / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(bodyW - strokeW, bodyH - strokeW),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = strokeW)
            )
            val pad = 1.85.dp.toPx()
            val maxInnerW = (bodyW - pad * 2f).coerceAtLeast(0f)
            val fillW = (maxInnerW * (clamped / 100f)).coerceAtLeast(if (clamped > 0) 1.5.dp.toPx() else 0f)
            val innerCorner = (corner - pad * 0.55f).coerceAtLeast(1.dp.toPx())
            if (fillW > 0f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(pad, pad),
                    size = Size(fillW, bodyH - pad * 2f),
                    cornerRadius = CornerRadius(innerCorner, innerCorner)
                )
            }
        }
    }
}
