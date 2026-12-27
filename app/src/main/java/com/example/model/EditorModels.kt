package com.example.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.CoverBronze
import com.example.ui.theme.CoverCharcoal
import com.example.ui.theme.CoverIvory
import com.example.ui.theme.CoverObsidian
import com.example.ui.theme.CoverWarmSand

enum class StudioTab(@StringRes val labelRes: Int) {
    HOME(R.string.tab_home),
    PHOTO(R.string.tab_photo),
    WEDDING(R.string.tab_wedding_short),
    AVATAR(R.string.tab_avatar),
    VIDEO(R.string.tab_video),
    REEL(R.string.tab_reel),
    STORY(R.string.tab_story),
    DIRECTOR(R.string.tab_director),
}

enum class AppExperienceMode {
    SIMPLE,
    PRO,
}

enum class BusinessPersona(
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int,
    @StringRes val heroTitleRes: Int,
    @StringRes val heroSubtitleRes: Int,
    val primaryTab: StudioTab,
    val quickCardOrder: List<StudioTab>,
) {
    GENERAL(
        labelRes = R.string.persona_general_title,
        descRes = R.string.persona_general_desc,
        heroTitleRes = R.string.home_hero_title,
        heroSubtitleRes = R.string.home_hero_subtitle,
        primaryTab = StudioTab.STORY,
        quickCardOrder = listOf(StudioTab.PHOTO, StudioTab.STORY, StudioTab.VIDEO, StudioTab.REEL),
    ),
    BOUTIQUE(
        labelRes = R.string.persona_boutique_title,
        descRes = R.string.persona_boutique_desc,
        heroTitleRes = R.string.persona_boutique_hero,
        heroSubtitleRes = R.string.persona_boutique_hero_sub,
        primaryTab = StudioTab.STORY,
        quickCardOrder = listOf(StudioTab.STORY, StudioTab.REEL, StudioTab.PHOTO, StudioTab.VIDEO),
    ),
    BEAUTY_SALON(
        labelRes = R.string.persona_salon_title,
        descRes = R.string.persona_salon_desc,
        heroTitleRes = R.string.persona_salon_hero,
        heroSubtitleRes = R.string.persona_salon_hero_sub,
        primaryTab = StudioTab.PHOTO,
        quickCardOrder = listOf(StudioTab.PHOTO, StudioTab.VIDEO, StudioTab.STORY, StudioTab.REEL),
    ),
    WEDDING_ATELIER(
        labelRes = R.string.persona_atelier_title,
        descRes = R.string.persona_atelier_desc,
        heroTitleRes = R.string.persona_atelier_hero,
        heroSubtitleRes = R.string.persona_atelier_hero_sub,
        primaryTab = StudioTab.WEDDING,
        quickCardOrder = listOf(StudioTab.PHOTO, StudioTab.REEL, StudioTab.STORY, StudioTab.VIDEO),
    ),
    SELF_MODELING(
        labelRes = R.string.persona_model_title,
        descRes = R.string.persona_model_desc,
        heroTitleRes = R.string.persona_model_hero,
        heroSubtitleRes = R.string.persona_model_hero_sub,
        primaryTab = StudioTab.AVATAR,
        quickCardOrder = listOf(StudioTab.PHOTO, StudioTab.STORY, StudioTab.REEL, StudioTab.VIDEO),
    ),
}

enum class EditorTool(@StringRes val labelRes: Int) {
    COVER(R.string.tool_cover),
    RESHAPE(R.string.tool_reshape),
    SKIN_TONE(R.string.tool_skin_tone),
    BACKGROUND(R.string.tool_background),
    VIEW(R.string.tool_view),
}

enum class CoverMode(@StringRes val labelRes: Int) {
    PIXELATE(R.string.cover_mode_pixelate),
    BLUR(R.string.cover_mode_blur),
    SOLID(R.string.cover_mode_solid),
    ROSE(R.string.cover_mode_rose),
    ERASE(R.string.cover_mode_erase),
}

enum class MaskShape(@StringRes val labelRes: Int) {
    BRUSH(R.string.shape_brush),
    RECT(R.string.shape_rect),
    OVAL(R.string.shape_oval),
}

enum class ReshapeMode(@StringRes val labelRes: Int) {
    EXPAND(R.string.reshape_expand),
    SHRINK(R.string.reshape_shrink),
    ELONGATE(R.string.reshape_elongate),
    HIGHLIGHT(R.string.reshape_highlight),
}

enum class ReshapeAxis(@StringRes val labelRes: Int) {
    ALL(R.string.axis_all),
    HORIZONTAL(R.string.axis_horizontal),
    VERTICAL(R.string.axis_vertical),
}

enum class SkinScope(@StringRes val labelRes: Int) {
    AUTO(R.string.skin_scope_auto),
    BRUSH(R.string.skin_scope_brush),
}

enum class ExportFormat(@StringRes val labelRes: Int, val mimeType: String, val extension: String) {
    JPEG_HIGH(R.string.export_quality_high, "image/jpeg", "jpg"),
    PNG_LOSSLESS(R.string.export_quality_png, "image/png", "png"),
}

@Immutable
data class BackgroundPreset(
    val id: String,
    @StringRes val labelRes: Int,
    val promptEn: String,
    val previewStartColor: Color,
    val previewEndColor: Color,
)

val StudioBackgroundPresets = listOf(
    BackgroundPreset(
        id = "studio_warm",
        labelRes = R.string.bg_preset_studio_warm,
        promptEn = "minimalist warm beige photography studio backdrop with soft diffused window light shadows and textured linen wall",
        previewStartColor = Color(0xFFD5BE9E),
        previewEndColor = Color(0xFF7B654D),
    ),
    BackgroundPreset(
        id = "luxury_cafe",
        labelRes = R.string.bg_preset_luxury_cafe,
        promptEn = "upscale warm European boutique cafe interior with soft bokeh pendant lamps, marble table and wood paneling",
        previewStartColor = Color(0xFF9C724E),
        previewEndColor = Color(0xFF3E2B1E),
    ),
    BackgroundPreset(
        id = "paris_street",
        labelRes = R.string.bg_preset_paris_street,
        promptEn = "elegant sunlit Parisian street with Haussmann cream stone architecture, soft depth of field bokeh and golden daylight",
        previewStartColor = Color(0xFFE5D2B5),
        previewEndColor = Color(0xFF6B7B8C),
    ),
    BackgroundPreset(
        id = "sunset_nature",
        labelRes = R.string.bg_preset_sunset_nature,
        promptEn = "serene golden hour outdoor meadow and distant trees bathed in soft amber sunset light with creamy bokeh",
        previewStartColor = Color(0xFFF0A868),
        previewEndColor = Color(0xFF4B3D32),
    ),
    BackgroundPreset(
        id = "dark_editorial",
        labelRes = R.string.bg_preset_dark_editorial,
        promptEn = "high-fashion moody charcoal studio backdrop with subtle soft rim spotlight gradient and editorial depth",
        previewStartColor = Color(0xFF4A4A57),
        previewEndColor = Color(0xFF141418),
    ),
    BackgroundPreset(
        id = "garden",
        labelRes = R.string.bg_preset_garden,
        promptEn = "lush luxury mansion garden courtyard with manicured greenery, blooming white roses and soft dappled afternoon sun",
        previewStartColor = Color(0xFF7C9C6F),
        previewEndColor = Color(0xFF283E2B),
    ),
    BackgroundPreset(
        id = "city_night",
        labelRes = R.string.bg_preset_city_night,
        promptEn = "modern city skyline promenade at blue hour evening with glowing golden bokeh streetlights and architectural blur",
        previewStartColor = Color(0xFF364968),
        previewEndColor = Color(0xFF141824),
    ),
    BackgroundPreset(
        id = "wedding_hall",
        labelRes = R.string.bg_preset_wedding_hall,
        promptEn = "grand luxury banquet hall interior with crystal chandeliers, floral arches, warm champagne spotlights and soft bokeh",
        previewStartColor = Color(0xFFE3C08D),
        previewEndColor = Color(0xFF5A402A),
    ),
    BackgroundPreset(
        id = "dubai_skyline",
        labelRes = R.string.bg_preset_dubai_skyline,
        promptEn = "luxury rooftop terrace overlooking illuminated golden Dubai skyline at sunset dusk with sleek marble railing and warm bokeh",
        previewStartColor = Color(0xFFD6A76C),
        previewEndColor = Color(0xFF1F2738),
    ),
    BackgroundPreset(
        id = "royal_boutique",
        labelRes = R.string.bg_preset_royal_boutique,
        promptEn = "high-end luxury fashion atelier boutique interior with gilded mirrors, travertine arches, warm spotlight display and ivory silk drapes",
        previewStartColor = Color(0xFFE7D3B5),
        previewEndColor = Color(0xFF473A2B),
    ),
    BackgroundPreset(
        id = "alyasin_showroom",
        labelRes = R.string.bg_preset_alyasin_showroom,
        promptEn = "refined contemporary Tehran luxury boutique showroom interior with sleek glass display vitrines, warm champagne track lighting, travertine marble counters, and soft commercial catalog bokeh",
        previewStartColor = Color(0xFFF1E3CE),
        previewEndColor = Color(0xFF5D4C3B),
    ),
    BackgroundPreset(
        id = "groom_lounge",
        labelRes = R.string.bg_preset_groom_lounge,
        promptEn = "classic luxury bespoke groom tailoring salon with dark walnut wood paneling, warm brass spotlights, vintage velvet armchair, full-length gilded mirrors, and refined menswear atmosphere",
        previewStartColor = Color(0xFF6B533E),
        previewEndColor = Color(0xFF1A1614),
    ),
    BackgroundPreset(
        id = "bridal_palace",
        labelRes = R.string.bg_preset_bridal_palace,
        promptEn = "magical luxury bridal salon showroom with white marble floors, crystal chandeliers, illuminated gown display showcases, and soft romantic champagne bokeh",
        previewStartColor = Color(0xFFF4ECE1),
        previewEndColor = Color(0xFF5A4838),
    ),
)

enum class WeddingScene(
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val promptEn: String,
) {
    WEDDING_CAR(
        titleRes = R.string.scene_car_title,
        descRes = R.string.scene_car_desc,
        promptEn = "The bride and groom are happily getting into a luxury white wedding car decorated with white roses, soft silk ribbons, and delicate greenery. The groom is gallantly holding the open car door for the bride as she smiles stepping inside with her bridal gown and bouquet. Warm golden-hour outdoor driveway outside an elegant villa.",
    ),
    HALL_ENTRANCE(
        titleRes = R.string.scene_entrance_title,
        descRes = R.string.scene_entrance_desc,
        promptEn = "The bride and groom are walking hand-in-hand making a grand entrance down a floral white aisle into an opulent wedding banquet hall with crystal chandeliers and glowing golden arches. Joyful well-dressed wedding guests stand on both sides warmly applauding, clapping hands, and cheering with celebratory sparkles and soft confetti in the air.",
    ),
    SLOW_DANCE(
        titleRes = R.string.scene_dance_title,
        descRes = R.string.scene_dance_desc,
        promptEn = "The bride and groom are sharing a romantic slow first dance closely together in the center of a grand illuminated wedding hall dance floor. A dreamy warm spotlight beams down on them with soft floating bokeh lights, crystal chandeliers overhead, and softly blurred applauding guests admiring from around the floor.",
    ),
}

enum class WeddingMood(
    @StringRes val labelRes: Int,
    val promptEn: String,
) {
    CLASSIC_WARM(
        R.string.mood_classic_warm,
        "classic timeless warm wedding editorial photography, natural skin tones, soft ivory highlights and gentle film grain",
    ),
    CINEMATIC_GOLD(
        R.string.mood_cinematic_gold,
        "cinematic golden hour luxury wedding photography, rich warm amber bokeh, dramatic rim lighting and shallow depth of field",
    ),
    MODERN_BRIGHT(
        R.string.mood_modern_bright,
        "bright airy modern luxury wedding lookbook style, crisp luminous whites, clean soft shadows and vivid floral detail",
    ),
}

@Immutable
data class CoverSettings(
    val mode: CoverMode = CoverMode.PIXELATE,
    val shape: MaskShape = MaskShape.BRUSH,
    val brushSizeFraction: Float = 0.085f,
    val pixelBlockSize: Int = 22,
    val blurStrength: Int = 18,
    val boldGrid: Boolean = true,
    val solidColorArgb: Int = CoverObsidian.toArgbInt(),
)

@Immutable
data class ReshapeSettings(
    val mode: ReshapeMode = ReshapeMode.SHRINK,
    val axis: ReshapeAxis = ReshapeAxis.ALL,
    val radiusFraction: Float = 0.16f,
    val strength: Float = 0.55f,
)

@Immutable
data class SkinToneSettings(
    val scope: SkinScope = SkinScope.AUTO,
    val tanLighten: Float = 0f,
    val warmth: Float = 0f,
    val saturation: Float = 0f,
    val sensitivity: Float = 0.65f,
    val brushSizeFraction: Float = 0.09f,
    val isErasingMask: Boolean = false,
)

@Immutable
data class SamplePhoto(
    val id: String,
    @StringRes val titleRes: Int,
    @DrawableRes val drawableRes: Int,
)

val StudioSamplePhotos = listOf(
    SamplePhoto(
        id = "studio_portrait",
        titleRes = R.string.sample_portrait_title,
        drawableRes = R.drawable.img_sample_studio_1_1798062090117,
    ),
    SamplePhoto(
        id = "studio_full_body",
        titleRes = R.string.sample_full_body_title,
        drawableRes = R.drawable.img_sample_studio_2_1798062090522,
    ),
)

val CoverColorSwatches = listOf(
    CoverObsidian,
    CoverCharcoal,
    CoverWarmSand,
    CoverBronze,
    CoverIvory,
)

@Immutable
data class SkinPreset(
    val id: String,
    @StringRes val labelRes: Int,
    val tanLighten: Float,
    val warmth: Float,
    val saturation: Float,
    val swatchColor: Color,
)

val SkinTonePresets = listOf(
    SkinPreset("porcelain", R.string.skin_preset_porcelain, -0.52f, -0.08f, -0.06f, Color(0xFFF3DAC7)),
    SkinPreset("soft_light", R.string.skin_preset_soft_light, -0.26f, 0.02f, 0.0f, Color(0xFFE5BEA3)),
    SkinPreset("natural", R.string.skin_preset_natural, 0f, 0f, 0f, Color(0xFFC89B7B)),
    SkinPreset("sun_tan", R.string.skin_preset_sun_tan, 0.42f, 0.24f, 0.10f, Color(0xFFA66E49)),
    SkinPreset("deep_bronze", R.string.skin_preset_deep_bronze, 0.78f, 0.34f, 0.14f, Color(0xFF70452C)),
)

@Immutable
data class WarpDragState(
    val startNormalized: Offset,
    val currentNormalized: Offset,
)

@Immutable
data class ShapePreviewState(
    val startNormalized: Offset,
    val currentNormalized: Offset,
)

@Immutable
data class EditorUiState(
    val originalBitmap: Bitmap? = null,
    val displayBitmap: Bitmap? = null,
    val activeSampleId: String? = StudioSamplePhotos.first().id,
    val activeTool: EditorTool = EditorTool.COVER,
    val coverSettings: CoverSettings = CoverSettings(),
    val reshapeSettings: ReshapeSettings = ReshapeSettings(),
    val skinToneSettings: SkinToneSettings = SkinToneSettings(),
    val selectedBgPresetId: String = StudioBackgroundPresets.first().id,
    val customBgPrompt: String = "",
    val isGeneratingBg: Boolean = false,
    val bgErrorMessage: String? = null,
    val showMaskOverlay: Boolean = false,
    val isComparingOriginal: Boolean = false,
    val isSplitViewEnabled: Boolean = false,
    val splitFraction: Float = 0.5f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val hasCoverEdits: Boolean = false,
    val hasWarpEdits: Boolean = false,
    val hasSkinMaskEdits: Boolean = false,
    val isProcessing: Boolean = false,
    val isExporting: Boolean = false,
    val showSamplesSheet: Boolean = false,
    val showExportSheet: Boolean = false,
    val showResetDialog: Boolean = false,
    val exportFormat: ExportFormat = ExportFormat.JPEG_HIGH,
    val activeBrushPosition: Offset? = null,
    val shapePreview: ShapePreviewState? = null,
    val warpDrag: WarpDragState? = null,
    val renderVersion: Int = 0,
    val snackbarMessageRes: Int? = null,
    val snackbarMessageDynamic: String? = null,
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "",
    val isExportingClip: Boolean = false,
    val clipProgressPercent: Int = 0,
    val exportedClipUri: Uri? = null,
)

@Immutable
data class WeddingUiState(
    val brideBitmap: Bitmap? = null,
    val groomBitmap: Bitmap? = null,
    val selectedScene: WeddingScene = WeddingScene.HALL_ENTRANCE,
    val selectedMood: WeddingMood = WeddingMood.CINEMATIC_GOLD,
    val customDetails: String = "",
    val isGenerating: Boolean = false,
    val resultBitmap: Bitmap? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val statusMessageRes: Int? = null,
    val isOfflineResult: Boolean = false,
    val offlineNote: String? = null,
)

enum class VideoCoverStyle(@StringRes val labelRes: Int) {
    PIXELATE(R.string.cover_mode_pixelate),
    BLUR(R.string.cover_mode_blur),
    SOLID(R.string.cover_mode_solid),
    ROSE(R.string.cover_mode_rose),
}

@Immutable
data class VideoFaceMask(
    val id: Long,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val isOval: Boolean = true,
)

enum class VideoVoiceEffect(@StringRes val labelRes: Int) {
    ORIGINAL(R.string.voice_fx_original),
    ROBOTIC(R.string.voice_fx_robotic),
    COMPUTER(R.string.voice_fx_computer),
    CHILD(R.string.voice_fx_child),
    MUTE(R.string.voice_fx_mute),
}

@Immutable
data class VideoUiState(
    val videoUri: Uri? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val rawFrameBitmap: Bitmap? = null,
    val aiReplacedFrameBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val faceMasks: List<VideoFaceMask> = emptyList(),
    val coverStyle: VideoCoverStyle = VideoCoverStyle.PIXELATE,
    val pixelBlockSize: Int = 20,
    val blurStrength: Int = 20,
    val boldGrid: Boolean = true,
    val solidColorArgb: Int = CoverObsidian.toArgbInt(),
    val selectedBgPresetId: String = StudioBackgroundPresets.first().id,
    val customBgPrompt: String = "",
    val isLoadingFrame: Boolean = false,
    val isGeneratingBg: Boolean = false,
    val bgErrorMessage: String? = null,
    val isExportingVideo: Boolean = false,
    val exportProgressPercent: Int = 0,
    val activeDragPreview: ShapePreviewState? = null,
    val statusMessageRes: Int? = null,
    val statusMessageDynamic: String? = null,
    val renderVersion: Int = 0,
    val autoTrackFaces: Boolean = true,
    val liteMode: Boolean = false,
    val voiceEffect: VideoVoiceEffect = VideoVoiceEffect.ORIGINAL,
    val exportedVideoUri: Uri? = null,
)

enum class AvatarGender(@StringRes val labelRes: Int, val promptEn: String) {
    FEMALE(R.string.avatar_gender_female, "Ms. Afarinesh (خانم آفرینش), an elegant adult Iranian luxury fashion muse and brand ambassador"),
    MALE(R.string.avatar_gender_male, "stylish young man fashion model"),
}

enum class AvatarBodyType(@StringRes val labelRes: Int, val promptEn: String) {
    HOURGLASS(R.string.body_hourglass, "graceful sculpted hourglass fashion-editorial proportions, tastefully poised and fully clothed"),
    TALL_RUNWAY(R.string.body_tall_runway, "tall elongated couture runway silhouette with elegant confident posture"),
    SLIM(R.string.body_slim, "slender runway fashion proportions"),
    FIT(R.string.body_fit, "balanced fit natural human proportions"),
    ATHLETIC(R.string.body_athletic, "toned athletic build"),
    CURVY(R.string.body_curvy, "fuller confident curvy editorial proportions"),
}

enum class AvatarSkinTone(@StringRes val labelRes: Int, val promptEn: String) {
    FAIR(R.string.skin_fair, "fair luminous skin tone"),
    WHEAT(R.string.skin_wheat, "warm light-olive Middle Eastern wheat skin tone"),
    TAN(R.string.skin_tan, "sun-kissed golden tanned skin tone"),
    DEEP(R.string.skin_deep, "rich deep bronze-brown skin tone"),
}

enum class AvatarAccessory(@StringRes val labelRes: Int, val promptEn: String) {
    SUNGLASSES(R.string.acc_sunglasses, "designer dark sunglasses"),
    JEWELRY(R.string.acc_jewelry, "elegant fine gold jewelry (necklace, earrings, rings)"),
    SHOES(R.string.acc_shoes, "luxury stylish matching fashion shoes"),
    WATCH(R.string.acc_watch, "refined luxury metallic wristwatch"),
    CROWN(R.string.acc_crown, "delicate royal jeweled tiara crown"),
    HEADBAND(R.string.acc_headband, "ornate luxury pearl and gold bridal hairband / headband"),
    LUXURY_BAG(R.string.acc_luxury_bag, "structured designer leather handbag matching the outfit"),
    SILK_SHAWL(R.string.acc_silk_shawl, "draped translucent champagne silk shawl scarf"),
    KHALEEJI_VEIL(R.string.acc_khaleeji_veil, "elegant traditional Gulf Khaleeji embroidered face veil (niqab/burqa-style modest fashion mask) framing the eyes"),
    MASQUERADE(R.string.acc_masquerade, "ornate luxury golden-and-black masquerade eye mask"),
}

enum class AvatarFacePrivacy(@StringRes val labelRes: Int) {
    NONE(R.string.face_privacy_none),
    PIXELATE(R.string.face_privacy_pixelate),
    BLUR(R.string.face_privacy_blur),
    ROSE(R.string.face_privacy_rose),
}

enum class PosterTemplate(@StringRes val labelRes: Int) {
    ROYAL_GOLD(R.string.poster_tpl_royal_gold),
    MINIMAL_CREAM(R.string.poster_tpl_minimal_cream),
    SPECIAL_SALE(R.string.poster_tpl_special_sale),
    BOUTIQUE_NOIR(R.string.poster_tpl_boutique_noir),
}

enum class StoryTemplate(@StringRes val labelRes: Int) {
    LUXURY_FRAME(R.string.story_tpl_luxury),
    SALE_PROMO(R.string.story_tpl_sale),
    MINIMAL_POLAROID(R.string.story_tpl_minimal),
    NEON_NIGHT(R.string.story_tpl_neon),
    BEAUTY_SALON_GLAM(R.string.story_tpl_salon),
    MAISON_CHIC(R.string.story_tpl_maison),
    AFRINOVA_PROMO(R.string.story_tpl_app_promo),
}

@Immutable
data class StoryUiState(
    val sourceBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val template: StoryTemplate = StoryTemplate.LUXURY_FRAME,
    val fitWithBlurredBg: Boolean = true,
    val showLogoBadge: Boolean = true,
    val badgeText: String = "",
    val headline: String = "",
    val subtitle: String = "",
    val priceText: String = "",
    val ctaText: String = "",
    val isExporting: Boolean = false,
    val statusMessageRes: Int? = null,
)

@Immutable
data class AvatarUiState(
    val gender: AvatarGender = AvatarGender.FEMALE,
    val bodyType: AvatarBodyType = AvatarBodyType.HOURGLASS,
    val skinTone: AvatarSkinTone = AvatarSkinTone.WHEAT,
    val wardrobePreset: AfarineshWardrobePreset = AfarineshWardrobePreset.SILK_EVENING_GOWN,
    val eyeLens: AfarineshEyeLens = AfarineshEyeLens.NATURAL_BROWN,
    val makeupStyle: AfarineshMakeupStyle = AfarineshMakeupStyle.SOFT_GLAM,
    val hairStyle: AfarineshHairStyle = AfarineshHairStyle.HOLLYWOOD_WAVES,
    val hairColor: AfarineshHairColor = AfarineshHairColor.CHESTNUT,
    val skinGlowAdjust: Float = 0f, // -1f fairer .. +1f richer bronze tan
    val silhouetteElongate: Float = 0f, // 0f natural .. +1f taller sculpted editorial
    val garmentBitmap: Bitmap? = null,
    val garmentDescription: String = "",
    val selectedAccessories: Set<AvatarAccessory> = setOf(AvatarAccessory.JEWELRY, AvatarAccessory.WATCH),
    val selectedBgPresetId: String = StudioBackgroundPresets.first().id,
    val customBgPrompt: String = "",
    val facePrivacy: AvatarFacePrivacy = AvatarFacePrivacy.NONE,
    val enablePosterMode: Boolean = true,
    val posterTemplate: PosterTemplate = PosterTemplate.ROYAL_GOLD,
    val posterBrand: String = "",
    val posterPrice: String = "",
    val posterDiscountTag: String = "",
    val posterTagline: String = "",
    val catalogOverlay: CatalogOverlaySpecs = CatalogOverlaySpecs(),
    val isGenerating: Boolean = false,
    val rawResultBitmap: Bitmap? = null,
    val finalPreviewBitmap: Bitmap? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val statusMessageRes: Int? = null,
    val isOfflineResult: Boolean = false,
    val offlineNote: String? = null,
)

fun Color.toArgbInt(): Int {
    val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
    val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}
