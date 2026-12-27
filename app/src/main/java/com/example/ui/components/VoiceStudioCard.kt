package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.VoiceDialectPreset
import com.example.engine.VoiceLanguage
import com.example.engine.VoicePersona
import com.example.engine.VoiceToneStyle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StudioCoral

/**
 * Interactive multilingual studio narrator panel embedded in ReelStudioScreen.
 * Supports authentic native Persian (fa-IR / fa-AF), Arabic (ar-XA / ar-EG / ar-SA),
 * and English (en-US / en-GB) via Gemini 3.8 TTS online or highest-quality installed
 * device voice offline.
 */
@Composable
fun VoiceStudioCard(
    scriptText: String,
    selectedPreset: VoiceDialectPreset,
    selectedPersona: VoicePersona,
    selectedTone: VoiceToneStyle,
    isSynthesizing: Boolean,
    lastVoiceBadge: String?,
    lastVoiceError: String?,
    onScriptChange: (String) -> Unit,
    onSelectPreset: (VoiceDialectPreset) -> Unit,
    onSelectPersona: (VoicePersona) -> Unit,
    onSelectTone: (VoiceToneStyle) -> Unit,
    onGenerateOnline: () -> Unit,
    onGenerateOffline: () -> Unit,
    onAutoDetectDialect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeLang = selectedPreset.language
    val dialectsForLanguage = VoiceDialectPreset.entries.filter { it.language == activeLang }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCanvas,
        border = BorderStroke(0.9.dp, ChampagneGold.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_studio_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = ChampagneGoldBright,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.voice_studio_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
                FilterChip(
                    selected = false,
                    enabled = !isSynthesizing && scriptText.isNotBlank(),
                    onClick = onAutoDetectDialect,
                    label = {
                        Text(
                            text = stringResource(R.string.voice_auto_detect),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                    },
                    modifier = Modifier.testTag("voice_auto_detect_btn"),
                )
            }

            Text(
                text = stringResource(R.string.voice_studio_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = StoneMuted,
            )

            // Step 1: Core Language selector (Persian / Arabic / English)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    val selected = activeLang == lang
                    FilterChip(
                        selected = selected,
                        enabled = !isSynthesizing,
                        onClick = {
                            val defaultPreset = VoiceDialectPreset.entries.first { it.language == lang }
                            onSelectPreset(defaultPreset)
                        },
                        label = {
                            Text(
                                text = stringResource(lang.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGoldDim,
                            selectedLabelColor = ChampagneGoldBright,
                        ),
                        modifier = Modifier.testTag("voice_lang_${lang.code}"),
                    )
                }
            }

            // Step 2: Authentic Regional Dialect & Accent selector
            Text(
                text = stringResource(R.string.voice_dialect_label),
                style = MaterialTheme.typography.labelSmall,
                color = StoneMuted,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                dialectsForLanguage.forEach { preset ->
                    val selected = selectedPreset == preset
                    FilterChip(
                        selected = selected,
                        enabled = !isSynthesizing,
                        onClick = { onSelectPreset(preset) },
                        label = {
                            Text(
                                text = stringResource(preset.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrivacyMint.copy(alpha = 0.22f),
                            selectedLabelColor = PrivacyMint,
                        ),
                        modifier = Modifier.testTag("voice_dialect_${preset.name.lowercase()}"),
                    )
                }
            }

            // Step 3: Voice Persona selector
            Text(
                text = stringResource(R.string.voice_persona_label),
                style = MaterialTheme.typography.labelSmall,
                color = StoneMuted,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VoicePersona.entries.forEach { persona ->
                    FilterChip(
                        selected = selectedPersona == persona,
                        enabled = !isSynthesizing,
                        onClick = { onSelectPersona(persona) },
                        label = {
                            Text(
                                text = stringResource(persona.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGoldDim,
                            selectedLabelColor = ChampagneGoldBright,
                        ),
                        modifier = Modifier.testTag("voice_persona_${persona.name.lowercase()}"),
                    )
                }
            }

            // Step 4: Delivery Tone selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VoiceToneStyle.entries.forEach { tone ->
                    FilterChip(
                        selected = selectedTone == tone,
                        enabled = !isSynthesizing,
                        onClick = { onSelectTone(tone) },
                        label = {
                            Text(
                                text = stringResource(tone.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SlateCard,
                            selectedLabelColor = IvoryText,
                        ),
                        modifier = Modifier.testTag("voice_tone_${tone.name.lowercase()}"),
                    )
                }
            }

            // Verbatim narration script input
            OutlinedTextField(
                value = scriptText,
                onValueChange = onScriptChange,
                enabled = !isSynthesizing,
                placeholder = {
                    Text(
                        text = stringResource(R.string.voice_script_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ChampagneGold,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    focusedContainerColor = SlateCard,
                    unfocusedContainerColor = SlateCard,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_script_input"),
            )

            // Primary Online Studio TTS Action (Gemini 3.8 TTS)
            Button(
                onClick = onGenerateOnline,
                enabled = !isSynthesizing && scriptText.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = Color(0xFF0A0A0D),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("voice_generate_online_btn"),
            ) {
                if (isSynthesizing) {
                    CircularProgressIndicator(
                        color = Color(0xFF0A0A0D),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.voice_generating), fontWeight = FontWeight.Bold, maxLines = 1)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.voice_generate_online_btn), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            // Secondary Offline Local Device TTS Action
            OutlinedButton(
                onClick = onGenerateOffline,
                enabled = !isSynthesizing && scriptText.isNotBlank(),
                border = BorderStroke(1.dp, PrivacyMint.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrivacyMint),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("voice_generate_offline_btn"),
            ) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.voice_generate_offline_btn), maxLines = 1)
            }

            // Honest engine source badge / error notice
            if (!lastVoiceBadge.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrivacyMint.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = PrivacyMint, modifier = Modifier.size(16.dp))
                    Text(
                        text = lastVoiceBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = PrivacyMint,
                    )
                }
            }

            if (!lastVoiceError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioCoral.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, StudioCoral.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_error_banner"),
                ) {
                    Text(
                        text = lastVoiceError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioCoral,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}
