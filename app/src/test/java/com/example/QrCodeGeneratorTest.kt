package com.example

import com.example.model.StorefrontProfile
import com.example.offline.qr.QrCodeGenerator
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeGeneratorTest {

    @Test
    fun buildStorefrontQrPayload_prefersInstagramUrl() {
        val profile = StorefrontProfile(
            storeName = "مزون رویال",
            instagramHandle = "@royal_mezon",
            telegramChannel = "@royal_tg",
        )
        assertEquals("https://instagram.com/royal_mezon", QrCodeGenerator.buildStorefrontQrPayload(profile))
    }

    @Test
    fun buildStorefrontQrPayload_fallsBackToTelegramUrl() {
        val profile = StorefrontProfile(
            storeName = "سالن نور",
            telegramChannel = "@noor_salon",
        )
        assertEquals("https://t.me/noor_salon", QrCodeGenerator.buildStorefrontQrPayload(profile))
    }

    @Test
    fun buildStorefrontQrPayload_fallsBackToContactCardOrAppLabel() {
        val profileWithAddress = StorefrontProfile(storeName = "بوتیک مهر", address = "تهران")
        val payload = QrCodeGenerator.buildStorefrontQrPayload(profileWithAddress)
        assertTrue(payload.contains("بوتیک مهر"))
        assertTrue(payload.contains("تهران"))

        val emptyPayload = QrCodeGenerator.buildStorefrontQrPayload(StorefrontProfile())
        assertTrue(emptyPayload.isNotBlank())
    }

    @Test
    fun encodeBitMatrix_decodesBackToExactUrl() {
        val expected = "https://instagram.com/afrinova_studio"
        val matrix = QrCodeGenerator.encodeBitMatrix(expected, 256)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            if (matrix.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val decoded = QRCodeReader().decode(binaryBitmap).text
        assertEquals(expected, decoded)
    }

    @Test
    fun encodeBitMatrix_decodesPersianUtf8Payload() {
        val expected = "✨ سالن عروس آفرینُوا • تهران"
        val matrix = QrCodeGenerator.encodeBitMatrix(expected, 300)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            if (matrix.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val decoded = QRCodeReader().decode(binaryBitmap).text
        assertEquals(expected, decoded)
    }
}
