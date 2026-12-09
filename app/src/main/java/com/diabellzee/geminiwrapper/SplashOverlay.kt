package com.diabellzee.geminiwrapper

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout

/**
 * Lightweight, native splash choreography built from the same five-point sparkle
 * path as the launcher mark. The launcher asset itself remains intentionally stretched.
 */
internal class SplashOverlay(context: Context) : FrameLayout(context) {
    private val stars = ArrayList<ImageView>(STAR_COUNT)
    private var sequence: AnimatorSet? = null
    private var dismissing = false

    init {
        setBackgroundColor(Color.BLACK)
        isClickable = true
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        repeat(STAR_COUNT) {
            val star = ImageView(context).apply {
                setImageResource(R.drawable.ic_splash_sparkle)
                scaleY = ORIGINAL_VERTICAL_STRETCH
                scaleX = 1f
                alpha = 1f
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                layoutParams = LinearLayout.LayoutParams(dp(STAR_SIZE_DP), dp(STAR_SIZE_DP)).apply {
                    marginStart = dp(STAR_GAP_DP / 2)
                    marginEnd = dp(STAR_GAP_DP / 2)
                }
            }
            stars += star
            row.addView(star)
        }

        addView(
            row,
            LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
    }

    fun start(onFinished: () -> Unit) {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            stars.forEach { it.scaleY = 1f }
            onFinished()
            return
        }

        val restore = AnimatorSet().apply {
            playTogether(stars.map { star ->
                ObjectAnimator.ofFloat(star, View.SCALE_Y, ORIGINAL_VERTICAL_STRETCH, 1f).apply {
                    duration = RESTORE_DURATION_MS
                    interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
                }
            })
        }

        // The center spark awakens first; the light then travels symmetrically outward.
        val awakeningOrder = listOf(2, 1, 3, 0, 4)
        val awakening = AnimatorSet().apply {
            playTogether(awakeningOrder.mapIndexed { index, starIndex ->
                val star = stars[starIndex]
                AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(star, View.SCALE_X, 1f, 1.18f, 1f),
                        ObjectAnimator.ofFloat(star, View.SCALE_Y, 1f, 1.12f, 1f),
                        ObjectAnimator.ofFloat(star, View.ALPHA, 0.72f, 1f)
                    )
                    duration = AWAKENING_PULSE_MS
                    startDelay = index * AWAKENING_STAGGER_MS
                    interpolator = DecelerateInterpolator()
                }
            })
        }

        // A restrained settling wave gives the five restored marks a unified finish.
        val formation = AnimatorSet().apply {
            playTogether(stars.mapIndexed { index, star ->
                AnimatorSet().apply {
                    val direction = if (index % 2 == 0) -1f else 1f
                    playTogether(
                        ObjectAnimator.ofFloat(star, View.TRANSLATION_Y, 0f, direction * dp(3), 0f),
                        ObjectAnimator.ofFloat(star, View.SCALE_X, 1f, 1.055f, 1f),
                        ObjectAnimator.ofFloat(star, View.SCALE_Y, 1f, 1.055f, 1f)
                    )
                    duration = FORMATION_DURATION_MS
                    startDelay = index * FORMATION_STAGGER_MS
                    interpolator = DecelerateInterpolator()
                }
            })
        }

        sequence = AnimatorSet().apply {
            playSequentially(restore, awakening, formation)
            addListener(object : Animator.AnimatorListener {
                override fun onAnimationStart(animation: Animator) = Unit
                override fun onAnimationCancel(animation: Animator) = Unit
                override fun onAnimationRepeat(animation: Animator) = Unit
                override fun onAnimationEnd(animation: Animator) {
                    if (sequence === animation && !dismissing) {
                        sequence = null
                        onFinished()
                    }
                }
            })
            start()
        }
    }

    fun dismiss(onDismissed: () -> Unit) {
        if (dismissing) return
        dismissing = true
        sequence?.cancel()
        sequence = null
        isClickable = false
        animate()
            .alpha(0f)
            .setDuration(HANDOFF_DURATION_MS)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                (parent as? ViewGroup)?.removeView(this)
                onDismissed()
            }
            .start()
    }

    fun cancel() {
        sequence?.cancel()
        sequence = null
        animate().cancel()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private const val STAR_COUNT = 5
        private const val STAR_SIZE_DP = 30
        private const val STAR_GAP_DP = 12
        private const val ORIGINAL_VERTICAL_STRETCH = 2.4f

        private const val RESTORE_DURATION_MS = 640L
        private const val AWAKENING_PULSE_MS = 420L
        private const val AWAKENING_STAGGER_MS = 85L
        private const val FORMATION_DURATION_MS = 520L
        private const val FORMATION_STAGGER_MS = 45L
        private const val HANDOFF_DURATION_MS = 260L
    }
}
