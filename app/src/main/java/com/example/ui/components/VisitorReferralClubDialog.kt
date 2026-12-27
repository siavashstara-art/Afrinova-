package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.model.VisitorReferralState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted
import java.util.Locale

/**
 * Visitor & Sales Rep Commission Club Dialog (باشگاه مشتریان ویزیتورها).
 * Displays illustrative preview figures until a live referral backend is connected,
 * and allows copying or sharing the referral link via Android's native share sheet.
 */
@Composable
fun VisitorReferralClubDialog(
    referral: VisitorReferralState,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val copiedMsg = stringResource(R.string.referral_copied_toast)
    val formattedCommission = remember(referral.monthlyCommissionToman) {
        String.format(Locale.US, "%,d", referral.monthlyCommissionToman)
    }
    val formattedPending = remember(referral.pendingPayoutToman) {
        String.format(Locale.US, "%,d", referral.pendingPayoutToman)
    }
    val shareMessage = remember(referral.visitorCode, referral.referralLink) {
        "دعوت به استفاده از آفرینُوا (کد معرف: ${referral.visitorCode})\n${referral.referralLink}"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianCanvas,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("visitor_referral_club_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.referral_dialog_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = "${referral.visitorName} • کد: ${referral.visitorCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StoneMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = StoneMuted,
                        )
                    }
                }

                Surface(
                    color = ChampagneGold.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "آمار زیر صرفاً نمونه نمایشی است؛ ثبت واقعی معرفی و تسویه کمیسیون نیازمند اتصال سرور است.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }

                // Stats Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, HairlineBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Text(stringResource(R.string.referral_active_shops), style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                            }
                            Text(
                                text = "${referral.activeShopsCount} مغازه",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                            )
                        }
                    }

                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, HairlineBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, tint = PrivacyMint, modifier = Modifier.size(16.dp))
                                Text(stringResource(R.string.referral_commission_earned), style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                            }
                            Text(
                                text = "$formattedCommission ت",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PrivacyMint,
                            )
                            Text(
                                text = "در انتظار نمونه: $formattedPending ت",
                                style = MaterialTheme.typography.labelSmall,
                                color = StoneMuted,
                            )
                        }
                    }
                }

                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.referral_link_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold,
                        )
                        Text(
                            text = referral.referralLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("AfrinovaReferral", referral.referralLink))
                            Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGoldDim,
                            contentColor = ChampagneGoldBright,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_referral_link_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.referral_copy_link_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareMessage)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            }.onFailure {
                                Toast.makeText(context, "برنامه‌ای برای اشتراک‌گذاری یافت نشد", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGoldBright),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("share_referral_link_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share_photo), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
