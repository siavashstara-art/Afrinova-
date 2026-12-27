package com.example

import com.example.model.StudioTab
import com.example.offline.models.PrivacyMode
import com.example.offline.privacy.ConsentState
import com.example.viewmodel.AssistantBlockReason
import com.example.viewmodel.GuideAssistantJsonParser
import com.example.viewmodel.GuideAssistantPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuideAssistantTest {

    @Test
    fun `policy blocks full offline missing consent and no network cleanly`() {
        assertEquals(
            AssistantBlockReason.PRIVACY_FULL_OFFLINE,
            GuideAssistantPolicy.evaluate(
                privacyMode = PrivacyMode.FULL_OFFLINE,
                isNetworkAvailable = true,
                consent = ConsentState(allowCloudTextUpload = true),
            ),
        )
        assertEquals(
            AssistantBlockReason.MISSING_CONSENT,
            GuideAssistantPolicy.evaluate(
                privacyMode = PrivacyMode.HYBRID,
                isNetworkAvailable = true,
                consent = ConsentState(allowCloudTextUpload = false),
            ),
        )
        assertEquals(
            AssistantBlockReason.NO_NETWORK,
            GuideAssistantPolicy.evaluate(
                privacyMode = PrivacyMode.FULL_ONLINE,
                isNetworkAvailable = false,
                consent = ConsentState(allowCloudTextUpload = true),
            ),
        )
        assertEquals(
            AssistantBlockReason.NONE,
            GuideAssistantPolicy.evaluate(
                privacyMode = PrivacyMode.HYBRID,
                isNetworkAvailable = true,
                consent = ConsentState(allowCloudTextUpload = true),
            ),
        )
    }

    @Test
    fun `json parser extracts structured advice and safe tab recommendation`() {
        val raw = """
            {
              "summary": "برای حفظ حریم خصوصی مشتری، از استودیوی عکس استفاده کنید.",
              "steps": ["عکس را وارد کنید", "حالت بلر را بزنید", "خروجی بگیرید"],
              "recommendedTab": "PHOTO",
              "privacyTip": "این ابزار کاملاً آفلاین است.",
              "quickActionLabel": "باز کردن استودیوی عکس"
            }
        """.trimIndent()
        val parsed = GuideAssistantJsonParser.parse(raw)
        assertNotNull(parsed)
        assertEquals(StudioTab.PHOTO, parsed!!.recommendedTab)
        assertEquals(3, parsed.steps.size)
        assertTrue(parsed.privacyTip.contains("آفلاین"))
    }

    @Test
    fun `json parser handles invalid tab and malformed json safely`() {
        val unknownTabJson = """{"summary":"پیشنهاد","steps":[],"recommendedTab":"UNKNOWN","privacyTip":"","quickActionLabel":""}"""
        val parsed = GuideAssistantJsonParser.parse(unknownTabJson)
        assertNotNull(parsed)
        assertNull(parsed!!.recommendedTab)

        assertNull(GuideAssistantJsonParser.parse(""))
        assertNull(GuideAssistantJsonParser.parse("{bad json"))
    }
}
