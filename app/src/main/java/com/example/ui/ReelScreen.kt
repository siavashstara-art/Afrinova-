package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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
import com.example.engine.BrandPrefs
import com.example.engine.QuotaFeature
import com.example.ui.components.ProOnlyVideoBanner
import com.example.ui.components.VoiceStudioCard
import com.example.viewmodel.ReelAudioSource
import com.example.viewmodel.ReelViewModel
import java.util.Locale

@Composable
fun ReelStudioScreen(
    viewModel: ReelViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val slidesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addSlidesFromUris(uris)
    }

    val musicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.setMusicUri(uri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.startRecording()
        } else {
            viewModel.notifyMicPermissionDenied()
        }
    }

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
                Text(stringResource(R.string.reel_title), style = MaterialTheme.typography.titleLarge, color = IvoryText)
                Text(stringResource(R.string.reel_subtitle), style = MaterialTheme.typography.bodySmall, color = StoneMuted)
            }

            if (!BrandPrefs.isProActive(context)) {
                ProOnlyVideoBanner(feature = QuotaFeature.REEL)
            }

            Button(
                onClick = { viewModel.loadAfrinovaPromoPreset() },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_load_afrinova_promo"),
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    tint = ObsidianCanvas,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ساخت تیزر رسمی معرفی آفرینوا (استاندارد آپارات)",
                    color = ObsidianCanvas,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
            }

            // Slides Mixer Card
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.label_reel_slides, uiState.slides.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                        )
                        if (uiState.slides.isNotEmpty()) {
                            Text(
                                text = stringResource(
                                    R.string.label_total_duration,
                                    uiState.slides.size * uiState.secondsPerSlide,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Add slides tile
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 112.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ChampagneGoldDim)
                                .border(1.dp, ChampagneGold, RoundedCornerShape(14.dp))
                                .clickable {
                                    slidesPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }
                                .testTag("add_reel_slides_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(26.dp))
                                Text(
                                    text = stringResource(R.string.action_add_slides),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold,
                                    maxLines = 1,
                                )
                            }
                        }

                        uiState.slides.forEach { slide ->
                            Box(
                                modifier = Modifier
                                    .size(width = 86.dp, height = 112.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp)),
                            ) {
                                Image(
                                    bitmap = slide.bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                        .clickable { viewModel.removeSlide(slide.id) }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.TopEnd,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.72f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_close),
                                            tint = IvoryText,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.label_slide_duration), style = MaterialTheme.typography.bodySmall, color = StoneMuted)
                        Text(
                            stringResource(R.string.msg_slide_sec, uiState.secondsPerSlide),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                        )
                    }
                    Slider(
                        value = uiState.secondsPerSlide.toFloat(),
                        onValueChange = { viewModel.setSecondsPerSlide(it.toInt()) },
                        valueRange = 2f..6f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = ChampagneGold,
                            activeTrackColor = ChampagneGold,
                            inactiveTrackColor = SlateCard,
                        ),
                    )
                }
            }

            // Voice-Over Recording & Music Card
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
                    Text(stringResource(R.string.label_reel_audio), style = MaterialTheme.typography.labelLarge, color = IvoryText)

                    if (uiState.aiVoiceoverScript.isNotBlank()) {
                        Surface(
                            color = ObsidianCanvas,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChampagneGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.reel_ai_teleprompter_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold,
                                )
                                Text(
                                    text = uiState.aiVoiceoverScript,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryText,
                                )
                                if (uiState.aiMusicMood.isNotBlank()) {
                                    Text(
                                        text = uiState.aiMusicMood,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrivacyMint,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Record / Stop Voice-Over Narration
                        Button(
                            onClick = {
                                if (uiState.isRecording) {
                                    viewModel.stopRecording()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.startRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.isRecording) StudioCoral else ChampagneGoldDim,
                                contentColor = if (uiState.isRecording) ObsidianCanvas else ChampagneGold,
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("record_voice_button"),
                        ) {
                            Icon(
                                imageVector = if (uiState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isRecording) {
                                    stringResource(R.string.action_stop_record)
                                } else {
                                    stringResource(R.string.action_record_voice)
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }

                        // Pick Music Track from device
                        OutlinedButton(
                            onClick = { musicPicker.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("pick_music_button"),
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_pick_music),
                                color = ChampagneGold,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    if (uiState.isRecording) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioCoral, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.label_recording_live, formatSeconds(uiState.recordingElapsedSec)),
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioCoral,
                            )
                        }
                    }

                    if (uiState.hasRecordedVoice) {
                        Text(
                            text = stringResource(R.string.label_voice_ready, formatSeconds(uiState.voiceDurationSec)),
                            style = MaterialTheme.typography.bodySmall,
                            color = PrivacyMint,
                        )
                    }

                    if (uiState.musicName != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.label_music_ready, uiState.musicName!!),
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = viewModel::clearMusic) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = StoneMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.label_mp3_supported),
                        style = MaterialTheme.typography.labelSmall,
                        color = PrivacyMint,
                    )

                    // Audio source selector + preview playback (horizontally scrollable for narrow phones)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReelAudioSource.entries.forEach { src ->
                            FilterChip(
                                selected = uiState.audioSource == src,
                                onClick = { viewModel.selectAudioSource(src) },
                                label = {
                                    Text(stringResource(src.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGoldDim,
                                    selectedLabelColor = ChampagneGold,
                                ),
                            )
                        }
                        if (((uiState.audioSource == ReelAudioSource.VOICE || uiState.audioSource == ReelAudioSource.MIXED) && uiState.hasRecordedVoice) ||
                            ((uiState.audioSource == ReelAudioSource.MUSIC || uiState.audioSource == ReelAudioSource.MIXED) && uiState.musicUri != null)
                        ) {
                            IconButton(onClick = viewModel::toggleAudioPreview) {
                                Icon(
                                    imageVector = if (uiState.isPlayingAudio) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (uiState.isPlayingAudio) R.string.action_stop_audio else R.string.action_play_audio,
                                    ),
                                    tint = ChampagneGold,
                                )
                            }
                        }
                    }

                    if (uiState.audioSource == ReelAudioSource.MIXED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.label_audio_ducking),
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                modifier = Modifier.weight(1f),
                            )
                            androidx.compose.material3.Switch(
                                checked = uiState.enableDucking,
                                onCheckedChange = viewModel::setDuckingEnabled,
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianCanvas,
                                    checkedTrackColor = ChampagneGold,
                                ),
                            )
                        }
                    }

                    // Premium Multilingual Native Voice Studio (Persian / Arabic / English)
                    VoiceStudioCard(
                        scriptText = uiState.voiceScriptDraft.ifBlank { uiState.aiVoiceoverScript },
                        selectedPreset = uiState.voiceDialectPreset,
                        selectedPersona = uiState.voicePersona,
                        selectedTone = uiState.voiceToneStyle,
                        isSynthesizing = uiState.isSynthesizingVoice,
                        lastVoiceBadge = uiState.generatedVoiceBadge,
                        lastVoiceError = uiState.voiceErrorText,
                        onScriptChange = viewModel::updateVoiceScriptDraft,
                        onSelectPreset = viewModel::selectVoiceDialect,
                        onSelectPersona = viewModel::selectVoicePersona,
                        onSelectTone = viewModel::selectVoiceTone,
                        onGenerateOnline = viewModel::generateOnlineVoiceover,
                        onGenerateOffline = viewModel::generateOfflineVoiceover,
                        onAutoDetectDialect = viewModel::autoDetectVoiceDialect,
                    )
                }
            }

            // Promotional Caption & Animated Per-Slide Subtitle Inputs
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
                    Text(stringResource(R.string.label_reel_caption), style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    OutlinedTextField(
                        value = uiState.headline,
                        onValueChange = viewModel::updateHeadline,
                        placeholder = { Text(stringResource(R.string.hint_reel_headline), style = MaterialTheme.typography.bodySmall) },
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
                        value = uiState.ctaText,
                        onValueChange = viewModel::updateCtaText,
                        placeholder = { Text(stringResource(R.string.hint_reel_cta), style = MaterialTheme.typography.bodySmall) },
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
                        value = uiState.subtitleScript,
                        onValueChange = viewModel::updateSubtitleScript,
                        placeholder = { Text(stringResource(R.string.hint_reel_subtitles), style = MaterialTheme.typography.bodySmall) },
                        minLines = 2,
                        maxLines = 4,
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

            // Export Progress / Button
            if (uiState.isExporting) {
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
                            text = stringResource(R.string.msg_reel_exporting, uiState.exportProgressPercent),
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
                Button(
                    onClick = viewModel::exportReel,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianCanvas,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("export_reel_button"),
                ) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_export_reel), style = MaterialTheme.typography.titleSmall)
                }
            }

            val shareReelTitle = stringResource(R.string.action_share_reel)
            uiState.exportedVideoUri?.let { videoUri ->
                OutlinedButton(
                    onClick = {
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, videoUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, shareReelTitle),
                            )
                        } catch (_: Exception) {
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(shareReelTitle, color = ChampagneGold)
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

private fun formatSeconds(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
