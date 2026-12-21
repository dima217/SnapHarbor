package com.example.snapharbor.activities.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.max

class SwipeDismissLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    var dismissTarget: View? = null
    var onDismiss: (() -> Unit)? = null
    private var onDragProgress: ((Float) -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val dismissDistance = 140 * resources.displayMetrics.density

    private var startX = 0f
    private var startY = 0f
    private var dragging = false
    private var trackingPanel = false
    private var dismissing = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val screenWidth = resources.displayMetrics.widthPixels
        val widthSpec = MeasureSpec.makeMeasureSpec(screenWidth, MeasureSpec.EXACTLY)
        super.onMeasure(widthSpec, heightMeasureSpec)
        val target = dismissTarget ?: getChildAt(0) ?: return
        val maxHeight = (resources.displayMetrics.heightPixels * 0.72f).toInt()
        val heightSpec = if (target.measuredHeight > maxHeight) {
            MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.EXACTLY)
        } else {
            MeasureSpec.makeMeasureSpec(target.measuredHeight, MeasureSpec.EXACTLY)
        }
        target.measure(widthSpec, heightSpec)
        setMeasuredDimension(screenWidth, target.measuredHeight)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        val target = dismissTarget ?: return false
        if (dismissing) return true

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.rawX
                startY = event.rawY
                dragging = false
                trackingPanel = isTouchInside(target, event)
            }

            MotionEvent.ACTION_MOVE -> {
                if (!trackingPanel) return false
                val dy = event.rawY - startY
                val dx = event.rawX - startX
                if (dy > touchSlop && dy > abs(dx) && !canChildScrollUp()) {
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
        }
        return dragging
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val target = dismissTarget ?: return super.onTouchEvent(event)
        if (dismissing) return true

        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (!dragging) return true
                val dy = max(0f, event.rawY - startY)
                target.translationY = dy
                val progress = (dy / height.coerceAtLeast(1)).coerceIn(0f, 1f)
                onDragProgress?.invoke(progress)
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    if (target.translationY > dismissDistance) {
                        dismiss(target)
                    } else {
                        settle(target)
                    }
                }
                dragging = false
                trackingPanel = false
            }
        }
        return true
    }

    fun dismiss(target: View? = dismissTarget) {
        if (target == null || dismissing) return
        dismissing = true
        val distance = height.coerceAtLeast(target.height) - target.top + target.height
        target.animate()
            .translationY(distance.toFloat())
            .setDuration(180)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onDismiss?.invoke()
                }
            })
            .start()
        onDragProgress?.invoke(1f)
    }

    private fun settle(target: View) {
        target.animate()
            .translationY(0f)
            .setDuration(180)
            .start()
        onDragProgress?.invoke(0f)
    }

    private fun canChildScrollUp(): Boolean {
        val scrollable = findScrollable(dismissTarget) ?: return false
        return scrollable.canScrollVertically(-1)
    }

    private fun findScrollable(view: View?): View? {
        if (view == null) return null
        if (view.canScrollVertically(-1) || view.canScrollVertically(1)) {
            return view
        }
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                findScrollable(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun isTouchInside(view: View, event: MotionEvent): Boolean {
        val location = IntArray(2)
        view.getLocationOnScreen(location)
        val x = event.rawX
        val y = event.rawY
        return x >= location[0] &&
                x <= location[0] + view.width &&
                y >= location[1] &&
                y <= location[1] + view.height
    }
}
