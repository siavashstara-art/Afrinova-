package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FaceRetouchingOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.BrandPrefs
import com.example.engine.QuotaFeature
import com.example.model.VideoCoverStyle
import com.example.ui.components.AiProcessingOverlay
import com.example.ui.components.BackgroundControls
import com.example.ui.components.ColorSwatchStrip
import com.example.ui.components.CompactModeChip
import com.example.ui.components.LabeledSlider
import com.example.ui.components.ProOnlyVideoBanner
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StudioCoral
import com.example.viewmodel.VideoViewModel
import java.util.Locale
import kotlin.math.min

@Composable
fun VideoStudioScreen(
    viewModel: VideoViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.loadVideo(uri)
        }
    }

    val statusText = uiState.statusMessageDynamic
        ?: uiState.statusMessageRes?.let { stringResource(it) }
    LaunchedEffect(uiState.statusMessageRes, uiState.statusMessageDynamic) {
        if (statusText != null) {
            snackbarHostState.showSnackbar(statusText)
            viewModel.consumeStatusMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(ObsidianCanvas)) {
        if (uiState.videoUri == null) {
            // Empty state invitation
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    color = ChampagneGoldDim,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.size(84.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.video_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.video_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneMuted,
                    textAlign = TextAlign.Center,
                )
                if (!BrandPrefs.isProActive(LocalContext.current)) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ProOnlyVideoBanner(feature = QuotaFeature.VIDEO)
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianCanvas,
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("pick_video_button"),
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_pick_video),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header Row
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val isOnline = remember(ctx) {
                    try {
                        val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
                        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
                        caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    } catch (_: Exception) {
                        false
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.video_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                    )
                    TextButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_change_video), color = ChampagneGold)
                    }
                }
                Surface(
                    color = PrivacyMint.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            if (isOnline) R.string.video_mode_online_ready else R.string.video_mode_offline_ready,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = PrivacyMint,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }

                // Interactive Video Frame Canvas (Drag to place face privacy oval masks)
                val frame = uiState.previewBitmap ?: uiState.rawFrameBitmap
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(
                                    if (frame != null && frame.height > 0) {
                                        (frame.width.toFloat() / frame.height.toFloat()).coerceIn(0.55f, 1.85f)
                                    } else {
                                        1.33f
                                    },
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianCanvas)
                                .pointerInput(uiState.isGeneratingBg, uiState.isExportingVideo) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val start = Offset(
                                            (down.position.x / size.width).coerceIn(0f, 1f),
                                            (down.position.y / size.height).coerceIn(0f, 1f),
                                        )
                                        viewModel.onMaskDragStart(start)
                                        do {
                                            val event = awaitPointerEvent()
                                            val ch = event.changes.firstOrNull() ?: break
                                            if (ch.pressed) {
                                                val norm = Offset(
                                                    (ch.position.x / size.width).coerceIn(0f, 1f),
                                                    (ch.position.y / size.height).coerceIn(0f, 1f),
                                                )
                                                viewModel.onMaskDragMove(norm)
                                                ch.consume()
                                            }
                                        } while (event.changes.any { it.pressed })
                                        viewModel.onMaskDragEnd()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (frame != null) {
                                Image(
                                    bitmap = frame.asImageBitmap(),
                                    contentDescription = stringResource(R.string.video_title),
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                CircularProgressIndicator(color = ChampagneGold)
                            }

                            // Active drag preview oval
                            val prev = uiState.activeDragPreview
                            if (prev != null) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val left = min(prev.startNormalized.x, prev.currentNormalized.x) * size.width
                                    val right = maxOf(prev.startNormalized.x, prev.currentNormalized.x) * size.width
                                    val top = min(prev.startNormalized.y, prev.currentNormalized.y) * size.height
                                    val bottom = maxOf(prev.startNormalized.y, prev.currentNormalized.y) * size.height
                                    drawOval(
                                        color = ChampagneGold.copy(alpha = 0.25f),
                                        topLeft = Offset(left, top),
                                        size = Size(right - left, bottom - top),
                                    )
                                    drawOval(
                                        color = ChampagneGold,
                                        topLeft = Offset(left, top),
                                        size = Size(right - left, bottom - top),
                                        style = Stroke(
                                            width = 2.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                        ),
                                    )
                                }
                            }

                            if (uiState.isGeneratingBg) {
                                AiProcessingOverlay(
                                    message = stringResource(R.string.msg_bg_loading),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Timeline Frame Scrubber
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.label_video_time,
                                    formatMs(uiState.positionMs),
                                    formatMs(uiState.durationMs),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                            )
                            Text(
                                text = stringResource(R.string.label_video_masks_count, uiState.faceMasks.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = StoneMuted,
                            )
                        }
                        if (uiState.durationMs > 0L) {
                            Slider(
                                value = uiState.positionMs.toFloat(),
                                onValueChange = { viewModel.seekTo(it.toLong()) },
                                valueRange = 0f..uiState.durationMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = ChampagneGold,
                                    activeTrackColor = ChampagneGold,
                                    inactiveTrackColor = SlateCard,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            text = stringResource(R.string.action_video_draw_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Auto Face Detection + Mask Undo/Clear Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = viewModel::autoDetectFaces,
                        enabled = !uiState.isLoadingFrame && !uiState.isExportingVideo,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGoldDim,
                            contentColor = ChampagneGold,
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("auto_detect_faces_button"),
                    ) {
                        Icon(Icons.Rounded.FaceRetouchingOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_detect_faces),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    IconButton(
                        onClick = viewModel::removeLastMask,
                        enabled = uiState.faceMasks.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.action_undo),
                            tint = if (uiState.faceMasks.isNotEmpty()) IvoryText else StoneMuted.copy(alpha = 0.4f),
                        )
                    }
                    IconButton(
                        onClick = viewModel::clearAllMasks,
                        enabled = uiState.faceMasks.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_clear_video_masks),
                            tint = if (uiState.faceMasks.isNotEmpty()) StudioCoral else StoneMuted.copy(alpha = 0.4f),
                        )
                    }
                }

                // Cover Style Controls
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_video_cover_style),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                VideoCoverStyle.PIXELATE to Icons.Rounded.GridOn,
                                VideoCoverStyle.BLUR to Icons.Rounded.BlurOn,
                                VideoCoverStyle.SOLID to Icons.Rounded.Shield,
                                VideoCoverStyle.ROSE to Icons.Rounded.LocalFlorist,
                            ).forEach { (style, icon) ->
                                CompactModeChip(
                                    label = stringResource(style.labelRes),
                                    icon = icon,
                                    selected = uiState.coverStyle == style,
                                    onClick = { viewModel.setCoverStyle(style) },
                                )
                            }
                        }

                        when (uiState.coverStyle) {
                            VideoCoverStyle.PIXELATE -> {
                                LabeledSlider(
                                    label = stringResource(R.string.label_pixel_block),
                                    valueText = "${uiState.pixelBlockSize}px",
                                    value = uiState.pixelBlockSize.toFloat(),
                                    valueRange = 8f..44f,
                                    onValueChange = { viewModel.setPixelBlockSize(it.toInt()) },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(stringResource(R.string.label_bold_grid), style = MaterialTheme.typography.bodySmall, color = IvoryText)
                                    Switch(
                                        checked = uiState.boldGrid,
                                        onCheckedChange = viewModel::setBoldGrid,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianCanvas,
                                            checkedTrackColor = ChampagneGold,
                                        ),
                                    )
                                }
                            }
                            VideoCoverStyle.BLUR -> {
                                LabeledSlider(
                                    label = stringResource(R.string.label_blur_strength),
                                    valueText = "${uiState.blurStrength}",
                                    value = uiState.blurStrength.toFloat(),
                                    valueRange = 6f..34f,
                                    onValueChange = { viewModel.setBlurStrength(it.toInt()) },
                                )
                            }
                            VideoCoverStyle.SOLID -> {
                                ColorSwatchStrip(
                                    selectedArgb = uiState.solidColorArgb,
                                    onSelectColor = viewModel::setSolidColor,
                                )
                            }
                            VideoCoverStyle.ROSE -> Unit
                        }
                    }
                }

                // AI Video Background Replacement Panel
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uiState.aiReplacedFrameBitmap != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.label_video_bg_applied),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrivacyMint,
                                )
                                TextButton(onClick = viewModel::clearAiBackground) {
                                    Text(stringResource(R.string.action_clear_video_bg), color = StudioCoral, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        BackgroundControls(
                            selectedPresetId = uiState.selectedBgPresetId,
                            customPrompt = uiState.customBgPrompt,
                            isGenerating = uiState.isGeneratingBg,
                            errorMessage = uiState.bgErrorMessage,
                            actionLabelRes = R.string.action_video_bg_replace,
                            onSelectPreset = viewModel::selectBgPreset,
                            onCustomPromptChange = viewModel::updateCustomBgPrompt,
                            onApply = viewModel::replaceFrameBackground,
                            onDismissError = viewModel::dismissBgError,
                        )
                        Text(
                            text = stringResource(R.string.msg_video_ai_bg_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }

                // Video Export Smart Options (Tracking + Lite Mode + Audio Preserved)
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.label_video_track_faces),
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = uiState.autoTrackFaces,
                                onCheckedChange = viewModel::setAutoTrackFaces,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianCanvas,
                                    checkedTrackColor = ChampagneGold,
                                ),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.label_video_lite_mode),
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = uiState.liteMode,
                                onCheckedChange = viewModel::setLiteMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianCanvas,
                                    checkedTrackColor = ChampagneGold,
                                ),
                            )
                        }
                        Text(
                            text = stringResource(R.string.label_video_voice_fx),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.model.VideoVoiceEffect.entries.forEach { fx ->
                                androidx.compose.material3.FilterChip(
                                    selected = uiState.voiceEffect == fx,
                                    onClick = { viewModel.setVoiceEffect(fx) },
                                    label = {
                                        Text(
                                            text = stringResource(fx.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ChampagneGold,
                                        selectedLabelColor = ObsidianCanvas,
                                    ),
                                )
                            }
                        }
                        if (uiState.voiceEffect == com.example.model.VideoVoiceEffect.ORIGINAL) {
                            Text(
                                text = stringResource(R.string.label_video_audio_preserved),
                                style = MaterialTheme.typography.labelSmall,
                                color = PrivacyMint,
                            )
                        }
                    }
                }

                // Export Actions: Save Frame + Export Real MP4 Video
                if (uiState.isExportingVideo) {
                    Surface(
                        color = GraphiteElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.msg_video_exporting, uiState.exportProgressPercent),
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGold,
                            )
                            LinearProgressIndicator(
                                progress = { uiState.exportProgressPercent / 100f },
                                color = ChampagneGold,
                                trackColor = SlateCard,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = viewModel::saveCurrentFrame,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_save_frame), color = ChampagneGold)
                        }
                        Button(
                            onClick = viewModel::exportMaskedVideo,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = ObsidianCanvas,
                            ),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("export_video_button"),
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_export_video))
                        }
                    }
                }

                val shareVideoTitle = stringResource(R.string.action_share_video)
                uiState.exportedVideoUri?.let { videoUri ->
                    OutlinedButton(
                        onClick = {
                            try {
                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(android.content.Intent.EXTRA_STREAM, videoUri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                ctx.startActivity(
                                    android.content.Intent.createChooser(shareIntent, shareVideoTitle),
                                )
                            } catch (_: Exception) {
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(shareVideoTitle, color = ChampagneGold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        )
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
