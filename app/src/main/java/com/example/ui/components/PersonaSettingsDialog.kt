package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.BrandPrefs
import com.example.model.BusinessPersona
import com.example.model.StudioTab
import com.example.offline.models.PrivacyMode
import com.example.offline.privacy.PrivacyModeStore
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted

private fun BusinessPersona.icon(): ImageVector = when (this) {
    BusinessPersona.GENERAL -> Icons.Rounded.Storefront
    BusinessPersona.BOUTIQUE -> Icons.Rounded.Storefront
    BusinessPersona.BEAUTY_SALON -> Icons.Rounded.FaceRetouchingNatural
    BusinessPersona.WEDDING_ATELIER -> Icons.Rounded.Favorite
    BusinessPersona.SELF_MODELING -> Icons.Rounded.Checkroom
}

private fun StudioTab.icon(): ImageVector = when (this) {
    StudioTab.HOME -> Icons.Rounded.Storefront
    StudioTab.PHOTO -> Icons.Rounded.CameraAlt
    StudioTab.WEDDING -> Icons.Rounded.Favorite
    StudioTab.AVATAR -> Icons.Rounded.Checkroom
    StudioTab.VIDEO -> Icons.Rounded.Videocam
    StudioTab.REEL -> Icons.Rounded.MovieFilter
    StudioTab.STORY -> Icons.Rounded.AutoStories
    StudioTab.DIRECTOR -> Icons.Rounded.AutoAwesome
}

private data class PersonaPreviewData(
    val primaryTab: StudioTab,
    @StringRes val nextActionRes: Int,
    val realToolsRes: List<Int>,
    val dedicatedTemplatesRes: List<Int>?,
)

private fun getPersonaPreviewData(persona: BusinessPersona): PersonaPreviewData = when (persona) {
    BusinessPersona.BOUTIQUE -> PersonaPreviewData(
        primaryTab = StudioTab.STORY,
        nextActionRes = R.string.persona_action_boutique,
        realToolsRes = listOf(
            R.string.persona_tool_boutique_1,
            R.string.persona_tool_boutique_2,
            R.string.persona_tool_boutique_3,
            R.string.persona_tool_boutique_4,
        ),
        dedicatedTemplatesRes = listOf(
            R.string.story_tpl_maison,
            R.string.story_tpl_sale,
            R.string.story_tpl_luxury,
            R.string.story_tpl_app_promo,
        ),
    )
    BusinessPersona.BEAUTY_SALON -> PersonaPreviewData(
        primaryTab = StudioTab.PHOTO,
        nextActionRes = R.string.persona_action_salon,
        realToolsRes = listOf(
            R.string.persona_tool_salon_1,
            R.string.persona_tool_salon_2,
            R.string.persona_tool_salon_3,
            R.string.persona_tool_salon_4,
        ),
        dedicatedTemplatesRes = listOf(
            R.string.story_tpl_salon,
        ),
    )
    BusinessPersona.WEDDING_ATELIER -> PersonaPreviewData(
        primaryTab = StudioTab.WEDDING,
        nextActionRes = R.string.persona_action_atelier,
        realToolsRes = listOf(
            R.string.persona_tool_atelier_1,
            R.string.persona_tool_atelier_2,
            R.string.persona_tool_atelier_3,
            R.string.persona_tool_atelier_4,
        ),
        dedicatedTemplatesRes = listOf(
            R.string.scene_entrance_title,
            R.string.scene_car_title,
            R.string.scene_dance_title,
        ),
    )
    BusinessPersona.SELF_MODELING -> PersonaPreviewData(
        primaryTab = StudioTab.AVATAR,
        nextActionRes = R.string.persona_action_model,
        realToolsRes = listOf(
            R.string.persona_tool_model_1,
            R.string.persona_tool_model_2,
            R.string.persona_tool_model_3,
            R.string.persona_tool_model_4,
        ),
        dedicatedTemplatesRes = listOf(
            R.string.poster_tpl_royal_gold,
            R.string.poster_tpl_minimal_cream,
            R.string.poster_tpl_boutique_noir,
        ),
    )
    BusinessPersona.GENERAL -> PersonaPreviewData(
        primaryTab = StudioTab.STORY,
        nextActionRes = R.string.persona_action_general,
        realToolsRes = listOf(
            R.string.persona_tool_general_1,
            R.string.persona_tool_general_2,
        ),
        dedicatedTemplatesRes = null,
    )
}

@Composable
private fun PersonaLivePreviewCard(
    persona: BusinessPersona,
    modifier: Modifier = Modifier,
) {
    val previewData = remember(persona) { getPersonaPreviewData(persona) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF16151B),
        border = BorderStroke(1.dp, ChampagneGoldBright.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("persona_live_preview_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header with title and Primary Studio Tab Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ChampagneGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.persona_preview_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ChampagneGoldDim.copy(alpha = 0.85f),
                    border = BorderStroke(0.8.dp, ChampagneGold),
                    modifier = Modifier.testTag("persona_preview_primary_studio_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = previewData.primaryTab.icon(),
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.persona_preview_primary_studio,
                                stringResource(previewData.primaryTab.labelRes),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Purpose & Focus
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.persona_preview_purpose_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = StoneMuted,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(persona.heroTitleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("persona_preview_purpose_title"),
                )
                Text(
                    text = stringResource(persona.heroSubtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                    modifier = Modifier.testTag("persona_preview_purpose_subtitle"),
                )
            }

            // Active Real Tools & Capabilities
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.persona_preview_tools_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("persona_preview_tools_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    previewData.realToolsRes.forEach { toolRes ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF222028),
                            border = BorderStroke(0.6.dp, HairlineBorder),
                        ) {
                            Text(
                                text = stringResource(toolRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Dedicated Templates vs Fast Tools
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.persona_preview_templates_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!previewData.dedicatedTemplatesRes.isNullOrEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("persona_preview_templates_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        previewData.dedicatedTemplatesRes.forEach { tplRes ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF2C2417),
                                border = BorderStroke(0.6.dp, ChampagneGold.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = stringResource(tplRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.persona_preview_no_dedicated_templates),
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted,
                        modifier = Modifier.testTag("persona_preview_no_templates_text"),
                    )
                }
            }

            // Recommended Next Action for Demonstrator / Shop Owner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0F1A15),
                border = BorderStroke(0.8.dp, PrivacyMint.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("persona_preview_next_action"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = PrivacyMint,
                        modifier = Modifier.size(16.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.persona_preview_next_action_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = PrivacyMint,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(previewData.nextActionRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersonaSettingsDialog(
    initialPersona: BusinessPersona,
    initialBrandName: String,
    initialWatermarkEnabled: Boolean,
    context: android.content.Context,
    onSave: (persona: BusinessPersona, brandName: String, watermarkEnabled: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPersona by remember(initialPersona) { mutableStateOf(initialPersona) }
    var brandName by remember(initialBrandName) { mutableStateOf(initialBrandName) }
    var watermarkEnabled by remember(initialWatermarkEnabled) { mutableStateOf(initialWatermarkEnabled) }
    var agentCodeInput by remember { mutableStateOf(BrandPrefs.getAgentCodeUsed(context)) }
    var isAgentActive by remember { mutableStateOf(BrandPrefs.isAgentActivated(context)) }
    var agentMessage by remember { mutableStateOf<String?>(null) }
    var agentSuccess by remember { mutableStateOf(isAgentActive) }
    var selectedPrivacyMode by remember { mutableStateOf(PrivacyModeStore.getMode(context)) }
    var cloudUploadConsent by remember { mutableStateOf(PrivacyModeStore.getConsent(context).allowCloudImageUpload) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CharcoalSurface,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.verticalGradient(listOf(ChampagneGoldBright, Color(0xFF4A3B27))),
            ),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("persona_settings_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(ChampagneGoldBright, ChampagneGold))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = Color(0xFF0A0A0D),
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.persona_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.persona_dialog_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }

                // 4 Professional Business Persona Choices (excluding generic)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        BusinessPersona.BOUTIQUE,
                        BusinessPersona.BEAUTY_SALON,
                        BusinessPersona.WEDDING_ATELIER,
                        BusinessPersona.SELF_MODELING,
                    ).forEach { persona ->
                        val isSelected = persona == selectedPersona
                        Surface(
                            onClick = { selectedPersona = persona },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) ChampagneGoldDim.copy(alpha = 0.7f) else Color(0xFF141418),
                            border = BorderStroke(
                                width = if (isSelected) 1.2.dp else 0.8.dp,
                                color = if (isSelected) ChampagneGoldBright else HairlineBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("persona_option_${persona.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ChampagneGold else Color(0xFF232229)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = persona.icon(),
                                        contentDescription = null,
                                        tint = if (isSelected) Color(0xFF0A0A0D) else ChampagneGoldBright,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(persona.labelRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSelected) ChampagneGoldBright else IvoryText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(persona.descRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StoneMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = PrivacyMint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Persona Studio Preview (Updates immediately on selection change)
                PersonaLivePreviewCard(persona = selectedPersona)

                // Shop / Salon / Atelier Brand Name synced directly to BrandPrefs watermark
                OutlinedTextField(
                    value = brandName,
                    onValueChange = { brandName = it.take(40) },
                    label = { Text(stringResource(R.string.persona_brand_name_label)) },
                    placeholder = { Text(stringResource(R.string.persona_brand_name_hint)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = ChampagneGold)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedLabelColor = ChampagneGoldBright,
                        unfocusedLabelColor = StoneMuted,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("persona_brand_name_input"),
                )

                var businessAddress by remember { mutableStateOf(BrandPrefs.getBusinessAddress(context)) }
                var businessHours by remember { mutableStateOf(BrandPrefs.getBusinessHours(context)) }
                var businessSocial by remember { mutableStateOf(BrandPrefs.getBusinessSocial(context)) }

                OutlinedTextField(
                    value = businessAddress,
                    onValueChange = { businessAddress = it.take(120) },
                    label = { Text(stringResource(R.string.business_address_label)) },
                    placeholder = { Text(stringResource(R.string.business_address_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedLabelColor = ChampagneGoldBright,
                        unfocusedLabelColor = StoneMuted,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = businessHours,
                    onValueChange = { businessHours = it.take(80) },
                    label = { Text(stringResource(R.string.business_hours_label)) },
                    placeholder = { Text(stringResource(R.string.business_hours_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedLabelColor = ChampagneGoldBright,
                        unfocusedLabelColor = StoneMuted,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = businessSocial,
                    onValueChange = { businessSocial = it.take(60) },
                    label = { Text(stringResource(R.string.business_social_label)) },
                    placeholder = { Text(stringResource(R.string.business_social_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedLabelColor = ChampagneGoldBright,
                        unfocusedLabelColor = StoneMuted,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.persona_brand_watermark_toggle),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = watermarkEnabled,
                        onCheckedChange = { watermarkEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF0A0A0D),
                            checkedTrackColor = PrivacyMint,
                        ),
                        modifier = Modifier.testTag("persona_watermark_switch"),
                    )
                }

                // Dual Online/Offline Privacy Mode Selector
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF131217),
                    border = BorderStroke(0.9.dp, PrivacyMint.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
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
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = PrivacyMint,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.privacy_mode_section_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = PrivacyMint,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                Triple(PrivacyMode.FULL_OFFLINE, R.string.privacy_mode_full_offline, Icons.Rounded.CloudOff),
                                Triple(PrivacyMode.HYBRID, R.string.privacy_mode_hybrid, Icons.Rounded.Sync),
                                Triple(PrivacyMode.FULL_ONLINE, R.string.privacy_mode_full_online, Icons.Rounded.CloudDone),
                            ).forEach { (mode, labelRes, icon) ->
                                FilterChip(
                                    selected = selectedPrivacyMode == mode,
                                    onClick = { selectedPrivacyMode = mode },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrivacyMint.copy(alpha = 0.22f),
                                        selectedLabelColor = PrivacyMint,
                                        selectedLeadingIconColor = PrivacyMint,
                                    ),
                                    modifier = Modifier.testTag("privacy_mode_chip_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.privacy_cloud_consent_toggle),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedPrivacyMode == PrivacyMode.FULL_OFFLINE) StoneMuted else IvoryText,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = cloudUploadConsent && selectedPrivacyMode != PrivacyMode.FULL_OFFLINE,
                                enabled = selectedPrivacyMode != PrivacyMode.FULL_OFFLINE,
                                onCheckedChange = { cloudUploadConsent = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF0A0A0D),
                                    checkedTrackColor = PrivacyMint,
                                ),
                                modifier = Modifier.testTag("privacy_cloud_consent_switch"),
                            )
                        }

                        val noticeRes = when (selectedPrivacyMode) {
                            PrivacyMode.FULL_OFFLINE -> R.string.privacy_notice_full_offline
                            PrivacyMode.HYBRID -> R.string.privacy_notice_hybrid
                            PrivacyMode.FULL_ONLINE -> R.string.privacy_notice_full_online
                        }
                        Text(
                            text = stringResource(noticeRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted,
                        )
                    }
                }

                // Media Agent / Representative Activation Code Box (Exclusive lock for authorized installations)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF131217),
                    border = BorderStroke(0.9.dp, if (isAgentActive) PrivacyMint else ChampagneGold),
                    modifier = Modifier.fillMaxWidth(),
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
                                imageVector = if (isAgentActive) Icons.Rounded.Verified else Icons.Rounded.Key,
                                contentDescription = null,
                                tint = if (isAgentActive) PrivacyMint else ChampagneGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.agent_section_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isAgentActive) PrivacyMint else ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = agentCodeInput,
                                onValueChange = { agentCodeInput = it.take(30) },
                                placeholder = { Text(stringResource(R.string.agent_code_hint)) },
                                singleLine = true,
                                enabled = !isAgentActive,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChampagneGold,
                                    unfocusedBorderColor = HairlineBorder,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText,
                                    focusedContainerColor = SlateCard,
                                    unfocusedContainerColor = SlateCard,
                                    disabledTextColor = PrivacyMint,
                                    disabledContainerColor = Color(0xFF101B17),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("agent_code_input"),
                            )

                            if (!isAgentActive) {
                                Button(
                                    onClick = {
                                        val ok = BrandPrefs.validateAndActivateAgentCode(context, agentCodeInput)
                                        isAgentActive = ok
                                        agentSuccess = ok
                                        agentMessage = if (ok) {
                                            context.getString(R.string.agent_msg_success)
                                        } else {
                                            context.getString(R.string.agent_msg_server_required)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("agent_activate_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.agent_activate_action),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF0A0A0D),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        BrandPrefs.revokeAgentActivation(context)
                                        isAgentActive = false
                                        agentCodeInput = ""
                                        agentMessage = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE07A5F)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE07A5F)),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("agent_revoke_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.agent_deactivate),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        if (agentMessage != null) {
                            Text(
                                text = agentMessage!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (agentSuccess) PrivacyMint else Color(0xFFE07A5F),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = {
                        // 1. Persist the selected BusinessPersona
                        BrandPrefs.setBusinessPersona(context, selectedPersona)
                        // 2. Persist brand name and watermark settings
                        BrandPrefs.setWatermark(
                            context,
                            watermarkEnabled && brandName.isNotBlank(),
                            brandName.trim(),
                        )
                        // 3. Persist business address, working hours and social media information
                        BrandPrefs.setBusinessDetails(
                            context,
                            businessAddress,
                            businessHours,
                            businessSocial,
                        )
                        // 4. Persist dual Online/Offline engine privacy mode and cloud upload consent
                        PrivacyModeStore.setMode(context, selectedPrivacyMode)
                        PrivacyModeStore.setCloudConsent(
                            context,
                            cloudUploadConsent && selectedPrivacyMode != PrivacyMode.FULL_OFFLINE,
                        )
                        // 5. Update active persona in HomeScreen, apply experience mode rules and navigate
                        onSave(selectedPersona, brandName.trim(), watermarkEnabled && brandName.isNotBlank())
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = Color(0xFF0A0A0D),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("persona_save_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = selectedPersona.icon(),
                            contentDescription = null,
                            tint = Color(0xFF0A0A0D),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.persona_save_and_enter),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
