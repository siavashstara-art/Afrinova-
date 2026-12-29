package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.BrandPrefs
import com.example.engine.QuotaFeature
import com.example.engine.UsageQuotaManager
import com.example.model.AppExperienceMode
import com.example.model.BusinessPersona
import com.example.model.StorefrontProfile
import com.example.model.StudioTab
import com.example.model.VisitorReferralState
import com.example.ui.components.AccountAuthDialog
import com.example.ui.components.AparatPromoBannerCard
import com.example.ui.components.PersonaSettingsDialog
import com.example.ui.components.PracticalGuideDialog
import com.example.ui.components.VisitorQuickPersonalizeDialog
import com.example.ui.components.VisitorStorefrontShowcaseCard
import com.example.ui.components.SalonVirtualConsultationCard
import com.example.ui.components.SalonVirtualConsultationDialog
import com.example.ui.components.MagicLookbookDialog
import com.example.ui.components.BridalAtelierConsultationDialog
import com.example.ui.components.BusinessGrowthKitDialog
import com.example.ui.components.VisitorReferralClubDialog
import com.example.ui.components.VisualTrustShowcase
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private val DeepVelvetBlack = Color(0xFF070709)
private val RichGoldBorder = Color(0xFF6B5335)

@Composable
fun StudioHomeScreen(
    experienceMode: AppExperienceMode,
    onModeChange: (AppExperienceMode) -> Unit,
    onOpenTab: (StudioTab) -> Unit,
    onQuickBlurPhoto: () -> Unit,
    onQuickBlurVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showGuideDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showPersonaDialog by remember { mutableStateOf(false) }
    var showVisitorDialog by remember { mutableStateOf(false) }
    var showSalonConsultationDialog by remember { mutableStateOf(false) }
    var showMagicLookbookDialog by remember { mutableStateOf(false) }
    var showBridalAtelierDialog by remember { mutableStateOf(false) }
    var showBusinessGrowthDialog by remember { mutableStateOf(false) }
    var showReferralClubDialog by remember { mutableStateOf(false) }
    var storefrontProfile by remember { mutableStateOf(BrandPrefs.getStorefrontProfile(context)) }
    var activePersona by remember { mutableStateOf(BrandPrefs.getBusinessPersona(context)) }
    var brandName by remember { mutableStateOf(BrandPrefs.getWatermarkText(context)) }
    var watermarkEnabled by remember { mutableStateOf(BrandPrefs.isWatermarkEnabled(context)) }
    val quotaUsedCounts by UsageQuotaManager.usedCounts.collectAsStateWithLifecycle()
    var currentUser by remember {
        mutableStateOf(
            try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            },
        )
    }

    DisposableEffect(Unit) {
        val auth = try {
            Firebase.auth
        } catch (_: Exception) {
            null
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepVelvetBlack, ObsidianCanvas, Color(0xFF13110E)),
                ),
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ChampagneGold.copy(alpha = 0.16f),
                            ChampagneGold.copy(alpha = 0.04f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = size.width * 0.85f,
                    ),
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Afrina Ecosystem Top Header Banner
            Surface(
                color = ChampagneGoldDim.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 0.9.dp,
                    brush = Brush.horizontalGradient(
                        listOf(RichGoldBorder, ChampagneGoldBright.copy(alpha = 0.8f), RichGoldBorder),
                    ),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ecosystem_top_banner"),
            ) {
                Text(
                    text = stringResource(R.string.ecosystem_banner),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }

            // Luxury Brand Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A0B0F))
                            .border(
                                width = 1.4.dp,
                                brush = Brush.linearGradient(listOf(ChampagneGoldBright, RichGoldBorder, ChampagneGold)),
                                shape = RoundedCornerShape(16.dp),
                            ),
                    ) {
                        val logoPreview = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_afrinova_logo)
                        } else {
                            null
                        }
                        AsyncImage(
                            model = R.drawable.img_afrinova_logo,
                            contentDescription = stringResource(R.string.cd_app_logo),
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    IconButton(
                        onClick = { UsageQuotaManager.openPaywallOverview() },
                        modifier = Modifier.testTag("home_quota_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = stringResource(R.string.cd_quota_button),
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    IconButton(
                        onClick = { showGuideDialog = true },
                        modifier = Modifier.testTag("home_guide_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.cd_guide_button),
                            tint = ChampagneGold,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showAuthDialog = true },
                            modifier = Modifier.testTag("home_account_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = stringResource(R.string.cd_account_button),
                                tint = if (currentUser != null) PrivacyMint else ChampagneGoldBright,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        if (currentUser != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(PrivacyMint),
                            )
                        }
                    }
                }
            }

            // Simple vs Pro Mode Segmented Switcher
            ExperienceModeSwitcher(
                mode = experienceMode,
                onModeChange = onModeChange,
            )

            // Instant Visitor Storefront Template & On-The-Spot Personalization Card
            VisitorStorefrontShowcaseCard(
                profile = storefrontProfile,
                onQuickSelectTemplate = { cat ->
                    val updated = storefrontProfile.copy(category = cat)
                    BrandPrefs.saveStorefrontProfile(context, updated)
                    storefrontProfile = updated
                    activePersona = cat.mappedPersona
                    if (cat.mappedPersona in setOf(
                            BusinessPersona.WEDDING_ATELIER,
                            BusinessPersona.SELF_MODELING,
                            BusinessPersona.BOUTIQUE,
                        ) && experienceMode == AppExperienceMode.SIMPLE
                    ) {
                        onModeChange(AppExperienceMode.PRO)
                    }
                },
                onOpenPersonalizer = { showVisitorDialog = true },
            )

            if (storefrontProfile.category == com.example.model.StorefrontCategory.BEAUTY_SALON) {
                SalonVirtualConsultationCard(
                    onOpenConsultation = { showSalonConsultationDialog = true },
                )
            }

            // Magic Lookbook & Viral Kit Banner Button
            Surface(
                onClick = { showMagicLookbookDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, Brush.linearGradient(listOf(ChampagneGold, PrivacyMint))),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("magic_lookbook_banner_btn"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = PrivacyMint.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = PrivacyMint,
                            modifier = Modifier.padding(9.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "آینه جادویی و کیت معرفی سالن (Magic Lookbook)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGoldBright,
                        )
                        Text(
                            text = "ساخت کد QR واقعی قابل اسکن و کیت معرفی واتساپ",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }
            }

            // Bridal Atelier Consultation & Draft Button
            Surface(
                onClick = { showBridalAtelierDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, ChampagneGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bridal_atelier_banner_btn"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = ChampagneGold.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.padding(9.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مشاوره و انتخاب پکیج عروس (Bridal Atelier)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGoldBright,
                        )
                        Text(
                            text = "انتخاب لباس، میکاپ، شینیون و کپی پیش‌نویس هماهنگی",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }
            }

            // Business Growth Kit Banner Button
            Surface(
                onClick = { showBusinessGrowthDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.5f.dp, Brush.linearGradient(listOf(PrivacyMint, ChampagneGold))),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_growth_banner_btn"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = PrivacyMint.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = PrivacyMint,
                            modifier = Modifier.padding(9.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "کیت معرفی و رشد کسب‌وکار",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrivacyMint,
                        )
                        Text(
                            text = "وضعیت اشتراک، کارت QR واقعی و قالب‌های کپی‌شدنی جشنواره",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }
            }

            // Visitor Referral Club Banner Button (Preview Mode)
            Surface(
                onClick = { showReferralClubDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visitor_referral_banner_btn"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = ChampagneGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.padding(9.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "باشگاه ویزیتوران و لینک معرفی (پیش‌نمایش)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGoldBright,
                        )
                        Text(
                            text = "کپی و اشتراک‌گذاری لینک دعوت و مشاهده آمار نمونه",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    }
                }
            }

            // Active Business Persona Customization Bar
            Surface(
                onClick = { showPersonaDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF151412),
                border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("persona_customize_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.persona_chip_prefix,
                                stringResource(activePersona.labelRes),
                            ) + if (brandName.isNotBlank()) " • $brandName" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = stringResource(R.string.persona_customize_action),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Editorial Black & Gold Hero Showcase Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                ChampagneGoldBright.copy(alpha = 0.75f),
                                RichGoldBorder.copy(alpha = 0.35f),
                                ChampagneGold.copy(alpha = 0.65f),
                            ),
                        ),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .clickable {
                        val target = activePersona.primaryTab
                        if (experienceMode == AppExperienceMode.SIMPLE &&
                            target in setOf(StudioTab.WEDDING, StudioTab.AVATAR, StudioTab.DIRECTOR)
                        ) {
                            onModeChange(AppExperienceMode.PRO)
                        }
                        onOpenTab(target)
                    }
                    .testTag("home_hero_card"),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_sample_studio_1_1798062090117),
                    contentDescription = stringResource(activePersona.heroTitleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xF208080A),
                                    Color(0xCC0E0D0B),
                                    Color(0x3308080A),
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth(0.82f),
                    ) {
                        if (brandName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ChampagneGold.copy(alpha = 0.2f),
                                border = BorderStroke(0.7.dp, ChampagneGoldBright.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.persona_greeting_fmt, brandName),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldBright,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(activePersona.heroTitleRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                if (activePersona == BusinessPersona.GENERAL) {
                                    if (experienceMode == AppExperienceMode.SIMPLE) R.string.mode_simple_desc else R.string.mode_pro_desc
                                } else {
                                    activePersona.heroSubtitleRes
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = {
                            val target = activePersona.primaryTab
                            if (experienceMode == AppExperienceMode.SIMPLE &&
                                target in setOf(StudioTab.WEDDING, StudioTab.AVATAR, StudioTab.DIRECTOR)
                            ) {
                                onModeChange(AppExperienceMode.PRO)
                            }
                            onOpenTab(target)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = DeepVelvetBlack,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_start_button"),
                    ) {
                        Icon(
                            imageVector = if (activePersona.primaryTab == StudioTab.STORY) {
                                Icons.Rounded.AutoStories
                            } else {
                                Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (activePersona.primaryTab == StudioTab.STORY) {
                                    R.string.home_hero_simple_cta
                                } else {
                                    R.string.home_cta_start
                                },
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // One-Tap Quick Blur Row for Photo & Video (always handy!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onQuickBlurPhoto,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PrivacyMint.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF0E1714),
                        contentColor = PrivacyMint,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_blur_photo_btn"),
                ) {
                    Icon(Icons.Rounded.BlurOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_quick_blur_photo),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onQuickBlurVideo,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF18140F),
                        contentColor = ChampagneGoldBright,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_blur_video_btn"),
                ) {
                    Icon(Icons.Rounded.BlurOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_quick_blur_video),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Section Title — Everyday Offline Tools
            SectionHeader(
                title = stringResource(
                    if (experienceMode == AppExperienceMode.SIMPLE) {
                        R.string.home_section_simple
                    } else {
                        R.string.home_section_studios
                    },
                ),
            )

            // Core 2x2 Offline Grid — dynamically ordered for the user's chosen business persona!
            val orderedTabs = activePersona.quickCardOrder
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                orderedTabs.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { tab ->
                            when (tab) {
                                StudioTab.PHOTO -> LuxuryStudioCard(
                                    title = stringResource(R.string.home_card_photo_title),
                                    description = stringResource(R.string.home_card_photo_desc),
                                    icon = Icons.Rounded.AutoAwesome,
                                    badgeText = stringResource(R.string.badge_hybrid_ai),
                                    badgeIsOnline = false,
                                    quotaFeature = QuotaFeature.PHOTO,
                                    usedCount = quotaUsedCounts[QuotaFeature.PHOTO] ?: 0,
                                    onClick = { onOpenTab(StudioTab.PHOTO) },
                                    modifier = Modifier.weight(1f).testTag("home_card_photo"),
                                )
                                StudioTab.STORY -> LuxuryStudioCard(
                                    title = stringResource(R.string.home_card_story_title),
                                    description = stringResource(R.string.home_card_story_desc),
                                    icon = Icons.Rounded.AutoStories,
                                    badgeText = stringResource(R.string.badge_offline),
                                    badgeIsOnline = false,
                                    quotaFeature = QuotaFeature.STORY,
                                    usedCount = quotaUsedCounts[QuotaFeature.STORY] ?: 0,
                                    onClick = { onOpenTab(StudioTab.STORY) },
                                    modifier = Modifier.weight(1f).testTag("home_card_story"),
                                )
                                StudioTab.VIDEO -> LuxuryStudioCard(
                                    title = stringResource(R.string.home_card_video_title),
                                    description = stringResource(R.string.home_card_video_desc),
                                    icon = Icons.Rounded.Videocam,
                                    badgeText = stringResource(R.string.badge_offline),
                                    badgeIsOnline = false,
                                    quotaFeature = QuotaFeature.VIDEO,
                                    usedCount = quotaUsedCounts[QuotaFeature.VIDEO] ?: 0,
                                    onClick = { onOpenTab(StudioTab.VIDEO) },
                                    modifier = Modifier.weight(1f).testTag("home_card_video"),
                                )
                                else -> LuxuryStudioCard(
                                    title = stringResource(R.string.tab_reel),
                                    description = stringResource(R.string.home_card_reel_desc),
                                    icon = Icons.Rounded.Mic,
                                    badgeText = stringResource(R.string.badge_offline),
                                    badgeIsOnline = false,
                                    quotaFeature = QuotaFeature.REEL,
                                    usedCount = quotaUsedCounts[QuotaFeature.REEL] ?: 0,
                                    onClick = { onOpenTab(StudioTab.REEL) },
                                    modifier = Modifier.weight(1f).testTag("home_card_reel"),
                                )
                            }
                        }
                    }
                }
            }

            // Simple Mode Upgrade Teaser → Switch to Pro in 1 tap
            AnimatedVisibility(
                visible = experienceMode == AppExperienceMode.SIMPLE,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    onClick = { onModeChange(AppExperienceMode.PRO) },
                    shape = RoundedCornerShape(20.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(ChampagneGoldBright, RichGoldBorder, ChampagneGold)),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_pro_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF211A10), CharcoalSurface)),
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(ChampagneGoldBright, ChampagneGold))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = DeepVelvetBlack,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.mode_unlock_pro_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.mode_unlock_pro_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Pro Mode Advanced & AI Studios Section
            AnimatedVisibility(
                visible = experienceMode == AppExperienceMode.PRO,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = stringResource(R.string.home_section_pro_ai))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LuxuryStudioCard(
                            title = stringResource(R.string.home_card_wedding_title),
                            description = stringResource(R.string.home_card_wedding_desc),
                            icon = Icons.Rounded.Favorite,
                            badgeText = stringResource(R.string.badge_online_ai),
                            badgeIsOnline = true,
                            quotaFeature = QuotaFeature.WEDDING,
                            usedCount = quotaUsedCounts[QuotaFeature.WEDDING] ?: 0,
                            onClick = { onOpenTab(StudioTab.WEDDING) },
                            modifier = Modifier.weight(1f).testTag("home_card_wedding"),
                        )
                        LuxuryStudioCard(
                            title = stringResource(R.string.home_card_avatar_title),
                            description = stringResource(R.string.home_card_avatar_desc),
                            icon = Icons.Rounded.Checkroom,
                            badgeText = stringResource(R.string.badge_online_ai),
                            badgeIsOnline = true,
                            quotaFeature = QuotaFeature.AVATAR,
                            usedCount = quotaUsedCounts[QuotaFeature.AVATAR] ?: 0,
                            onClick = { onOpenTab(StudioTab.AVATAR) },
                            modifier = Modifier.weight(1f).testTag("home_card_avatar"),
                        )
                    }

                    // Featured Full-Width Card: AI Ad Director
                    Surface(
                        onClick = { onOpenTab(StudioTab.DIRECTOR) },
                        shape = RoundedCornerShape(20.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(listOf(PrivacyMint, ChampagneGoldBright, RichGoldBorder)),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_card_director"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF101B17), CharcoalSurface)),
                                )
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(PrivacyMint, ChampagneGoldBright))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MovieFilter,
                                    contentDescription = null,
                                    tint = DeepVelvetBlack,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_card_director_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ChampagneGoldBright,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.home_card_director_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoneMuted,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusBadgePill(
                                        text = stringResource(R.string.badge_online_ai),
                                        isOnline = true,
                                    )
                                    QuotaMiniBadge(
                                        feature = QuotaFeature.DIRECTOR,
                                        usedCount = quotaUsedCounts[QuotaFeature.DIRECTOR] ?: 0,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = PrivacyMint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Practical Visual Step-by-Step Guide Card (Accompanies user to results)
            Surface(
                onClick = { showGuideDialog = true },
                color = SlateCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ChampagneGoldDim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_visual_guide_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ChampagneGoldBright, ChampagneGold))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFF0A0A0D),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.home_visual_guide_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.home_visual_guide_card_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ChampagneGoldDim,
                        border = BorderStroke(0.8.dp, ChampagneGold),
                    ) {
                        Text(
                            text = stringResource(R.string.home_visual_guide_card_action),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Live Visual Trust Showcase (Before & After processed by real engines)
            VisualTrustShowcase(onOpenTab = onOpenTab)

            // Official Dark 16:9 Aparat-Standard Promo Ad (in-app preview + HD save + share)
            AparatPromoBannerCard()

            // Custom Private Editions Promise for Industries & Business Owners
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(ChampagneGoldBright.copy(alpha = 0.7f), ChampagneGoldDim),
                    ),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_custom_guild_promise_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ChampagneGoldDim),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = ChampagneGoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_custom_guild_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.home_custom_guild_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryText,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.home_custom_guild_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText.copy(alpha = 0.86f),
                    )
                }
            }

            // Quiet Offline Privacy Guarantee Footer
            Surface(
                color = Color(0xFF101814),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, PrivacyMint.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = PrivacyMint,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_footer_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText.copy(alpha = 0.85f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        if (showVisitorDialog) {
            VisitorQuickPersonalizeDialog(
                initialProfile = storefrontProfile,
                onApplyHomeOnly = { updated ->
                    BrandPrefs.saveStorefrontProfile(context, updated)
                    storefrontProfile = updated
                    activePersona = updated.category.mappedPersona
                    brandName = updated.storeName.trim()
                    watermarkEnabled = updated.applyWatermark && brandName.isNotBlank()
                    if (updated.category.mappedPersona in setOf(
                            BusinessPersona.WEDDING_ATELIER,
                            BusinessPersona.SELF_MODELING,
                            BusinessPersona.BOUTIQUE,
                        ) && experienceMode == AppExperienceMode.SIMPLE
                    ) {
                        onModeChange(AppExperienceMode.PRO)
                    }
                    showVisitorDialog = false
                },
                onApplyAndOpenStudio = { updated ->
                    BrandPrefs.saveStorefrontProfile(context, updated)
                    storefrontProfile = updated
                    activePersona = updated.category.mappedPersona
                    brandName = updated.storeName.trim()
                    watermarkEnabled = updated.applyWatermark && brandName.isNotBlank()
                    if (updated.category.primaryTab in setOf(
                            StudioTab.WEDDING,
                            StudioTab.AVATAR,
                            StudioTab.DIRECTOR,
                        ) && experienceMode == AppExperienceMode.SIMPLE
                    ) {
                        onModeChange(AppExperienceMode.PRO)
                    }
                    showVisitorDialog = false
                    onOpenTab(updated.category.primaryTab)
                },
                onDismiss = { showVisitorDialog = false },
            )
        }
        if (showSalonConsultationDialog) {
            SalonVirtualConsultationDialog(
                onDismiss = { showSalonConsultationDialog = false },
            )
        }
        if (showMagicLookbookDialog) {
            MagicLookbookDialog(
                profile = storefrontProfile,
                onDismiss = { showMagicLookbookDialog = false },
            )
        }
        if (showBridalAtelierDialog) {
            BridalAtelierConsultationDialog(
                profile = storefrontProfile,
                onDismiss = { showBridalAtelierDialog = false },
            )
        }
        if (showBusinessGrowthDialog) {
            BusinessGrowthKitDialog(
                profile = storefrontProfile,
                onDismiss = { showBusinessGrowthDialog = false },
            )
        }
        if (showReferralClubDialog) {
            VisitorReferralClubDialog(
                referral = remember { VisitorReferralState() },
                onDismiss = { showReferralClubDialog = false },
            )
        }
        if (showPersonaDialog) {
            PersonaSettingsDialog(
                initialPersona = activePersona,
                initialBrandName = brandName,
                initialWatermarkEnabled = watermarkEnabled,
                context = context,
                onSave = { persona, newBrand, wmOn ->
                    // 1 & 2. Persist selected BusinessPersona and watermark settings
                    BrandPrefs.setBusinessPersona(context, persona)
                    BrandPrefs.setWatermark(context, wmOn, newBrand)
                    // 4. Update the active persona in HomeScreen
                    activePersona = persona
                    brandName = newBrand
                    watermarkEnabled = wmOn
                    storefrontProfile = BrandPrefs.getStorefrontProfile(context)
                    // 5. Apply the existing experience-mode rules without breaking user settings
                    if (persona in setOf(
                            BusinessPersona.WEDDING_ATELIER,
                            BusinessPersona.SELF_MODELING,
                            BusinessPersona.BOUTIQUE,
                        ) && experienceMode == AppExperienceMode.SIMPLE
                    ) {
                        onModeChange(AppExperienceMode.PRO)
                    }
                    // 6. Close the dialog
                    showPersonaDialog = false
                    // 7. Navigate directly to the selected persona's primary StudioTab
                    onOpenTab(persona.primaryTab)
                },
                onDismiss = { showPersonaDialog = false },
            )
        }
        if (showGuideDialog) {
            PracticalGuideDialog(
                initialTab = activePersona.primaryTab,
                onNavigateToStudio = { tab ->
                    showGuideDialog = false
                    if (tab in setOf(StudioTab.WEDDING, StudioTab.AVATAR, StudioTab.DIRECTOR) && experienceMode == AppExperienceMode.SIMPLE) {
                        onModeChange(AppExperienceMode.PRO)
                    }
                    onOpenTab(tab)
                },
                onDismiss = { showGuideDialog = false },
            )
        }
        if (showAuthDialog) {
            AccountAuthDialog(
                currentUser = currentUser,
                onAuthChanged = {
                    currentUser = try {
                        Firebase.auth.currentUser
                    } catch (_: Exception) {
                        null
                    }
                },
                onDismiss = { showAuthDialog = false },
            )
        }
    }
}

@Composable
private fun ExperienceModeSwitcher(
    mode: AppExperienceMode,
    onModeChange: (AppExperienceMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF131317),
        border = BorderStroke(1.dp, RichGoldBorder.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("experience_mode_switcher"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ModePill(
                label = stringResource(R.string.mode_simple),
                icon = Icons.Rounded.Speed,
                selected = mode == AppExperienceMode.SIMPLE,
                accentColor = PrivacyMint,
                onClick = { onModeChange(AppExperienceMode.SIMPLE) },
                modifier = Modifier.weight(1f).testTag("mode_simple_button"),
            )
            ModePill(
                label = stringResource(R.string.mode_pro),
                icon = Icons.Rounded.WorkspacePremium,
                selected = mode == AppExperienceMode.PRO,
                accentColor = ChampagneGoldBright,
                onClick = { onModeChange(AppExperienceMode.PRO) },
                modifier = Modifier.weight(1f).testTag("mode_pro_button"),
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)) else null,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else StoneMuted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accentColor else StoneMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(ChampagneGold),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = IvoryText,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun StatusBadgePill(
    text: String,
    isOnline: Boolean,
) {
    val color = if (isOnline) ChampagneGoldBright else PrivacyMint
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(0.7.dp, color.copy(alpha = 0.42f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun QuotaMiniBadge(
    feature: QuotaFeature,
    usedCount: Int,
) {
    val remaining = (feature.maxFreeUses - usedCount.coerceAtLeast(0)).coerceAtLeast(0)
    val isExhausted = remaining == 0
    val color = if (isExhausted) Color(0xFFE07A5F) else StoneMuted
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isExhausted) color.copy(alpha = 0.16f) else Color(0xFF1E1E24),
        border = BorderStroke(0.6.dp, color.copy(alpha = if (isExhausted) 0.55f else 0.35f)),
    ) {
        Text(
            text = if (isExhausted) {
                stringResource(R.string.quota_badge_locked)
            } else {
                stringResource(R.string.quota_badge_short, remaining, feature.maxFreeUses)
            },
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun LuxuryStudioCard(
    title: String,
    description: String,
    icon: ImageVector,
    badgeText: String,
    badgeIsOnline: Boolean,
    quotaFeature: QuotaFeature,
    usedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF141418),
        border = BorderStroke(
            width = 0.9.dp,
            brush = Brush.verticalGradient(
                listOf(ChampagneGold.copy(alpha = 0.55f), RichGoldBorder.copy(alpha = 0.25f)),
            ),
        ),
        modifier = modifier.height(172.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ChampagneGoldDim),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ChampagneGoldBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatusBadgePill(text = badgeText, isOnline = badgeIsOnline)
                    QuotaMiniBadge(feature = quotaFeature, usedCount = usedCount)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
