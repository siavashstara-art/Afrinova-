package com.example.offline.fashion

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.AvatarBodyType
import com.example.model.AvatarSkinTone
import com.example.offline.image.LayerCompositor
import com.example.offline.models.EngineOutcome
import com.example.offline.models.LayerSpec

/**
 * Simple **layer-based** offline avatar compositor.
 * Explicitly NOT AI Virtual Try-On, cloth deformation, landmark detection, or auto warp.
 */
data class FashionAvatarRequest(
    val outputWidth: Int,
    val outputHeight: Int,
    val baseAvatar: Bitmap,
    val bodyType: AvatarBodyType = AvatarBodyType.FIT,
    val skinTone: AvatarSkinTone = AvatarSkinTone.WHEAT,
    val background: Bitmap? = null,
    val backgroundColor: Int = Color.parseColor("#141418"),
    val garment: Bitmap? = null,
    val garmentMask: Bitmap? = null,
    val garmentOffsetY: Float = 0f,
    val garmentScale: Float = 1f,
    val accessories: List<LayerSpec> = emptyList(),
)

data class FashionAvatarRenderResult(
    val bitmap: Bitmap,
    val bodyTypeUsed: AvatarBodyType,
    val skinToneUsed: AvatarSkinTone,
    val isGenerativeAi: Boolean = false,
)

object OfflineFashionAvatar {

    suspend fun renderLayeredAvatar(
        request: FashionAvatarRequest,
    ): EngineOutcome<FashionAvatarRenderResult> {
        val orderedLayers = buildList {
            add(
                LayerSpec(
                    id = "base_avatar",
                    bitmap = request.baseAvatar,
                    scale = 1f,
                    alpha = 1f,
                ),
            )
            if (request.garment != null) {
                add(
                    LayerSpec(
                        id = "garment_layer",
                        bitmap = request.garment,
                        maskBitmap = request.garmentMask,
                        translateY = request.garmentOffsetY,
                        scale = request.garmentScale,
                        alpha = 1f,
                    ),
                )
            }
            addAll(request.accessories)
        }

        return when (
            val composite = LayerCompositor.compose(
                outputWidth = request.outputWidth,
                outputHeight = request.outputHeight,
                background = request.background,
                backgroundColor = request.backgroundColor,
                layers = orderedLayers,
            )
        ) {
            is EngineOutcome.Success -> EngineOutcome.Success(
                value = FashionAvatarRenderResult(
                    bitmap = composite.value,
                    bodyTypeUsed = request.bodyType,
                    skinToneUsed = request.skinTone,
                    isGenerativeAi = false,
                ),
                engineUsed = composite.engineUsed,
                warnings = composite.warnings,
            )
            is EngineOutcome.FallbackSuccess -> EngineOutcome.FallbackSuccess(
                value = FashionAvatarRenderResult(
                    bitmap = composite.value,
                    bodyTypeUsed = request.bodyType,
                    skinToneUsed = request.skinTone,
                    isGenerativeAi = false,
                ),
                engineUsed = composite.engineUsed,
                fallbackFrom = composite.fallbackFrom,
                reason = composite.reason,
            )
            is EngineOutcome.Failure -> composite
            EngineOutcome.Cancelled -> EngineOutcome.Cancelled
        }
    }
}
