package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.PaymentNotificationSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentNotificationParserTest {

    @Test
    fun `parses Curve notification in Spanish`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Has pagado 14,50 € en Mercadona con Visa •••• 1234",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CURVE, parsed!!.source)
        assertEquals(1450L, parsed.amountMinor)
        assertEquals("Mercadona", parsed.merchant)
    }

    @Test
    fun `parses Samsung Pay notification`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.samsung.android.spay",
            title = "Samsung Pay",
            text = "Pago realizado de 1.234,50 € en Ikea",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.SAMSUNG_PAY, parsed!!.source)
        assertEquals(123450L, parsed.amountMinor)
        assertEquals("Ikea", parsed.merchant)
    }

    @Test
    fun `parses Google Wallet notification with merchant in title`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.walletnfcrel",
            title = "Cafetería Central",
            text = "8,90 € con Mastercard •••• 4321",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.GOOGLE_WALLET, parsed!!.source)
        assertEquals(890L, parsed.amountMinor)
        assertEquals("Cafetería Central", parsed.merchant)
    }

    @Test
    fun `parses Crypto com notification in English`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "co.mona.android",
            title = "Crypto.com",
            text = "Visa Card Transaction: €12.40 at Amazon",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CRYPTO_COM, parsed!!.source)
        assertEquals(1240L, parsed.amountMinor)
        assertEquals("Amazon", parsed.merchant)
    }

    @Test
    fun `rejects non purchase notifications such as declined, refund, or OTP`() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = "com.imaginecurve.curve.prd",
                title = "Curve",
                text = "Pago rechazado de 14,50 € en Mercadona",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = "co.mona.android",
                title = "Crypto.com",
                text = "Refund of €12.40 from Amazon",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = "com.google.android.apps.walletnfcrel",
                title = "Google Wallet",
                text = "Tu código de verificación es 123456",
            ),
        )
    }

    @Test
    fun `rejects non EUR currencies and unknown packages`() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = "co.mona.android",
                title = "Crypto.com",
                text = "Card purchase of $19.99 at Apple",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = "com.whatsapp",
                title = "Amigo",
                text = "Me debes 10,00 €",
            ),
        )
    }
}
