package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.BridalDataProvider
import com.example.model.StorefrontProfile
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted

@Composable
fun BridalAtelierConsultationDialog(
    profile: StorefrontProfile,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedDress by remember { mutableStateOf(BridalDataProvider.dresses.first()) }
    var selectedPackage by remember { mutableStateOf(BridalDataProvider.packages.first()) }
    val successToast = stringResource(R.string.bridal_contract_copied)
    val shopName = profile.storeName.ifBlank { "مزون و سالن عروس رویال" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianCanvas,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, ChampagneGold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("bridal_atelier_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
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
                            color = ChampagneGold.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = ChampagneGoldBright,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.bridal_atelier_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = stringResource(R.string.bridal_atelier_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = StoneMuted)
                    }
                }

                // Section 1: Dress selection
                Text(
                    text = stringResource(R.string.bridal_tab_dresses),
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BridalDataProvider.dresses.forEach { dress ->
                        val selected = selectedDress.id == dress.id
                        Surface(
                            onClick = { selectedDress = dress },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ChampagneGold.copy(alpha = 0.18f) else GraphiteElevated,
                            border = BorderStroke(1.dp, if (selected) ChampagneGold else HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bridal_dress_${dress.id}"),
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
                                        text = dress.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ChampagneGoldBright else IvoryText,
                                    )
                                    Text(
                                        text = "${dress.description} • ${dress.priceEstimate}",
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

                // Section 2: Package (Makeup, Hairstyle, VIP) selection
                Text(
                    text = stringResource(R.string.bridal_tab_packages),
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BridalDataProvider.packages.forEach { pkg ->
                        val selected = selectedPackage.id == pkg.id
                        Surface(
                            onClick = { selectedPackage = pkg },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PrivacyMint.copy(alpha = 0.18f) else GraphiteElevated,
                            border = BorderStroke(1.dp, if (selected) PrivacyMint else HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bridal_package_${pkg.id}"),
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
                                        text = pkg.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) PrivacyMint else IvoryText,
                                    )
                                    Text(
                                        text = "${pkg.inclusions} • ${pkg.price}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoneMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = PrivacyMint, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                // Action button: Digital Contract & Booking
                Button(
                    onClick = {
                        val contractText = buildString {
                            appendLine("📜 [پیش‌نویس هماهنگی و انتخاب پکیج عروس - $shopName]")
                            appendLine("══════════════════════════")
                            appendLine("✨ لباس عروس انتخابی: ${selectedDress.title}")
                            appendLine("   - شرح: ${selectedDress.description}")
                            appendLine("   - قیمت تخمینی لباس: ${selectedDress.priceEstimate}")
                            appendLine("──────────────────────────")
                            appendLine("✨ پکیج خدمات میکاپ و شینیون: ${selectedPackage.title}")
                            appendLine("   - شامل: ${selectedPackage.inclusions}")
                            appendLine("   - مبلغ تخمینی پکیج: ${selectedPackage.price}")
                            appendLine("──────────────────────────")
                            appendLine("📍 آدرس مزون/سالن: ${profile.address.ifBlank { "تهران / هماهنگی قبلی" }}")
                            appendLine("📞 ساعات پذیرایی: ${profile.receptionHours.ifBlank { "۱۰ صبح الی ۲۰" }}")
                            appendLine("🔗 اینستاگرام: ${profile.instagramHandle.ifBlank { "@royal_bridal" }}")
                            appendLine("══════════════════════════")
                            appendLine("ℹ️ این متن یک پیش‌نویس هماهنگی است؛ ثبت نهایی رزرو و قرارداد رسمی پس از تأیید سالن انجام می‌شود.")
                        }.trim()

                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("BridalContract", contractText))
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
                        .testTag("generate_bridal_contract_btn"),
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.bridal_contract_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
