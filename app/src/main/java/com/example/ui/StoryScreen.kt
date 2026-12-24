package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.StoryTemplate
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted
import com.example.viewmodel.StoryViewModel

@Composable
fun StoryMakerScreen(
    viewModel: StoryViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.loadFromUri(uri)
    }

    val statusMsg = uiState.statusMessageRes?.let { stringResource(it) }
    LaunchedEffect(uiState.statusMessageRes) {
        if (statusMsg != null) {
            snackbarHostState.showSnackbar(statusMsg)
            viewModel.consumeStatusMessage()
        }
    }

    val quickBadges = listOf(
        stringResource(R.string.story_badge_new),
        stringResource(R.string.story_badge_sale),
        stringResource(R.string.story_badge_free_ship),
        stringResource(R.string.story_badge_limited),
        stringResource(R.string.story_badge_today),
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChampagneGold,
        unfocusedBorderColor = HairlineBorder,
        focusedTextColor = IvoryText,
        unfocusedTextColor = IvoryText,
        cursorColor = ChampagneGold,
        focusedContainerColor = SlateCard,
        unfocusedContainerColor = SlateCard,
        focusedPlaceholderColor = StoneMuted,
        unfocusedPlaceholderColor = StoneMuted,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.story_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.story_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                )
            }

            // Live 9:16 Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .fillMaxWidth(0.72f)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(CharcoalSurface)
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                listOf(ChampagneGoldBright.copy(alpha = 0.8f), HairlineBorder, ChampagneGold.copy(alpha = 0.6f)),
                            ),
                            shape = RoundedCornerShape(22.dp),
                        )
                        .testTag("story_preview_card"),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = uiState.previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_story_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CircularProgressIndicator(
                            color = ChampagneGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }

            // Quick Controls: Pick Photo / Fit vs Fill / Show Afrinova Logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    border = BorderStroke(1.dp, ChampagneGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("story_pick_photo_button"),
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_pick_photo), maxLines = 1)
                }

                FilterChip(
                    selected = uiState.fitWithBlurredBg,
                    onClick = { viewModel.toggleFitMode() },
                    leadingIcon = {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            text = stringResource(
                                if (uiState.fitWithBlurredBg) R.string.story_fit_blur else R.string.story_fit_fill,
                            ),
                            maxLines = 1,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChampagneGoldDim,
                        selectedLabelColor = ChampagneGoldBright,
                        selectedLeadingIconColor = ChampagneGoldBright,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("story_fit_toggle"),
                )

                FilterChip(
                    selected = uiState.showLogoBadge,
                    onClick = { viewModel.toggleLogoBadge() },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.story_show_logo), maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChampagneGoldDim,
                        selectedLabelColor = ChampagneGoldBright,
                        selectedLeadingIconColor = ChampagneGoldBright,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("story_logo_toggle"),
                )
            }

            // Template Picker Card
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
                        text = stringResource(R.string.label_story_templates),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StoryTemplate.entries.forEach { tpl ->
                            FilterChip(
                                selected = uiState.template == tpl,
                                onClick = { viewModel.setTemplate(tpl) },
                                label = { Text(stringResource(tpl.labelRes), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGold,
                                    selectedLabelColor = ObsidianCanvas,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("story_tpl_${tpl.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Text & Quick Badges Card
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_story_quick_badges),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickBadges.forEach { preset ->
                            FilterChip(
                                selected = uiState.badgeText == preset,
                                onClick = {
                                    viewModel.setBadgeText(if (uiState.badgeText == preset) "" else preset)
                                },
                                label = { Text(preset, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGoldDim,
                                    selectedLabelColor = ChampagneGoldBright,
                                ),
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.badgeText,
                        onValueChange = viewModel::setBadgeText,
                        placeholder = { Text(stringResource(R.string.hint_story_badge)) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_badge_input"),
                    )

                    OutlinedTextField(
                        value = uiState.headline,
                        onValueChange = viewModel::setHeadline,
                        placeholder = { Text(stringResource(R.string.hint_story_headline)) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_headline_input"),
                    )

                    OutlinedTextField(
                        value = uiState.subtitle,
                        onValueChange = viewModel::setSubtitle,
                        placeholder = { Text(stringResource(R.string.hint_story_subtitle)) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_subtitle_input"),
                    )

                    OutlinedTextField(
                        value = uiState.priceText,
                        onValueChange = viewModel::setPriceText,
                        placeholder = { Text(stringResource(R.string.hint_story_price)) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_price_input"),
                    )

                    OutlinedTextField(
                        value = uiState.ctaText,
                        onValueChange = viewModel::setCtaText,
                        placeholder = { Text(stringResource(R.string.hint_story_cta)) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_cta_input"),
                    )
                }
            }

            // Export & Direct Share Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { viewModel.saveStoryToGallery() },
                    enabled = !uiState.isExporting && uiState.sourceBitmap != null,
                    border = BorderStroke(1.dp, ChampagneGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGoldBright),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("story_save_button"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_save_story), maxLines = 1)
                }

                Button(
                    onClick = { viewModel.shareStoryToInstagram() },
                    enabled = !uiState.isExporting && uiState.sourceBitmap != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = Color(0xFF0A0B0F),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("story_share_button"),
                ) {
                    if (uiState.isExporting) {
                        CircularProgressIndicator(
                            color = Color(0xFF0A0B0F),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_post_story), maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp),
        )
    }
}
