package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ImageProcessor
import com.example.engine.StoryRenderer
import com.example.model.CoverSettings
import com.example.model.SkinToneSettings
import com.example.model.StoryTemplate
import com.example.model.StudioTab
import com.example.model.VideoCoverStyle
import com.example.model.VideoFaceMask
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private enum class TrustDemoTab {
    PRIVACY,
    TONE,
    STORY,
}

@Immutable
private data class TrustDemoAssets(
    val portraitBefore: Bitmap,
    val portraitPrivacyAfter: Bitmap,
    val portraitToneAfter: Bitmap,
    val fullBodyBefore: Bitmap,
    val storyAfter: Bitmap,
)

@Composable
fun VisualTrustShowcase(
    onOpenTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(TrustDemoTab.PRIVACY) }
    var splitFraction by remember { mutableFloatStateOf(0.52f) }
    var assets by remember { mutableStateOf<TrustDemoAssets?>(null) }

    val sampleBadge = stringResource(R.string.trust_story_sample_badge)
    val sampleHeadline = stringResource(R.string.trust_story_sample_headline)
    val sampleSubtitle = stringResource(R.string.trust_story_sample_subtitle)
    val samplePrice = stringResource(R.string.trust_story_sample_price)
    val sampleCta = stringResource(R.string.trust_story_sample_cta)

    LaunchedEffect(Unit) {
        if (assets != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.Default) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val rawPortrait = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.img_sample_studio_1_1798062090117,
                    opts,
                ) ?: return@runCatching null
                val portrait = scaleMaxSide(rawPortrait, 540)

                val rawFull = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.img_sample_studio_2_1798062090522,
                    opts,
                ) ?: portrait
                val fullBody = scaleMaxSide(rawFull, 540)

                // 1) Real privacy pixelation processed by ImageProcessor
                val privacyAfter = ImageProcessor.applyVideoFrameMasks(
                    source = portrait,
                    masks = listOf(
                        VideoFaceMask(
                            id = 1L,
                            leftNorm = 0.34f,
                            topNorm = 0.14f,
                            rightNorm = 0.66f,
                            bottomNorm = 0.44f,
                            isOval = true,
                        ),
                    ),
                    style = VideoCoverStyle.PIXELATE,
                    pixelBlockSize = 18,
                    blurStrength = 18,
                    boldGrid = true,
                    solidColorArgb = AndroidColor.BLACK,
                )

                // 2) Real warm skin-tone editorial pass processed by ImageProcessor
                val emptyMask = ImageProcessor.createEmptyMask(portrait.width, portrait.height)
                val toneAfter = ImageProcessor.renderComposite(
                    warpedBase = portrait,
                    pixelateMask = emptyMask,
                    blurMask = emptyMask,
                    solidMask = emptyMask,
                    roseMask = emptyMask,
                    skinMask = emptyMask,
                    coverSettings = CoverSettings(),
                    skinSettings = SkinToneSettings(
                        tanLighten = 0.48f,
                        warmth = 0.30f,
                        saturation = 0.16f,
                        sensitivity = 0.7f,
                    ),
                    showMaskOverlay = false,
                    activeToolIsSkinBrush = false,
                )

                // 3) Real 9:16 Instagram Story rendered by StoryRenderer
                val storyAfter = StoryRenderer.renderStoryBitmap(
                    context = context,
                    source = fullBody,
                    template = StoryTemplate.LUXURY_FRAME,
                    fitWithBlurredBg = true,
                    showLogoBadge = true,
                    badgeText = sampleBadge,
                    headline = sampleHeadline,
                    subtitle = sampleSubtitle,
                    priceText = samplePrice,
                    ctaText = sampleCta,
                    watermarkText = "Afrinova",
                    targetWidth = 360,
                    targetHeight = 640,
                )

                TrustDemoAssets(
                    portraitBefore = portrait,
                    portraitPrivacyAfter = privacyAfter,
                    portraitToneAfter = toneAfter,
                    fullBodyBefore = fullBody,
                    storyAfter = storyAfter,
                )
            }.getOrNull()
        }
        assets = loaded
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF111115),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(ChampagneGold.copy(alpha = 0.6f), Color(0xFF3E3122)),
            ),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_trust_showcase"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header + Live Verified Pill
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
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = PrivacyMint,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.trust_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = PrivacyMint.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, PrivacyMint.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = stringResource(R.string.trust_badge_live),
                        style = MaterialTheme.typography.labelSmall,
                        color = PrivacyMint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.trust_section_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = StoneMuted,
            )

            // 3 Compact Showcase Selector Chips (48.dp touch target guaranteed by M3 FilterChip)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrustChip(
                    label = stringResource(R.string.trust_tab_privacy),
                    icon = Icons.Rounded.PrivacyTip,
                    selected = selectedTab == TrustDemoTab.PRIVACY,
                    onClick = {
                        selectedTab = TrustDemoTab.PRIVACY
                        splitFraction = 0.5f
                    },
                    modifier = Modifier.weight(1f).testTag("trust_tab_privacy"),
                )
                TrustChip(
                    label = stringResource(R.string.trust_tab_tone),
                    icon = Icons.Rounded.AutoAwesome,
                    selected = selectedTab == TrustDemoTab.TONE,
                    onClick = {
                        selectedTab = TrustDemoTab.TONE
                        splitFraction = 0.5f
                    },
                    modifier = Modifier.weight(1f).testTag("trust_tab_tone"),
                )
                TrustChip(
                    label = stringResource(R.string.trust_tab_story),
                    icon = Icons.Rounded.AutoStories,
                    selected = selectedTab == TrustDemoTab.STORY,
                    onClick = { selectedTab = TrustDemoTab.STORY },
                    modifier = Modifier.weight(1f).testTag("trust_tab_story"),
                )
            }

            // Live Rendered Preview Container
            val currentAssets = assets
            if (currentAssets == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CharcoalSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = ChampagneGold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(32.dp),
                    )
                }
            } else {
                Crossfade(targetState = selectedTab, label = "trust_showcase_tab") { tab ->
                    when (tab) {
                        TrustDemoTab.PRIVACY -> InteractiveBeforeAfterSlider(
                            beforeBitmap = currentAssets.portraitBefore,
                            afterBitmap = currentAssets.portraitPrivacyAfter,
                            splitFraction = splitFraction,
                            onSplitChange = { splitFraction = it },
                        )

                        TrustDemoTab.TONE -> InteractiveBeforeAfterSlider(
                            beforeBitmap = currentAssets.portraitBefore,
                            afterBitmap = currentAssets.portraitToneAfter,
                            splitFraction = splitFraction,
                            onSplitChange = { splitFraction = it },
                        )

                        TrustDemoTab.STORY -> StorySideBySidePreview(
                            beforeBitmap = currentAssets.fullBodyBefore,
                            storyBitmap = currentAssets.storyAfter,
                        )
                    }
                }
            }

            if (selectedTab != TrustDemoTab.STORY) {
                Text(
                    text = stringResource(R.string.trust_drag_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            // Direct Action Button into the showcased studio
            val targetTab = if (selectedTab == TrustDemoTab.STORY) StudioTab.STORY else StudioTab.PHOTO
            val ctaRes = if (selectedTab == TrustDemoTab.STORY) R.string.trust_cta_story else R.string.trust_cta_photo
            OutlinedButton(
                onClick = { onOpenTab(targetTab) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGoldBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trust_showcase_cta"),
            ) {
                Text(
                    text = stringResource(ctaRes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TrustChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ChampagneGoldDim,
            selectedLabelColor = ChampagneGoldBright,
            selectedLeadingIconColor = ChampagneGoldBright,
            containerColor = CharcoalSurface,
            labelColor = StoneMuted,
            iconColor = StoneMuted,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color(0xFF2B2823),
            selectedBorderColor = ChampagneGold,
        ),
        modifier = modifier.height(48.dp),
    )
}

@Composable
private fun InteractiveBeforeAfterSlider(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    splitFraction: Float,
    onSplitChange: (Float) -> Unit,
) {
    val sliderDesc = stringResource(R.string.cd_trust_slider)
    val density = LocalDensity.current
    val beforeClipShape = remember(splitFraction) {
        GenericShape { size, _ ->
            addRect(Rect(0f, 0f, size.width * splitFraction, size.height))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A0A0D))
            .border(1.dp, ChampagneGold.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .semantics { contentDescription = sliderDesc }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                    onSplitChange(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                    onSplitChange(frac)
                }
            }
            .testTag("trust_compare_slider"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val handleX = (widthPx * splitFraction).roundToInt()

        // Full "AFTER" image underneath
        Image(
            bitmap = afterBitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.trust_label_after),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Clipped "BEFORE" image on the left half
        Image(
            bitmap = beforeBitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.trust_label_before),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = true
                    shape = beforeClipShape
                },
        )

        // Corner labels
        CornerTag(
            text = stringResource(R.string.trust_label_before),
            isHighlighted = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        )
        CornerTag(
            text = stringResource(R.string.trust_label_after),
            isHighlighted = true,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
        )

        // Golden vertical divider line
        Box(
            modifier = Modifier
                .offset { IntOffset(handleX - 1, 0) }
                .width(2.dp)
                .fillMaxHeight()
                .background(ChampagneGoldBright),
        )

        // Tactile circular drag handle
        val halfHandlePx = with(density) { 18.dp.roundToPx() }
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(handleX - halfHandlePx, 0) }
                .size(36.dp)
                .clip(CircleShape)
                .background(ChampagneGoldBright)
                .border(2.dp, Color(0xFF0A0A0D), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                contentDescription = null,
                tint = Color(0xFF0A0A0D),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun StorySideBySidePreview(
    beforeBitmap: Bitmap,
    storyBitmap: Bitmap,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(268.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .border(0.9.dp, Color(0xFF35322C), RoundedCornerShape(16.dp)),
        ) {
            Image(
                bitmap = beforeBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.trust_label_before),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            CornerTag(
                text = stringResource(R.string.trust_label_before),
                isHighlighted = false,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            )
        }

        Box(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .border(1.2.dp, ChampagneGold, RoundedCornerShape(16.dp)),
        ) {
            Image(
                bitmap = storyBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.trust_label_after),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            CornerTag(
                text = stringResource(R.string.trust_label_after),
                isHighlighted = true,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun CornerTag(
    text: String,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (isHighlighted) ChampagneGold.copy(alpha = 0.92f) else Color(0xBB0A0A0D),
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isHighlighted) Color(0xFF0A0A0D) else IvoryText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

private fun scaleMaxSide(src: Bitmap, maxDim: Int): Bitmap {
    val largest = max(src.width, src.height)
    if (largest <= maxDim) return src
    val ratio = maxDim.toFloat() / largest.toFloat()
    val w = max(1, (src.width * ratio).roundToInt())
    val h = max(1, (src.height * ratio).roundToInt())
    return Bitmap.createScaledBitmap(src, w, h, true)
}
