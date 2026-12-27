package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.HairstylePreset
import com.example.model.MakeupPreset
import com.example.model.SalonPresetDataProvider
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.StoneMuted

@Composable
fun SalonVirtualConsultationDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedHair by remember { mutableStateOf(SalonPresetDataProvider.hairstyles.first()) }
    var selectedMakeup by remember { mutableStateOf(SalonPresetDataProvider.makeups.first()) }
    val successToast = stringResource(R.string.salon_order_copied)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianCanvas,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("salon_consultation_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            color = ChampagneGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FaceRetouchingNatural,
                                contentDescription = null,
                                tint = ChampagneGoldBright,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.salon_consultation_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = stringResource(R.string.salon_consultation_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = StoneMuted)
                    }
                }

                // Hairstyles section
                Text(
                    text = stringResource(R.string.salon_tab_hair),
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SalonPresetDataProvider.hairstyles.forEach { hair ->
                        val selected = selectedHair.id == hair.id
                        Surface(
                            onClick = { selectedHair = hair },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ChampagneGold.copy(alpha = 0.18f) else GraphiteElevated,
                            border = BorderStroke(1.dp, if (selected) ChampagneGold else HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hair_preset_${hair.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hair.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ChampagneGoldBright else IvoryText,
                                    )
                                    Text(
                                        text = hair.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoneMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                // Makeups section
                Text(
                    text = stringResource(R.string.salon_tab_makeup),
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SalonPresetDataProvider.makeups.forEach { makeup ->
                        val selected = selectedMakeup.id == makeup.id
                        val colorParsed = try { Color(android.graphics.Color.parseColor(makeup.hexColor)) } catch (_: Exception) { ChampagneGold }
                        Surface(
                            onClick = { selectedMakeup = makeup },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ChampagneGold.copy(alpha = 0.18f) else GraphiteElevated,
                            border = BorderStroke(1.dp, if (selected) ChampagneGold else HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("makeup_preset_${makeup.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorParsed,
                                    modifier = Modifier.size(24.dp),
                                    border = BorderStroke(1.dp, IvoryText.copy(alpha = 0.3f)),
                                ) {}
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = makeup.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ChampagneGoldBright else IvoryText,
                                    )
                                    Text(
                                        text = makeup.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoneMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                // Action button: Copy formatted client order for WhatsApp / Hairstylist
                Button(
                    onClick = {
                        val orderText = buildString {
                            appendLine("✨ [دستور کار میکاپ و شینیون عروس / مشتری]")
                            appendLine("• مدل مو انتخاب‌شده: ${selectedHair.title} (${selectedHair.tag})")
                            appendLine("• جزئیات مو: ${selectedHair.description}")
                            appendLine("• سبک آرایش انتخاب‌شده: ${selectedMakeup.title}")
                            appendLine("• جزئیات میکاپ: ${selectedMakeup.description}")
                            appendLine("📌 این دستور کار توسط مشاوره پرو مجازی آفرینوا برای اجرا به آرایشگر ابلاغ شد.")
                        }.trim()

                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("SalonMakeupOrder", orderText))
                        Toast.makeText(context, successToast, Toast.LENGTH_LONG).show()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianCanvas,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("generate_salon_order_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.salon_order_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
