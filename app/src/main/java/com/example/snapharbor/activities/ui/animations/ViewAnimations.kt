package com.example.snapharbor.activities.ui.animations

import android.view.View
import android.view.animation.AnimationUtils
import androidx.annotation.AnimRes

fun View.playAnimation(@AnimRes animationRes: Int) {
    val animation = AnimationUtils.loadAnimation(
        context,
        animationRes
    )

    startAnimation(animation)
}

fun View.showAnimated(@AnimRes animationRes: Int) {
    visibility = View.VISIBLE
    playAnimation(animationRes)
}

fun View.hideAnimated(@AnimRes animationRes: Int) {
    val animation = AnimationUtils.loadAnimation(
        context,
        animationRes
    )

    animation.setAnimationListener(
        object : android.view.animation.Animation.AnimationListener {

            override fun onAnimationStart(animation: android.view.animation.Animation?) = Unit

            override fun onAnimationRepeat(animation: android.view.animation.Animation?) = Unit

            override fun onAnimationEnd(animation: android.view.animation.Animation?) {
                visibility = View.GONE
            }
        }
    )

    startAnimation(animation)
}