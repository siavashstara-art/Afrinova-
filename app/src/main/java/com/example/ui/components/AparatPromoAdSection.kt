package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInFull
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.AparatPromoExporter
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * In-app showcase card displaying the dark 16:9 Aparat-standard promotional ad
 * with one-tap Fullscreen preview, 1920x1080 PNG Gallery export, and cross-platform Share.
 */
@Composable
fun AparatPromoBannerCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showFullscreen by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("aparat_promo_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.aparat_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.aparat_card_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneMuted,
                    )
                }
                IconButton(
                    onClick = { showFullscreen = true },
                    modifier = Modifier.testTag("aparat_promo_fullscreen_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(R.string.aparat_ad_preview_cd),
                        tint = ChampagneGoldBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Live 16:9 Aparat Dark Ad Preview (tap to open fullscreen)
            AparatPromoBannerVisual(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showFullscreen = true }
                    .testTag("aparat_promo_preview_box"),
            )

            // Export & Share actions (min 48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        if (!isSaving) {
                            isSaving = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    AparatPromoExporter.saveBannerToGallery(context)
                                }
                                isSaving = false
                                Toast.makeText(
                                    context,
                                    context.getString(
                                        if (ok) R.string.aparat_ad_saved_ok else R.string.aparat_ad_saved_fail,
                                    ),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = Color(0xFF0A0A0D),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("aparat_promo_save_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.aparat_ad_save_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                AparatPromoExporter.shareBanner(context)
                            }
                            if (!ok) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.aparat_ad_saved_fail),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("aparat_promo_share_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = ChampagneGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.aparat_ad_share_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                color = Color(0xFF0A0A0D),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ChampagneGoldBright.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .testTag("aparat_promo_fullscreen_dialog"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.aparat_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = { showFullscreen = false },
                            modifier = Modifier.testTag("aparat_promo_close_fullscreen_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = IvoryText,
                            )
                        }
                    }

                    AparatPromoBannerVisual(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp)),
                    )

                    Text(
                        text = stringResource(R.string.aparat_ad_share_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun AparatPromoBannerVisual(
    modifier: Modifier = Modifier,
) {
    val bgPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_aparat_ad_bg)
    } else {
        null
    }
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_afrinova_logo)
    } else {
        null
    }

    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .background(Color(0xFF0A0A0D)),
    ) {
        AsyncImage(
            model = R.drawable.img_aparat_ad_bg,
            contentDescription = stringResource(R.string.aparat_ad_bg_cd),
            placeholder = bgPreview,
            error = bgPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.15f to Color(0x220A0A0D),
                        0.5f to Color(0xBB0A0A0D),
                        1f to Color(0xEB0A0A0D),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .align(Alignment.CenterEnd),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ChampagneGoldDim.copy(alpha = 0.72f),
                        border = BorderStroke(0.6.dp, ChampagneGold),
                    ) {
                        Text(
                            text = stringResource(R.string.aparat_ad_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    AsyncImage(
                        model = R.drawable.img_afrinova_logo,
                        contentDescription = stringResource(R.string.cd_app_logo),
                        placeholder = logoPreview,
                        error = logoPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
                Text(
                    text = stringResource(R.string.aparat_ad_headline),
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                )
                Text(
                    text = stringResource(R.string.aparat_ad_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryText.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.aparat_ad_footer_spec),
                        style = MaterialTheme.typography.labelSmall,
                        color = PrivacyMint,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ChampagneGold,
                        border = BorderStroke(0.5.dp, HairlineBorder),
                    ) {
                        Text(
                            text = stringResource(R.string.aparat_ad_cta),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0A0A0D),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
