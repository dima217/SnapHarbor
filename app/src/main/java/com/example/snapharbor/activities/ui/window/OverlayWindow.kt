package com.example.snapharbor.activities.ui.window

import android.app.Activity
import android.view.Gravity
import android.view.WindowManager
import androidx.core.view.WindowCompat

object OverlayWindow {

    fun attachToBottom(activity: Activity) {
        WindowCompat.setDecorFitsSystemWindows(
            activity.window,
            false
        )

        activity.window.setGravity(
            Gravity.BOTTOM or Gravity.FILL_HORIZONTAL
        )

        activity.window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }
}