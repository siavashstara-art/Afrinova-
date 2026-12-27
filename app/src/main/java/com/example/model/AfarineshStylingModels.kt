package com.example.model

import androidx.annotation.StringRes
import com.example.R

/**
 * Curated wardrobe presets for Ms. Afarinesh (خانم آفرینش), complementing
 * direct garment try-on from the user's photo gallery.
 */
enum class AfarineshWardrobePreset(
    @StringRes val labelRes: Int,
    val promptEn: String,
    val usesCatalogMannequin: Boolean = false,
    val isMenswear: Boolean = false,
) {
    GALLERY_TRYON(
        R.string.afarinesh_wardrobe_gallery,
        "exact outfit uploaded from gallery",
    ),
    CHADOR_HIJAB(
        R.string.afarinesh_wardrobe_chador,
        "graceful flowing black Iranian luxury silk-crepe chador with neat dark underscarf and complete modest Islamic hijab",
    ),
    MANTEAU_SCARF(
        R.string.afarinesh_wardrobe_manteau_scarf,
        "tailored modern Iranian luxury manteau coat paired with wide-leg trousers and a neatly draped matching silk scarf hijab",
    ),
    ISLAMIC_HIJAB_SET(
        R.string.afarinesh_wardrobe_islamic_hijab,
        "refined complete modest Islamic hijab fashion ensemble with layered silk headscarf, floor-length tailored dress, and polished styling",
    ),
    CHIC_ABAYA_MANTEAU(
        R.string.afarinesh_wardrobe_manteau,
        "modern embroidered luxury Persian manteau / Khaleeji couture abaya with refined gold trim and matching sheer-free shawl",
    ),
    SILK_EVENING_GOWN(
        R.string.afarinesh_wardrobe_gown,
        "tailored floor-length champagne silk evening gown with graceful drape and refined couture seams",
    ),
    LUXURY_BLAZER_SET(
        R.string.afarinesh_wardrobe_blazer,
        "sharp luxury ivory tailored blazer and high-waisted wide-leg trousers suit",
    ),
    CLASSIC_TRENCH_LOOK(
        R.string.afarinesh_wardrobe_trench,
        "timeless belted sand-beige Parisian trench coat styled over sleek cream knitwear",
    ),
    COCKTAIL_MIDI_DRESS(
        R.string.afarinesh_wardrobe_midi,
        "elegant obsidian-velvet structured midi couture dress with modest architectural sleeves",
    ),
    BRIDAL_COUTURE(
        R.string.afarinesh_wardrobe_bridal,
        "opulent modest lace bridal couture gown with soft cathedral veil detail",
    ),
    LOUNGEWEAR_HOME_SET(
        R.string.afarinesh_wardrobe_loungewear,
        "tasteful luxury full-coverage two-piece champagne satin pajama and loungewear robe set, modest high-fashion homewear catalog look",
    ),
    MODEST_SWIMWEAR_BURKINI(
        R.string.afarinesh_wardrobe_burkini,
        "chic modern full-coverage modest swimwear burkini with fitted athletic hood and water-repellent resort styling beside a sunlit luxury pool",
    ),
    ONE_PIECE_SWIM_RESORT(
        R.string.afarinesh_wardrobe_swim_one_piece,
        "luxury tailored one-piece athletic resort swimsuit displayed cleanly on an invisible headless ghost mannequin with crisp studio lighting, folded silk towel, and minimalist boutique staging",
        usesCatalogMannequin = true,
    ),
    SWIMWEAR_TWO_PIECE_CATALOG(
        R.string.afarinesh_wardrobe_swim_two_piece,
        "designer two-piece resort swimwear set displayed neatly on a luxury flat-lay marble surface and invisible boutique display hanger with soft shadows and minimalist editorial props",
        usesCatalogMannequin = true,
    ),
    INTIMATE_BOUTIQUE_MANNEQUIN(
        R.string.afarinesh_wardrobe_intimate_catalog,
        "luxury fine-fabric intimate apparel and loungewear boutique gift-box display with neutral mannequin torso form, velvet hangers, champagne silk tissue paper, and crisp commercial showroom lighting suitable for Tehran Al-Yasin market wholesale catalogs",
        usesCatalogMannequin = true,
    ),
    GROOM_CLASSIC_TUXEDO(
        R.string.menswear_groom_tuxedo,
        "bespoke black peak-lapel groom tuxedo with crisp white pleated dress shirt, black silk bow tie, pocket square, and polished patent leather dress shoes",
        isMenswear = true,
    ),
    GROOM_ROYAL_NAVY_SUIT(
        R.string.menswear_royal_navy,
        "sharp luxury royal-navy three-piece groom wedding suit with tailored waistcoat, crisp white shirt, satin tie, and classic leather oxford shoes",
        isMenswear = true,
    ),
    GROOM_IVORY_DINNER_JACKET(
        R.string.menswear_ivory_dinner,
        "opulent ivory-white shawl-lapel groom dinner jacket paired with black tailored trousers, black bow tie, and subtle gold cufflinks",
        isMenswear = true,
    ),
    MENS_CHARCOAL_BUSINESS_SUIT(
        R.string.menswear_charcoal_suit,
        "modern Italian-cut charcoal gray tailored business suit with crisp dress shirt and refined silk tie",
        isMenswear = true,
    ),
    MENS_BEIGE_SUMMER_SUIT(
        R.string.menswear_beige_suit,
        "relaxed luxury sand-beige tailored summer linen suit styled over a crisp cream open-collar shirt with refined loafers",
        isMenswear = true,
    ),
    BRIDAL_BALL_GOWN(
        R.string.bridal_catalog_ball_gown,
        "opulent royal princess ball-gown wedding dress with sparkling beaded bodice, voluminous tiered tulle skirt, and cathedral lace train",
    ),
    BRIDAL_MERMAID_COUTURE(
        R.string.bridal_catalog_mermaid,
        "sensational form-fitting mermaid bridal couture gown with sheer illusion sweetheart neckline, French chantilly lace, and dramatic cascading train",
    ),
    BRIDAL_EMBROIDERED_KHAWTAI(
        R.string.bridal_catalog_khawtai,
        "traditional-meets-modern Persian luxury royal bridal Khawtai / white embroidered wedding robe with delicate gold-thread Persian motifs and sheer veil",
    ),
    BRIDAL_MODEST_HIGH_NECK(
        R.string.bridal_catalog_modest_high,
        "regal modest high-neck long-sleeve lace bridal couture gown with satin corset bodice and graceful chapel veil",
    ),
    BRIDAL_MINIMAL_CREPE(
        R.string.bridal_catalog_minimal_crepe,
        "modern minimalist architectural ivory silk-crepe bridal gown with sleek cowl neckline and sophisticated effortless drape",
    ),
    BRIDAL_PRINCESS_TIARA_SET(
        R.string.bridal_catalog_tiara_set,
        "romantic layered tulle princess wedding gown paired with a sparkling diamond tiara, pearl drop earrings, and soft cascading bouquet",
    ),
}

/**
 * Contact lens eye colors for Ms. Afarinesh.
 */
enum class AfarineshEyeLens(@StringRes val labelRes: Int, val promptEn: String) {
    NATURAL_BROWN(R.string.lens_natural_brown, "warm natural dark brown eyes"),
    EMERALD_GREEN(R.string.lens_emerald, "captivating emerald green contact lenses"),
    SAPPHIRE_BLUE(R.string.lens_sapphire, "crisp luminous sapphire blue contact lenses"),
    HONEY_HAZEL(R.string.lens_honey_hazel, "soft golden honey-hazel contact lenses"),
    ICE_GRAY(R.string.lens_ice_gray, "chic editorial pearl ice-gray contact lenses"),
    AMBER_GOLD(R.string.lens_amber, "warm sunlit amber contact lenses"),
}

/**
 * Modern editorial makeup styles.
 */
enum class AfarineshMakeupStyle(@StringRes val labelRes: Int, val promptEn: String) {
    NATURAL_GLOW(
        R.string.makeup_natural_glow,
        "fresh modern dewy natural editorial makeup with softly groomed brows and satin nude lips",
    ),
    SOFT_GLAM(
        R.string.makeup_soft_glam,
        "luxury soft-glam evening makeup with champagne shimmer eyelids, defined lashes, and rose-mauve lips",
    ),
    BRIDAL_ROSE(
        R.string.makeup_bridal_rose,
        "luminous romantic rose bridal makeup with porcelain glow blush and delicate eyeliner",
    ),
    WARM_BRONZE(
        R.string.makeup_warm_bronze,
        "sun-kissed golden bronze editorial makeup with warm sculpted cheeks and glossy terracotta lips",
    ),
    CLASSIC_RED(
        R.string.makeup_classic_red,
        "timeless Parisian red-carpet makeup with crisp winged eyeliner and refined velvet crimson lips",
    ),
}

/**
 * Contemporary fashion hairstyles, haircuts, blowouts, and chignon updos.
 */
enum class AfarineshHairStyle(@StringRes val labelRes: Int, val promptEn: String) {
    HOLLYWOOD_WAVES(
        R.string.hair_style_waves,
        "long glossy Hollywood brushed waves styled effortlessly over the shoulders",
    ),
    ROYAL_CHIGNON(
        R.string.hair_style_chignon,
        "sculpted luxury low chignon bridal updo with delicate face-framing tendrils",
    ),
    SLEEK_BOB(
        R.string.hair_style_bob,
        "sharp Parisian sleek collarbone-length straight bob haircut",
    ),
    LAYERED_BLOWOUT(
        R.string.hair_style_blowout,
        "voluminous modern 90s layered salon blowout with soft bouncing ends",
    ),
    HIGH_PONYTAIL(
        R.string.hair_style_ponytail,
        "polished high fashion sleek ponytail with wrapped hair band finish",
    ),
    MODERN_PIXIE(
        R.string.hair_style_pixie,
        "chic textured contemporary short fashion haircut with refined volume",
    ),
}

/**
 * Hair colors, highlights (مش), balayage, and ombre finishes.
 */
enum class AfarineshHairColor(@StringRes val labelRes: Int, val promptEn: String) {
    JET_BLACK(R.string.hair_color_black, "rich glossy jet-black hair"),
    CHESTNUT(R.string.hair_color_chestnut, "warm lustrous dark chestnut brown hair"),
    HONEY_HIGHLIGHTS(R.string.hair_color_honey_mesh, "warm brunette hair with finely blended honey-blonde highlights (mesh)"),
    ASH_BALAYAGE(R.string.hair_color_ash_balayage, "modern cool ash-blonde balayage salon gradient hair color"),
    COPPER_AUBURN(R.string.hair_color_copper, "radiant warm copper-auburn editorial hair color"),
    ESPRESSO_OMBRE(R.string.hair_color_ombre, "glossy espresso roots melting into silky caramel-gold ombre ends"),
}

/**
 * Pure Kotlin prompt composer for Ms. Afarinesh (خانم آفرینش), ensuring all requested
 * styling details are combined coherently and tastefully for high-fashion commercial photography.
 */
object AfarineshPromptBuilder {

    fun buildBeautyAndHairPrompt(
        eyeLens: AfarineshEyeLens,
        makeup: AfarineshMakeupStyle,
        hairStyle: AfarineshHairStyle,
        hairColor: AfarineshHairColor,
        skinGlowAdjust: Float,
        silhouetteElongate: Float,
    ): String {
        val glowNote = when {
            skinGlowAdjust > 0.2f -> "slightly richer warm sun-kissed bronze complexion glow"
            skinGlowAdjust < -0.2f -> "slightly brighter luminous porcelain-fair complexion glow"
            else -> "balanced natural healthy skin radiance"
        }
        val proportionNote = when {
            silhouetteElongate > 0.25f -> "gracefully elongated tall runway posture and poised hourglass silhouette"
            else -> "balanced natural sculpted high-fashion editorial silhouette"
        }
        return "Eyes: ${eyeLens.promptEn}. Makeup: ${makeup.promptEn}. " +
            "Hair: ${hairStyle.promptEn} in ${hairColor.promptEn}. " +
            "Complexion nuance: $glowNote. Posture & silhouette: $proportionNote."
    }

    fun resolveOutfitDescription(
        preset: AfarineshWardrobePreset,
        hasGalleryGarment: Boolean,
        customDescription: String,
    ): String {
        val custom = customDescription.trim()
        if (hasGalleryGarment) {
            return custom
        }
        if (custom.isNotBlank() && preset == AfarineshWardrobePreset.GALLERY_TRYON) {
            return custom
        }
        return if (custom.isNotBlank()) {
            "${preset.promptEn}. Extra outfit detail: $custom"
        } else {
            preset.promptEn
        }
    }
}
