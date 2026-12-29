package com.example.engine

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "AiImageStudio"
private const val PRIMARY_IMAGE_TIMEOUT_MS = 45_000L
private const val FALLBACK_IMAGE_TIMEOUT_MS = 35_000L

private val TRANSIENT_IMAGE_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_IMAGE_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_IMAGE_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiImageResult {
    data class Success(val bitmap: Bitmap) : AiImageResult
    data class Error(val message: String, val isQuotaOrBilling: Boolean = false) : AiImageResult
}

/**
 * Firebase AI Logic image editing & compositing service with automatic 3-model failover
 * across supported Gemini image models (separate quota buckets when available):
 *   1. gemini-nano-banana-2.1 (default fast studio quality)
 *   2. gemini-3.1-flash-lite-image (ultra-fast cost-efficient fallback)
 *   3. gemini-3-pro-image (high-fidelity pro fallback)
 *
 * Note: All Gemini image-generation models require the Firebase Blaze plan.
 */
class AiImageStudioService {

    private fun createImageModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
        )

    private val primaryModel: GenerativeModel by lazy {
        createImageModel("gemini-nano-banana-2.1")
    }

    private val flashLiteModel: GenerativeModel by lazy {
        createImageModel("gemini-3.1-flash-lite-image")
    }

    private val proModel: GenerativeModel by lazy {
        createImageModel("gemini-3-pro-image")
    }

    private val modelChain: List<Pair<String, () -> Pair<GenerativeModel, Long>>> by lazy {
        listOf(
            "gemini-nano-banana-2.1" to { primaryModel to PRIMARY_IMAGE_TIMEOUT_MS },
            "gemini-3.1-flash-lite-image" to { flashLiteModel to FALLBACK_IMAGE_TIMEOUT_MS },
            "gemini-3-pro-image" to { proModel to FALLBACK_IMAGE_TIMEOUT_MS },
        )
    }

    suspend fun replaceBackground(
        subjectBitmap: Bitmap,
        backgroundPrompt: String,
        privacyGuard: (() -> String?)? = null,
    ): AiImageResult {
        val instruction = """
            Replace ONLY the background behind the main person(s) in this photograph with the following scene:
            $backgroundPrompt.
            Keep the exact person(s), face, identity, hair, body posture, skin tone, and clothing unchanged and sharply preserved.
            Blend lighting, shadows, depth of field, and color temperature naturally so the composite looks like a single real editorial photograph with no visible cutout edges, text, or watermarks.
        """.trimIndent()

        return runImageGeneration(privacyGuard = privacyGuard) { model ->
            model.generateContent(
                content {
                    image(subjectBitmap)
                    text(instruction)
                },
            )
        }
    }

    suspend fun createWeddingMontage(
        brideBitmap: Bitmap,
        groomBitmap: Bitmap,
        scenePrompt: String,
        moodPrompt: String,
        customDetails: String,
        privacyGuard: (() -> String?)? = null,
    ): AiImageResult {
        val extra = if (customDetails.isNotBlank()) "Additional details: $customDetails." else ""
        val instruction = """
            Create a single photorealistic, high-end wedding photograph seamlessly combining the woman from the first image (as the bride) and the man from the second image (as the groom) together side by side in the same frame.
            Preserve both individuals' recognizable facial features, likeness, and natural expressions accurately.
            Dress the bride in an elegant, tasteful wedding gown with a soft bridal veil and bouquet, and dress the groom in a sharp tailored wedding tuxedo or classic dark suit with boutonniere.
            Scene: $scenePrompt
            Photography style & lighting mood: $moodPrompt
            $extra
            Ensure cohesive camera perspective, matching realistic lighting, natural shadows, crisp skin textures, and cinematic wedding photography depth of field. No text, borders, or watermarks.
        """.trimIndent()

        return runImageGeneration(privacyGuard = privacyGuard) { model ->
            model.generateContent(
                content {
                    image(brideBitmap)
                    image(groomBitmap)
                    text(instruction)
                },
            )
        }
    }

    suspend fun generateAvatarTryOn(
        genderPrompt: String,
        bodyTypePrompt: String,
        skinTonePrompt: String,
        garmentBitmap: Bitmap?,
        garmentDescription: String,
        accessoriesPrompt: String,
        backgroundPrompt: String,
        facePrivacyNote: String,
        beautyStylingPrompt: String = "",
        usesCatalogMannequin: Boolean = false,
        privacyGuard: (() -> String?)? = null,
    ): AiImageResult {
        val garmentInstruction = if (garmentBitmap != null) {
            if (usesCatalogMannequin) {
                "Display the exact garment shown in the provided product photo on a minimalist invisible headless ghost mannequin or luxury flat-lay display, preserving its cut, fabric texture, colors, lace or trim, and stitching faithfully." +
                    if (garmentDescription.isNotBlank()) " Product notes: $garmentDescription." else ""
            } else {
                "Dress the model in the exact outfit/garment shown in the provided clothing photo, preserving its cut, fabric texture, colors, and pattern faithfully." +
                    if (garmentDescription.isNotBlank()) " Outfit notes: $garmentDescription." else ""
            }
        } else if (garmentDescription.isNotBlank()) {
            if (usesCatalogMannequin) {
                "Showcase this commercial product: $garmentDescription."
            } else {
                "Dress the model in: $garmentDescription."
            }
        } else {
            "Dress the model in stylish, modest contemporary high-fashion editorial clothing."
        }

        val accessoriesInstruction = if (accessoriesPrompt.isNotBlank()) {
            if (usesCatalogMannequin) {
                "Companion boutique styling props arranged beside the display: $accessoriesPrompt."
            } else {
                "Accessories worn naturally: $accessoriesPrompt."
            }
        } else {
            ""
        }

        val stylingBlock = if (!usesCatalogMannequin && beautyStylingPrompt.isNotBlank()) {
            "Beauty & styling direction: $beautyStylingPrompt"
        } else {
            ""
        }

        val instruction = if (usesCatalogMannequin) {
            """
            Generate a high-end commercial e-commerce boutique catalog photograph featuring NO live human skin or nudity — strictly using an invisible headless ghost mannequin, minimalist neutral matte store mannequin form, or refined silk flat-lay showcase.
            $garmentInstruction
            $accessoriesInstruction
            Background setting: $backgroundPrompt.
            Lighting & quality: soft luxury retail showroom lighting, crisp fabric detail, clean refined presentation suitable for commercial store posters, Instagram Stories, and Telegram catalogs. No explicit content, no text, no labels, no watermarks, no borders.
            """.trimIndent()
        } else {
            """
            Generate a full-body high-fashion editorial e-commerce studio photograph of a photorealistic human AI fashion avatar: $genderPrompt with $bodyTypePrompt and $skinTonePrompt.
            $stylingBlock
            $garmentInstruction
            $accessoriesInstruction
            Background setting: $backgroundPrompt.
            $facePrivacyNote
            Pose: confident natural full-length modeling pose showcasing the outfit and accessories clearly from head to toe, fully clothed and tasteful.
            Ultra-crisp realistic photography, natural lighting matching the background, accurate fabric drape, luxury magazine lookbook quality. No text, labels, watermarks, or borders.
            """.trimIndent()
        }

        return runImageGeneration(privacyGuard = privacyGuard) { model ->
            model.generateContent(
                content {
                    if (garmentBitmap != null) {
                        image(garmentBitmap)
                    }
                    text(instruction)
                },
            )
        }
    }

    private fun isTransientOrQuotaFailure(e: Exception): Boolean {
        if (e is QuotaExceededException) return true
        val msg = e.message.orEmpty().lowercase()
        if ("app check" in msg || NON_TRANSIENT_IMAGE_STATUS_REGEX.containsMatchIn(msg)) return false
        return TRANSIENT_IMAGE_STATUS_REGEX.containsMatchIn(msg) ||
            TRANSIENT_IMAGE_PHRASES.any { it in msg }
    }

    private suspend fun runImageGeneration(
        privacyGuard: (() -> String?)? = null,
        request: suspend (GenerativeModel) -> com.google.firebase.ai.type.GenerateContentResponse,
    ): AiImageResult {
        var lastError: AiImageResult.Error? = null

        for ((modelName, provider) in modelChain) {
            val blockedReason = privacyGuard?.invoke()
            if (blockedReason != null) {
                return AiImageResult.Error(blockedReason)
            }
            val (model, timeoutMs) = provider()
            try {
                val response = withTimeout(timeoutMs) {
                    request(model)
                }
                val generatedBitmap = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image

                if (generatedBitmap != null) {
                    return AiImageResult.Success(generatedBitmap)
                }

                val textNote = response.text?.takeIf { it.isNotBlank() }
                lastError = AiImageResult.Error(
                    textNote ?: "مدل هوش مصنوعی تصویری برنگرداند. لطفاً دوباره امتحان کنید.",
                )
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Image model $modelName timed out after ${timeoutMs}ms; trying next fallback", e)
                lastError = AiImageResult.Error("زمان پردازش تصویر تمام شد. لطفاً دوباره تلاش کنید.")
            } catch (e: QuotaExceededException) {
                Log.w(TAG, "Quota exceeded on $modelName; trying next fallback model", e)
                lastError = AiImageResult.Error(
                    "سهمیه تولید تصویر هر ۳ مدل پر شده یا پروژه Firebase نیاز به فعال‌سازی پلن Blaze دارد.",
                    isQuotaOrBilling = true,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed on $modelName", e)
                val rawMsg = e.localizedMessage ?: "خطای نامشخص در ارتباط با هوش مصنوعی"
                val isBilling = rawMsg.contains("billing", ignoreCase = true) ||
                    rawMsg.contains("blaze", ignoreCase = true)
                val isQuota = isBilling ||
                    rawMsg.contains("quota", ignoreCase = true) ||
                    rawMsg.contains("429")
                lastError = AiImageResult.Error(
                    if (isQuota) {
                        "سهمیه یا پلن Blaze در پروژه Firebase برای تولید تصویر لازم است ($rawMsg)"
                    } else {
                        rawMsg
                    },
                    isQuotaOrBilling = isQuota,
                )
                if (!isTransientOrQuotaFailure(e)) {
                    return lastError
                }
            }
        }

        return lastError ?: AiImageResult.Error(
            "تولید تصویر ناموفق بود. لطفاً اتصال اینترنت و پلن Firebase Blaze را بررسی کنید.",
            isQuotaOrBilling = true,
        )
    }
}
