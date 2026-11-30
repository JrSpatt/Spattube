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

/** A solid selection pill follows a drag across the same accessible Material menu items. */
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

    override fun dispatchDraw(canvas: Canvas) {
        findViewById<View>(selectedItemId)?.let { item ->
            val x = centerOf(item)
            if (center.isNaN()) center = x
            if (!dragging && x != target) {
                target = x
                postOnAnimation { if (!dragging && target == x) settle(x) }
            }
            val y = (item.parent as View).y + item.y + item.height / 2f
            val radius = 19 * density
            val half = minOf(item.width * 0.44f, 29 * density)
            canvas.drawRoundRect(center - half, y - radius, center + half, y + radius, radius, radius, paint)
        }
        super.dispatchDraw(canvas)
    }

    private fun settle(x: Float) {
        animation?.cancel()
        target = x
        if (center == x || !ValueAnimator.areAnimatorsEnabled()) {
            center = x
            invalidate()
            return
        }
        animation = ValueAnimator.ofFloat(center, x).apply {
            duration = 180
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
                parent.requestDisallowInterceptTouchEvent(true)
                return true
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!dragging) return super.onTouchEvent(event)
        val items = (0 until menu.size()).map { menu.getItem(it) }
            .filter { it.isVisible && it.isEnabled }.mapNotNull { findViewById<View>(it.itemId) }
        if (items.isEmpty()) return super.onTouchEvent(event)
        center = event.x.coerceIn(items.minOf(::centerOf), items.maxOf(::centerOf))
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                invalidate()
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                dragging = false
                target = Float.NaN
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    val next = items.minBy { abs(centerOf(it) - center) }.id
                    if (next != selectedItemId) selectedItemId = next
                }
                invalidate()
            }
        }
        return true
    }
}
