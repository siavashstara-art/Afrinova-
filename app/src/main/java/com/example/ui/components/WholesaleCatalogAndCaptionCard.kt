package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CatalogColorSwatch
import com.example.model.CatalogOverlaySpecs
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.StoneMuted

/**
 * Wholesale/Retail Catalog Spec Card (built for Tehran Al-Yasin underwear/lingerie merchants,
 * boutiques, salons, and groom suit shops) with product code, size range, wholesale price,
 * color swatch dots, repeating anti-copy diagonal watermark, and one-tap sales caption copy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WholesaleCatalogAndCaptionCard(
    catalog: CatalogOverlaySpecs,
    generatedCaption: String,
    onEnabledChange: (Boolean) -> Unit,
    onProductCodeChange: (String) -> Unit,
    onSizeRangeChange: (String) -> Unit,
    onWholesalePriceChange: (String) -> Unit,
    onAntiCopyContactChange: (String) -> Unit,
    onShippingNoteChange: (String) -> Unit,
    onToggleColorSwatch: (CatalogColorSwatch) -> Unit,
    onCaptionCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .testTag("wholesale_catalog_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.catalog_card_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = IvoryText,
                        )
                        Text(
                            text = stringResource(R.string.catalog_card_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted,
                        )
                    }
                }
                Switch(
                    checked = catalog.enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianCanvas,
                        checkedTrackColor = ChampagneGold,
                    ),
                    modifier = Modifier.testTag("catalog_mode_switch"),
                )
            }

            if (catalog.enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CatalogTextField(
                        value = catalog.productCode,
                        onValueChange = onProductCodeChange,
                        placeholder = stringResource(R.string.catalog_hint_code),
                        modifier = Modifier.weight(1f).testTag("catalog_code_input"),
                    )
                    CatalogTextField(
                        value = catalog.sizeRange,
                        onValueChange = onSizeRangeChange,
                        placeholder = stringResource(R.string.catalog_hint_size),
                        modifier = Modifier.weight(1f).testTag("catalog_size_input"),
                    )
                }

                CatalogTextField(
                    value = catalog.wholesalePrice,
                    onValueChange = onWholesalePriceChange,
                    placeholder = stringResource(R.string.catalog_hint_wholesale),
                    modifier = Modifier.fillMaxWidth().testTag("catalog_wholesale_input"),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = PrivacyMint,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.catalog_label_anticopy),
                        style = MaterialTheme.typography.labelMedium,
                        color = PrivacyMint,
                    )
                }
                CatalogTextField(
                    value = catalog.antiCopyContact,
                    onValueChange = onAntiCopyContactChange,
                    placeholder = stringResource(R.string.catalog_hint_anticopy),
                    modifier = Modifier.fillMaxWidth().testTag("catalog_anticopy_input"),
                )

                CatalogTextField(
                    value = catalog.shippingNote,
                    onValueChange = onShippingNoteChange,
                    placeholder = stringResource(R.string.catalog_hint_shipping),
                    modifier = Modifier.fillMaxWidth().testTag("catalog_shipping_input"),
                )

                Text(
                    text = stringResource(R.string.catalog_label_colors),
                    style = MaterialTheme.typography.labelMedium,
                    color = IvoryText,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CatalogColorSwatch.entries.forEach { swatch ->
                        val selected = swatch in catalog.colorSwatches
                        val checkTint = if (swatch == CatalogColorSwatch.WHITE || swatch == CatalogColorSwatch.CREAM || swatch == CatalogColorSwatch.GOLD) {
                            ObsidianCanvas
                        } else {
                            Color.White
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) ChampagneGold else HairlineBorder,
                                    shape = CircleShape,
                                )
                                .background(Color(swatch.argb))
                                .clickable { onToggleColorSwatch(swatch) }
                                .testTag("catalog_swatch_${swatch.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(swatch.labelRes),
                                    tint = checkTint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (generatedCaption.isNotBlank()) {
                Surface(
                    color = GraphiteElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.catalog_caption_preview_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                        )
                        Text(
                            text = generatedCaption,
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                        )
                    }
                }

                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("AfrinovaSalesCaption", generatedCaption))
                        onCaptionCopied()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGoldDim,
                        contentColor = ChampagneGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("copy_sales_caption_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.catalog_copy_caption_btn),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ChampagneGold,
            unfocusedBorderColor = HairlineBorder,
            focusedTextColor = IvoryText,
            unfocusedTextColor = IvoryText,
        ),
        modifier = modifier,
    )
}
