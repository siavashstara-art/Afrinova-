package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.AparatPromoExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "fa")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AparatPromoExporterTest {

    @Test
    fun `aparat promo banner renders crisp 16x9 Full HD 1920x1080 non-blank bitmap`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bmp = AparatPromoExporter.renderBannerBitmap(context)
        try {
            assertEquals(1920, bmp.width)
            assertEquals(1080, bmp.height)
            // Verify rich visual variance (not a blank solid frame)
            val corner = bmp.getPixel(16, 16)
            var varied = 0
            for (y in 0 until bmp.height step 24) {
                for (x in 0 until bmp.width step 24) {
                    if (bmp.getPixel(x, y) != corner) varied++
                }
            }
            assertTrue("Rendered Aparat ad banner should contain rich visual elements", varied > 150)
        } finally {
            bmp.recycle()
        }
    }
}
