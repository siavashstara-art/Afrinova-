package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.WeddingMood
import com.example.model.WeddingScene
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AiProcessingOverlay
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
import com.example.ui.theme.TerracottaBronze
import com.example.viewmodel.WeddingViewModel

@Composable
fun WeddingMontageScreen(
    viewModel: WeddingViewModel,
    onSendToPhotoStudio: (Bitmap) -> Unit,
    onSendToStory: (Bitmap) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val bridePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.setBridePhoto(uri) }

    val groomPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.setGroomPhoto(uri) }

    val statusMsg = uiState.statusMessageRes?.let { stringResource(it) }
    LaunchedEffect(uiState.statusMessageRes) {
        if (statusMsg != null) {
            snackbarHostState.showSnackbar(statusMsg)
            viewModel.consumeStatusMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(ObsidianCanvas)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.wedding_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText,
                )
                Text(
                    text = stringResource(R.string.wedding_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                )
            }

            // Dual Bride & Groom Photo Picker Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CouplePhotoCard(
                    label = stringResource(R.string.label_bride_photo),
                    buttonLabel = if (uiState.brideBitmap == null) {
                        stringResource(R.string.action_pick_bride)
                    } else {
                        stringResource(R.string.action_change_photo)
                    },
                    bitmap = uiState.brideBitmap,
                    onClick = {
                        bridePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_bride_card"),
                )

                Surface(
                    shape = CircleShape,
                    color = GraphiteElevated,
                    modifier = Modifier.border(1.dp, HairlineBorder, CircleShape),
                ) {
                    IconButton(onClick = viewModel::swapPhotos) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.action_swap_photos),
                            tint = ChampagneGold,
                        )
                    }
                }

                CouplePhotoCard(
                    label = stringResource(R.string.label_groom_photo),
                    buttonLabel = if (uiState.groomBitmap == null) {
                        stringResource(R.string.action_pick_groom)
                    } else {
                        stringResource(R.string.action_change_photo)
                    },
                    bitmap = uiState.groomBitmap,
                    onClick = {
                        groomPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_groom_card"),
                )
            }

            // Scene Selection Cards (3 Requested Scenes)
            Text(
                text = stringResource(R.string.label_choose_scene),
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SceneOptionCard(
                    scene = WeddingScene.WEDDING_CAR,
                    icon = Icons.Rounded.DirectionsCar,
                    selected = uiState.selectedScene == WeddingScene.WEDDING_CAR,
                    onClick = { viewModel.selectScene(WeddingScene.WEDDING_CAR) },
                )
                SceneOptionCard(
                    scene = WeddingScene.HALL_ENTRANCE,
                    icon = Icons.Rounded.Celebration,
                    selected = uiState.selectedScene == WeddingScene.HALL_ENTRANCE,
                    onClick = { viewModel.selectScene(WeddingScene.HALL_ENTRANCE) },
                )
                SceneOptionCard(
                    scene = WeddingScene.SLOW_DANCE,
                    icon = Icons.Rounded.Favorite,
                    selected = uiState.selectedScene == WeddingScene.SLOW_DANCE,
                    onClick = { viewModel.selectScene(WeddingScene.SLOW_DANCE) },
                )
            }

            // Lighting Mood Chips
            Text(
                text = stringResource(R.string.label_wedding_mood),
                style = MaterialTheme.typography.labelLarge,
                color = IvoryText,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WeddingMood.entries.forEach { mood ->
                    FilterChip(
                        selected = uiState.selectedMood == mood,
                        onClick = { viewModel.selectMood(mood) },
                        label = {
                            Text(
                                text = stringResource(mood.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGoldDim,
                            selectedLabelColor = ChampagneGold,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Optional custom scene details
            OutlinedTextField(
                value = uiState.customDetails,
                onValueChange = viewModel::updateCustomDetails,
                label = { Text(stringResource(R.string.label_wedding_custom), style = MaterialTheme.typography.bodySmall) },
                placeholder = { Text(stringResource(R.string.hint_wedding_custom), style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ChampagneGold,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            // Real Error Display with one-tap offline continuation
            if (!uiState.errorMessage.isNullOrBlank()) {
                AiErrorBanner(
                    message = uiState.errorMessage!!,
                    onRetry = viewModel::generateMontage,
                    onDismiss = viewModel::dismissError,
                )
                OutlinedButton(
                    onClick = { viewModel.generateOfflineMontage() },
                    enabled = !uiState.isGenerating,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wedding_continue_offline_button"),
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = PrivacyMint, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_continue_offline),
                        color = PrivacyMint,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Primary Generate CTA
            Button(
                onClick = viewModel::generateMontage,
                enabled = !uiState.isGenerating,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = ObsidianCanvas,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_wedding_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_generate_montage),
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            // Direct Offline Layered Montage CTA (never consumes AI quota)
            OutlinedButton(
                onClick = { viewModel.generateOfflineMontage() },
                enabled = !uiState.isGenerating,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wedding_offline_button"),
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = PrivacyMint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.wedding_offline_button),
                    color = PrivacyMint,
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Generated Montage Result Preview
            if (uiState.isGenerating || uiState.resultBitmap != null) {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.85f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GraphiteElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            uiState.resultBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.wedding_title),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (uiState.isGenerating) {
                                AiProcessingOverlay(
                                    message = stringResource(R.string.msg_wedding_loading),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        if (!uiState.isGenerating && uiState.resultBitmap != null) {
                            if (uiState.isOfflineResult) {
                                Surface(
                                    color = PrivacyMint.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = uiState.offlineNote?.takeIf { it.isNotBlank() }
                                            ?: stringResource(R.string.badge_layered_offline),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrivacyMint,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            val bmp = uiState.resultBitmap!!
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = viewModel::saveResultToGallery,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = ObsidianCanvas,
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_save_gallery), style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = viewModel::shareResult,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                }
                            }
                            OutlinedButton(
                                onClick = { onSendToPhotoStudio(bmp) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_edit_in_photo_studio),
                                    color = ChampagneGold,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            OutlinedButton(
                                onClick = { onSendToStory(bmp) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("wedding_send_to_story"),
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_send_to_story),
                                    color = ChampagneGold,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun CouplePhotoCard(
    label: String,
    buttonLabel: String,
    bitmap: Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GraphiteElevated,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (bitmap != null) 1.5.dp else 1.dp,
                color = if (bitmap != null) ChampagneGold else HairlineBorder,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(listOf(SlateCard, CharcoalSurface)),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = IvoryText,
            )
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SceneOptionCard(
    scene: WeddingScene,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) ChampagneGoldDim else GraphiteElevated,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ChampagneGold else HairlineBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wedding_scene_${scene.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) ChampagneGold else SlateCard),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) ObsidianCanvas else TerracottaBronze,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(scene.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) ChampagneGold else IvoryText,
                )
                Text(
                    text = stringResource(scene.descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                )
            }
        }
    }
}
