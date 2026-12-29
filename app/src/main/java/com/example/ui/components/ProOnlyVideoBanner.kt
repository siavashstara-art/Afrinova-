package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.QuotaFeature
import com.example.engine.UsageQuotaManager
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.IvoryText

/**
 * Transparent upfront notice displayed in video studios on Free tier so users know
 * MP4 Video & Reel exports require Pro (watermark-free) before investing editing time.
 */
@Composable
fun ProOnlyVideoBanner(
    feature: QuotaFeature,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val remaining = UsageQuotaManager.getRemaining(context, feature)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ChampagneGoldDim.copy(alpha = 0.45f),
        border = BorderStroke(0.9.dp, ChampagneGold.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_only_video_banner"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = ChampagneGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (feature.isProOnly) {
                            stringResource(R.string.pro_only_video_badge)
                        } else {
                            stringResource(R.string.quota_remaining_fmt, remaining, feature.maxFreeUses)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(
                    onClick = { UsageQuotaManager.openPaywallForFeature(feature) },
                    modifier = Modifier.testTag("pro_only_view_plans_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.pro_only_view_plans),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = if (feature.isProOnly) {
                    stringResource(R.string.pro_only_video_banner_desc)
                } else {
                    "استفاده آفلاین در نسخه رایگان فعال است؛ برای سهمیه بیشتر پلن‌های پلاس و پرو را ببینید."
                },
                style = MaterialTheme.typography.bodySmall,
                color = IvoryText.copy(alpha = 0.9f),
            )
            Spacer(modifier = Modifier.width(1.dp))
        }
    }
}
