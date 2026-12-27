package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.StorefrontBrandCardFormatter
import com.example.model.StorefrontCategory
import com.example.model.StorefrontProfile
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted

private fun StorefrontCategory.icon(): ImageVector = when (this) {
    StorefrontCategory.MAISON -> Icons.Rounded.Favorite
    StorefrontCategory.BOUTIQUE -> Icons.Rounded.Storefront
    StorefrontCategory.BEAUTY_SALON -> Icons.Rounded.FaceRetouchingNatural
    StorefrontCategory.CLOTHING_STORE -> Icons.Rounded.Checkroom
    StorefrontCategory.INTIMATE_AL_YASIN -> Icons.Rounded.Inventory2
}

/**
 * Top-of-Home storefront showcase card designed for field sales reps (ویزیتورها)
 * to personalize Afrinova on the spot inside any maison, boutique, salon, clothing shop,
 * or Al-Yasin underwear store.
 */
@Composable
fun VisitorStorefrontShowcaseCard(
    profile: StorefrontProfile,
    onQuickSelectTemplate: (StorefrontCategory) -> Unit,
    onOpenPersonalizer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accent = profile.category.accentColor

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CharcoalSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(accent.copy(alpha = 0.72f), HairlineBorder),
            ),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("visitor_storefront_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.14f),
                            CharcoalSurface,
                        ),
                    ),
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top bar: label + Edit & Copy buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = profile.category.icon(),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.padding(7.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (profile.storeName.isNotBlank()) {
                                profile.storeName
                            } else {
                                stringResource(R.string.storefront_card_default_title)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(profile.category.labelRes) + " • " + stringResource(R.string.storefront_visitor_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (profile.hasCustomInfo) {
                    val copiedMsg = stringResource(R.string.storefront_card_copied)
                    IconButton(
                        onClick = {
                            val cardText = StorefrontBrandCardFormatter.buildContactCard(profile)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("AfrinovaStoreCard", cardText))
                            Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("storefront_copy_card_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.storefront_copy_card_cd),
                            tint = ChampagneGold,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // One-tap ready-made templates row (5 business types)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StorefrontCategory.entries.forEach { cat ->
                    val selected = profile.category == cat
                    FilterChip(
                        selected = selected,
                        onClick = { onQuickSelectTemplate(cat) },
                        label = {
                            Text(
                                text = stringResource(cat.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cat.accentColor,
                            selectedLabelColor = ObsidianCanvas,
                            selectedLeadingIconColor = ObsidianCanvas,
                        ),
                        modifier = Modifier.testTag("storefront_tpl_${cat.name.lowercase()}"),
                    )
                }
            }

            // Personalized live shop details preview
            if (profile.hasCustomInfo) {
                Surface(
                    color = GraphiteElevated.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.7.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (profile.address.isNotBlank()) {
                            StorefrontInfoRow(Icons.Rounded.LocationOn, profile.address, accent)
                        }
                        if (profile.receptionHours.isNotBlank()) {
                            StorefrontInfoRow(Icons.Rounded.Schedule, profile.receptionHours, accent)
                        }
                        if (profile.emailOrTeam.isNotBlank()) {
                            StorefrontInfoRow(Icons.Rounded.Email, profile.emailOrTeam, accent)
                        }
                        val socials = buildList {
                            profile.instagramHandle.takeIf { it.isNotBlank() }?.let { add("IG: $it") }
                            profile.telegramChannel.takeIf { it.isNotBlank() }?.let { add("TG: $it") }
                        }.joinToString("  •  ")
                        if (socials.isNotBlank()) {
                            StorefrontInfoRow(Icons.AutoMirrored.Rounded.Send, socials, PrivacyMint)
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.storefront_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                )
            }

            Button(
                onClick = onOpenPersonalizer,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGoldDim,
                    contentColor = ChampagneGoldBright,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("storefront_personalize_now_button"),
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.storefront_personalize_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun StorefrontInfoRow(
    icon: ImageVector,
    text: String,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = IvoryText.copy(alpha = 0.92f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Full on-the-spot personalization dialog for visitors (ویزیتورها) to configure
 * business type, name, address, reception hours, email/team, Instagram, and Telegram
 * right in front of the store owner.
 */
@Composable
fun VisitorQuickPersonalizeDialog(
    initialProfile: StorefrontProfile,
    onApplyHomeOnly: (StorefrontProfile) -> Unit,
    onApplyAndOpenStudio: (StorefrontProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    var category by remember { mutableStateOf(initialProfile.category) }
    var storeName by remember { mutableStateOf(initialProfile.storeName) }
    var address by remember { mutableStateOf(initialProfile.address) }
    var receptionHours by remember { mutableStateOf(initialProfile.receptionHours) }
    var emailOrTeam by remember { mutableStateOf(initialProfile.emailOrTeam) }
    var instagramHandle by remember { mutableStateOf(initialProfile.instagramHandle) }
    var telegramChannel by remember { mutableStateOf(initialProfile.telegramChannel) }
    var applyWatermark by remember { mutableStateOf(initialProfile.applyWatermark) }

    fun currentProfile() = StorefrontProfile(
        category = category,
        storeName = storeName,
        address = address,
        receptionHours = receptionHours,
        emailOrTeam = emailOrTeam,
        instagramHandle = instagramHandle,
        telegramChannel = telegramChannel,
        applyWatermark = applyWatermark,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianCanvas,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.storefront_dialog_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGoldBright,
                        )
                        Text(
                            text = stringResource(R.string.storefront_dialog_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = StoneMuted,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.storefront_select_template_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StorefrontCategory.entries.forEach { cat ->
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = { Text(stringResource(cat.labelRes), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cat.accentColor,
                                selectedLabelColor = ObsidianCanvas,
                            ),
                        )
                    }
                }

                // One-tap demo filler & reset for moving between shops
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val sample = category.createSampleProfile()
                            storeName = sample.storeName
                            address = sample.address
                            receptionHours = sample.receptionHours
                            emailOrTeam = sample.emailOrTeam
                            instagramHandle = sample.instagramHandle
                            telegramChannel = sample.telegramChannel
                            applyWatermark = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("storefront_fill_sample_button"),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.storefront_fill_sample_btn),
                            color = ChampagneGold,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            storeName = ""
                            address = ""
                            receptionHours = ""
                            emailOrTeam = ""
                            instagramHandle = ""
                            telegramChannel = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("storefront_clear_form_button"),
                    ) {
                        Icon(Icons.Rounded.ClearAll, contentDescription = null, tint = StoneMuted, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.storefront_clear_btn),
                            color = StoneMuted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }

                StorefrontField(
                    value = storeName,
                    onValueChange = { storeName = it.take(80) },
                    label = stringResource(R.string.storefront_field_name),
                    hint = stringResource(R.string.storefront_hint_name),
                    modifier = Modifier.testTag("storefront_name_input"),
                )
                StorefrontField(
                    value = address,
                    onValueChange = { address = it.take(140) },
                    label = stringResource(R.string.storefront_field_address),
                    hint = stringResource(R.string.storefront_hint_address),
                    modifier = Modifier.testTag("storefront_address_input"),
                )
                StorefrontField(
                    value = receptionHours,
                    onValueChange = { receptionHours = it.take(100) },
                    label = stringResource(R.string.storefront_field_hours),
                    hint = stringResource(R.string.storefront_hint_hours),
                    modifier = Modifier.testTag("storefront_hours_input"),
                )
                StorefrontField(
                    value = emailOrTeam,
                    onValueChange = { emailOrTeam = it.take(120) },
                    label = stringResource(R.string.storefront_field_email_team),
                    hint = stringResource(R.string.storefront_hint_email_team),
                    modifier = Modifier.testTag("storefront_email_team_input"),
                )
                StorefrontField(
                    value = instagramHandle,
                    onValueChange = { instagramHandle = it.take(60) },
                    label = stringResource(R.string.storefront_field_instagram),
                    hint = stringResource(R.string.storefront_hint_instagram),
                    modifier = Modifier.testTag("storefront_instagram_input"),
                )
                StorefrontField(
                    value = telegramChannel,
                    onValueChange = { telegramChannel = it.take(60) },
                    label = stringResource(R.string.storefront_field_telegram),
                    hint = stringResource(R.string.storefront_hint_telegram),
                    modifier = Modifier.testTag("storefront_telegram_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.storefront_watermark_toggle),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = applyWatermark,
                        onCheckedChange = { applyWatermark = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianCanvas,
                            checkedTrackColor = ChampagneGold,
                        ),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onApplyHomeOnly(currentProfile()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianCanvas,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("storefront_apply_home_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.storefront_apply_home_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = { onApplyAndOpenStudio(currentProfile()) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ChampagneGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("storefront_apply_open_studio_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.storefront_apply_open_btn),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGoldBright,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StorefrontField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        placeholder = { Text(hint, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ChampagneGold,
            unfocusedBorderColor = HairlineBorder,
            focusedTextColor = IvoryText,
            unfocusedTextColor = IvoryText,
            focusedLabelColor = ChampagneGold,
            unfocusedLabelColor = StoneMuted,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
