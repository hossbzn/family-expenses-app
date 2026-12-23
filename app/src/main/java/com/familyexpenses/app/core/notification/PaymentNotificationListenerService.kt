package com.familyexpenses.app.core.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.familyexpenses.app.core.model.PaymentNotificationSource
import com.familyexpenses.app.domain.usecase.ProcessPaymentNotificationUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PaymentNotificationListenerService : NotificationListenerService() {

    @Inject
    lateinit var processPaymentNotificationUseCase: ProcessPaymentNotificationUseCase

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.isOngoing) return
        val packageName = sbn.packageName ?: return
        if (PaymentNotificationSource.fromPackageName(packageName) == null) return

        val notification = sbn.notification ?: return
        if (NotificationPayloadExtractor.isGroupSummary(notification)) return
        val payload = NotificationPayloadExtractor.extract(notification)
        val postedAt = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        serviceScope.launch {
            runCatching {
                processPaymentNotificationUseCase(
                    packageName = packageName,
                    title = payload.title,
                    text = payload.text,
                    detectedAt = postedAt,
                )
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
