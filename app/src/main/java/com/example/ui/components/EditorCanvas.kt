package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.MaskShape
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun EditorCanvas(
    uiState: EditorUiState,
    zoomScale: Float,
    panOffset: Offset,
    onTransformChange: (Float, Offset) -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onTap: (Offset) -> Unit,
    onSplitFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeBitmap = if (uiState.isComparingOriginal) {
        uiState.originalBitmap
    } else {
        uiState.displayBitmap ?: uiState.originalBitmap
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (activeBitmap == null) {
            CircularProgressIndicator(color = ChampagneGold)
            return@BoxWithConstraints
        }

        val density = LocalDensity.current
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 12.dp.toPx() }
        val availW = (maxWpx - padPx * 2f).coerceAtLeast(1f)
        val availH = (maxHpx - padPx * 2f).coerceAtLeast(1f)

        val imgAspect = activeBitmap.width.toFloat() / activeBitmap.height.toFloat()
        val boxAspect = availW / availH
        val dispWpx = if (imgAspect > boxAspect) availW else availH * imgAspect
        val dispHpx = if (imgAspect > boxAspect) availW / imgAspect else availH
        val dispWdp = with(density) { dispWpx.toDp() }
        val dispHdp = with(density) { dispHpx.toDp() }

        val interactiveDraw = uiState.activeTool != EditorTool.VIEW &&
            uiState.activeTool != EditorTool.BACKGROUND &&
            !uiState.isSplitViewEnabled &&
            !uiState.isGeneratingBg

        Box(
            modifier = Modifier
                .width(dispWdp)
                .height(dispHdp)
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y,
                )
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFF2B2B36), RoundedCornerShape(14.dp))
                .then(
                    if (uiState.activeTool == EditorTool.VIEW && !uiState.isSplitViewEnabled) {
                        Modifier.pointerInput(zoomScale, panOffset) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                val maxPanX = (dispWpx * (newScale - 1f)) / 2f
                                val maxPanY = (dispHpx * (newScale - 1f)) / 2f
                                val newOffset = Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY),
                                )
                                onTransformChange(newScale, newOffset)
                            }
                        }
                    } else if (interactiveDraw) {
                        Modifier
                            .pointerInput(uiState.activeTool, uiState.coverSettings.shape, uiState.renderVersion) {
                                detectTapGestures { pos ->
                                    val nx = (pos.x / size.width).coerceIn(0f, 1f)
                                    val ny = (pos.y / size.height).coerceIn(0f, 1f)
                                    onTap(Offset(nx, ny))
                                }
                            }
                            .pointerInput(uiState.activeTool, uiState.coverSettings.shape) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startNorm = Offset(
                                        (down.position.x / size.width).coerceIn(0f, 1f),
                                        (down.position.y / size.height).coerceIn(0f, 1f),
                                    )
                                    var dragged = false
                                    do {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (change.pressed) {
                                            val dist = (change.position - down.position).getDistance()
                                            if (!dragged && dist > 6f) {
                                                dragged = true
                                                onDragStart(startNorm)
                                            }
                                            if (dragged) {
                                                val norm = Offset(
                                                    (change.position.x / size.width).coerceIn(0f, 1f),
                                                    (change.position.y / size.height).coerceIn(0f, 1f),
                                                )
                                                onDragMove(norm)
                                                change.consume()
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                    if (dragged) onDragEnd()
                                }
                            }
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Base / edited image
            Image(
                bitmap = activeBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_canvas_image),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )

            // Split Before / After mode
            if (uiState.isSplitViewEnabled && uiState.originalBitmap != null && uiState.displayBitmap != null) {
                val orig = uiState.originalBitmap
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val splitX = size.width * uiState.splitFraction
                    // Draw original clipped to the left side
                    drawContext.canvas.save()
                    drawContext.canvas.clipRect(0f, 0f, splitX, size.height)
                    drawImage(
                        image = orig.asImageBitmap(),
                        dstSize = androidx.compose.ui.unit.IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    )
                    drawContext.canvas.restore()

                    drawLine(
                        color = ChampagneGold,
                        start = Offset(splitX, 0f),
                        end = Offset(splitX, size.height),
                        strokeWidth = 3.dp.toPx(),
                    )
                }

                // Draggable split handle
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dispWpx * uiState.splitFraction - 24.dp.toPx()).roundToInt(),
                                y = (dispHpx * 0.5f - 24.dp.toPx()).roundToInt(),
                            )
                        }
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ChampagneGold)
                        .border(2.dp, ObsidianCanvas, CircleShape)
                        .pointerInput(dispWpx) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                onSplitFractionChange(uiState.splitFraction + dragAmount / dispWpx)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                        contentDescription = stringResource(R.string.action_split_view),
                        tint = ObsidianCanvas,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Before / After corner pills
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_before),
                        style = MaterialTheme.typography.labelSmall,
                        color = IvoryText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    color = ChampagneGold.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_after),
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianCanvas,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Live brush / shape / warp reticle overlays
            Canvas(modifier = Modifier.fillMaxSize()) {
                val brushPos = uiState.activeBrushPosition
                if (brushPos != null) {
                    val radiusFraction = when (uiState.activeTool) {
                        EditorTool.COVER -> uiState.coverSettings.brushSizeFraction
                        EditorTool.RESHAPE -> uiState.reshapeSettings.radiusFraction
                        EditorTool.SKIN_TONE -> uiState.skinToneSettings.brushSizeFraction
                        else -> 0f
                    }
                    if (radiusFraction > 0f) {
                        val rPx = min(size.width, size.height) * radiusFraction
                        val center = Offset(brushPos.x * size.width, brushPos.y * size.height)
                        drawCircle(
                            color = ChampagneGold.copy(alpha = 0.16f),
                            radius = rPx,
                            center = center,
                        )
                        drawCircle(
                            color = ChampagneGold,
                            radius = rPx,
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                val shapePrev = uiState.shapePreview
                if (shapePrev != null) {
                    val left = min(shapePrev.startNormalized.x, shapePrev.currentNormalized.x) * size.width
                    val right = maxOf(shapePrev.startNormalized.x, shapePrev.currentNormalized.x) * size.width
                    val top = min(shapePrev.startNormalized.y, shapePrev.currentNormalized.y) * size.height
                    val bottom = maxOf(shapePrev.startNormalized.y, shapePrev.currentNormalized.y) * size.height
                    val stroke = Stroke(
                        width = 2.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                    )
                    if (uiState.coverSettings.shape == MaskShape.OVAL) {
                        drawOval(
                            color = ChampagneGold.copy(alpha = 0.22f),
                            topLeft = Offset(left, top),
                            size = Size(right - left, bottom - top),
                        )
                        drawOval(
                            color = ChampagneGold,
                            topLeft = Offset(left, top),
                            size = Size(right - left, bottom - top),
                            style = stroke,
                        )
                    } else {
                        drawRoundRect(
                            color = ChampagneGold.copy(alpha = 0.22f),
                            topLeft = Offset(left, top),
                            size = Size(right - left, bottom - top),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
                        drawRoundRect(
                            color = ChampagneGold,
                            topLeft = Offset(left, top),
                            size = Size(right - left, bottom - top),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = stroke,
                        )
                    }
                }

                val warp = uiState.warpDrag
                if (warp != null) {
                    val s = Offset(warp.startNormalized.x * size.width, warp.startNormalized.y * size.height)
                    val e = Offset(warp.currentNormalized.x * size.width, warp.currentNormalized.y * size.height)
                    drawLine(
                        color = ChampagneGold,
                        start = s,
                        end = e,
                        strokeWidth = 3.dp.toPx(),
                    )
                    drawCircle(color = IvoryText, radius = 6.dp.toPx(), center = s)
                    drawCircle(color = ChampagneGold, radius = 7.dp.toPx(), center = e)
                }
            }

            // Comparing original badge
            if (uiState.isComparingOriginal && !uiState.isSplitViewEnabled) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_before),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }

            // AI Background Replacement Shimmer Overlay
            if (uiState.isGeneratingBg) {
                AiProcessingOverlay(
                    message = stringResource(R.string.msg_bg_loading),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun AiProcessingOverlay(
    message: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ai_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.72f))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        ChampagneGold.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    start = Offset(shift - 200f, 0f),
                    end = Offset(shift + 200f, 500f),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = ChampagneGold,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(56.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText,
                textAlign = TextAlign.Center,
            )
        }
    }
}
