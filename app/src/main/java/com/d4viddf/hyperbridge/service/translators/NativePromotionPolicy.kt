package com.d4viddf.hyperbridge.service.translators

import com.d4viddf.hyperbridge.models.NotificationType

/** Android+ modification: only ongoing task categories qualify for Android live promotion. */
object NativePromotionPolicy {
    fun isEligible(type: NotificationType, ongoing: Boolean): Boolean =
        ongoing && type in setOf(
            NotificationType.PROGRESS, NotificationType.DOWNLOAD,
            NotificationType.NAVIGATION, NotificationType.CALL, NotificationType.TIMER
        )
}
