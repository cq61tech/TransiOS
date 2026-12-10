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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        config.statusBarEra == StatusBarEra.IPADOS && config.clockShowSeconds -> "09:41:12  Thu, Dec 10"
        config.statusBarEra == StatusBarEra.IPADOS -> "09:41  Thu, Dec 10"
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
                    letterSpacing = (-0.2).sp
                )
            }

            if (config.clockPosition != ClockPosition.RIGHT) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = if (config.cutoutPosition == CutoutPosition.RIGHT) 22.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SignalIcon(era = config.statusBarEra)
                    WifiIcon(era = config.statusBarEra)
                    BatteryIcon(era = config.statusBarEra)
                }
            }
        }
    }
}

@Composable
private fun SignalIcon(era: StatusBarEra) {
    Canvas(modifier = Modifier.size(width = 18.dp, height = 12.dp)) {
        if (era == StatusBarEra.IOS_10) {
            val dotR = size.height * 0.20f
            val step = size.width / 5f
            for (i in 0 until 5) {
                drawCircle(
                    color = if (i < 4) Color.White else Color.White.copy(alpha = 0.35f),
                    radius = dotR,
                    center = Offset(step * i + dotR, size.height / 2f)
                )
            }
        } else {
            val count = if (era == StatusBarEra.IOS_6) 5 else 4
            val gap = 1.6.dp.toPx()
            val barW = (size.width - gap * (count - 1)) / count
            val radius = when (era) {
                StatusBarEra.IOS_6 -> 0f
                StatusBarEra.IOS_27 -> barW / 2f
                else -> 1.2.dp.toPx()
            }
            for (i in 0 until count) {
                val h = size.height * (0.35f + 0.65f * ((i + 1f) / count))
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
    val strokeW = if (era == StatusBarEra.IOS_27) 2.dp else 1.5.dp
    Canvas(modifier = Modifier.size(width = 15.dp, height = 12.dp)) {
        val sw = strokeW.toPx()
        val cx = size.width / 2f
        val cy = size.height * 0.85f
        listOf(0.85f, 0.56f).forEach { scale ->
            val r = size.width * 0.5f * scale
            drawArc(
                color = Color.White,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        }
        drawCircle(color = Color.White, radius = sw * 0.8f, center = Offset(cx, cy))
    }
}

@Composable
private fun BatteryIcon(era: StatusBarEra) {
    Canvas(modifier = Modifier.size(width = 24.dp, height = 12.dp)) {
        val bodyW = size.width - 3.dp.toPx()
        val corner = when (era) {
            StatusBarEra.IOS_6 -> 1.5.dp.toPx()
            StatusBarEra.IOS_27 -> 4.dp.toPx()
            else -> 3.dp.toPx()
        }
        if (era == StatusBarEra.IOS_27) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset.Zero,
                size = Size(bodyW, size.height),
                cornerRadius = CornerRadius(corner, corner)
            )
        } else {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset.Zero,
                size = Size(bodyW, size.height),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 1.2.dp.toPx())
            )
            val pad = 2.dp.toPx()
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pad, pad),
                size = Size((bodyW - pad * 2f) * 0.82f, size.height - pad * 2f),
                cornerRadius = CornerRadius(corner * 0.6f, corner * 0.6f)
            )
        }
        drawRoundRect(
            color = Color.White.copy(alpha = 0.7f),
            topLeft = Offset(bodyW + 1.dp.toPx(), size.height * 0.3f),
            size = Size(2.dp.toPx(), size.height * 0.4f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}
