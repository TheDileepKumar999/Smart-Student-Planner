package com.dileepkumar.smartstudentplanner.ui.profile.editphoto

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

class CropImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var originalBitmap: Bitmap? = null
    var cropShape: CropShape = CropShape.CIRCLE
        private set

    private var currentRotation: Int = 0
    private var userScale: Float = 1.0f
    private var baseScale: Float = 1.0f
    private var userTranslationX: Float = 0f
    private var userTranslationY: Float = 0f

    private val cropRect = RectF()
    private val shapePath = Path()
    private val scrimPath = Path()
    private val bitmapDrawMatrix = Matrix()

    private var lastTouchX: Float = 0f
    private var lastTouchY: Float = 0f
    private var isDragging: Boolean = false

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(190, 15, 23, 42) // Dark scrim (#BD0F172A)
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * resources.displayMetrics.density
        color = Color.parseColor("#4F46E5") // Brand Primary Purple
    }

    private val guidelinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * resources.displayMetrics.density
        color = Color.argb(60, 255, 255, 255)
    }

    private val scaleGestureDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val previousScale = userScale
                userScale = (userScale * detector.scaleFactor).coerceIn(MIN_SCALE, MAX_SCALE)
                
                // Adjust translation relative to focal point so zoom centers around user's fingers
                val deltaScale = userScale / previousScale
                userTranslationX += (cropRect.centerX() - detector.focusX) * (1f - deltaScale)
                userTranslationY += (cropRect.centerY() - detector.focusY) * (1f - deltaScale)

                invalidate()
                return true
            }
        }
    )

    init {
        isClickable = true
        isFocusable = true
    }

    fun setImageBitmap(bitmap: Bitmap) {
        this.originalBitmap = bitmap
        resetTransformations()
        calculateBaseScale()
        invalidate()
    }

    fun setCropShape(shape: CropShape) {
        this.cropShape = shape
        invalidate()
    }

    fun zoomIn(step: Float = 1.25f) {
        userScale = (userScale * step).coerceIn(MIN_SCALE, MAX_SCALE)
        invalidate()
    }

    fun zoomOut(step: Float = 0.8f) {
        userScale = (userScale * step).coerceIn(MIN_SCALE, MAX_SCALE)
        invalidate()
    }

    fun rotateLeft() {
        currentRotation = (currentRotation - 90 + 360) % 360
        calculateBaseScale()
        invalidate()
    }

    fun rotateRight() {
        currentRotation = (currentRotation + 90) % 360
        calculateBaseScale()
        invalidate()
    }

    fun reset() {
        resetTransformations()
        calculateBaseScale()
        invalidate()
    }

    private fun resetTransformations() {
        currentRotation = 0
        userScale = 1.0f
        userTranslationX = 0f
        userTranslationY = 0f
        cropShape = CropShape.CIRCLE
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val density = resources.displayMetrics.density
        val padding = 28f * density
        val availableW = (w - padding * 2).coerceAtLeast(100f)
        val availableH = (h - padding * 2).coerceAtLeast(100f)
        val size = minOf(availableW, availableH)

        val left = (w - size) / 2f
        val top = (h - size) / 2f
        cropRect.set(left, top, left + size, top + size)

        calculateBaseScale()
    }

    private fun calculateBaseScale() {
        val bitmap = originalBitmap ?: return
        if (cropRect.width() <= 0f || cropRect.height() <= 0f) return

        val effectiveWidth = if (currentRotation % 180 == 0) bitmap.width else bitmap.height
        val effectiveHeight = if (currentRotation % 180 == 0) bitmap.height else bitmap.width

        val scaleX = cropRect.width() / effectiveWidth.toFloat()
        val scaleY = cropRect.height() / effectiveHeight.toFloat()
        baseScale = maxOf(scaleX, scaleY)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleGestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleGestureDetector.isInProgress && event.pointerCount == 1 && isDragging) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    userTranslationX += dx
                    userTranslationY += dy
                    lastTouchX = event.x
                    lastTouchY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = originalBitmap

        if (bitmap != null && !bitmap.isRecycled) {
            bitmapDrawMatrix.reset()
            bitmapDrawMatrix.postTranslate(-bitmap.width / 2f, -bitmap.height / 2f)
            bitmapDrawMatrix.postRotate(currentRotation.toFloat())
            val totalScale = baseScale * userScale
            bitmapDrawMatrix.postScale(totalScale, totalScale)
            bitmapDrawMatrix.postTranslate(
                cropRect.centerX() + userTranslationX,
                cropRect.centerY() + userTranslationY
            )
            canvas.drawBitmap(bitmap, bitmapDrawMatrix, bitmapPaint)
        }

        // Draw Scrim Overlay around the crop window
        drawScrim(canvas)

        // Draw Guidelines (Rule of thirds)
        drawGuidelines(canvas)

        // Draw Shape Border
        drawBorder(canvas)
    }

    private fun drawScrim(canvas: Canvas) {
        scrimPath.reset()
        scrimPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)

        shapePath.reset()
        when (cropShape) {
            CropShape.CIRCLE -> {
                shapePath.addCircle(
                    cropRect.centerX(),
                    cropRect.centerY(),
                    cropRect.width() / 2f,
                    Path.Direction.CW
                )
            }
            CropShape.ROUNDED_SQUARE -> {
                val corner = cropRect.width() * 0.18f
                shapePath.addRoundRect(cropRect, corner, corner, Path.Direction.CW)
            }
            CropShape.SQUARE -> {
                shapePath.addRect(cropRect, Path.Direction.CW)
            }
        }

        scrimPath.op(shapePath, Path.Op.DIFFERENCE)
        canvas.drawPath(scrimPath, scrimPaint)
    }

    private fun drawGuidelines(canvas: Canvas) {
        canvas.save()
        canvas.clipPath(shapePath)

        val oneThirdW = cropRect.width() / 3f
        val oneThirdH = cropRect.height() / 3f

        canvas.drawLine(
            cropRect.left + oneThirdW,
            cropRect.top,
            cropRect.left + oneThirdW,
            cropRect.bottom,
            guidelinePaint
        )
        canvas.drawLine(
            cropRect.left + oneThirdW * 2,
            cropRect.top,
            cropRect.left + oneThirdW * 2,
            cropRect.bottom,
            guidelinePaint
        )
        canvas.drawLine(
            cropRect.left,
            cropRect.top + oneThirdH,
            cropRect.right,
            cropRect.top + oneThirdH,
            guidelinePaint
        )
        canvas.drawLine(
            cropRect.left,
            cropRect.top + oneThirdH * 2,
            cropRect.right,
            cropRect.top + oneThirdH * 2,
            guidelinePaint
        )

        canvas.restore()
    }

    private fun drawBorder(canvas: Canvas) {
        when (cropShape) {
            CropShape.CIRCLE -> {
                canvas.drawCircle(
                    cropRect.centerX(),
                    cropRect.centerY(),
                    cropRect.width() / 2f,
                    borderPaint
                )
            }
            CropShape.ROUNDED_SQUARE -> {
                val corner = cropRect.width() * 0.18f
                canvas.drawRoundRect(cropRect, corner, corner, borderPaint)
            }
            CropShape.SQUARE -> {
                canvas.drawRect(cropRect, borderPaint)
            }
        }
    }

    /**
     * Extracts the exact transformed and cropped bitmap according to the current
     * zoom, rotation, translation, and chosen shape.
     */
    fun getCroppedBitmap(targetSize: Int = 720): Bitmap? {
        val bitmap = originalBitmap ?: return null
        if (bitmap.isRecycled || cropRect.width() <= 0f) return null

        return try {
            val outputBitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)

            // Current view-level transformation matrix
            val currentMatrix = Matrix().apply {
                postTranslate(-bitmap.width / 2f, -bitmap.height / 2f)
                postRotate(currentRotation.toFloat())
                val totalScale = baseScale * userScale
                postScale(totalScale, totalScale)
                postTranslate(
                    cropRect.centerX() + userTranslationX,
                    cropRect.centerY() + userTranslationY
                )
            }

            // Map from cropRect on screen into (0, 0, targetSize, targetSize)
            val outputMatrix = Matrix(currentMatrix)
            outputMatrix.postTranslate(-cropRect.left, -cropRect.top)
            val scaleToTarget = targetSize / cropRect.width()
            outputMatrix.postScale(scaleToTarget, scaleToTarget)

            // Step 1: Draw shape mask with anti-aliasing
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
            val targetRect = RectF(0f, 0f, targetSize.toFloat(), targetSize.toFloat())

            when (cropShape) {
                CropShape.CIRCLE -> {
                    canvas.drawCircle(
                        targetSize / 2f,
                        targetSize / 2f,
                        targetSize / 2f,
                        maskPaint
                    )
                }
                CropShape.ROUNDED_SQUARE -> {
                    val corner = targetSize * 0.18f
                    canvas.drawRoundRect(targetRect, corner, corner, maskPaint)
                }
                CropShape.SQUARE -> {
                    canvas.drawRect(targetRect, maskPaint)
                }
            }

            // Step 2: Draw the image using SRC_IN xfermode for smooth anti-aliased shape masking
            val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            }
            canvas.drawBitmap(bitmap, outputMatrix, imagePaint)

            outputBitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    companion object {
        private const val MIN_SCALE = 0.5f
        private const val MAX_SCALE = 5.0f
    }
}
