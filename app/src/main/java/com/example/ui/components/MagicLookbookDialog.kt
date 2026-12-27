package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.StorefrontProfile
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
    val shopName = profile.storeName.ifBlank { "مزون / سالن زیبایی آفرینوا" }
    val viralToast = "کیت وایرال و لینک اختصاصی $shopName برای ارسال در واتساپ کپی شد!"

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
                                text = "✨ آینه جادویی و کیت وایرال بازار (Magic Lookbook)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = "ابزار انفجاری جذب مشتری • انحصار بازار برای $shopName",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = StoneMuted)
                    }
                }

                // QR Code Mockup Banner for Salon / Boutique
                Surface(
                    color = GraphiteElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = ObsidianCanvas,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PrivacyMint),
                            modifier = Modifier.size(90.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = PrivacyMint,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                        Text(
                            text = "نمونه نمایشی کارت QR باشگاه مشتریان $shopName",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText,
                        )
                        Text(
                            text = "این بخش پیش‌نمایش بصری کارت معرفی است؛ ساخت کد QR واقعی قابل اسکن و باشگاه مشتریان متصل به سرور در نسخه نهایی فعال می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }

                // Viral Marketing Strategy Box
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
                            text = "🚀 چرا این قابلیت بازار را منفجر می‌کند؟",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGoldBright,
                        )
                        Text(
                            text = "1. رفع ۱۰۰٪ بی‌تصمیمی عروس‌ها قبل از شروع کار با پرو مجازی تاج، لباس و میکاپ.\n2. انتشار پست‌های قبل و بعد با واترمارک ضدکپی و حفظ کامل حریم خصوصی مشتری.\n3. اشتراک‌گذاری کیت وایرال و کاتالوگ در گروه‌های واتساپ و تلگرام با یک کلیک.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText.copy(alpha = 0.9f),
                        )
                    }
                }

                // Copy Viral Kit Button
                Button(
                    onClick = {
                        val viralKit = buildString {
                            appendLine("✨ [کیت وایرال و کاتالوگ اختصاصی $shopName]")
                            appendLine("عروس‌ها و مشکل‌پسندان عزیز؛ دیگر نگران انتخاب مدل مو و میکاپ نباشید!")
                            appendLine("با آینه جادویی و پرو مجازی ما در $shopName، بهترین استایل را انتخاب کنید.")
                            appendLine("📍 آدرس: ${profile.address.ifBlank { "تهران / حضور در سالن" }}")
                            appendLine("📞 ساعات پذیرایی: ${profile.receptionHours.ifBlank { "با تعیین وقت قبلی" }}")
                            appendLine("🔗 اینستاگرام: ${profile.instagramHandle.ifBlank { "@salon" }} | تلگرام: ${profile.telegramChannel.ifBlank { "@channel" }}")
                            appendLine("📥 دانلود اپلیکیشن اختصاصی آفرینوا و مشاهده کاتالوگ زنده.")
                        }.trim()

                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("AfrinovaViralKit", viralKit))
                        Toast.makeText(context, viralToast, Toast.LENGTH_LONG).show()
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
                        .testTag("copy_viral_kit_btn"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "کپی کیت وایرال و متن تبلیغاتی واتساپ و اینستاگرام",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
