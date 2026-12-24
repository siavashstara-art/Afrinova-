package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.EditorCanvas
import com.example.ui.components.ExportDialog
import com.example.ui.components.PhotoToolInspectorPanel
import com.example.ui.components.ResetConfirmDialog
import com.example.ui.components.SamplesDialog
import com.example.ui.components.ToolCategoryStrip
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.StoneMuted
import com.example.viewmodel.EditorViewModel

@Composable
fun PhotoEditorScreen(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            zoomScale = 1f
            panOffset = Offset.Zero
            viewModel.loadPhotoFromUri(uri)
        }
    }

    val snackMsg = uiState.snackbarMessageDynamic
        ?: uiState.snackbarMessageRes?.let { stringResource(it) }
    LaunchedEffect(uiState.snackbarMessageRes, uiState.snackbarMessageDynamic) {
        if (snackMsg != null) {
            snackbarHostState.showSnackbar(snackMsg)
            viewModel.consumeSnackbar()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(ObsidianCanvas)) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorTopBar(
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                isSplitView = uiState.isSplitViewEnabled,
                onPickPhoto = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onOpenSamples = { viewModel.setSamplesSheetVisible(true) },
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onCompareHoldStart = { viewModel.setComparingOriginal(true) },
                onCompareHoldEnd = { viewModel.setComparingOriginal(false) },
                onToggleSplit = viewModel::toggleSplitView,
                onResetClick = { viewModel.setResetDialogVisible(true) },
                onExportClick = { viewModel.setExportSheetVisible(true) },
            )

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp

                val panelContent: @Composable (Modifier) -> Unit = { panelMod ->
                    PhotoToolInspectorPanel(
                        uiState = uiState,
                        onCoverMode = viewModel::setCoverMode,
                        onMaskShape = viewModel::setMaskShape,
                        onCoverBrushSize = viewModel::setCoverBrushSize,
                        onPixelBlockSize = viewModel::setPixelBlockSize,
                        onBlurStrength = viewModel::setBlurStrength,
                        onBoldGrid = viewModel::setBoldGrid,
                        onSolidColor = viewModel::setSolidCoverColor,
                        onClearCover = viewModel::clearCoverLayer,
                        onOneTapFaceCover = viewModel::applyOneTapFaceCover,
                        onToggleMaskOverlay = viewModel::toggleMaskOverlay,
                        onReshapeMode = viewModel::setReshapeMode,
                        onReshapeAxis = viewModel::setReshapeAxis,
                        onReshapeRadius = viewModel::setReshapeRadius,
                        onReshapeStrength = viewModel::setReshapeStrength,
                        onResetWarp = viewModel::resetWarpLayer,
                        onSkinScope = viewModel::setSkinScope,
                        onSkinTanLighten = viewModel::setSkinTanLighten,
                        onSkinWarmth = viewModel::setSkinWarmth,
                        onSkinSaturation = viewModel::setSkinSaturation,
                        onSkinSensitivity = viewModel::setSkinSensitivity,
                        onSkinBrushSize = viewModel::setSkinBrushSize,
                        onSkinBrushErase = viewModel::setSkinBrushErase,
                        onSkinPreset = viewModel::applySkinPreset,
                        onResetSkinTone = viewModel::resetSkinTone,
                        onClearSkinMask = viewModel::clearSkinMask,
                        onSelectBgPreset = viewModel::selectBgPreset,
                        onCustomBgPrompt = viewModel::updateCustomBgPrompt,
                        onApplyAiBg = viewModel::applyAiBackgroundReplacement,
                        onDismissBgError = viewModel::dismissBgError,
                        onFitScreen = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = panelMod,
                    )
                }

                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        EditorCanvas(
                            uiState = uiState,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onTransformChange = { s, o ->
                                zoomScale = s
                                panOffset = o
                            },
                            onDragStart = viewModel::onCanvasDragStart,
                            onDragMove = viewModel::onCanvasDragMove,
                            onDragEnd = viewModel::onCanvasDragEnd,
                            onTap = viewModel::onCanvasTap,
                            onSplitFractionChange = viewModel::updateSplitFraction,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        Column(
                            modifier = Modifier
                                .width(340.dp)
                                .fillMaxHeight()
                                .background(CharcoalSurface)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            ToolCategoryStrip(
                                activeTool = uiState.activeTool,
                                onSelectTool = viewModel::selectTool,
                            )
                            panelContent(Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        EditorCanvas(
                            uiState = uiState,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onTransformChange = { s, o ->
                                zoomScale = s
                                panOffset = o
                            },
                            onDragStart = viewModel::onCanvasDragStart,
                            onDragMove = viewModel::onCanvasDragMove,
                            onDragEnd = viewModel::onCanvasDragEnd,
                            onTap = viewModel::onCanvasTap,
                            onSplitFractionChange = viewModel::updateSplitFraction,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                        ToolCategoryStrip(
                            activeTool = uiState.activeTool,
                            onSelectTool = viewModel::selectTool,
                            modifier = Modifier.background(CharcoalSurface),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            panelContent(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }

    if (uiState.showSamplesSheet) {
        SamplesDialog(
            activeSampleId = uiState.activeSampleId,
            onSelectSample = {
                zoomScale = 1f
                panOffset = Offset.Zero
                viewModel.loadSamplePhoto(it)
            },
            onDismiss = { viewModel.setSamplesSheetVisible(false) },
        )
    }

    if (uiState.showExportSheet) {
        ExportDialog(
            selectedFormat = uiState.exportFormat,
            isExporting = uiState.isExporting,
            watermarkEnabled = uiState.watermarkEnabled,
            watermarkText = uiState.watermarkText,
            isExportingClip = uiState.isExportingClip,
            clipProgressPercent = uiState.clipProgressPercent,
            onSelectFormat = viewModel::setExportFormat,
            onWatermarkToggle = viewModel::setWatermarkEnabled,
            onWatermarkTextChange = viewModel::updateWatermarkText,
            onSaveGallery = viewModel::saveToGallery,
            onShare = viewModel::shareCurrentImage,
            onExportBeforeAfterClip = viewModel::exportBeforeAfterVideo,
            onDismiss = { viewModel.setExportSheetVisible(false) },
        )
    }

    if (uiState.showResetDialog) {
        ResetConfirmDialog(
            onConfirm = {
                zoomScale = 1f
                panOffset = Offset.Zero
                viewModel.confirmResetAll()
            },
            onDismiss = { viewModel.setResetDialogVisible(false) },
        )
    }
}

@Composable
private fun EditorTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    isSplitView: Boolean,
    onPickPhoto: () -> Unit,
    onOpenSamples: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCompareHoldStart: () -> Unit,
    onCompareHoldEnd: () -> Unit,
    onToggleSplit: () -> Unit,
    onResetClick: () -> Unit,
    onExportClick: () -> Unit,
) {
    Surface(
        color = CharcoalSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPickPhoto,
                    modifier = Modifier.testTag("pick_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.action_pick_photo),
                        tint = ChampagneGold,
                    )
                }
                IconButton(
                    onClick = onOpenSamples,
                    modifier = Modifier.testTag("samples_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Collections,
                        contentDescription = stringResource(R.string.action_samples),
                        tint = IvoryText,
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    maxLines = 1,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.action_undo),
                        tint = if (canUndo) IvoryText else StoneMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(R.string.action_redo),
                        tint = if (canRedo) IvoryText else StoneMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                // Press-and-hold compare button (48dp target)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    onCompareHoldStart()
                                    tryAwaitRelease()
                                    onCompareHoldEnd()
                                },
                            )
                        }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RemoveRedEye,
                        contentDescription = stringResource(R.string.action_compare_hold),
                        tint = IvoryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onToggleSplit) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = stringResource(R.string.action_split_view),
                        tint = if (isSplitView) ChampagneGold else IvoryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onResetClick) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.action_reset),
                        tint = StoneMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Surface(
                    onClick = onExportClick,
                    shape = RoundedCornerShape(10.dp),
                    color = ChampagneGold,
                    modifier = Modifier
                        .padding(start = 2.dp, end = 4.dp)
                        .testTag("export_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.action_export),
                        tint = ObsidianCanvas,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .size(18.dp),
                    )
                }
            }
        }
    }
}
