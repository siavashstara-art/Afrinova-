package com.example.offline.models

import android.graphics.RectF
import androidx.annotation.DrawableRes
import com.example.model.BusinessPersona

/**
 * Immutable normalized rectangle in [0f, 1f] coordinates.
 * Never exposes a shared mutable Android [RectF].
 */
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun validate(slotId: String): List<String> {
        val errors = mutableListOf<String>()
        if (left !in 0f..1f || top !in 0f..1f || right !in 0f..1f || bottom !in 0f..1f) {
            errors += "Slot '$slotId' coordinates must be within [0f, 1f]."
        }
        if (right <= left) errors += "Slot '$slotId' right ($right) must be greater than left ($left)."
        if (bottom <= top) errors += "Slot '$slotId' bottom ($bottom) must be greater than top ($top)."
        return errors
    }

    fun toPixelRectF(widthPx: Int, heightPx: Int): RectF = RectF(
        left * widthPx,
        top * heightPx,
        right * widthPx,
        bottom * heightPx,
    )
}

data class SceneSlot(
    val id: String,
    val labelFa: String,
    val bounds: NormalizedRect,
    val rotationDegrees: Float = 0f,
    val zIndex: Int = 0,
)

data class SceneTemplate(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val persona: BusinessPersona,
    val backgroundAssetPath: String? = null,
    @DrawableRes val backgroundDrawableRes: Int? = null,
    val slots: List<SceneSlot> = emptyList(),
    val isLegacyPreserved: Boolean = false,
) {
    fun validate(): List<String> {
        val errors = mutableListOf<String>()
        if (id.isBlank()) errors += "Template id must not be blank."
        if (titleFa.isBlank()) errors += "Template '$id' title must not be blank."
        val slotIds = mutableSetOf<String>()
        slots.forEach { slot ->
            if (!slotIds.add(slot.id)) {
                errors += "Template '$id' contains duplicate slot id '${slot.id}'."
            }
            errors += slot.bounds.validate(slot.id)
        }
        return errors
    }
}
