package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AvatarAccessory
import com.example.model.AvatarBodyType
import com.example.model.AvatarFacePrivacy
import com.example.model.AvatarGender
import com.example.model.AvatarSkinTone
import com.example.model.StudioBackgroundPresets
import com.example.ui.components.AfarineshHeroAndBeautyCard
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AiProcessingOverlay
import com.example.ui.components.CompactModeChip
import com.example.ui.components.WholesaleCatalogAndCaptionCard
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
import com.example.viewmodel.AvatarViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarStudioScreen(
    viewModel: AvatarViewModel,
    onSendToPhotoStudio: (Bitmap) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val garmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.loadGarmentPhoto(uri) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.avatar_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText,
                )
                Text(
                    text = stringResource(R.string.avatar_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                )
            }

            // Ms. Afarinesh Flagship Hero Portrait & Styling Studio Controls
            AfarineshHeroAndBeautyCard(
                uiState = uiState,
                onSelectWardrobe = viewModel::selectWardrobePreset,
                onSelectEyeLens = viewModel::selectEyeLens,
                onSelectMakeup = viewModel::selectMakeupStyle,
                onSelectHairStyle = viewModel::selectHairStyle,
                onSelectHairColor = viewModel::selectHairColor,
                onSkinGlowChange = viewModel::updateSkinGlowAdjust,
                onSilhouetteChange = viewModel::updateSilhouetteElongate,
            )

            // Avatar Profile Card (Gender, Body Type, Skin Tone)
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
                    Text(stringResource(R.string.label_avatar_gender), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarGender.entries.forEach { g ->
                            FilterChip(
                                selected = uiState.gender == g,
                                onClick = { viewModel.selectGender(g) },
                                label = { Text(stringResource(g.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGoldDim,
                                    selectedLabelColor = ChampagneGold,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Text(stringResource(R.string.label_avatar_body), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AvatarBodyType.entries.forEach { b ->
                            FilterChip(
                                selected = uiState.bodyType == b,
                                onClick = { viewModel.selectBodyType(b) },
                                label = { Text(stringResource(b.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGoldDim,
                                    selectedLabelColor = ChampagneGold,
                                ),
                            )
                        }
                    }

                    Text(stringResource(R.string.label_avatar_skin), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AvatarSkinTone.entries.forEach { s ->
                            FilterChip(
                                selected = uiState.skinTone == s,
                                onClick = { viewModel.selectSkinTone(s) },
                                label = { Text(stringResource(s.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGoldDim,
                                    selectedLabelColor = ChampagneGold,
                                ),
                            )
                        }
                    }
                }
            }

            // Virtual Try-On Garment Card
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
                    Text(stringResource(R.string.label_garment_photo), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GraphiteElevated)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    garmentPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.garmentBitmap != null) {
                                Image(
                                    bitmap = uiState.garmentBitmap!!.asImageBitmap(),
                                    contentDescription = stringResource(R.string.label_garment_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(30.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    garmentPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGoldDim,
                                    contentColor = ChampagneGold,
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_garment_button"),
                            ) {
                                Text(
                                    text = if (uiState.garmentBitmap == null) {
                                        stringResource(R.string.action_pick_garment)
                                    } else {
                                        stringResource(R.string.action_change_photo)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        if (uiState.garmentBitmap != null) {
                            IconButton(onClick = viewModel::clearGarmentPhoto) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear_garment), tint = StoneMuted)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = uiState.garmentDescription,
                        onValueChange = viewModel::updateGarmentDescription,
                        placeholder = { Text(stringResource(R.string.hint_garment_desc), style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Accessories (Sunglasses, Jewelry, Shoes, Watch, Crown, Khaleeji Veil, Masquerade)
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
                    Text(stringResource(R.string.label_accessories), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AvatarAccessory.entries.forEach { acc ->
                            val selected = acc in uiState.selectedAccessories
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.toggleAccessory(acc) },
                                label = { Text(stringResource(acc.labelRes), style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGold,
                                    selectedLabelColor = ObsidianCanvas,
                                    selectedLeadingIconColor = ObsidianCanvas,
                                ),
                            )
                        }
                    }
                }
            }

            // Background Picker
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
                    Text(stringResource(R.string.label_bg_presets), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioBackgroundPresets.forEach { preset ->
                            val selected = uiState.selectedBgPresetId == preset.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(74.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectBgPreset(preset.id) }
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
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Brush.linearGradient(listOf(preset.previewStartColor, preset.previewEndColor))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = IvoryText, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.height(3.dp))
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
                        value = uiState.customBgPrompt,
                        onValueChange = viewModel::updateCustomBgPrompt,
                        placeholder = { Text(stringResource(R.string.hint_bg_custom), style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Face Privacy + Promotional Poster Builder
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
                    Text(stringResource(R.string.label_avatar_face_privacy), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            AvatarFacePrivacy.NONE to Icons.Rounded.Face,
                            AvatarFacePrivacy.PIXELATE to Icons.Rounded.GridOn,
                            AvatarFacePrivacy.BLUR to Icons.Rounded.BlurOn,
                            AvatarFacePrivacy.ROSE to Icons.Rounded.LocalFlorist,
                        ).forEach { (privacy, icon) ->
                            CompactModeChip(
                                label = stringResource(privacy.labelRes),
                                icon = icon,
                                selected = uiState.facePrivacy == privacy,
                                onClick = { viewModel.selectFacePrivacy(privacy) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.label_enable_poster), style = MaterialTheme.typography.bodySmall, color = IvoryText)
                        Switch(
                            checked = uiState.enablePosterMode,
                            onCheckedChange = viewModel::setPosterMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianCanvas,
                                checkedTrackColor = ChampagneGold,
                            ),
                        )
                    }

                    if (uiState.enablePosterMode) {
                        Text(
                            text = stringResource(R.string.label_poster_template),
                            style = MaterialTheme.typography.labelMedium,
                            color = StoneMuted,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.model.PosterTemplate.entries.forEach { tpl ->
                                FilterChip(
                                    selected = uiState.posterTemplate == tpl,
                                    onClick = { viewModel.selectPosterTemplate(tpl) },
                                    label = {
                                        Text(
                                            text = stringResource(tpl.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ChampagneGold,
                                        selectedLabelColor = ObsidianCanvas,
                                    ),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = uiState.posterBrand,
                            onValueChange = viewModel::updatePosterBrand,
                            placeholder = { Text(stringResource(R.string.hint_poster_brand), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.posterPrice,
                            onValueChange = viewModel::updatePosterPrice,
                            placeholder = { Text(stringResource(R.string.hint_poster_price), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.posterDiscountTag,
                            onValueChange = viewModel::updatePosterDiscountTag,
                            placeholder = { Text(stringResource(R.string.hint_poster_discount), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.posterTagline,
                            onValueChange = viewModel::updatePosterTagline,
                            placeholder = { Text(stringResource(R.string.hint_poster_tagline), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Wholesale / Retail Catalog Builder & Ready-to-Post Sales Caption
            val generatedCaption = remember(
                uiState.posterBrand,
                uiState.posterPrice,
                uiState.posterTagline,
                uiState.posterDiscountTag,
                uiState.catalogOverlay,
                uiState.gender,
                uiState.wardrobePreset,
                uiState.selectedBgPresetId,
            ) {
                viewModel.buildSalesCaption()
            }
            WholesaleCatalogAndCaptionCard(
                catalog = uiState.catalogOverlay,
                generatedCaption = generatedCaption,
                onEnabledChange = viewModel::setCatalogEnabled,
                onProductCodeChange = viewModel::updateCatalogProductCode,
                onSizeRangeChange = viewModel::updateCatalogSizeRange,
                onWholesalePriceChange = viewModel::updateCatalogWholesalePrice,
                onAntiCopyContactChange = viewModel::updateCatalogAntiCopyContact,
                onShippingNoteChange = viewModel::updateCatalogShippingNote,
                onToggleColorSwatch = viewModel::toggleCatalogColorSwatch,
                onCaptionCopied = viewModel::notifyCaptionCopied,
            )

            if (!uiState.errorMessage.isNullOrBlank()) {
                AiErrorBanner(
                    message = uiState.errorMessage!!,
                    onRetry = viewModel::generateAvatar,
                    onDismiss = viewModel::dismissError,
                )
                OutlinedButton(
                    onClick = { viewModel.generateOfflineAvatar() },
                    enabled = !uiState.isGenerating,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("avatar_continue_offline_button"),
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

            Button(
                onClick = viewModel::generateAvatar,
                enabled = !uiState.isGenerating,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = ObsidianCanvas,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_avatar_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_generate_avatar), style = MaterialTheme.typography.titleSmall)
            }

            // Home Self-Modeling Privacy Note Card
            Surface(
                color = PrivacyMint.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, PrivacyMint.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.privacy_self_modeling_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = PrivacyMint,
                    modifier = Modifier.padding(12.dp),
                )
            }

            // Direct Offline Layered Avatar Composite (never consumes AI quota)
            OutlinedButton(
                onClick = { viewModel.generateOfflineAvatar() },
                enabled = !uiState.isGenerating,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("avatar_offline_button"),
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = PrivacyMint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.avatar_offline_button),
                    color = PrivacyMint,
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Generated Avatar & Poster Preview + Telegram / Instagram Stories Share
            if (uiState.isGenerating || uiState.finalPreviewBitmap != null) {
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
                                .aspectRatio(0.76f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GraphiteElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            uiState.finalPreviewBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.avatar_title),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (uiState.isGenerating) {
                                AiProcessingOverlay(
                                    message = stringResource(R.string.msg_avatar_loading),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        if (!uiState.isGenerating && uiState.finalPreviewBitmap != null) {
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
                            val bmp = uiState.finalPreviewBitmap!!
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = viewModel::sharePosterToTelegram,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = ObsidianCanvas,
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("share_telegram_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_share_telegram), style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = viewModel::sharePosterToInstagramStory,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGoldDim,
                                        contentColor = ChampagneGold,
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("share_instagram_button"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_share_instagram_story), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::savePosterToGallery,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_save_gallery), color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onSendToPhotoStudio(bmp) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_edit_in_photo_studio), color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                }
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
