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

    @Test
    fun `parses real Curve Pay notification with fixed width city suffix`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "11.85€ - Turris Caspe         Barcelona",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CURVE, parsed!!.source)
        assertEquals(1185L, parsed.amountMinor)
        assertEquals("Turris Caspe", parsed.merchant)
    }

    @Test
    fun `parses real Curve Pay notification with truncated city`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "11.85€ - Turris Caspe         Barcelon...",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CURVE, parsed!!.source)
        assertEquals(1185L, parsed.amountMinor)
        assertEquals("Turris Caspe", parsed.merchant)
    }

    @Test
    fun `parses real Samsung Wallet notification for Curve Card`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.samsung.android.spay",
            title = "Curve Card",
            text = "TURRIS CASPE 11,85 €",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.SAMSUNG_PAY, parsed!!.source)
        assertEquals(1185L, parsed.amountMinor)
        assertEquals("TURRIS CASPE", parsed.merchant)
    }

    @Test
    fun `parses real Crypto com spend notification with rewards footer and Crv prefix`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "co.mona.android",
            title = "€11.85 EUR gastados en Crv*Turris Caspe",
            text = "You earned €0.30 EUR of rewards on your Crypto.com Card transaction.",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CRYPTO_COM, parsed!!.source)
        assertEquals(1185L, parsed.amountMinor)
        assertEquals("Turris Caspe", parsed.merchant)
    }

    @Test
    fun `rejects standalone Crypto com reward notification without spend`() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = "co.mona.android",
                title = "Crypto.com",
                text = "You earned €0.30 EUR of rewards.",
            ),
        )
    }

    @Test
    fun `skips generic payment prefix before amount and falls back to title merchant`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.walletnfcrel",
            title = "Panadería Sol",
            text = "Pago de 4,20 €",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.GOOGLE_WALLET, parsed!!.source)
        assertEquals(420L, parsed.amountMinor)
        assertEquals("Panadería Sol", parsed.merchant)
    }

    @Test
    fun `parses multiline Curve big text without keeping city line`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve Pay",
            text = "11.85€ - Turris Caspe\nBarcelona",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CURVE, parsed!!.source)
        assertEquals(1185L, parsed.amountMinor)
        assertEquals("Turris Caspe", parsed.merchant)
    }

    @Test
    fun `parses real Curve Pay multiline notification from screenshot with card emoji line`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Curve\n2.50€ - Benevola Pasteleri Barcelona Esp\n💳 CRO",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CURVE, parsed!!.source)
        assertEquals(250L, parsed.amountMinor)
        assertEquals("Benevola Pasteleri Barcelona", parsed.merchant)
    }

    @Test
    fun `parses real Curve Pay notification with wrapped Esp line`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Curve\n2.50€ - Benevola Pasteleri Barcelona\nEsp\n💳 CRO",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CURVE, parsed!!.source)
        assertEquals(250L, parsed.amountMinor)
        assertEquals("Benevola Pasteleri Barcelona", parsed.merchant)
    }

    @Test
    fun `parses Curve Pay notification with Curve Pay title and card line`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve Pay",
            text = "2.50€ - Benevola Pasteleri Barcelona Esp\n💳 CRO",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CURVE, parsed!!.source)
        assertEquals(250L, parsed.amountMinor)
        assertEquals("Benevola Pasteleri Barcelona", parsed.merchant)
    }

    @Test
    fun `preserves Curve Pay merchant names containing in or en prepositions`() {
        val englishPrep = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "10.64€ - Made in Spain Barcelona Esp\n💳 CRO",
        )
        assertNotNull(englishPrep)
        assertEquals(1064L, englishPrep!!.amountMinor)
        assertEquals("Made in Spain Barcelona", englishPrep.merchant)

        val spanishPrep = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "10.64€ - Restaurante en Gracia\n💳 CRO",
        )
        assertNotNull(spanishPrep)
        assertEquals(1064L, spanishPrep!!.amountMinor)
        assertEquals("Restaurante en Gracia", spanishPrep.merchant)
    }

    @Test
    fun `normalizes unicode spaces, bidi marks, dashes, pipes, leading minus and EUR suffix`() {
        val nbspAndBidi = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve\u200E",
            text = "\u200E-10.64\u00A0€\u202F–\u00A0Cafe Central | 💳 CRO",
        )
        assertNotNull(nbspAndBidi)
        assertEquals(1064L, nbspAndBidi!!.amountMinor)
        assertEquals("Cafe Central", nbspAndBidi.merchant)

        val eurPrefixSuffix = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "€10.64 EUR - Panadería Norte Esp",
        )
        assertNotNull(eurPrefixSuffix)
        assertEquals(1064L, eurPrefixSuffix!!.amountMinor)
        assertEquals("Panadería Norte", eurPrefixSuffix.merchant)

        val pipeSep = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "10.64€ | Mercado Central Barcelona Esp",
        )
        assertNotNull(pipeSep)
        assertEquals(1064L, pipeSep!!.amountMinor)
        assertEquals("Mercado Central Barcelona", pipeSep.merchant)
    }

    @Test
    fun `parses Curve Pay when amount and merchant are in title`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "2.50€ - Benevola Pasteleri Barcelona Esp",
            text = "💳 CRO",
        )

        assertNotNull(parsed)
        assertEquals(250L, parsed!!.amountMinor)
        assertEquals("Benevola Pasteleri Barcelona", parsed.merchant)
    }

    @Test
    fun `parses Curve Pay when merchant appears on a separate line after amount`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Curve\n10.64€\nBenevola Pasteleri Barcelona Esp\n💳 CRO",
        )

        assertNotNull(parsed)
        assertEquals(1064L, parsed!!.amountMinor)
        assertEquals("Benevola Pasteleri Barcelona", parsed.merchant)
    }

    @Test
    fun `preserves numeric merchant names and short merchant ending in Esp`() {
        val numericMerchant = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "10.64€ - 365 Obrador Barcelona Esp\n💳 CRO",
        )
        assertNotNull(numericMerchant)
        assertEquals(1064L, numericMerchant!!.amountMinor)
        assertEquals("365 Obrador Barcelona", numericMerchant.merchant)

        val shortEsp = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "10.64€ - Bar Esp\n💳 CRO",
        )
        assertNotNull(shortEsp)
        assertEquals(1064L, shortEsp!!.amountMinor)
        assertEquals("Bar Esp", shortEsp.merchant)
    }

    @Test
    fun `falls back to Curve and never to card emoji metadata when only amount and card exist`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Curve\n10.64€\n💳 CRO",
        )

        assertNotNull(parsed)
        assertEquals(1064L, parsed!!.amountMinor)
        assertEquals("Curve", parsed.merchant)
    }

    @Test
    fun `parses real Crypto com notification from screenshot`() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "co.mona.android",
            title = "€2.50 EUR gastados en Crv*Benevola Pasteleri",
            text = "You earned €0.07 EUR of rewards on your Crypto.com Card transaction.",
        )

        assertNotNull(parsed)
        assertEquals(PaymentNotificationSource.CRYPTO_COM, parsed!!.source)
        assertEquals(250L, parsed.amountMinor)
        assertEquals("Benevola Pasteleri", parsed.merchant)
    }
}
