package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Square
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CoverColorSwatches
import com.example.model.CoverMode
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.MaskShape
import com.example.model.ReshapeAxis
import com.example.model.ReshapeMode
import com.example.model.SkinPreset
import com.example.model.SkinScope
import com.example.model.SkinTonePresets
import com.example.model.StudioBackgroundPresets
import com.example.model.toArgbInt
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCoralContainer

@Composable
fun ToolCategoryStrip(
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val items = listOf(
            EditorTool.COVER to Icons.Rounded.GridOn,
            EditorTool.RESHAPE to Icons.Rounded.OpenInFull,
            EditorTool.SKIN_TONE to Icons.Rounded.Palette,
            EditorTool.BACKGROUND to Icons.Rounded.Wallpaper,
            EditorTool.VIEW to Icons.Rounded.OpenWith,
        )
        items.forEach { (tool, icon) ->
            val selected = activeTool == tool
            Surface(
                onClick = { onSelectTool(tool) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) ChampagneGoldDim else GraphiteElevated,
                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold) else null,
                modifier = Modifier.testTag("photo_tool_${tool.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) ChampagneGold else StoneMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(tool.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) ChampagneGold else IvoryText,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoToolInspectorPanel(
    uiState: EditorUiState,
    onCoverMode: (CoverMode) -> Unit,
    onMaskShape: (MaskShape) -> Unit,
    onCoverBrushSize: (Float) -> Unit,
    onPixelBlockSize: (Int) -> Unit,
    onBlurStrength: (Int) -> Unit,
    onBoldGrid: (Boolean) -> Unit,
    onSolidColor: (Int) -> Unit,
    onClearCover: () -> Unit,
    onOneTapFaceCover: () -> Unit,
    onToggleMaskOverlay: () -> Unit,
    onReshapeMode: (ReshapeMode) -> Unit,
    onReshapeAxis: (ReshapeAxis) -> Unit,
    onReshapeRadius: (Float) -> Unit,
    onReshapeStrength: (Float) -> Unit,
    onResetWarp: () -> Unit,
    onSkinScope: (SkinScope) -> Unit,
    onSkinTanLighten: (Float) -> Unit,
    onSkinWarmth: (Float) -> Unit,
    onSkinSaturation: (Float) -> Unit,
    onSkinSensitivity: (Float) -> Unit,
    onSkinBrushSize: (Float) -> Unit,
    onSkinBrushErase: (Boolean) -> Unit,
    onSkinPreset: (SkinPreset) -> Unit,
    onResetSkinTone: () -> Unit,
    onClearSkinMask: () -> Unit,
    onSelectBgPreset: (String) -> Unit,
    onCustomBgPrompt: (String) -> Unit,
    onApplyAiBg: () -> Unit,
    onDismissBgError: () -> Unit,
    onFitScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, HairlineBorder.copy(alpha = 0.6f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (uiState.activeTool) {
                EditorTool.COVER -> CoverControls(
                    uiState = uiState,
                    onCoverMode = onCoverMode,
                    onMaskShape = onMaskShape,
                    onCoverBrushSize = onCoverBrushSize,
                    onPixelBlockSize = onPixelBlockSize,
                    onBlurStrength = onBlurStrength,
                    onBoldGrid = onBoldGrid,
                    onSolidColor = onSolidColor,
                    onClearCover = onClearCover,
                    onOneTapFaceCover = onOneTapFaceCover,
                    onToggleMaskOverlay = onToggleMaskOverlay,
                )
                EditorTool.RESHAPE -> ReshapeControls(
                    uiState = uiState,
                    onReshapeMode = onReshapeMode,
                    onReshapeAxis = onReshapeAxis,
                    onReshapeRadius = onReshapeRadius,
                    onReshapeStrength = onReshapeStrength,
                    onResetWarp = onResetWarp,
                )
                EditorTool.SKIN_TONE -> SkinToneControls(
                    uiState = uiState,
                    onSkinScope = onSkinScope,
                    onSkinTanLighten = onSkinTanLighten,
                    onSkinWarmth = onSkinWarmth,
                    onSkinSaturation = onSkinSaturation,
                    onSkinSensitivity = onSkinSensitivity,
                    onSkinBrushSize = onSkinBrushSize,
                    onSkinBrushErase = onSkinBrushErase,
                    onSkinPreset = onSkinPreset,
                    onResetSkinTone = onResetSkinTone,
                    onClearSkinMask = onClearSkinMask,
                    onToggleMaskOverlay = onToggleMaskOverlay,
                )
                EditorTool.BACKGROUND -> BackgroundControls(
                    selectedPresetId = uiState.selectedBgPresetId,
                    customPrompt = uiState.customBgPrompt,
                    isGenerating = uiState.isGeneratingBg,
                    errorMessage = uiState.bgErrorMessage,
                    actionLabelRes = R.string.action_apply_bg,
                    onSelectPreset = onSelectBgPreset,
                    onCustomPromptChange = onCustomBgPrompt,
                    onApply = onApplyAiBg,
                    onDismissError = onDismissBgError,
                )
                EditorTool.VIEW -> ViewControls(onFitScreen = onFitScreen)
            }
        }
    }
}

@Composable
private fun CoverControls(
    uiState: EditorUiState,
    onCoverMode: (CoverMode) -> Unit,
    onMaskShape: (MaskShape) -> Unit,
    onCoverBrushSize: (Float) -> Unit,
    onPixelBlockSize: (Int) -> Unit,
    onBlurStrength: (Int) -> Unit,
    onBoldGrid: (Boolean) -> Unit,
    onSolidColor: (Int) -> Unit,
    onClearCover: () -> Unit,
    onOneTapFaceCover: () -> Unit,
    onToggleMaskOverlay: () -> Unit,
) {
    val cfg = uiState.coverSettings
    val modeItems = listOf(
        CoverMode.PIXELATE to Icons.Rounded.GridOn,
        CoverMode.BLUR to Icons.Rounded.BlurOn,
        CoverMode.SOLID to Icons.Rounded.Shield,
        CoverMode.ROSE to Icons.Rounded.LocalFlorist,
        CoverMode.ERASE to Icons.Rounded.CleaningServices,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        modeItems.forEach { (mode, icon) ->
            CompactModeChip(
                label = stringResource(mode.labelRes),
                icon = icon,
                selected = cfg.mode == mode,
                onClick = { onCoverMode(mode) },
                testTag = "cover_mode_${mode.name.lowercase()}",
            )
        }
    }

    Button(
        onClick = onOneTapFaceCover,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ChampagneGoldDim,
            contentColor = ChampagneGold,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("one_tap_anonymize_button"),
    ) {
        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.action_one_tap_anonymize),
            style = MaterialTheme.typography.labelMedium,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                MaskShape.BRUSH to Icons.Rounded.Brush,
                MaskShape.RECT to Icons.Rounded.CropSquare,
                MaskShape.OVAL to Icons.Rounded.Circle,
            ).forEach { (shape, icon) ->
                FilterChip(
                    selected = cfg.shape == shape,
                    onClick = { onMaskShape(shape) },
                    label = {
                        Text(
                            text = stringResource(shape.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    },
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChampagneGoldDim,
                        selectedLabelColor = ChampagneGold,
                        selectedLeadingIconColor = ChampagneGold,
                    ),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onToggleMaskOverlay)
                    .padding(6.dp)
                    .semantics { contentDescription = "toggle_mask" },
            ) {
                Icon(
                    imageVector = if (uiState.showMaskOverlay) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = stringResource(R.string.cd_toggle_mask),
                    tint = if (uiState.showMaskOverlay) ChampagneGold else StoneMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (uiState.hasCoverEdits) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onClearCover)
                        .padding(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.action_clear_cover_layer),
                        tint = StudioCoral,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }

    if (cfg.shape == MaskShape.BRUSH) {
        LabeledSlider(
            label = stringResource(R.string.label_brush_size),
            valueText = "${(cfg.brushSizeFraction * 100).toInt()}%",
            value = cfg.brushSizeFraction,
            valueRange = 0.03f..0.22f,
            onValueChange = onCoverBrushSize,
        )
    }

    when (cfg.mode) {
        CoverMode.PIXELATE -> {
            LabeledSlider(
                label = stringResource(R.string.label_pixel_block),
                valueText = "${cfg.pixelBlockSize}px",
                value = cfg.pixelBlockSize.toFloat(),
                valueRange = 8f..48f,
                onValueChange = { onPixelBlockSize(it.toInt()) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.label_bold_grid),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText,
                )
                Switch(
                    checked = cfg.boldGrid,
                    onCheckedChange = onBoldGrid,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianCanvas,
                        checkedTrackColor = ChampagneGold,
                    ),
                )
            }
        }
        CoverMode.BLUR -> {
            LabeledSlider(
                label = stringResource(R.string.label_blur_strength),
                valueText = "${cfg.blurStrength}",
                value = cfg.blurStrength.toFloat(),
                valueRange = 6f..34f,
                onValueChange = { onBlurStrength(it.toInt()) },
            )
        }
        CoverMode.SOLID -> {
            ColorSwatchStrip(
                selectedArgb = cfg.solidColorArgb,
                onSelectColor = onSolidColor,
            )
        }
        CoverMode.ROSE, CoverMode.ERASE -> {
            Text(
                text = if (cfg.shape == MaskShape.BRUSH) {
                    stringResource(R.string.action_cover_hint)
                } else {
                    stringResource(R.string.action_shape_hint)
                },
                style = MaterialTheme.typography.bodySmall,
                color = StoneMuted,
            )
        }
    }
}

@Composable
private fun ReshapeControls(
    uiState: EditorUiState,
    onReshapeMode: (ReshapeMode) -> Unit,
    onReshapeAxis: (ReshapeAxis) -> Unit,
    onReshapeRadius: (Float) -> Unit,
    onReshapeStrength: (Float) -> Unit,
    onResetWarp: () -> Unit,
) {
    val cfg = uiState.reshapeSettings
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            ReshapeMode.EXPAND to Icons.Rounded.OpenInFull,
            ReshapeMode.SHRINK to Icons.Rounded.CloseFullscreen,
            ReshapeMode.ELONGATE to Icons.Rounded.Height,
            ReshapeMode.HIGHLIGHT to Icons.Rounded.AutoFixHigh,
        ).forEach { (mode, icon) ->
            CompactModeChip(
                label = stringResource(mode.labelRes),
                icon = icon,
                selected = cfg.mode == mode,
                onClick = { onReshapeMode(mode) },
                testTag = "reshape_mode_${mode.name.lowercase()}",
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReshapeAxis.entries.forEach { axis ->
                FilterChip(
                    selected = cfg.axis == axis,
                    onClick = { onReshapeAxis(axis) },
                    label = {
                        Text(
                            text = stringResource(axis.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChampagneGoldDim,
                        selectedLabelColor = ChampagneGold,
                    ),
                )
            }
        }
        if (uiState.hasWarpEdits) {
            TextButton(onClick = onResetWarp) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_reset_warp), style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    LabeledSlider(
        label = stringResource(R.string.label_warp_radius),
        valueText = "${(cfg.radiusFraction * 100).toInt()}%",
        value = cfg.radiusFraction,
        valueRange = 0.08f..0.32f,
        onValueChange = onReshapeRadius,
    )
    LabeledSlider(
        label = stringResource(R.string.label_warp_strength),
        valueText = "${(cfg.strength * 100).toInt()}%",
        value = cfg.strength,
        valueRange = 0.15f..1f,
        onValueChange = onReshapeStrength,
    )
    Text(
        text = stringResource(R.string.action_reshape_hint),
        style = MaterialTheme.typography.bodySmall,
        color = StoneMuted,
    )
}

@Composable
private fun SkinToneControls(
    uiState: EditorUiState,
    onSkinScope: (SkinScope) -> Unit,
    onSkinTanLighten: (Float) -> Unit,
    onSkinWarmth: (Float) -> Unit,
    onSkinSaturation: (Float) -> Unit,
    onSkinSensitivity: (Float) -> Unit,
    onSkinBrushSize: (Float) -> Unit,
    onSkinBrushErase: (Boolean) -> Unit,
    onSkinPreset: (SkinPreset) -> Unit,
    onResetSkinTone: () -> Unit,
    onClearSkinMask: () -> Unit,
    onToggleMaskOverlay: () -> Unit,
) {
    val cfg = uiState.skinToneSettings
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkinScope.entries.forEach { scope ->
                FilterChip(
                    selected = cfg.scope == scope,
                    onClick = { onSkinScope(scope) },
                    label = {
                        Text(stringResource(scope.labelRes), style = MaterialTheme.typography.labelSmall)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChampagneGoldDim,
                        selectedLabelColor = ChampagneGold,
                    ),
                )
            }
        }
        TextButton(onClick = onResetSkinTone) {
            Text(stringResource(R.string.action_skin_reset), style = MaterialTheme.typography.labelSmall)
        }
    }

    // One-tap skin tone presets
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SkinTonePresets.forEach { preset ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSkinPreset(preset) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(preset.swatchColor)
                        .border(1.5.dp, HairlineBorder, CircleShape),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(preset.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryText,
                    maxLines = 1,
                )
            }
        }
    }

    LabeledSlider(
        label = stringResource(R.string.label_tan_lighten),
        valueText = when {
            cfg.tanLighten > 0.05f -> "+${(cfg.tanLighten * 100).toInt()}"
            cfg.tanLighten < -0.05f -> "${(cfg.tanLighten * 100).toInt()}"
            else -> "0"
        },
        value = cfg.tanLighten,
        valueRange = -1f..1f,
        onValueChange = onSkinTanLighten,
    )
    LabeledSlider(
        label = stringResource(R.string.label_warmth),
        valueText = "${(cfg.warmth * 100).toInt()}",
        value = cfg.warmth,
        valueRange = -1f..1f,
        onValueChange = onSkinWarmth,
    )

    if (cfg.scope == SkinScope.AUTO) {
        LabeledSlider(
            label = stringResource(R.string.label_skin_sensitivity),
            valueText = "${(cfg.sensitivity * 100).toInt()}%",
            value = cfg.sensitivity,
            valueRange = 0.25f..1f,
            onValueChange = onSkinSensitivity,
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactModeChip(
                    label = stringResource(R.string.shape_brush),
                    icon = Icons.Rounded.Brush,
                    selected = !cfg.isErasingMask,
                    onClick = { onSkinBrushErase(false) },
                )
                CompactModeChip(
                    label = stringResource(R.string.cover_mode_erase),
                    icon = Icons.Rounded.CleaningServices,
                    selected = cfg.isErasingMask,
                    onClick = { onSkinBrushErase(true) },
                )
            }
            Row {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onToggleMaskOverlay)
                        .padding(6.dp),
                ) {
                    Icon(
                        imageVector = if (uiState.showMaskOverlay) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = stringResource(R.string.cd_toggle_mask),
                        tint = if (uiState.showMaskOverlay) ChampagneGold else StoneMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (uiState.hasSkinMaskEdits) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onClearSkinMask)
                            .padding(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_clear_skin_mask),
                            tint = StudioCoral,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        LabeledSlider(
            label = stringResource(R.string.label_brush_size),
            valueText = "${(cfg.brushSizeFraction * 100).toInt()}%",
            value = cfg.brushSizeFraction,
            valueRange = 0.03f..0.22f,
            onValueChange = onSkinBrushSize,
        )
    }

    LabeledSlider(
        label = stringResource(R.string.label_saturation),
        valueText = "${(cfg.saturation * 100).toInt()}",
        value = cfg.saturation,
        valueRange = -0.5f..0.5f,
        onValueChange = onSkinSaturation,
    )
}

@Composable
fun BackgroundControls(
    selectedPresetId: String,
    customPrompt: String,
    isGenerating: Boolean,
    errorMessage: String?,
    actionLabelRes: Int,
    onSelectPreset: (String) -> Unit,
    onCustomPromptChange: (String) -> Unit,
    onApply: () -> Unit,
    onDismissError: () -> Unit,
) {
    Text(
        text = stringResource(R.string.label_bg_presets),
        style = MaterialTheme.typography.labelLarge,
        color = IvoryText,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioBackgroundPresets.forEach { preset ->
            val selected = selectedPresetId == preset.id
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectPreset(preset.id) }
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) ChampagneGold else HairlineBorder,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .background(SlateCard)
                    .padding(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(preset.previewStartColor, preset.previewEndColor),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = IvoryText,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(preset.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) ChampagneGold else IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    OutlinedTextField(
        value = customPrompt,
        onValueChange = onCustomPromptChange,
        label = { Text(stringResource(R.string.label_bg_custom), style = MaterialTheme.typography.bodySmall) },
        placeholder = { Text(stringResource(R.string.hint_bg_custom), style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ChampagneGold,
            unfocusedBorderColor = HairlineBorder,
            focusedTextColor = IvoryText,
            unfocusedTextColor = IvoryText,
            focusedLabelColor = ChampagneGold,
            unfocusedLabelColor = StoneMuted,
        ),
        modifier = Modifier.fillMaxWidth(),
    )

    if (!errorMessage.isNullOrBlank()) {
        AiErrorBanner(
            message = errorMessage,
            onRetry = onApply,
            onDismiss = onDismissError,
        )
    }

    Button(
        onClick = onApply,
        enabled = !isGenerating,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ChampagneGold,
            contentColor = ObsidianCanvas,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("apply_ai_bg_button"),
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(actionLabelRes),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun ViewControls(onFitScreen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.action_view_hint),
            style = MaterialTheme.typography.bodySmall,
            color = StoneMuted,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Button(
            onClick = onFitScreen,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ChampagneGoldDim,
                contentColor = ChampagneGold,
            ),
            modifier = Modifier.height(48.dp),
        ) {
            Icon(Icons.Rounded.FitScreen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_fit_screen), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun AiErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = StudioCoralContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = StudioCoral,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryText,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_dismiss), color = StoneMuted, style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.action_retry), color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun ColorSwatchStrip(
    selectedArgb: Int,
    onSelectColor: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.label_cover_color),
            style = MaterialTheme.typography.bodySmall,
            color = StoneMuted,
        )
        CoverColorSwatches.forEach { swatch ->
            val argb = swatch.toArgbInt()
            val selected = argb == selectedArgb
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelectColor(argb) }
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) ChampagneGold else HairlineBorder,
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
fun CompactModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ChampagneGold else SlateCard,
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ObsidianCanvas else IvoryText,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ObsidianCanvas else IvoryText,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ChampagneGold,
                activeTrackColor = ChampagneGold,
                inactiveTrackColor = SlateCard,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
        )
    }
}
