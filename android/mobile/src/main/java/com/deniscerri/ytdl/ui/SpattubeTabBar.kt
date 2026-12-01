package com.deniscerri.ytdl.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.color.MaterialColors
import kotlin.math.abs

/**
 * A solid selection pill over the standard accessible Material menu items.
 *
 * One state drives both the indicator and the content: the checked item. A tap or the end of a drag
 * starts the indicator animation in the same frame in which the selection changes, so the screen and
 * the indicator settle on the same target together. While dragging, the pill follows the finger.
 */
class SpattubeTabBar(context: Context, attrs: AttributeSet) : BottomNavigationView(context, attrs) {
    private val density = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MaterialColors.getColor(this@SpattubeTabBar, com.google.android.material.R.attr.colorPrimaryContainer)
    }
    private var down = 0f
    private var dragging = false
    private var center = Float.NaN
    private var target = Float.NaN
    private var animation: ValueAnimator? = null

    init {
        isItemActiveIndicatorEnabled = false
        isItemHorizontalTranslationEnabled = false
    }

    private fun centerOf(item: View): Float = (item.parent as View).x + item.x + item.width / 2f

    private fun visibleItems(): List<View> = (0 until menu.size()).map { menu.getItem(it) }
        .filter { it.isVisible && it.isEnabled }.mapNotNull { findViewById<View>(it.itemId) }

    override fun dispatchDraw(canvas: Canvas) {
        findViewById<View>(selectedItemId)?.let { item ->
            val x = centerOf(item)
            if (center.isNaN()) center = x
            // The checked item moved (tap, back navigation, restored state). Start moving right away.
            if (!dragging && x != target) settle(x)
            val y = (item.parent as View).y + item.y + item.height / 2f
            val radius = 16 * density
            val half = minOf(item.width * 0.42f, 26 * density)
            canvas.drawRoundRect(center - half, y - radius, center + half, y + radius, radius, radius, paint)
        }
        super.dispatchDraw(canvas)
    }

    /** Moves the pill from wherever it is now. A newer target always replaces an older animation. */
    private fun settle(x: Float) {
        animation?.cancel()
        target = x
        if (center == x || !ValueAnimator.areAnimatorsEnabled()) {
            center = x
            return
        }
        animation = ValueAnimator.ofFloat(center, x).apply {
            duration = 160
            interpolator = DecelerateInterpolator()
            addUpdateListener { center = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> down = ev.x
            MotionEvent.ACTION_MOVE -> if (abs(ev.x - down) > slop) {
                dragging = true
                animation?.cancel()
                target = Float.NaN
                parent.requestDisallowInterceptTouchEvent(true)
                return true
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!dragging) return super.onTouchEvent(event)
        val items = visibleItems()
        if (items.isEmpty()) {
            dragging = false
            return super.onTouchEvent(event)
        }
        center = event.x.coerceIn(items.minOf(::centerOf), items.maxOf(::centerOf))
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> invalidate()
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                dragging = false
                val next = if (event.actionMasked == MotionEvent.ACTION_UP) {
                    items.minBy { abs(centerOf(it) - center) }
                } else {
                    findViewById<View>(selectedItemId) ?: items.first()
                }
                // Start the pill toward its final place first, then change the selection in the same frame.
                settle(centerOf(next))
                if (next.id != selectedItemId) selectedItemId = next.id
                invalidate()
            }
        }
        return true
    }
}
