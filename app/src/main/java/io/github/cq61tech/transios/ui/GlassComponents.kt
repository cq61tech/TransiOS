package io.github.cq61tech.transios.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.AnimatedImageDecoder
import coil3.request.ImageRequest
import io.github.cq61tech.transios.R
import io.github.cq61tech.transios.data.DockStyle
import io.github.cq61tech.transios.data.TransiOSConfig
import kotlin.math.roundToInt

object IosColors {
    val SystemBlue = Color(0xFF0A84FF)
    val SystemGreen = Color(0xFF30D158)
    val SystemOrange = Color(0xFFFF9F0A)
    val SystemRed = Color(0xFFFF453A)

    val AmoledBg = Color(0xFF000000)
    val CardSurface = Color(0xFF141416)
    val CardElevated = Color(0xFF1C1C1E)
    val CardBorder = Color(0x1EFFFFFF)
    val HairlineDivider = Color(0x18FFFFFF)
    val SwitchOff = Color(0xFF39393D)
    val SliderTrack = Color(0xFF3A3A3C)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF8E8E93)
    val TextTertiary = Color(0xFF636366)
}

private const val LIQUID_GLASS_OPTICS_AGSL = """
uniform float2 uSize;
uniform float uAlpha;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0));
    float topSpecular = smoothstep(0.32, 0.0, uv.y) * 0.16;
    float bottomRim = smoothstep(0.76, 1.0, uv.y) * 0.09;
    float sideLens = pow(abs(uv.x - 0.5) * 2.0, 4.0) * 0.10;
    float sheen = clamp((topSpecular + bottomRim + sideLens) * uAlpha, 0.0, 0.42);
    return half4(float3(sheen), sheen);
}
"""

@Composable
fun BackdropBlurSurface(
    backdropLayer: GraphicsLayer,
    backdropTick: Long,
    blurRadius: Dp,
    originInRoot: Offset,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val radiusPx = with(density) { blurRadius.toPx().coerceAtLeast(1f) }
    val blurEffect = remember(radiusPx) {
        RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.MIRROR)
            .asComposeRenderEffect()
    }

    Canvas(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer {
                renderEffect = blurEffect
                clip = true
            }
    ) {
        val tick = backdropTick
        if (tick >= 0L && backdropLayer.size.width > 0 && backdropLayer.size.height > 0) {
            translate(left = -originInRoot.x, top = -originInRoot.y) {
                drawLayer(backdropLayer)
            }
        }
    }
}

@Composable
fun FrozenTopBar(
    title: String,
    versionLabel: String,
    actionIcon: ImageVector,
    actionContentDesc: String,
    backdropLayer: GraphicsLayer,
    backdropTick: Long,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
    ) {
        BackdropBlurSurface(
            backdropLayer = backdropLayer,
            backdropTick = backdropTick,
            blurRadius = 26.dp,
            originInRoot = Offset.Zero,
            modifier = Modifier.matchParentSize()
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xCC000000),
                            Color(0x990A0A0C)
                        )
                    )
                )
                .drawBehind {
                    drawLine(
                        color = Color(0x1EFFFFFF),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 0.75.dp.toPx()
                    )
                }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_transios_logo),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.75.dp, Color(0x28FFFFFF), RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    color = IosColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x991C1C1E))
                        .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = versionLabel,
                        color = Color(0xFFE5E5EA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x991C1C1E))
                        .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                        .clickable(onClick = onActionClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = actionContentDesc,
                        tint = Color(0xFFE5E5EA),
                        modifier = Modifier.size(18.dp)
                    )
                }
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
            .clip(RoundedCornerShape(24.dp))
            .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(24.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF071934),
                        Color(0xFF0E325C),
                        Color(0xFF164370)
                    )
                )
            )
            val stars = listOf(
                Offset(0.14f, 0.22f) to 2.0f,
                Offset(0.32f, 0.16f) to 1.6f,
                Offset(0.55f, 0.28f) to 2.6f,
                Offset(0.78f, 0.18f) to 2.2f,
                Offset(0.86f, 0.42f) to 1.5f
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
                        0.0f to Color(0x10000000),
                        0.45f to Color(0x3D000000),
                        1.0f to Color(0xCC000000)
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
            .background(IosColors.CardSurface)
            .border(0.8.dp, IosColors.CardBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                color = IosColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        content()
    }
}

@Composable
fun CollapsibleGlassSectionCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = IosColors.SystemBlue,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.82f),
        label = "sectionChevron"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(IosColors.CardSurface)
            .border(0.8.dp, IosColors.CardBorder, RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(0.7.dp, accentColor.copy(alpha = 0.34f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = IosColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        color = IosColors.TextSecondary,
                        fontSize = 11.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = IosColors.TextSecondary,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .height(0.6.dp)
                        .background(IosColors.HairlineDivider)
                )
                content()
            }
        }
    }
}

@Composable
fun GlassDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp)
            .height(0.6.dp)
            .background(IosColors.HairlineDivider)
    )
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) IosColors.SystemBlue else IosColors.SwitchOff,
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
                .shadow(3.dp, CircleShape)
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
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueLabel,
                color = IosColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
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
                val trackHeight = 4.dp.toPx()
                val radius = trackHeight / 2f
                val thumbRadius = 11.dp.toPx()
                val usableW = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
                val thumbX = thumbRadius + fraction * usableW

                drawRoundRect(
                    color = IosColors.SliderTrack,
                    topLeft = Offset(0f, trackY - radius),
                    size = Size(size.width, trackHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawRoundRect(
                    color = IosColors.SystemBlue,
                    topLeft = Offset(0f, trackY - radius),
                    size = Size(thumbX.coerceAtLeast(trackHeight), trackHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawCircle(
                    color = Color(0x40000000),
                    radius = thumbRadius + 1.dp.toPx(),
                    center = Offset(thumbX, trackY + 1.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbRadius,
                    center = Offset(thumbX, trackY)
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
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1C1C1E))
            .border(0.75.dp, Color(0x1AFFFFFF), RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        items.forEach { (item, label) ->
            val active = item == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) Color(0xFF333336) else Color.Transparent)
                    .then(
                        if (active) {
                            Modifier.border(0.6.dp, Color(0x28FFFFFF), RoundedCornerShape(9.dp))
                        } else {
                            Modifier
                        }
                    )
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
    backdropLayer: GraphicsLayer,
    backdropTick: Long,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val opacity = (config.dockOpacityPercent / 100f).coerceIn(0.25f, 1f)
    val isLiquid = config.dockStyle == DockStyle.LIQUID_GLASS
    val shape = if (config.dockFloating) {
        RoundedCornerShape(999.dp)
    } else {
        RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    }
    val widthFraction = if (config.dockFloating) {
        (config.dockWidthPercent / 100f).coerceIn(0.6f, 1f)
    } else {
        1f
    }
    val bottomPadding: Dp = if (config.dockFloating) config.dockBottomMarginDp.dp else 0.dp

    val hiddenOffset by animateDpAsState(
        targetValue = if (visible) 0.dp else (config.dockHeightDp + config.dockBottomMarginDp + 56).dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.86f),
        label = "dockSlide"
    )

    var dockPosInRoot by remember { mutableStateOf(Offset.Zero) }
    var innerWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFloatIndex by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var lastHoveredIndex by remember { mutableIntStateOf(selectedIndex) }

    val targetFloatIndex = if (isDragging) dragFloatIndex else selectedIndex.toFloat()
    val animatedIndex by animateFloatAsState(
        targetValue = targetFloatIndex,
        animationSpec = spring(
            dampingRatio = if (isDragging) 0.90f else 0.72f,
            stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "dockPillPos"
    )
    val capsuleScale by animateFloatAsState(
        targetValue = if (isDragging && isLiquid) 1.06f else if (isDragging) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "dockCapsuleScale"
    )

    val liquidShader = remember { RuntimeShader(LIQUID_GLASS_OPTICS_AGSL) }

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
                .onGloballyPositioned { coords ->
                    dockPosInRoot = coords.positionInRoot()
                }
                .shadow(
                    elevation = if (config.dockFloating) 20.dp else 8.dp,
                    shape = shape,
                    ambientColor = Color(0xB3000000),
                    spotColor = Color(0xCC000000)
                )
                .clip(shape)
        ) {
            BackdropBlurSurface(
                backdropLayer = backdropLayer,
                backdropTick = backdropTick,
                blurRadius = if (isLiquid) 20.dp else 30.dp,
                originInRoot = dockPosInRoot,
                modifier = Modifier.matchParentSize()
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (isLiquid) {
                            Color(0xFF101012).copy(alpha = 0.54f * opacity)
                        } else {
                            Color(0xFF141416).copy(alpha = 0.72f * opacity)
                        }
                    )
                    .drawBehind {
                        if (isLiquid) {
                            liquidShader.setFloatUniform("uSize", size.width, size.height)
                            liquidShader.setFloatUniform("uAlpha", opacity)
                            drawRect(brush = ShaderBrush(liquidShader))
                        }
                    }
                    .border(
                        width = if (isLiquid) 1.dp else 0.8.dp,
                        brush = Brush.verticalGradient(
                            if (isLiquid) {
                                listOf(
                                    Color.White.copy(alpha = 0.34f * opacity),
                                    Color.White.copy(alpha = 0.10f * opacity),
                                    Color.White.copy(alpha = 0.22f * opacity)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.18f * opacity),
                                    Color.White.copy(alpha = 0.08f * opacity)
                                )
                            }
                        ),
                        shape = shape
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .onSizeChanged { innerWidthPx = it.width.toFloat() }
                    .pointerInput(tabs.size, innerWidthPx) {
                        detectTapGestures { offset ->
                            if (innerWidthPx <= 0f) return@detectTapGestures
                            val slotW = innerWidthPx / tabs.size
                            val idx = (offset.x / slotW).toInt().coerceIn(0, tabs.lastIndex)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        }
                    }
                    .pointerInput(tabs.size, innerWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (innerWidthPx <= 0f) return@detectHorizontalDragGestures
                                val slotW = innerWidthPx / tabs.size
                                isDragging = true
                                val raw = ((offset.x / slotW) - 0.5f).coerceIn(0f, tabs.lastIndex.toFloat())
                                dragFloatIndex = raw
                                lastHoveredIndex = raw.roundToInt().coerceIn(0, tabs.lastIndex)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                if (innerWidthPx <= 0f) return@detectHorizontalDragGestures
                                val slotW = innerWidthPx / tabs.size
                                val raw = ((change.position.x / slotW) - 0.5f).coerceIn(0f, tabs.lastIndex.toFloat())
                                dragFloatIndex = raw
                                val hovered = raw.roundToInt().coerceIn(0, tabs.lastIndex)
                                if (hovered != lastHoveredIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    lastHoveredIndex = hovered
                                    onSelect(hovered)
                                }
                            },
                            onDragEnd = {
                                val finalIdx = dragFloatIndex.roundToInt().coerceIn(0, tabs.lastIndex)
                                onSelect(finalIdx)
                                isDragging = false
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    }
            ) {
                val slotW = if (tabs.isNotEmpty()) innerWidthPx / tabs.size else 0f

                Box(
                    modifier = Modifier
                        .offset { IntOffset((animatedIndex * slotW).roundToInt(), 0) }
                        .fillMaxWidth(1f / tabs.size)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = capsuleScale
                            scaleY = capsuleScale
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isLiquid) {
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x42FFFFFF),
                                        Color(0x1EFFFFFF),
                                        Color(0x28FFFFFF)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF28282B).copy(alpha = 0.92f),
                                        Color(0xFF222225).copy(alpha = 0.92f)
                                    )
                                )
                            }
                        )
                        .border(
                            width = if (isLiquid) 1.dp else 0.75.dp,
                            brush = Brush.verticalGradient(
                                if (isLiquid) {
                                    listOf(
                                        Color(0x70FFFFFF),
                                        Color(0x1CFFFFFF),
                                        Color(0x38FFFFFF)
                                    )
                                } else {
                                    listOf(
                                        Color(0x2EFFFFFF),
                                        Color(0x12FFFFFF)
                                    )
                                }
                            ),
                            shape = RoundedCornerShape(999.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeVisualIndex = animatedIndex.roundToInt().coerceIn(0, tabs.lastIndex)
                    tabs.forEachIndexed { index, tab ->
                        val active = index == activeVisualIndex
                        val tint by animateColorAsState(
                            targetValue = if (active) IosColors.SystemBlue else IosColors.TextSecondary,
                            label = "dockTint"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = tint,
                                modifier = Modifier.size(if (config.dockShowLabels) 22.dp else 25.dp)
                            )
                            if (config.dockShowLabels) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.title,
                                    color = tint,
                                    fontSize = config.dockFontSizeSp.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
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
}

fun Float.roundToIntSafe(): Int = roundToInt()
