package com.dileepkumar.smartstudentplanner.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import com.dileepkumar.smartstudentplanner.R
import kotlin.math.min

/**
 * A custom circular image view designed for Studenfy profile photos.
 * Ensures:
 * 1. The view and photo are always a mathematically perfect circle on all screen sizes.
 * 2. The circular border has uniform, equal thickness on all 360 degrees without clipping or distortion.
 * 3. Photos (portrait, landscape, or square) are centered and scaled uniformly (center-crop) with zero stretching.
 * 4. Automatic support for Light and Dark modes.
 */
class CircularProfileImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        isDither = true
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        isDither = true
    }

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        isDither = true
    }

    private val shaderMatrix = Matrix()
    private val borderRect = RectF()

    var borderWidth: Float = 2.5f * resources.displayMetrics.density
        set(value) {
            field = value
            borderPaint.strokeWidth = value
            setupBounds()
            invalidate()
        }

    var borderColor: Int = Color.parseColor("#4F46E5")
        set(value) {
            field = value
            borderPaint.color = value
            invalidate()
        }

    var circleBackgroundColor: Int = Color.parseColor("#F1F5F9")
        set(value) {
            field = value
            backgroundPaint.color = value
            invalidate()
        }

    private var isPlaceholder: Boolean = false
    private var cachedBitmap: Bitmap? = null

    init {
        scaleType = ScaleType.CENTER_CROP
        resolveThemeColors()

        attrs?.let {
            val a = context.obtainStyledAttributes(it, R.styleable.CircularProfileImageView)
            if (a.hasValue(R.styleable.CircularProfileImageView_strokeColor)) {
                borderColor = a.getColor(R.styleable.CircularProfileImageView_strokeColor, borderColor)
            }
            if (a.hasValue(R.styleable.CircularProfileImageView_strokeWidth)) {
                borderWidth = a.getDimension(R.styleable.CircularProfileImageView_strokeWidth, borderWidth)
            }
            a.recycle()
        }

        borderPaint.strokeWidth = borderWidth
        borderPaint.color = borderColor
    }

    private fun resolveThemeColors() {
        val typedValue = TypedValue()

        // Resolve Primary Color for border
        val primaryColor = if (context.theme.resolveAttribute(com.google.android.material.R.attr.colorPrimary, typedValue, true)) {
            if (typedValue.resourceId != 0) ContextCompat.getColor(context, typedValue.resourceId) else typedValue.data
        } else {
            ContextCompat.getColor(context, R.color.primary)
        }
        borderColor = primaryColor

        // Resolve Surface Variant for avatar background
        val surfaceVariant = if (context.theme.resolveAttribute(com.google.android.material.R.attr.colorSurfaceVariant, typedValue, true)) {
            if (typedValue.resourceId != 0) ContextCompat.getColor(context, typedValue.resourceId) else typedValue.data
        } else {
            ContextCompat.getColor(context, R.color.surface_variant_light)
        }
        circleBackgroundColor = surfaceVariant
        backgroundPaint.color = circleBackgroundColor
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        // Enforce equal dimensions to guarantee a true circle regardless of layout constraints
        val size = min(measuredWidth, measuredHeight)
        setMeasuredDimension(size, size)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        setupBounds()
    }

    private fun setupBounds() {
        if (width <= 0 || height <= 0) return

        val diameter = min(width, height).toFloat()
        val centerX = width / 2f
        val centerY = height / 2f

        // Border is stroked centered on radius.
        // Insetting by half borderWidth ensures outer stroke boundary touches exactly the view bounds.
        val borderRadius = (diameter - borderWidth) / 2f
        borderRect.set(
            centerX - borderRadius,
            centerY - borderRadius,
            centerX + borderRadius,
            centerY + borderRadius
        )

        updateShader()
    }

    private fun updateShader() {
        val d = drawable ?: return
        if (isPlaceholder) return

        val bitmap = cachedBitmap ?: getBitmapFromDrawable(d) ?: return
        if (bitmap.isRecycled) return

        val bWidth = bitmap.width.toFloat()
        val bHeight = bitmap.height.toFloat()
        if (bWidth <= 0f || bHeight <= 0f) return

        val diameter = min(width, height).toFloat()
        if (diameter <= 0f) return

        val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)

        // Uniform center-crop scaling to prevent stretching of portrait/landscape images
        val scale: Float
        var dx = 0f
        var dy = 0f

        if (bWidth * diameter > diameter * bHeight) {
            // Landscape photo: fit height, center horizontally
            scale = diameter / bHeight
            dx = (diameter - bWidth * scale) * 0.5f
        } else {
            // Portrait or square photo: fit width, center vertically
            scale = diameter / bWidth
            dy = (diameter - bHeight * scale) * 0.5f
        }

        shaderMatrix.reset()
        shaderMatrix.setScale(scale, scale)
        shaderMatrix.postTranslate((dx + 0.5f).toInt().toFloat(), (dy + 0.5f).toInt().toFloat())

        shader.setLocalMatrix(shaderMatrix)
        bitmapPaint.shader = shader
    }

    override fun setImageDrawable(drawable: Drawable?) {
        cachedBitmap = null
        super.setImageDrawable(drawable)
        setupBounds()
        invalidate()
    }

    override fun setImageResource(resId: Int) {
        cachedBitmap = null
        isPlaceholder = (resId == R.drawable.ic_person)
        super.setImageResource(resId)
        setupBounds()
        invalidate()
    }

    override fun setImageBitmap(bm: Bitmap?) {
        cachedBitmap = bm
        isPlaceholder = (bm == null)
        super.setImageBitmap(bm)
        setupBounds()
        invalidate()
    }

    /**
     * Sets a real user profile photo bitmap, clearing placeholder tints
     * and activating circular center-crop shader rendering.
     */
    fun setProfileBitmap(bitmap: Bitmap?) {
        if (bitmap == null || bitmap.isRecycled) {
            setPlaceholderAvatar()
            return
        }
        cachedBitmap = bitmap
        isPlaceholder = false
        clearColorFilter()
        super.setImageBitmap(bitmap)
        setupBounds()
        invalidate()
    }

    /**
     * Sets the default placeholder avatar with brand purple icon and circular background.
     */
    fun setPlaceholderAvatar() {
        cachedBitmap = null
        isPlaceholder = true
        super.setImageResource(R.drawable.ic_person)
        val tintColor = ContextCompat.getColor(context, R.color.primary)
        setColorFilter(tintColor)
        setupBounds()
        invalidate()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        super.setColorFilter(colorFilter)
        bitmapPaint.colorFilter = colorFilter
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val diameter = min(width, height).toFloat()
        if (diameter <= 0f) return

        if (bitmapPaint.shader == null && !isPlaceholder && (cachedBitmap != null || drawable != null)) {
            updateShader()
        }

        val centerX = width / 2f
        val centerY = height / 2f
        val borderRadius = (diameter - borderWidth) / 2f

        if (isPlaceholder || drawable == null) {
            // 1. Draw circular background for placeholder
            canvas.drawCircle(centerX, centerY, diameter / 2f - borderWidth / 2f, backgroundPaint)

            // 2. Draw centered placeholder icon
            drawable?.let { d ->
                val iconSize = (diameter * 0.54f).toInt()
                val left = (width - iconSize) / 2
                val top = (height - iconSize) / 2
                d.setBounds(left, top, left + iconSize, top + iconSize)
                d.draw(canvas)
            }
        } else {
            // 1. Draw background in case image has alpha
            canvas.drawCircle(centerX, centerY, diameter / 2f - borderWidth / 2f, backgroundPaint)

            // 2. Draw circular photo: radius slightly underlaps the stroke for a seamless edge
            val photoRadius = borderRadius + (borderWidth * 0.25f)
            if (bitmapPaint.shader != null) {
                canvas.drawCircle(centerX, centerY, photoRadius, bitmapPaint)
            } else {
                super.onDraw(canvas)
            }
        }

        // 3. Draw uniform circular border on top
        if (borderWidth > 0f) {
            canvas.drawCircle(centerX, centerY, borderRadius, borderPaint)
        }
    }

    private fun getBitmapFromDrawable(drawable: Drawable): Bitmap? {
        if (drawable is BitmapDrawable) {
            return drawable.bitmap
        }
        return try {
            val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 300
            val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 300
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Exception) {
            null
        }
    }
}
