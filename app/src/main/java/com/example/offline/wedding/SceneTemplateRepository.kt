package com.example.offline.wedding

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.example.R
import com.example.model.BusinessPersona
import com.example.model.WeddingMood
import com.example.model.WeddingScene
import com.example.offline.image.ColorGradeParams
import com.example.offline.image.ColorGradingEngine
import com.example.offline.image.LayerCompositor
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.LayerSpec
import com.example.offline.models.LightDir
import com.example.offline.models.NormalizedRect
import com.example.offline.models.SceneSlot
import com.example.offline.models.SceneTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

class SceneTemplateRepository(
    initialCustomTemplates: List<SceneTemplate> = emptyList(),
) {
    private val builtInTemplates: List<SceneTemplate> = listOf(
        SceneTemplate(
            id = "legacy_wedding_${WeddingScene.WEDDING_CAR.name.lowercase()}",
            titleFa = "ماشین عروس (قالب پایه)",
            descriptionFa = "جایگاه مرجع عروس و داماد در کنار ماشین عروس — حفظ‌شده از WeddingScene موجود.",
            persona = BusinessPersona.WEDDING_ATELIER,
            backgroundDrawableRes = R.drawable.img_sample_studio_1_1798062090117,
            slots = listOf(
                SceneSlot("bride", "عروس", NormalizedRect(0.08f, 0.14f, 0.49f, 0.88f), zIndex = 1),
                SceneSlot("groom", "داماد", NormalizedRect(0.51f, 0.14f, 0.92f, 0.88f), zIndex = 1),
            ),
            isLegacyPreserved = true,
        ),
        SceneTemplate(
            id = "legacy_wedding_${WeddingScene.HALL_ENTRANCE.name.lowercase()}",
            titleFa = "ورود به تالار (قالب پایه)",
            descriptionFa = "جایگاه مرجع ورود عروس و داماد — حفظ‌شده از WeddingScene موجود.",
            persona = BusinessPersona.WEDDING_ATELIER,
            backgroundDrawableRes = R.drawable.img_sample_studio_2_1798062090522,
            slots = listOf(
                SceneSlot("bride", "عروس", NormalizedRect(0.08f, 0.12f, 0.49f, 0.90f), zIndex = 1),
                SceneSlot("groom", "داماد", NormalizedRect(0.51f, 0.12f, 0.92f, 0.90f), zIndex = 1),
            ),
            isLegacyPreserved = true,
        ),
        SceneTemplate(
            id = "legacy_wedding_${WeddingScene.SLOW_DANCE.name.lowercase()}",
            titleFa = "رقص دونفره (قالب پایه)",
            descriptionFa = "جایگاه مرجع رقص دو‌نفره — حفظ‌شده از WeddingScene موجود.",
            persona = BusinessPersona.WEDDING_ATELIER,
            backgroundDrawableRes = R.drawable.img_sample_studio_1_1798062090117,
            slots = listOf(
                SceneSlot("bride", "عروس", NormalizedRect(0.10f, 0.14f, 0.50f, 0.90f), zIndex = 1),
                SceneSlot("groom", "داماد", NormalizedRect(0.50f, 0.14f, 0.90f, 0.90f), zIndex = 1),
            ),
            isLegacyPreserved = true,
        ),
    )

    private val templatesById: LinkedHashMap<String, SceneTemplate> = linkedMapOf()

    init {
        builtInTemplates.forEach { templatesById[it.id] = it }
        initialCustomTemplates.forEach { register(it) }
    }

    fun getAll(): List<SceneTemplate> = templatesById.values.toList()

    fun getById(id: String): SceneTemplate? = templatesById[id]

    fun getForWeddingScene(scene: WeddingScene): SceneTemplate? =
        getById("legacy_wedding_${scene.name.lowercase()}")

    fun getForPersona(persona: BusinessPersona): List<SceneTemplate> =
        templatesById.values.filter { it.persona == persona }

    fun register(template: SceneTemplate): Result<SceneTemplate> {
        val errors = template.validate()
        if (errors.isNotEmpty()) {
            return Result.failure(IllegalArgumentException(errors.joinToString(" | ")))
        }
        if (templatesById.containsKey(template.id)) {
            return Result.failure(IllegalStateException("شناسه قالب '${template.id}' تکراری است."))
        }
        templatesById[template.id] = template
        return Result.success(template)
    }

    fun hasValidBackgroundAsset(context: Context, template: SceneTemplate): Boolean {
        val assetPath = template.backgroundAssetPath ?: return template.backgroundDrawableRes != null
        if (assetPath.isBlank()) return false
        return try {
            context.assets.open(assetPath).use { true }
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Real offline layered wedding collage compositor (NOT photorealistic generative AI).
 * Places bride and groom cleanly onto the selected [SceneTemplate] with scene color-tone grading.
 */
object OfflineWeddingCompositor {
    private val repository = SceneTemplateRepository()

    suspend fun composeLayeredMontage(
        context: Context,
        brideBitmap: Bitmap,
        groomBitmap: Bitmap,
        scene: WeddingScene,
        mood: WeddingMood,
        outputWidth: Int = 960,
        outputHeight: Int = 1200,
    ): EngineOutcome<Bitmap> = withContext(Dispatchers.Default) {
        val template = repository.getForWeddingScene(scene)
            ?: return@withContext EngineOutcome.Failure(
                EngineFailureReason.ASSET_NOT_FOUND,
                "قالب آفلاین برای این صحنه یافت نشد.",
            )

        var bgBitmap: Bitmap? = null
        var graded: Bitmap? = null
        try {
            val resId = template.backgroundDrawableRes
            if (resId != null) {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                bgBitmap = BitmapFactory.decodeResource(context.resources, resId, opts)
            }

            val brideRect = template.slots.firstOrNull { it.id == "bride" }?.bounds?.toPixelRectF(outputWidth, outputHeight)
            val groomRect = template.slots.firstOrNull { it.id == "groom" }?.bounds?.toPixelRectF(outputWidth, outputHeight)

            val layers = buildList {
                if (brideRect != null) {
                    val scale = min(brideRect.width() / brideBitmap.width.coerceAtLeast(1), brideRect.height() / brideBitmap.height.coerceAtLeast(1))
                    add(
                        LayerSpec(
                            id = "bride",
                            bitmap = brideBitmap,
                            translateX = brideRect.centerX() - brideBitmap.width * 0.5f,
                            translateY = brideRect.centerY() - brideBitmap.height * 0.5f,
                            scale = scale,
                            alpha = 0.98f,
                        ),
                    )
                }
                if (groomRect != null) {
                    val scale = min(groomRect.width() / groomBitmap.width.coerceAtLeast(1), groomRect.height() / groomBitmap.height.coerceAtLeast(1))
                    add(
                        LayerSpec(
                            id = "groom",
                            bitmap = groomBitmap,
                            translateX = groomRect.centerX() - groomBitmap.width * 0.5f,
                            translateY = groomRect.centerY() - groomBitmap.height * 0.5f,
                            scale = scale,
                            alpha = 0.98f,
                        ),
                    )
                }
            }

            val compositeOutcome = LayerCompositor.compose(
                outputWidth = outputWidth,
                outputHeight = outputHeight,
                background = bgBitmap,
                backgroundColor = Color.parseColor("#18151C"),
                layers = layers,
            )
            if (compositeOutcome !is EngineOutcome.Success) {
                return@withContext compositeOutcome
            }

            val tone = when (mood) {
                WeddingMood.CLASSIC_WARM -> LightDir.SOFT_ROSE
                WeddingMood.CINEMATIC_GOLD -> LightDir.WARM_GOLDEN
                WeddingMood.MODERN_BRIGHT -> LightDir.COOL_STUDIO
            }
            val gradeOutcome = ColorGradingEngine.applyGrade(
                source = compositeOutcome.value,
                params = ColorGradeParams(
                    warmth = if (mood == WeddingMood.CINEMATIC_GOLD) 0.18f else 0.05f,
                    contrast = 0.08f,
                    sceneTone = tone,
                    sceneToneStrength = 0.45f,
                ),
            )
            if (gradeOutcome is EngineOutcome.Success) {
                graded = gradeOutcome.value
                if (!compositeOutcome.value.isRecycled) compositeOutcome.value.recycle()
                EngineOutcome.Success(graded, EngineKind.LOCAL_OFFLINE)
            } else {
                compositeOutcome
            }
        } catch (e: Exception) {
            graded?.let { if (!it.isRecycled) it.recycle() }
            EngineOutcome.Failure(
                EngineFailureReason.PROCESSING_FAILED,
                "خطا در ساخت مونتاژ لایه‌ای آفلاین: ${e.message ?: "نامشخص"}",
                e,
            )
        } finally {
            bgBitmap?.let { if (!it.isRecycled) it.recycle() }
        }
    }
}
