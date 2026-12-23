package com.familyexpenses.app.core.notification

import android.app.Notification
import android.content.Context
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.familyexpenses.app.domain.usecase.PaymentNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotificationPayloadExtractorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `isGroupSummary detects FLAG_GROUP_SUMMARY accurately`() {
        val summaryNotification = NotificationCompat.Builder(context, "test")
            .setContentTitle("Curve")
            .setContentText("2 pagos")
            .setGroupSummary(true)
            .build()
        val normalNotification = NotificationCompat.Builder(context, "test")
            .setContentTitle("Curve")
            .setContentText("2.50€ - Benevola Pasteleri Barcelona Esp")
            .build()

        assertTrue(NotificationPayloadExtractor.isGroupSummary(summaryNotification))
        assertFalse(NotificationPayloadExtractor.isGroupSummary(normalNotification))
    }

    @Test
    fun `falls back to EXTRA_TEXT when EXTRA_BIG_TEXT is blank`() {
        val notification = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Curve")
                putCharSequence(Notification.EXTRA_BIG_TEXT, "   ")
                putCharSequence(Notification.EXTRA_TEXT, "2.50€ - Benevola Pasteleri Barcelona Esp")
            }
        }

        val payload = NotificationPayloadExtractor.extract(notification)
        assertEquals("Curve", payload.title)
        assertEquals("2.50€ - Benevola Pasteleri Barcelona Esp", payload.text)
    }

    @Test
    fun `preserves distinct EXTRA_BIG_TEXT and EXTRA_TEXT without duplicating contained text`() {
        val distinct = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Curve")
                putCharSequence(Notification.EXTRA_BIG_TEXT, "2.50€ - Benevola Pasteleri Barcelona Esp")
                putCharSequence(Notification.EXTRA_TEXT, "💳 CRO")
            }
        }
        val distinctPayload = NotificationPayloadExtractor.extract(distinct)
        assertEquals("2.50€ - Benevola Pasteleri Barcelona Esp\n💳 CRO", distinctPayload.text)

        val duplicated = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Curve")
                putCharSequence(Notification.EXTRA_BIG_TEXT, "Curve\n2.50€ - Benevola Pasteleri Barcelona Esp\n💳 CRO")
                putCharSequence(Notification.EXTRA_TEXT, "2.50€ - Benevola Pasteleri Barcelona Esp")
            }
        }
        val duplicatedPayload = NotificationPayloadExtractor.extract(duplicated)
        assertEquals("Curve\n2.50€ - Benevola Pasteleri Barcelona Esp\n💳 CRO", duplicatedPayload.text)
    }

    @Test
    fun `extracts InboxStyle EXTRA_TEXT_LINES and parses into Curve merchant`() {
        val notification = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Curve Pay")
                putCharSequenceArray(
                    Notification.EXTRA_TEXT_LINES,
                    arrayOf(
                        "Curve",
                        "2.50€ - Benevola Pasteleri Barcelona Esp",
                        "💳 CRO",
                    ),
                )
            }
        }

        val payload = NotificationPayloadExtractor.extract(notification)
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.imaginecurve.curve.prd",
            title = payload.title,
            text = payload.text,
        )

        assertNotNull(parsed)
        assertEquals(250L, parsed!!.amountMinor)
        assertEquals("Benevola Pasteleri Barcelona", parsed.merchant)
    }

    @Test
    fun `prefers EXTRA_TITLE_BIG when it contains more detail than EXTRA_TITLE`() {
        val notification = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Curve")
                putCharSequence(Notification.EXTRA_TITLE_BIG, "Curve Pay")
                putCharSequence(Notification.EXTRA_TEXT, "2.50€ - Benevola Pasteleri Barcelona Esp")
            }
        }

        val payload = NotificationPayloadExtractor.extract(notification)
        assertEquals("Curve Pay", payload.title)
    }
}
