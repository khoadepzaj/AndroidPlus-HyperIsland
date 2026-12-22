package com.d4viddf.hyperbridge.service.translators

import com.d4viddf.hyperbridge.models.NotificationType
import org.junit.Assert.*
import org.junit.Test

class NativePromotionPolicyTest {
    @Test fun messagesAndAmbientNotificationsAreNotPromoted() {
        listOf(NotificationType.MESSAGE, NotificationType.STANDARD, NotificationType.MEDIA).forEach {
            assertFalse(NativePromotionPolicy.isEligible(it, true))
        }
    }

    @Test fun ongoingNavigationIsEligibleButCompletedNavigationIsNot() {
        assertTrue(NativePromotionPolicy.isEligible(NotificationType.NAVIGATION, true))
        assertFalse(NativePromotionPolicy.isEligible(NotificationType.NAVIGATION, false))
    }
}
