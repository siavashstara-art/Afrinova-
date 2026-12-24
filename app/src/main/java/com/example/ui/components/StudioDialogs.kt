package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExportFormat
import com.example.model.StudioSamplePhotos
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StudioCoral

@Composable
fun SamplesDialog(
    activeSampleId: String?,
    onSelectSample: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        title = {
            Text(
                text = stringResource(R.string.dialog_samples_title),
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_samples_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudioSamplePhotos.forEach { sample ->
                        val selected = sample.id == activeSampleId
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) ChampagneGold else HairlineBorder,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelectSample(sample.id) }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                painter = painterResource(sample.drawableRes),
                                contentDescription = stringResource(R.string.cd_sample_image),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.75f)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(sample.titleRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ChampagneGold else IvoryText,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = ChampagneGold)
            }
        },
    )
}

@Composable
fun ExportDialog(
    selectedFormat: ExportFormat,
    isExporting: Boolean,
    watermarkEnabled: Boolean,
    watermarkText: String,
    isExportingClip: Boolean,
    clipProgressPercent: Int,
    onSelectFormat: (ExportFormat) -> Unit,
    onWatermarkToggle: (Boolean) -> Unit,
    onWatermarkTextChange: (String) -> Unit,
    onSaveGallery: () -> Unit,
    onShare: () -> Unit,
    onExportBeforeAfterClip: () -> Unit,
    onDismiss: () -> Unit,
) {
    val busy = isExporting || isExportingClip
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = GraphiteElevated,
        title = {
            Text(
                text = stringResource(R.string.dialog_export_title),
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = PrivacyMint.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = PrivacyMint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.dialog_export_privacy),
                            style = MaterialTheme.typography.bodySmall,
                            color = PrivacyMint,
                        )
                    }
                }

                // Shop Signature / Watermark section (persisted across all studios)
                Text(
                    text = stringResource(R.string.label_watermark_section),
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_watermark_toggle),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText,
                    )
                    androidx.compose.material3.Switch(
                        checked = watermarkEnabled,
                        onCheckedChange = onWatermarkToggle,
                        colors = androidx.compose.material3.SwitchDefaults.colors(
                            checkedThumbColor = ObsidianCanvas,
                            checkedTrackColor = ChampagneGold,
                        ),
                    )
                }
                if (watermarkEnabled) {
                    androidx.compose.material3.OutlinedTextField(
                        value = watermarkText,
                        onValueChange = onWatermarkTextChange,
                        placeholder = {
                            Text(stringResource(R.string.hint_watermark_text), style = MaterialTheme.typography.bodySmall)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text(
                    text = stringResource(R.string.label_export_format),
                    style = MaterialTheme.typography.labelMedium,
                    color = StoneMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = selectedFormat == fmt,
                            onClick = { onSelectFormat(fmt) },
                            label = {
                                Text(stringResource(fmt.labelRes), style = MaterialTheme.typography.labelSmall)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGoldDim,
                                selectedLabelColor = ChampagneGold,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (isExportingClip) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.msg_clip_exporting, clipProgressPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { clipProgressPercent / 100f },
                            color = ChampagneGold,
                            trackColor = ObsidianCanvas,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else if (isExporting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = ChampagneGold,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.msg_processing),
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                        )
                    }
                } else {
                    Button(
                        onClick = onSaveGallery,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianCanvas,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_save_gallery))
                    }
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_share_photo), color = ChampagneGold)
                    }
                    OutlinedButton(
                        onClick = onExportBeforeAfterClip,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(stringResource(R.string.action_export_before_after), color = IvoryText, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            if (!busy) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close), color = StoneMuted)
                }
            }
        },
    )
}

@Composable
fun ResetConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        title = {
            Text(
                text = stringResource(R.string.dialog_reset_title),
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.dialog_reset_body),
                style = MaterialTheme.typography.bodyMedium,
                color = StoneMuted,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioCoral,
                    contentColor = ObsidianCanvas,
                ),
            ) {
                Text(stringResource(R.string.action_reset))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = IvoryText)
            }
        },
    )
}
