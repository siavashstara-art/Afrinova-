package com.example

import com.example.engine.IranPhoneUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IranPhoneUtilsTest {

    @Test
    fun `normalizes standard Iranian mobile formats to E164`() {
        assertEquals("+989123456789", IranPhoneUtils.normalizeToE164("09123456789"))
        assertEquals("+989123456789", IranPhoneUtils.normalizeToE164("9123456789"))
        assertEquals("+989123456789", IranPhoneUtils.normalizeToE164("+989123456789"))
        assertEquals("+989123456789", IranPhoneUtils.normalizeToE164("00989123456789"))
        assertEquals("+989123456789", IranPhoneUtils.normalizeToE164("989123456789"))
    }

    @Test
    fun `normalizes Persian and Arabic digits with spaces and dashes`() {
        assertEquals("+989351234567", IranPhoneUtils.normalizeToE164("۰۹۳۵ ۱۲۳ ۴۵۶۷"))
        assertEquals("+989351234567", IranPhoneUtils.normalizeToE164("+۹۸-۹۳۵-۱۲۳-۴۵۶۷"))
        assertEquals("+989123456789", IranPhoneUtils.normalizeToE164("٠٩١٢٣٤٥٦٧٨٩"))
    }

    @Test
    fun `rejects invalid Iranian mobile numbers`() {
        assertNull(IranPhoneUtils.normalizeToE164(""))
        assertNull(IranPhoneUtils.normalizeToE164("02188887777")) // landline
        assertNull(IranPhoneUtils.normalizeToE164("0912345"))     // too short
        assertNull(IranPhoneUtils.normalizeToE164("091234567890")) // too long
        assertNull(IranPhoneUtils.normalizeToE164("+14155551234")) // non-Iran
    }
}
