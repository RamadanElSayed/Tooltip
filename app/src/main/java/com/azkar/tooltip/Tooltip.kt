package com.azkar.tooltip

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

// ═══════════════════════════════════════════════════════════════════
// Data Models
// ═══════════════════════════════════════════════════════════════════

enum class TooltipPlacement { Top, Bottom, Start, End }

private data class TooltipPosition(
    val placement: TooltipPlacement,
    val offset: IntOffset,
    val arrowX: Float,
    val arrowY: Float
)

// ═══════════════════════════════════════════════════════════════════
// Theme & Style
// ═══════════════════════════════════════════════════════════════════

data class TooltipColors(
    val background: Color,
    val text: Color,
    val arrowColor: Color,
    val spotlightOverlay: Color
)

data class TooltipStyle(
    val cornerRadius: Dp,
    val padding: PaddingValues,
    val arrowWidth: Dp,
    val arrowHeight: Dp,
    val elevation: Dp,
    val maxWidth: Dp,
    val screenPadding: Dp,
    val spotlightCornerRadius: Dp
)

object TooltipDefaults {
    fun colors(
        background: Color = Color(0xFF2D2D2D),
        text: Color = Color.White,
        arrowColor: Color = Color(0xFF2D2D2D),
        spotlightOverlay: Color = Color.Black.copy(alpha = 0.6f)
    ) = TooltipColors(background, text, arrowColor, spotlightOverlay)

    fun style(
        cornerRadius: Dp = 8.dp,
        padding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        arrowWidth: Dp = 14.dp,
        arrowHeight: Dp = 8.dp,
        elevation: Dp = 4.dp,
        maxWidth: Dp = 240.dp,
        screenPadding: Dp = 12.dp,
        spotlightCornerRadius: Dp = 8.dp
    ) = TooltipStyle(
        cornerRadius, padding, arrowWidth, arrowHeight,
        elevation, maxWidth, screenPadding, spotlightCornerRadius
    )
}

// ═══════════════════════════════════════════════════════════════════
// Positioning Algorithm
// ═══════════════════════════════════════════════════════════════════

private fun buildPlacementOrder(
    preferred: TooltipPlacement,
    spaceAbove: Float,
    spaceBelow: Float,
    spaceStart: Float,
    spaceEnd: Float,
    requiredVertical: Float,
    requiredHorizontal: Float
): List<TooltipPlacement> {
    val fits = mapOf(
        TooltipPlacement.Top to (spaceAbove >= requiredVertical),
        TooltipPlacement.Bottom to (spaceBelow >= requiredVertical),
        TooltipPlacement.Start to (spaceStart >= requiredHorizontal),
        TooltipPlacement.End to (spaceEnd >= requiredHorizontal)
    )

    val opposite = when (preferred) {
        TooltipPlacement.Top -> TooltipPlacement.Bottom
        TooltipPlacement.Bottom -> TooltipPlacement.Top
        TooltipPlacement.Start -> TooltipPlacement.End
        TooltipPlacement.End -> TooltipPlacement.Start
    }

    val remaining = TooltipPlacement.entries
        .filter { it != preferred && it != opposite }

    val order = mutableListOf<TooltipPlacement>()
    if (fits[preferred] == true) order.add(preferred)
    if (fits[opposite] == true) order.add(opposite)
    remaining.filter { fits[it] == true }.forEach { order.add(it) }
    if (order.isEmpty()) order.add(preferred)

    return order
}

private fun calculateTooltipPosition(
    anchorBounds: Rect,
    tooltipSize: IntSize,
    screenSize: IntSize,
    preferredPlacement: TooltipPlacement,
    arrowSize: Float,
    padding: Float
): TooltipPosition {
    val anchorCenterX = anchorBounds.left + anchorBounds.width / 2
    val anchorCenterY = anchorBounds.top + anchorBounds.height / 2

    val spaceAbove = anchorBounds.top - padding
    val spaceBelow = screenSize.height - anchorBounds.bottom - padding
    val spaceStart = anchorBounds.left - padding
    val spaceEnd = screenSize.width - anchorBounds.right - padding

    val tooltipW = tooltipSize.width.toFloat()
    val tooltipH = tooltipSize.height.toFloat()

    val placementOrder = buildPlacementOrder(
        preferredPlacement, spaceAbove, spaceBelow, spaceStart, spaceEnd,
        tooltipH + arrowSize, tooltipW + arrowSize
    )

    val placement = placementOrder.first()

    val (x, y) = when (placement) {
        TooltipPlacement.Top -> {
            val tx = (anchorCenterX - tooltipW / 2)
                .coerceIn(padding, screenSize.width - tooltipW - padding)
            val ty = anchorBounds.top - tooltipH - arrowSize
            tx to ty
        }

        TooltipPlacement.Bottom -> {
            val tx = (anchorCenterX - tooltipW / 2)
                .coerceIn(padding, screenSize.width - tooltipW - padding)
            val ty = anchorBounds.bottom + arrowSize
            tx to ty
        }

        TooltipPlacement.Start -> {
            val tx = anchorBounds.left - tooltipW - arrowSize
            val ty = (anchorCenterY - tooltipH / 2)
                .coerceIn(padding, screenSize.height - tooltipH - padding)
            tx to ty
        }

        TooltipPlacement.End -> {
            val tx = anchorBounds.right + arrowSize
            val ty = (anchorCenterY - tooltipH / 2)
                .coerceIn(padding, screenSize.height - tooltipH - padding)
            tx to ty
        }
    }

    val (arrowRelX, arrowRelY) = when (placement) {
        TooltipPlacement.Top, TooltipPlacement.Bottom ->
            (anchorCenterX - x) to 0f

        TooltipPlacement.Start, TooltipPlacement.End ->
            0f to (anchorCenterY - y)
    }

    return TooltipPosition(
        placement = placement,
        offset = IntOffset(x.toInt(), y.toInt()),
        arrowX = arrowRelX.coerceIn(arrowSize, tooltipW - arrowSize),
        arrowY = arrowRelY.coerceIn(arrowSize, tooltipH - arrowSize)
    )
}

// ═══════════════════════════════════════════════════════════════════
// Animation Helpers
// ═══════════════════════════════════════════════════════════════════

private fun placementToTransformOrigin(
    placement: TooltipPlacement,
    arrowX: Float,
    arrowY: Float,
    tooltipWidth: Float,
    tooltipHeight: Float
): TransformOrigin {
    return when (placement) {
        TooltipPlacement.Top -> TransformOrigin(
            pivotFractionX = if (tooltipWidth > 0f) (arrowX / tooltipWidth).coerceIn(
                0f,
                1f
            ) else 0.5f,
            pivotFractionY = 1f
        )

        TooltipPlacement.Bottom -> TransformOrigin(
            pivotFractionX = if (tooltipWidth > 0f) (arrowX / tooltipWidth).coerceIn(
                0f,
                1f
            ) else 0.5f,
            pivotFractionY = 0f
        )

        TooltipPlacement.Start -> TransformOrigin(
            pivotFractionX = 1f,
            pivotFractionY = if (tooltipHeight > 0f) (arrowY / tooltipHeight).coerceIn(
                0f,
                1f
            ) else 0.5f
        )

        TooltipPlacement.End -> TransformOrigin(
            pivotFractionX = 0f,
            pivotFractionY = if (tooltipHeight > 0f) (arrowY / tooltipHeight).coerceIn(
                0f,
                1f
            ) else 0.5f
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// Spotlight Overlay
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun SpotlightOverlay(
    anchorBounds: Rect,
    alpha: Float,
    overlayColor: Color,
    cornerRadius: Float,
    onClick: () -> Unit
) {
    if (alpha <= 0.01f) return

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
    ) {
        drawRect(overlayColor)
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(
                anchorBounds.left - 4.dp.toPx(),
                anchorBounds.top - 4.dp.toPx()
            ),
            size = Size(
                anchorBounds.width + 8.dp.toPx(),
                anchorBounds.height + 8.dp.toPx()
            ),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// Arrow Drawing
// ═══════════════════════════════════════════════════════════════════

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTooltipArrow(
    placement: TooltipPlacement,
    arrowX: Float,
    arrowY: Float,
    arrowWidth: Float,
    arrowHeight: Float,
    color: Color
) {
    val path = Path()
    when (placement) {
        TooltipPlacement.Top -> {
            path.moveTo(arrowX - arrowWidth / 2, size.height)
            path.lineTo(arrowX, size.height + arrowHeight)
            path.lineTo(arrowX + arrowWidth / 2, size.height)
            path.close()
        }

        TooltipPlacement.Bottom -> {
            path.moveTo(arrowX - arrowWidth / 2, 0f)
            path.lineTo(arrowX, -arrowHeight)
            path.lineTo(arrowX + arrowWidth / 2, 0f)
            path.close()
        }

        TooltipPlacement.Start -> {
            path.moveTo(size.width, arrowY - arrowWidth / 2)
            path.lineTo(size.width + arrowHeight, arrowY)
            path.lineTo(size.width, arrowY + arrowWidth / 2)
            path.close()
        }

        TooltipPlacement.End -> {
            path.moveTo(0f, arrowY - arrowWidth / 2)
            path.lineTo(-arrowHeight, arrowY)
            path.lineTo(0f, arrowY + arrowWidth / 2)
            path.close()
        }
    }
    drawPath(path, color)
}

// ═══════════════════════════════════════════════════════════════════
// Main Components
// ═══════════════════════════════════════════════════════════════════

@Composable
fun AnimatedTooltip(
    modifier: Modifier = Modifier,
    visible: Boolean,
    onDismiss: () -> Unit,
    anchorBounds: LayoutCoordinates?,
    preferredPlacement: TooltipPlacement = TooltipPlacement.Top,
    showSpotlight: Boolean = false,
    colors: TooltipColors = TooltipDefaults.colors(),
    style: TooltipStyle = TooltipDefaults.style(),
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val view = LocalView.current

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.7f,
        animationSpec = if (visible) spring(dampingRatio = 0.65f, stiffness = 500f)
        else tween(durationMillis = 150),
        label = "tooltipScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (visible) 200 else 150,
            easing = FastOutSlowInEasing
        ),
        label = "tooltipAlpha"
    )

    val showPopup = visible || alpha > 0.01f
    if (!showPopup || anchorBounds == null) return

    val anchorRect = anchorBounds.boundsInWindow()
    val screenWidth = view.width
    val screenHeight = view.height

    var tooltipSize by remember { mutableStateOf(IntSize.Zero) }

    val arrowHeightPx = with(density) { style.arrowHeight.toPx() }
    val arrowWidthPx = with(density) { style.arrowWidth.toPx() }
    val screenPaddingPx = with(density) { style.screenPadding.toPx() }

    val position = remember(anchorRect, tooltipSize, screenWidth, screenHeight) {
        if (tooltipSize == IntSize.Zero) {
            TooltipPosition(preferredPlacement, IntOffset.Zero, 0f, 0f)
        } else {
            calculateTooltipPosition(
                anchorBounds = anchorRect,
                tooltipSize = tooltipSize,
                screenSize = IntSize(screenWidth, screenHeight),
                preferredPlacement = preferredPlacement,
                arrowSize = arrowHeightPx,
                padding = screenPaddingPx
            )
        }
    }

    val transformOrigin = placementToTransformOrigin(
        placement = position.placement,
        arrowX = position.arrowX,
        arrowY = position.arrowY,
        tooltipWidth = tooltipSize.width.toFloat(),
        tooltipHeight = tooltipSize.height.toFloat()
    )

    // Spotlight overlay
    if (showSpotlight) {
        Popup(
            properties = PopupProperties(focusable = false)
        ) {
            SpotlightOverlay(
                anchorBounds = anchorRect,
                alpha = alpha,
                overlayColor = colors.spotlightOverlay,
                cornerRadius = with(density) { style.spotlightCornerRadius.toPx() },
                onClick = onDismiss
            )
        }
    }

    // Tooltip popup
    Popup(
        offset = position.offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(style.cornerRadius),
            color = colors.background,
            shadowElevation = style.elevation,
            modifier = modifier
                .sizeIn(maxWidth = style.maxWidth)
                .onSizeChanged { tooltipSize = it }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                    this.transformOrigin = transformOrigin
                }
                .drawBehind {
                    drawTooltipArrow(
                        placement = position.placement,
                        arrowX = position.arrowX,
                        arrowY = position.arrowY,
                        arrowWidth = arrowWidthPx,
                        arrowHeight = arrowHeightPx,
                        color = colors.arrowColor
                    )
                }
        ) {
            Box(modifier = Modifier.padding(style.padding)) {
                content()
            }
        }
    }
}

@Composable
fun TooltipAnchor(
    modifier: Modifier = Modifier,
    tooltip: @Composable () -> Unit,
    visible: Boolean,
    onDismiss: () -> Unit,
    preferredPlacement: TooltipPlacement = TooltipPlacement.Top,
    showSpotlight: Boolean = false,
    colors: TooltipColors = TooltipDefaults.colors(),
    style: TooltipStyle = TooltipDefaults.style(),
    content: @Composable () -> Unit
) {
    var anchorCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier.onGloballyPositioned { coordinates ->
            anchorCoordinates = coordinates
        }
    ) {
        content()
    }

    AnimatedTooltip(
        visible = visible,
        onDismiss = onDismiss,
        anchorBounds = anchorCoordinates,
        preferredPlacement = preferredPlacement,
        showSpotlight = showSpotlight,
        colors = colors,
        style = style,
        content = tooltip
    )
}