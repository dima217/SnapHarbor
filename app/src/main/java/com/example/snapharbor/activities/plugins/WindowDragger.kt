package com.example.snapharbor.activities.plugins

import android.app.Activity
import android.view.MotionEvent
import android.view.View

class WindowDragger(
    private val activity: Activity,
    private val handle: View
) {
    private var startX = 0f
    private var startY = 0f

    private var windowStartX = 0
    private var windowStartY = 0

    init {
        handle.setOnTouchListener { _, event ->
            val params = activity.window.attributes

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY

                    windowStartX = params.x
                    windowStartY = params.y

                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x = windowStartX +
                            (event.rawX - startX).toInt()

                    params.y = windowStartY +
                            (event.rawY - startY).toInt()

                    activity.window.attributes = params
                    true
                }

                MotionEvent.ACTION_UP -> {
                    handle.performClick()
                    true
                }
                MotionEvent.ACTION_CANCEL -> true

                else -> false
            }
        }
    }
}
