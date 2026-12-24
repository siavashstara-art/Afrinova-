package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StudioCoral
import com.example.viewmodel.AdDirectorViewModel
import com.example.viewmodel.AiAdCampaign
import kotlinx.coroutines.launch

@Composable
fun AdDirectorScreen(
    viewModel: AdDirectorViewModel,
    onSendToReel: (bitmaps: List<Bitmap>, campaign: AiAdCampaign) -> Unit,
    onSendToStory: (leadBitmap: Bitmap, campaign: AiAdCampaign) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photosPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addPhotos(uris)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.addVideoKeyframe(uri)
    }

    val statusMsg = uiState.statusRes?.let { stringResource(it) }
    LaunchedEffect(uiState.statusRes) {
        if (statusMsg != null) {
            snackbarHostState.showSnackbar(statusMsg)
            viewModel.consumeStatus()
        }
    }

    val copiedMsg = stringResource(R.string.director_copied)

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
                    text = stringResource(R.string.director_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.director_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                )
            }

            // Media Input Card (Photos + Video Keyframes)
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
                        text = stringResource(R.string.director_media_count, uiState.mediaItems.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                photosPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            border = BorderStroke(1.dp, ChampagneGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGoldBright),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("director_pick_photos"),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.director_pick_photos), maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                )
                            },
                            border = BorderStroke(1.dp, HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryText),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("director_pick_video"),
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.director_pick_video), maxLines = 1)
                        }
                    }

                    if (uiState.mediaItems.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.mediaItems.forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 82.dp, height = 104.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp)),
                                ) {
                                    Image(
                                        bitmap = item.bitmap.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (item.isFromVideo) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.72f))
                                                .padding(4.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Videocam,
                                                contentDescription = null,
                                                tint = ChampagneGoldBright,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .minimumInteractiveComponentSize()
                                            .clickable { viewModel.removeMedia(item.id) }
                                            .padding(4.dp),
                                        contentAlignment = Alignment.TopEnd,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.75f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.action_close),
                                                tint = IvoryText,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.director_brief_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                    OutlinedTextField(
                        value = uiState.productBrief,
                        onValueChange = viewModel::updateBrief,
                        placeholder = { Text(stringResource(R.string.director_brief_hint)) },
                        maxLines = 3,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("director_brief_input"),
                    )

                    Text(
                        text = stringResource(R.string.director_online_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted,
                    )

                    Button(
                        onClick = { viewModel.generateCampaign() },
                        enabled = !uiState.isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianCanvas,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("director_generate_button"),
                    ) {
                        if (uiState.isGenerating) {
                            CircularProgressIndicator(
                                color = ObsidianCanvas,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.director_generating), maxLines = 1)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.director_generate_btn), maxLines = 1)
                        }
                    }
                }
            }

            // Transparent Error Banner
            val errText = uiState.errorDynamic ?: uiState.errorRes?.let { stringResource(it) }
            if (errText != null) {
                Surface(
                    color = StudioCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, StudioCoral.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = uiState.errorDynamic?.let { stringResource(R.string.director_error_generic, it) } ?: errText,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioCoral,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Generated Campaign Package Card
            val campaign = uiState.campaign
            if (campaign != null) {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("director_result_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGoldBright)
                            Text(
                                text = stringResource(R.string.director_result_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        DirectorInfoBlock(stringResource(R.string.director_label_headline), campaign.headline)
                        if (campaign.badge.isNotBlank()) {
                            DirectorInfoBlock(stringResource(R.string.director_label_badge), campaign.badge)
                        }
                        DirectorInfoBlock(stringResource(R.string.director_label_voiceover), campaign.voiceoverScript)

                        if (campaign.slideSubtitles.isNotEmpty()) {
                            DirectorInfoBlock(
                                stringResource(R.string.director_label_subtitles),
                                campaign.slideSubtitles.mapIndexed { i, line -> "${i + 1}. $line" }.joinToString("\n"),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ChampagneGoldDim.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = ChampagneGoldBright, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(
                                    R.string.director_music_pacing,
                                    campaign.musicMood,
                                    campaign.recommendedSecondsPerSlide,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGoldBright,
                            )
                        }

                        if (campaign.hashtags.isNotBlank()) {
                            DirectorInfoBlock(stringResource(R.string.director_label_hashtags), campaign.hashtags)
                        }

                        // Real Handoff Actions into Offline Engines
                        Button(
                            onClick = {
                                val bitmaps = uiState.mediaItems.map { it.bitmap }
                                if (bitmaps.isNotEmpty()) onSendToReel(bitmaps, campaign)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = ObsidianCanvas,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("director_send_reel"),
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.director_send_reel), maxLines = 1)
                        }

                        Button(
                            onClick = {
                                val lead = uiState.mediaItems.firstOrNull()?.bitmap ?: return@Button
                                onSendToStory(lead, campaign)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrivacyMint,
                                contentColor = ObsidianCanvas,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("director_send_story"),
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.director_send_story), maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                val clipText = buildString {
                                    appendLine(campaign.voiceoverScript)
                                    if (campaign.hashtags.isNotBlank()) {
                                        appendLine()
                                        append(campaign.hashtags)
                                    }
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("AfrinovaScript", clipText))
                                scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                            },
                            border = BorderStroke(1.dp, HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryText),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("director_copy_script"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.director_copy_script), maxLines = 1)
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
                .padding(12.dp),
        )
    }
}

@Composable
private fun DirectorInfoBlock(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianCanvas)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = IvoryText)
    }
}
