package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.CappedSubscriptionPlans
import com.example.engine.PlusSubscriptionPlans
import com.example.engine.QuotaFeature
import com.example.engine.StarterCreditPacks
import com.example.engine.SubscriptionTier
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted

@Composable
fun QuotaPaywallDialog(
    blockedFeature: QuotaFeature?,
    usedCounts: Map<QuotaFeature, Int>,
    onDismiss: () -> Unit,
) {
    var selectedTier by remember { mutableStateOf(SubscriptionTier.PRO) }
    val activePlans = if (selectedTier == SubscriptionTier.PLUS) PlusSubscriptionPlans else CappedSubscriptionPlans
    var selectedPlanIdx by remember(selectedTier) { mutableIntStateOf(activePlans.lastIndex) }
    val selectedPlan = activePlans[selectedPlanIdx.coerceIn(0, activePlans.lastIndex)]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CharcoalSurface,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.verticalGradient(listOf(ChampagneGoldBright, Color(0xFF4A3B27))),
            ),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("quota_paywall_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(ChampagneGoldBright, ChampagneGold))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (blockedFeature != null) Icons.Rounded.Lock else Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFF0A0A0D),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                when {
                                    blockedFeature?.isProOnly == true -> R.string.pro_only_paywall_title
                                    blockedFeature != null -> R.string.quota_paywall_title
                                    else -> R.string.quota_overview_title
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (blockedFeature != null) {
                                stringResource(
                                    R.string.quota_paywall_subtitle,
                                    stringResource(blockedFeature.titleRes),
                                    blockedFeature.maxFreeUses,
                                )
                            } else {
                                stringResource(R.string.quota_overview_subtitle)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }

                // Live Per-Feature Free Quota Table
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF131317),
                    border = BorderStroke(0.8.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuotaFeature.entries.forEachIndexed { idx, feature ->
                            val used = (usedCounts[feature] ?: 0).coerceAtLeast(0)
                            val remaining = (feature.maxFreeUses - used).coerceAtLeast(0)
                            val isBlocked = blockedFeature == feature
                            val statusColor = if (remaining > 0) PrivacyMint else Color(0xFFE07A5F)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(feature.titleRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isBlocked) ChampagneGoldBright else IvoryText,
                                    fontWeight = if (isBlocked) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = statusColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.6.dp, statusColor.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        text = if (remaining > 0) {
                                            stringResource(R.string.quota_remaining_fmt, remaining, feature.maxFreeUses)
                                        } else {
                                            stringResource(R.string.quota_exhausted_short)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (idx < QuotaFeature.entries.lastIndex) {
                                HorizontalDivider(color = HairlineBorder.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                // 5 Capped Subscription Tiers Selector (1, 3, 6, 9, 12 Months — NO Unlimited!)
                Text(
                    text = stringResource(R.string.quota_plan_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.Bold,
                )

                // Tier selector: Plus vs Pro
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        SubscriptionTier.PLUS to "پلاس (اقتصادی)",
                        SubscriptionTier.PRO to "پرو (حرفه‌ای و جامع)",
                    ).forEach { (tier, label) ->
                        val isSelected = selectedTier == tier
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedTier = tier },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (tier == SubscriptionTier.PRO) ChampagneGoldDim else PrivacyMint.copy(alpha = 0.22f),
                                selectedLabelColor = if (tier == SubscriptionTier.PRO) ChampagneGoldBright else PrivacyMint,
                                containerColor = Color(0xFF151519),
                                labelColor = StoneMuted,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = HairlineBorder,
                                selectedBorderColor = if (tier == SubscriptionTier.PRO) ChampagneGold else PrivacyMint,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tier_chip_${tier.name.lowercase()}"),
                        )
                    }
                }

                // Primary 3-column spotlight: 1 Month | 6 Months | 1 Year
                val primaryIndices = if (selectedTier == SubscriptionTier.PLUS) listOf(0, 1, 2) else listOf(0, 2, 4)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    primaryIndices.forEach { idx ->
                        val plan = activePlans[idx]
                        val isSelected = idx == selectedPlanIdx
                        val isGold = plan.isBestValue
                        Surface(
                            onClick = { selectedPlanIdx = idx },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isGold && isSelected -> ChampagneGoldDim
                                isSelected -> Color(0xFF232229)
                                isGold -> Color(0xFF1F1910)
                                else -> Color(0xFF141418)
                            },
                            border = BorderStroke(
                                width = if (isSelected || isGold) 1.3.dp else 0.8.dp,
                                color = when {
                                    isGold -> ChampagneGoldBright
                                    isSelected -> ChampagneGold
                                    else -> HairlineBorder
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isGold) 82.dp else 76.dp)
                                .testTag("plan_chip_${plan.id}"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(plan.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isGold) ChampagneGoldBright else IvoryText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = plan.monthlyIranToman.replace(" تومان", ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isGold) PrivacyMint else StoneMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (plan.discountPct > 0) PrivacyMint.copy(alpha = 0.16f) else Color(0xFF222228),
                                ) {
                                    Text(
                                        text = when {
                                            plan.bonusDays > 0 && plan.discountPct > 0 -> "-${plan.discountPct}% • +${plan.bonusDays}ر"
                                            plan.discountPct > 0 -> stringResource(R.string.plan_discount_badge, plan.discountPct)
                                            else -> plan.monthlyUsd
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (plan.discountPct > 0) PrivacyMint else StoneMuted,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Secondary durations (3m & 9m) shown only for Pro tier
                if (selectedTier == SubscriptionTier.PRO) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.plan_other_durations_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted,
                        )
                        listOf(1, 3).forEach { idx ->
                            val plan = activePlans[idx]
                            val isSelected = idx == selectedPlanIdx
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedPlanIdx = idx },
                                label = {
                                    Text(
                                        text = "${stringResource(plan.labelRes)} (-${plan.discountPct}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGoldDim,
                                    selectedLabelColor = ChampagneGoldBright,
                                    containerColor = Color(0xFF151519),
                                    labelColor = StoneMuted,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = HairlineBorder,
                                    selectedBorderColor = ChampagneGold,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("plan_chip_${plan.id}"),
                            )
                        }
                    }
                }

                // Selected Plan Strict Caps & Calculated Prices
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ChampagneGoldDim.copy(alpha = 0.42f),
                    border = BorderStroke(0.9.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(selectedPlan.labelRes),
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                            if (selectedPlan.isBestValue) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = PrivacyMint.copy(alpha = 0.16f),
                                    border = BorderStroke(0.7.dp, PrivacyMint.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = stringResource(R.string.plan_best_value_tag),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrivacyMint,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = "آفلاین: عکس ${selectedPlan.photoLimit} | استوری ${selectedPlan.storyLimit} | ویدئو ${selectedPlan.videoLimit} | ریلز ${selectedPlan.reelLimit}\n" +
                                "هوش مصنوعی: پس‌زمینه ${selectedPlan.aiBackgroundLimit} | آواتار ${selectedPlan.avatarLimit} | عروس ${selectedPlan.weddingLimit} | کارگردان ${selectedPlan.directorLimit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = if (selectedPlan.hasComprehensiveAssistant) {
                                "دستیار هوش مصنوعی: نسخه جامع و حرفه‌ای (تقویم کمپین، چندزبانه و مشاوره فروش)"
                            } else {
                                "دستیار هوش مصنوعی: نسخه استاندارد (کپشن، هشتگ و معرفی محصول)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedPlan.hasComprehensiveAssistant) ChampagneGoldBright else PrivacyMint,
                            fontWeight = FontWeight.SemiBold,
                        )
                        HorizontalDivider(color = ChampagneGold.copy(alpha = 0.25f))
                        Text(
                            text = stringResource(R.string.quota_plan_pricing_iran, selectedPlan.priceIranToman),
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.plan_monthly_equivalent_iran, selectedPlan.monthlyIranToman),
                            style = MaterialTheme.typography.labelSmall,
                            color = PrivacyMint,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.quota_plan_pricing_global, selectedPlan.priceUsd) +
                                " • " + stringResource(R.string.plan_monthly_equivalent_global, selectedPlan.monthlyUsd),
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (selectedPlan.discountPct > 0) {
                            Text(
                                text = stringResource(R.string.plan_discount_badge, selectedPlan.discountPct),
                                style = MaterialTheme.typography.labelSmall,
                                color = PrivacyMint,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (selectedPlan.bonusDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ChampagneGoldDim.copy(alpha = 0.65f),
                                border = BorderStroke(0.7.dp, ChampagneGoldBright.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("plan_bonus_days_badge"),
                            ) {
                                Text(
                                    text = "هدیه زمانی: +${selectedPlan.bonusDays} روز اشانتیون دسترسی آفلاین (بدون افزایش سقف مصرف هوش مصنوعی)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldBright,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        if (selectedPlan.months == 12) {
                            val savingsToman = if (selectedPlan.tier == SubscriptionTier.PLUS) "۲,۲۹۰,۰۰۰" else "۵,۳۹۰,۰۰۰"
                            val savingsUsd = if (selectedPlan.tier == SubscriptionTier.PLUS) "$34.89" else "$69.89"
                            Text(
                                text = stringResource(R.string.plan_annual_savings_line, savingsToman, savingsUsd),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                        } else if (selectedPlan.months == 6) {
                            val savingsToman = if (selectedPlan.tier == SubscriptionTier.PLUS) "۶۵۰,۰۰۰" else "۱,۷۵۰,۰۰۰"
                            val savingsUsd = if (selectedPlan.tier == SubscriptionTier.PLUS) "$9.95" else "$19.95"
                            Text(
                                text = stringResource(R.string.plan_six_month_savings_line, savingsToman, savingsUsd),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (selectedPlan.hasAnnualBonus) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PrivacyMint.copy(alpha = 0.12f),
                                border = BorderStroke(0.7.dp, PrivacyMint.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(R.string.plan_annual_bonus_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrivacyMint,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.plan_topup_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText.copy(alpha = 0.85f),
                        )
                        Text(
                            text = stringResource(R.string.plan_offline_only_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText.copy(alpha = 0.85f),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.quota_billing_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted,
                            textAlign = TextAlign.Start,
                        )
                    }
                }

                // Low-friction credit pack alternatives (pre-launch estimate)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF131217),
                    border = BorderStroke(0.8.dp, PrivacyMint.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("credit_packs_preview_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.credit_packs_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = PrivacyMint,
                            fontWeight = FontWeight.Bold,
                        )
                        StarterCreditPacks.forEach { pack ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(pack.labelRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryText,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stringResource(
                                        R.string.credit_pack_item_label,
                                        pack.aiCredits,
                                        pack.priceIranToman,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldBright,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.credit_packs_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted,
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = Color(0xFF0A0A0D),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quota_paywall_close_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
