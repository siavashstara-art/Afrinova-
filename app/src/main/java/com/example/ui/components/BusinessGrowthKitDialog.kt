package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalActivity
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.BrandPrefs
import com.example.model.BusinessGrowthDataProvider
import com.example.model.StorefrontProfile
import com.example.offline.qr.QrCodeGenerator
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted

@Composable
fun BusinessGrowthKitDialog(
    profile: StorefrontProfile,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val shopName = profile.storeName.ifBlank { "سالن / مزون رویال" }
    val cardToast = stringResource(R.string.growth_card_copied)
    val qrPayload = remember(profile) { QrCodeGenerator.buildStorefrontQrPayload(profile) }
    val qrBitmap = remember(qrPayload) { QrCodeGenerator.generateQrBitmap(qrPayload, 256) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianCanvas,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5f.dp, Brush.linearGradient(listOf(ChampagneGold, PrivacyMint))),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("business_growth_kit_dialog"),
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
                            color = PrivacyMint.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = PrivacyMint,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.growth_kit_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = stringResource(R.string.growth_kit_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = StoneMuted)
                    }
                }

                // 1. Honest Subscription / Trial Status Card
                val isProActive = remember { BrandPrefs.isProActive(context) }
                Surface(
                    color = GraphiteElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (isProActive) PrivacyMint else ChampagneGold, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (isProActive) {
                                    "اشتراک پرو فعال است"
                                } else {
                                    "سهمیه آزمایشی محلی (درگاه پرداخت آنلاین متصل نیست)"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                            )
                        }
                        Text(
                            text = if (isProActive) {
                                "دسترسی کامل به تمامی ابزارهای حرفه‌ای برای حساب تأییدشده فعال است."
                            } else {
                                "ابزارهای آفلاین با سهمیه آزمایشی محلی در دسترس هستند. فعال‌سازی اشتراک ۷ روزه یا دائم نیازمند تأیید سرور و اتصال درگاه پرداخت است."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }

                // 2. Digital Business Card with real scannable QR code
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (qrBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "کد QR کارت معرفی $shopName",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("growth_kit_qr_image"),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "کارت معرفی دیجیتال $shopName",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGoldBright,
                                )
                                Text(
                                    text = "آدرس: ${profile.address.ifBlank { "تهران / آتلیه مرکزی" }}\nاینستاگرام: ${profile.instagramHandle.ifBlank { "@salon" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryText,
                                )
                                Text(
                                    text = "QR قابل اسکن آفلاین",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrivacyMint,
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val cardText = buildString {
                                    appendLine("📇 [کارت معرفی $shopName]")
                                    appendLine("📍 آدرس: ${profile.address.ifBlank { "تهران" }}")
                                    appendLine("📞 ساعات کاری: ${profile.receptionHours.ifBlank { "۱۰ تا ۲۰" }}")
                                    appendLine("🔗 لینک / اینستاگرام: $qrPayload")
                                    appendLine("✨ طراحی با استودیوی آفرینُوا")
                                }.trim()
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("DigitalCard", cardText))
                                Toast.makeText(context, cardToast, Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold.copy(alpha = 0.2f),
                                contentColor = ChampagneGoldBright,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("copy_digital_card_btn"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.growth_copy_card_btn), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // 3. Interactive Seasonal Festival Banners (tap to copy promo caption)
                Text(
                    text = "قالب‌های جشنواره (برای کپی متن تبلیغاتی بزنید)",
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BusinessGrowthDataProvider.festivalTemplates.forEach { fest ->
                        Surface(
                            onClick = {
                                val promoText = buildString {
                                    appendLine("🎉 ${fest.title} — ${fest.discountBadge}")
                                    appendLine(fest.subtitle)
                                    appendLine("📍 $shopName | ${profile.address.ifBlank { "هماهنگی قبلی" }}")
                                    appendLine("🔗 $qrPayload")
                                }.trim()
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("FestivalPromo", promoText))
                                Toast.makeText(context, "متن جشنواره «${fest.title}» کپی شد", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = GraphiteElevated,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("festival_template_${fest.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.LocalActivity, contentDescription = null, tint = PrivacyMint, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text(
                                            text = fest.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryText,
                                        )
                                        Text(
                                            text = "${fest.subtitle} • ${fest.discountBadge}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StoneMuted,
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "کپی متن جشنواره",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Close Button
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianCanvas,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("growth_kit_close_btn"),
                ) {
                    Text(
                        text = "بستن کیت رشد و بازگشت به استودیو",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
