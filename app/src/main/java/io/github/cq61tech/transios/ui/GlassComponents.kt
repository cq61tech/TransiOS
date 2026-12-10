package io.github.cq61tech.transios.ui

import android.graphics.RuntimeShader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.AnimatedImageDecoder
import coil3.request.ImageRequest
import io.github.cq61tech.transios.data.DockStyle
import io.github.cq61tech.transios.data.TransiOSConfig
import kotlin.math.roundToInt

object IosColors {
    val SystemBlue = Color(0xFF0A84FF)
    val SystemGreen = Color(0xFF30D158)
    val SystemOrange = Color(0xFFFF9F0A)
    val SystemRed = Color(0xFFFF453A)
    val CanvasBgTop = Color(0xFF070D1A)
    val CanvasBgBottom = Color(0xFF0D1729)
    val GlassCard = Color(0xAA162033)
    val GlassCardBorder = Color(0x33FFFFFF)
    val GlassDivider = Color(0x1EFFFFFF)
    val TextPrimary = Color(0xFFF5F8FF)
    val TextSecondary = Color(0xFF9FB0CC)
}

private const val LIQUID_GLASS_AGSL = """
uniform float2 uSize;
uniform float uAlpha;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0));
    float topHighlight = smoothstep(0.45, 0.0, uv.y) * 0.24;
    float bottomRim = smoothstep(0.70, 1.0, uv.y) * 0.14;
    float edgeX = pow(abs(uv.x - 0.5) * 2.0, 3.0) * 0.16;
    float caustic = sin(uv.x * 6.28318 + uv.y * 2.4) * 0.035 + 0.035;

    float3 tint = float3(0.42, 0.72, 1.0) * (0.14 + caustic) + float3(1.0) * (topHighlight + bottomRim + edgeX);
    float alpha = clamp((0.24 + topHighlight + edgeX) * uAlpha, 0.0, 0.85);
    return half4(tint * alpha, alpha);
}
"""

@Composable
fun FrozenTopBar(
    title: String,
    versionLabel: String,
    actionIcon: ImageVector,
    actionContentDesc: String,
    onActionClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xE00A1426),
                        Color(0xB80E1B33)
                    )
                )
            )
            .drawBehind {
                drawLine(
                    color = Color(0x38A7D3FF),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = IosColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x2B0A84FF))
                        .border(1.dp, Color(0x660A84FF), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = versionLabel,
                        color = Color(0xFF7EC2FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0x26FFFFFF))
                    .border(1.dp, Color(0x3DFFFFFF), CircleShape)
                    .clickable(onClick = onActionClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = actionContentDesc,
                    tint = IosColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun SkyQuoteBanner(
    quote: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasBannerAsset = remember {
        runCatching {
            context.assets.open("banner_sky.gif").close()
            true
        }.getOrDefault(false)
    }
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(AnimatedImageDecoder.Factory()) }
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(188.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(26.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF071B38),
                        Color(0xFF0E396A),
                        Color(0xFF194B7C)
                    )
                )
            )
            val stars = listOf(
                Offset(0.14f, 0.22f) to 2.2f,
                Offset(0.32f, 0.16f) to 1.8f,
                Offset(0.55f, 0.28f) to 3.0f,
                Offset(0.78f, 0.18f) to 2.4f,
                Offset(0.86f, 0.42f) to 1.6f,
                Offset(0.24f, 0.56f) to 2.0f,
                Offset(0.66f, 0.50f) to 1.7f
            )
            stars.forEach { (pos, radius) ->
                drawCircle(
                    color = Color(0xFFFFF1C1),
                    radius = radius * density,
                    center = Offset(size.width * pos.x, size.height * pos.y)
                )
            }
        }

        if (hasBannerAsset) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/banner_sky.gif")
                    .build(),
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x14000000),
                        0.45f to Color(0x40050B16),
                        1.0f to Color(0xCC040914)
                    )
                )
        )

        Text(
            text = quote,
            color = Color.White,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        )
    }
}

@Composable
fun GlassSectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(IosColors.GlassCard)
            .border(1.dp, IosColors.GlassCardBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                color = Color(0xFF7EC2FF),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
        content()
    }
}

@Composable
fun GlassDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .height(0.8.dp)
            .background(IosColors.GlassDivider)
    )
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) IosColors.SystemBlue else Color(0xFF2D3952),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, Color(0x28FFFFFF), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun IosToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = IosColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = IosColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        IosSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun IosSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = IosColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueLabel,
                color = Color(0xFF7EC2FF),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + ratio * (valueRange.endInclusive - valueRange.start))
                    }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + ratio * (valueRange.endInclusive - valueRange.start))
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackY = size.height / 2f
                val trackHeight = 6.dp.toPx()
                val radius = trackHeight / 2f
                val thumbX = fraction * size.width

                drawRoundRect(
                    color = Color(0xFF283550),
                    topLeft = Offset(0f, trackY - radius),
                    size = androidx.compose.ui.geometry.Size(size.width, trackHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawRoundRect(
                    color = IosColors.SystemBlue,
                    topLeft = Offset(0f, trackY - radius),
                    size = androidx.compose.ui.geometry.Size(thumbX.coerceAtLeast(trackHeight), trackHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(thumbX.coerceIn(10.dp.toPx(), size.width - 10.dp.toPx()), trackY)
                )
            }
        }
    }
}

@Composable
fun <T> IosSegmentedRow(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF10192B))
            .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(14.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (item, label) ->
            val active = item == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (active) IosColors.SystemBlue else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) Color.White else IosColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class DockTabItem(
    val title: String,
    val icon: ImageVector
)

@Composable
fun TransiOSDock(
    tabs: List<DockTabItem>,
    selectedIndex: Int,
    config: TransiOSConfig,
    visible: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val opacity = (config.dockOpacityPercent / 100f).coerceIn(0.2f, 1f)
    val shape = if (config.dockFloating) RoundedCornerShape(999.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val widthFraction = if (config.dockFloating) (config.dockWidthPercent / 100f).coerceIn(0.6f, 1f) else 1f
    val bottomPadding: Dp = if (config.dockFloating) config.dockBottomMarginDp.dp else 0.dp
    val hiddenOffset by animateDpAsState(
        targetValue = if (visible) 0.dp else (config.dockHeightDp + config.dockBottomMarginDp + 48).dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
        label = "dockSlide"
    )

    val liquidShader = remember { RuntimeShader(LIQUID_GLASS_AGSL) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset(y = hiddenOffset)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .height(config.dockHeightDp.dp)
                .shadow(
                    elevation = if (config.dockFloating) 18.dp else 8.dp,
                    shape = shape,
                    ambientColor = Color(0x88000000),
                    spotColor = Color(0xAA000000)
                )
                .clip(shape)
                .background(
                    if (config.dockStyle == DockStyle.BLUR) {
                        Color(0xFF172338).copy(alpha = 0.84f * opacity)
                    } else {
                        Color(0xFF0E1B30).copy(alpha = 0.56f * opacity)
                    }
                )
                .drawBehind {
                    if (config.dockStyle == DockStyle.LIQUID_GLASS) {
                        liquidShader.setFloatUniform("uSize", size.width, size.height)
                        liquidShader.setFloatUniform("uAlpha", opacity)
                        drawRect(brush = ShaderBrush(liquidShader))
                    } else {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.14f * opacity),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                }
                .border(
                    width = if (config.dockStyle == DockStyle.LIQUID_GLASS) 1.2.dp else 0.8.dp,
                    brush = Brush.verticalGradient(
                        if (config.dockStyle == DockStyle.LIQUID_GLASS) {
                            listOf(
                                Color.White.copy(alpha = 0.62f * opacity),
                                Color(0xFF74BEFF).copy(alpha = 0.25f * opacity),
                                Color.White.copy(alpha = 0.35f * opacity)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.24f * opacity),
                                Color.White.copy(alpha = 0.08f * opacity)
                            )
                        }
                    ),
                    shape = shape
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEachIndexed { index, tab ->
                    val active = index == selectedIndex
                    val pillColor by animateColorAsState(
                        targetValue = when {
                            active && config.dockStyle == DockStyle.LIQUID_GLASS -> Color(0x450A84FF)
                            active -> Color(0x33FFFFFF)
                            else -> Color.Transparent
                        },
                        label = "tabPill"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = if (active) Color(0xFF69B9FF) else IosColors.TextSecondary,
                            modifier = Modifier.size(if (config.dockShowLabels) 22.dp else 25.dp)
                        )
                        if (config.dockShowLabels) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.title,
                                color = if (active) Color.White else IosColors.TextSecondary,
                                fontSize = config.dockFontSizeSp.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

fun Float.roundToIntSafe(): Int = roundToInt()
