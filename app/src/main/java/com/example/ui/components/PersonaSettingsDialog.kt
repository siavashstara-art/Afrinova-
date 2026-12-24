package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

@Composable
fun PersonaSettingsDialog(
    initialPersona: BusinessPersona,
    initialBrandName: String,
    initialWatermarkEnabled: Boolean,
    context: android.content.Context,
    onSave: (persona: BusinessPersona, brandName: String, watermarkEnabled: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPersona by remember { mutableStateOf(initialPersona) }
    var brandName by remember { mutableStateOf(initialBrandName) }
    var watermarkEnabled by remember { mutableStateOf(initialWatermarkEnabled) }
    var agentCodeInput by remember { mutableStateOf(BrandPrefs.getAgentCodeUsed(context)) }
    var isAgentActive by remember { mutableStateOf(BrandPrefs.isAgentActivated(context)) }
    var agentMessage by remember { mutableStateOf<String?>(null) }
    var agentSuccess by remember { mutableStateOf(isAgentActive) }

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
                                            context.getString(R.string.agent_msg_invalid)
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
                        BrandPrefs.setBusinessDetails(context, businessAddress, businessHours, businessSocial)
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
                    Text(
                        text = stringResource(R.string.persona_save_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
