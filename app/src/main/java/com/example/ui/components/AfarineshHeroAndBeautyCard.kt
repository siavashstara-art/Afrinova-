package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AfarineshEyeLens
import com.example.model.AfarineshHairColor
import com.example.model.AfarineshHairStyle
import com.example.model.AfarineshMakeupStyle
import com.example.model.AfarineshWardrobePreset
import com.example.model.AvatarGender
import com.example.model.AvatarUiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted
import kotlin.math.roundToInt

/**
 * Signature showcase card for Ms. Afarinesh (خانم آفرینش) — Afrinova's flagship AI fashion model
 * — paired with curated wardrobe, contact lens, modern makeup, hairstyle/chignon,
 * hair color/highlights (mesh), skin glow, and silhouette elongation controls.
 */
@Composable
fun AfarineshHeroAndBeautyCard(
    uiState: AvatarUiState,
    onSelectWardrobe: (AfarineshWardrobePreset) -> Unit,
    onSelectEyeLens: (AfarineshEyeLens) -> Unit,
    onSelectMakeup: (AfarineshMakeupStyle) -> Unit,
    onSelectHairStyle: (AfarineshHairStyle) -> Unit,
    onSelectHairColor: (AfarineshHairColor) -> Unit,
    onSkinGlowChange: (Float) -> Unit,
    onSilhouetteChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Luxury Signature Hero Portrait Card
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(ChampagneGold.copy(alpha = 0.65f), HairlineBorder),
                    ),
                    shape = RoundedCornerShape(22.dp),
                )
                .testTag("afarinesh_hero_card"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                ChampagneGold.copy(alpha = 0.12f),
                                CharcoalSurface,
                            ),
                        ),
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .aspectRatio(0.75f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GraphiteElevated)
                        .border(1.dp, ChampagneGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_afarinesh_muse_1798391225873),
                        contentDescription = stringResource(R.string.afarinesh_cd_portrait),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = ChampagneGoldDim,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = stringResource(R.string.afarinesh_hero_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.afarinesh_hero_name),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText,
                    )

                    Text(
                        text = stringResource(R.string.afarinesh_hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Wardrobe, Beauty, Lens, Hair & Silhouette Studio Card
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Curated Wardrobe Presets (Female/Modest/Al-Yasin vs Groom/Menswear Suits)
                val visiblePresets = AfarineshWardrobePreset.entries.filter { preset ->
                    if (preset == AfarineshWardrobePreset.GALLERY_TRYON) {
                        true
                    } else if (uiState.gender == AvatarGender.MALE) {
                        preset.isMenswear
                    } else {
                        !preset.isMenswear
                    }
                }
                StylingSectionHeader(
                    icon = Icons.Rounded.Checkroom,
                    title = stringResource(
                        if (uiState.gender == AvatarGender.MALE) {
                            R.string.menswear_wardrobe_label
                        } else {
                            R.string.afarinesh_wardrobe_label
                        },
                    ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    visiblePresets.forEach { preset ->
                        val selected = uiState.wardrobePreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectWardrobe(preset) },
                            label = {
                                Text(
                                    text = stringResource(preset.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGold,
                                selectedLabelColor = ObsidianCanvas,
                                selectedLeadingIconColor = ObsidianCanvas,
                            ),
                            modifier = Modifier.testTag("wardrobe_chip_${preset.name.lowercase()}"),
                        )
                    }
                }

                if (uiState.wardrobePreset.usesCatalogMannequin) {
                    Surface(
                        color = ChampagneGoldDim,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("afarinesh_catalog_mannequin_note"),
                    ) {
                        Text(
                            text = stringResource(R.string.afarinesh_catalog_mannequin_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }

                // Contact Lens Eye Color
                StylingSectionHeader(
                    icon = Icons.Rounded.RemoveRedEye,
                    title = stringResource(R.string.afarinesh_lens_label),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AfarineshEyeLens.entries.forEach { lens ->
                        val selected = uiState.eyeLens == lens
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectEyeLens(lens) },
                            label = {
                                Text(
                                    text = stringResource(lens.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGoldDim,
                                selectedLabelColor = ChampagneGold,
                            ),
                            modifier = Modifier.testTag("lens_chip_${lens.name.lowercase()}"),
                        )
                    }
                }

                // Modern Makeup Style (highlighted primarily for Ms. Afarinesh, still editable anytime)
                if (uiState.gender == AvatarGender.FEMALE) {
                    StylingSectionHeader(
                        icon = Icons.Rounded.FaceRetouchingNatural,
                        title = stringResource(R.string.afarinesh_makeup_label),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AfarineshMakeupStyle.entries.forEach { makeup ->
                            val selected = uiState.makeupStyle == makeup
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectMakeup(makeup) },
                                label = {
                                    Text(
                                        text = stringResource(makeup.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGoldDim,
                                    selectedLabelColor = ChampagneGold,
                                ),
                                modifier = Modifier.testTag("makeup_chip_${makeup.name.lowercase()}"),
                            )
                        }
                    }
                }

                // Hairstyle / Haircut / Chignon
                StylingSectionHeader(
                    icon = Icons.Rounded.Style,
                    title = stringResource(R.string.afarinesh_hair_style_label),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AfarineshHairStyle.entries.forEach { style ->
                        val selected = uiState.hairStyle == style
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectHairStyle(style) },
                            label = {
                                Text(
                                    text = stringResource(style.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGoldDim,
                                selectedLabelColor = ChampagneGold,
                            ),
                            modifier = Modifier.testTag("hair_style_chip_${style.name.lowercase()}"),
                        )
                    }
                }

                // Hair Color / Highlights (Mesh) / Balayage / Ombre
                StylingSectionHeader(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.afarinesh_hair_color_label),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AfarineshHairColor.entries.forEach { hairColor ->
                        val selected = uiState.hairColor == hairColor
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectHairColor(hairColor) },
                            label = {
                                Text(
                                    text = stringResource(hairColor.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGoldDim,
                                selectedLabelColor = ChampagneGold,
                            ),
                            modifier = Modifier.testTag("hair_color_chip_${hairColor.name.lowercase()}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Skin Brightness ↔ Bronze Glow Slider
                val glowPercent = (uiState.skinGlowAdjust * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.afarinesh_skin_glow_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                    Text(
                        text = if (glowPercent > 0) "+$glowPercent%" else "$glowPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                    )
                }
                Slider(
                    value = uiState.skinGlowAdjust,
                    onValueChange = onSkinGlowChange,
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ChampagneGold,
                        activeTrackColor = ChampagneGold,
                        inactiveTrackColor = HairlineBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("afarinesh_skin_glow_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.afarinesh_skin_fairer),
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneMuted,
                    )
                    Text(
                        text = stringResource(R.string.afarinesh_skin_bronze),
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneMuted,
                    )
                }

                // Silhouette Elongation & Poise Slider
                val elongPercent = (uiState.silhouetteElongate * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.afarinesh_silhouette_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                    Text(
                        text = "$elongPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                    )
                }
                Slider(
                    value = uiState.silhouetteElongate,
                    onValueChange = onSilhouetteChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ChampagneGold,
                        activeTrackColor = ChampagneGold,
                        inactiveTrackColor = HairlineBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("afarinesh_silhouette_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.afarinesh_silhouette_natural),
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneMuted,
                    )
                    Text(
                        text = stringResource(R.string.afarinesh_silhouette_tall),
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneMuted,
                    )
                }

                Surface(
                    color = PrivacyMint.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.afarinesh_offline_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = PrivacyMint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StylingSectionHeader(
    icon: ImageVector,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ChampagneGold,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = IvoryText,
        )
    }
}
