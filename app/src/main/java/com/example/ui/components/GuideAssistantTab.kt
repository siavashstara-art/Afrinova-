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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.StudioTab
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
import com.example.viewmodel.AssistantBlockReason
import com.example.viewmodel.GuideAssistantViewModel

@Composable
fun GuideAssistantTab(
    onSwitchToOfflineGuide: () -> Unit,
    onLaunchStudio: ((StudioTab) -> Unit)?,
    viewModel: GuideAssistantViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshAvailability()
    }

    val quickPrompts = listOf(
        stringResource(R.string.assistant_prompt_privacy_post),
        stringResource(R.string.assistant_prompt_sales_reel),
        stringResource(R.string.assistant_prompt_wedding_offline),
        stringResource(R.string.assistant_prompt_boutique_poster),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Honest Online/Privacy Gate Notice
        if (uiState.blockReason != AssistantBlockReason.NONE) {
            val blockMsgRes = when (uiState.blockReason) {
                AssistantBlockReason.PRIVACY_FULL_OFFLINE -> R.string.assistant_blocked_full_offline
                AssistantBlockReason.MISSING_CONSENT -> R.string.assistant_blocked_no_consent
                AssistantBlockReason.NO_NETWORK -> R.string.assistant_blocked_no_network
                AssistantBlockReason.NONE -> R.string.assistant_intro_note
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1A1714),
                border = BorderStroke(0.9.dp, ChampagneGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assistant_offline_notice"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.assistant_blocked_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = stringResource(blockMsgRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText.copy(alpha = 0.9f),
                    )
                    OutlinedButton(
                        onClick = onSwitchToOfflineGuide,
                        border = BorderStroke(1.dp, PrivacyMint.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrivacyMint),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("assistant_switch_offline_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.assistant_go_offline_guide))
                    }
                }
            }
        } else {
            Text(
                text = stringResource(R.string.assistant_intro_note),
                style = MaterialTheme.typography.bodySmall,
                color = StoneMuted,
            )

            // Quick starter prompt chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quickPrompts.forEachIndexed { idx, promptText ->
                    FilterChip(
                        selected = false,
                        enabled = !uiState.isLoading,
                        onClick = { viewModel.askAssistant(promptText) },
                        label = {
                            Text(
                                text = promptText,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianCanvas,
                            labelColor = IvoryText,
                        ),
                        modifier = Modifier.testTag("assistant_quick_prompt_$idx"),
                    )
                }
            }

            // Input & Ask Button
            OutlinedTextField(
                value = uiState.queryInput,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text(stringResource(R.string.assistant_input_hint), style = MaterialTheme.typography.bodySmall) },
                maxLines = 3,
                enabled = !uiState.isLoading,
                shape = RoundedCornerShape(14.dp),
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
                    .testTag("assistant_query_input"),
            )

            Button(
                onClick = { viewModel.askAssistant() },
                enabled = !uiState.isLoading && uiState.queryInput.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = Color(0xFF0A0A0D),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("assistant_ask_button"),
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        color = Color(0xFF0A0A0D),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.assistant_loading), fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.assistant_send_btn), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Transparent Error Banner
        val errText = uiState.errorDynamic ?: uiState.errorRes?.let { stringResource(it) }
        if (errText != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioCoral.copy(alpha = 0.14f),
                border = BorderStroke(0.8.dp, StudioCoral.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = errText,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioCoral,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        // Real AI Responses with One-Tap Workflow Launch
        uiState.entries.forEach { entry ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCanvas,
                border = BorderStroke(0.9.dp, ChampagneGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assistant_answer_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.question,
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneMuted,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = entry.advice.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                        )
                    }
                    if (entry.advice.steps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            entry.advice.steps.forEachIndexed { idx, stepText ->
                                Text(
                                    text = "${idx + 1}. $stepText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryText.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                    if (entry.advice.privacyTip.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF121B17),
                            border = BorderStroke(0.6.dp, PrivacyMint.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = PrivacyMint,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = entry.advice.privacyTip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrivacyMint,
                                )
                            }
                        }
                    }
                    val targetTab = entry.advice.recommendedTab
                    if (targetTab != null && onLaunchStudio != null) {
                        val actionLabel = entry.advice.quickActionLabel.ifBlank {
                            stringResource(
                                R.string.visual_guide_launch_studio_btn,
                                stringResource(targetTab.labelRes),
                            )
                        }
                        Button(
                            onClick = { onLaunchStudio(targetTab) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrivacyMint,
                                contentColor = Color(0xFF0A0A0D),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("assistant_launch_studio_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = actionLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
