package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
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
fun MagicLookbookDialog(
    profile: StorefrontProfile,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val shopName = profile.storeName.ifBlank { "مزون / سالن زیبایی آفرینُوا" }
    val qrPayload = remember(profile) { QrCodeGenerator.buildStorefrontQrPayload(profile) }
    val qrBitmap = remember(qrPayload) { QrCodeGenerator.generateQrBitmap(qrPayload, 512) }
    val viralKitText = remember(profile, shopName, qrPayload) {
        buildString {
            appendLine("✨ [کیت معرفی و کاتالوگ اختصاصی $shopName]")
            appendLine("قبل از انتخاب مدل مو، میکاپ یا لباس، با آینه جادویی و پرو مجازی بهترین استایل را ببینید.")
            appendLine("📍 آدرس: ${profile.address.ifBlank { "تهران / حضور در سالن" }}")
            appendLine("📞 ساعات پذیرایی: ${profile.receptionHours.ifBlank { "با تعیین وقت قبلی" }}")
            if (profile.instagramHandle.isNotBlank()) appendLine("📷 اینستاگرام: ${profile.instagramHandle}")
            if (profile.telegramChannel.isNotBlank()) appendLine("✈️ تلگرام: ${profile.telegramChannel}")
            appendLine("🔗 لینک سریع: $qrPayload")
        }.trim()
    }
    val viralToast = "کیت معرفی و لینک اختصاصی $shopName کپی شد!"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianCanvas,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(ChampagneGold, PrivacyMint))),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("magic_lookbook_dialog"),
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
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ChampagneGoldBright,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "آینه جادویی و کیت معرفی سالن",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = "کد QR واقعی قابل اسکن و متن معرفی $shopName",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = StoneMuted)
                    }
                }

                // Real Scannable QR Code Card
                Surface(
                    color = GraphiteElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PrivacyMint.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(176.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "کد QR قابل اسکن برای $shopName",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("magic_lookbook_qr_image"),
                                )
                            } else {
                                Text(
                                    text = "خطا در تولید کد QR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        Text(
                            text = "کد QR واقعی و قابل اسکن — $shopName",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrivacyMint,
                        )
                        Text(
                            text = qrPayload,
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "مشتری با دوربین گوشی خود می‌تواند همین الان اسکن کند. برای تغییر لینک، نام اینستاگرام یا تلگرام فروشگاه را در تنظیمات برند ویرایش کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                            textAlign = TextAlign.Center,
                        )
                        if (qrBitmap != null) {
                            OutlinedButton(
                                onClick = {
                                    val saved = QrCodeGenerator.saveQrPngToGallery(context, qrBitmap, "afrinova_lookbook_qr")
                                    Toast.makeText(
                                        context,
                                        if (saved) "تصویر کد QR در گالری (Pictures/Afrinova) ذخیره شد" else "ذخیره تصویر ناموفق بود",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PrivacyMint.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrivacyMint),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_qr_to_gallery_btn"),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ذخیره تصویر QR در گالری", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Tips Box
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "کاربرد سریع برای سالن‌ها و بوتیک‌ها",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGoldBright,
                        )
                        Text(
                            text = "۱. چاپ کد QR روی میز پذیرش یا آینه سالن برای هدایت سریع مشتری به پیج شما.\n۲. انتشار تصاویر قبل و بعد با واترمارک اختصاصی و حفظ حریم خصوصی مشتری.\n۳. ارسال یک‌کلیک متن معرفی و لینک در واتساپ و تلگرام.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText.copy(alpha = 0.9f),
                        )
                    }
                }

                // Copy & Share buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("AfrinovaViralKit", viralKitText))
                            Toast.makeText(context, viralToast, Toast.LENGTH_LONG).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianCanvas,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_viral_kit_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "کپی کیت معرفی",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, viralKitText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, null))
                            }.onFailure {
                                Toast.makeText(context, "برنامه‌ای برای اشتراک‌گذاری یافت نشد", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGoldBright),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("share_viral_kit_btn"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share_photo), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
