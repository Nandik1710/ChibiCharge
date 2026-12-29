package com.nandik.chibicharge.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import androidx.core.graphics.withTranslation
import com.nandik.chibicharge.battery.*
import com.nandik.chibicharge.characters.Sprites
import com.nandik.chibicharge.data.Options

class BatteryOverlayView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        textSize = 21f
    }
    private val spriteBox = RectF(0f, 4f, 100f, 76f)
    private val fillClip = Path().apply { addRoundRect(8f, 79f, 88f, 103f, 5f, 5f, Path.Direction.CW) }
    private val bolt = Path().apply {
        moveTo(20f, 81f); lineTo(12f, 92f); lineTo(17f, 92f)
        lineTo(15f, 101f); lineTo(24f, 89f); lineTo(19f, 89f); close()
    }
    private var sprite: Bitmap? = null
    private var spriteId = 0
    private var options = Options()
    private var reading = Reading()
    private var lift = 0f
    private var animator: ValueAnimator? = null

    fun stopMotion() {
        animator?.cancel()
        animator = null
        lift = 0f
    }

    fun render(o: Options, r: Reading) {
        val animate = o.motion && !o.saver && !r.saving && ValueAnimator.areAnimatorsEnabled()
        if (!animate) stopMotion()
        val mood = r.mood
        val id = if (o.character && mood != null) o.pack.resource(mood) else 0
        if (id == spriteId && options == o && reading == r) return
        val transition = mood != reading.mood && spriteId != 0
        if (id != spriteId) {
            stopMotion()
            spriteId = id
            sprite = if (id == 0) null else Sprites.get(resources, id)
        }
        options = o
        reading = r
        if (animate && transition && id != 0 && isShown) {
            animator = ValueAnimator.ofFloat(0f, if (mood == Mood.FULL) 4f else 3f, 0f).apply {
                duration = 360
                addUpdateListener { lift = it.animatedValue as Float; invalidate() }
                start()
            }
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        stopMotion()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val scale = width / 100f
        canvas.save()
        canvas.scale(scale, scale)
        if (!options.character) canvas.translate(0f, -73f)
        paint.color = Color.WHITE
        sprite?.let {
            canvas.withTranslation(y = -lift) { drawBitmap(it, null, spriteBox, paint) }
        }
        canvas.drawRoundRect(2f, 73f, 94f, 109f, 11f, 11f, paint)
        canvas.drawRoundRect(89f, 81f, 100f, 101f, 5f, 5f, paint)
        paint.color = Color.BLACK
        canvas.drawRoundRect(87f, 83f, 98f, 99f, 4f, 4f, paint)
        canvas.drawRoundRect(4f, 75f, 92f, 107f, 9f, 9f, paint)
        paint.color = Color.WHITE
        canvas.drawRoundRect(7f, 78f, 89f, 104f, 6f, 6f, paint)
        canvas.save()
        canvas.clipPath(fillClip)
        paint.color = if (options.tint != 0) options.tint else reading.mood?.color ?: Color.LTGRAY
        canvas.drawRect(8f, 79f, 8f + 80f * reading.level.coerceIn(0, 100) / 100f, 103f, paint)
        canvas.restore()
        paint.color = Color.BLACK
        val charging = reading.mood == Mood.CHARGING
        if (charging) canvas.drawPath(bolt, paint)
        if (options.numbers) canvas.drawText(reading.text, if (charging) 54f else 48f, 98.5f, paint)
        canvas.restore()
    }
}
