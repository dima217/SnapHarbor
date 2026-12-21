package com.example.snapharbor.activities.ui.animations

import android.app.Activity
import android.os.Build
import androidx.annotation.AnimRes

fun Activity.finishWithExitAnimation(
    @AnimRes exitAnimation: Int,
    removeTask: Boolean = false
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(
            Activity.OVERRIDE_TRANSITION_CLOSE,
            0,
            exitAnimation
        )

        if (removeTask) finishAndRemoveTask() else finish()

    } else {
        if (removeTask) finishAndRemoveTask() else finish()

        @Suppress("DEPRECATION")
        overridePendingTransition(0, exitAnimation)
    }
}