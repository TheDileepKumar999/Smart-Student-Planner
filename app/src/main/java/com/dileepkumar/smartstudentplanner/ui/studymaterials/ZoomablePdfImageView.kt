package com.dileepkumar.smartstudentplanner.ui.studymaterials

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import androidx.appcompat.widget.AppCompatImageView

class ZoomablePdfImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val matrixInstance = Matrix()
    private var currentScaleFactor = 1.0f

    val minScale = 1.0f
    val maxScale = 5.0f

    private var fitScale = 1.0f
    private var bitmapWidth = 0
    private var bitmapHeight = 0

    private val scaleDetector: ScaleGestureDetector
    private val gestureDetector: GestureDetector

    // Swipe callbacks for natural page navigation
    var onSwipeNext: (() -> Unit)? = null
    var onSwipePrevious: (() -> Unit)? = null

    // Touch tracking for swipes and gestures
    private var downX = 0f
    private var downY = 0f
    private var swipeHandled = false
    private var multiTouchOccurred = false
    private var lastScaleEndTime = 0L

    private val minFlingVelocity: Float
    private val minSwipeDistance: Float

    init {
        scaleType = ScaleType.MATRIX
        val viewConfig = ViewConfiguration.get(context)
        minFlingVelocity = viewConfig.scaledMinimumFlingVelocity.toFloat() * 1.25f
        minSwipeDistance = (context.resources.displayMetrics.density * 48f).coerceAtLeast(50f)

        scaleDetector = ScaleGestureDetector(context, ScaleListener())
        gestureDetector = GestureDetector(context, GestureListener())
    }

    fun isZoomed(): Boolean = currentScaleFactor > 1.05f

    fun setPdfBitmap(bitmap: Bitmap?) {
        setImageBitmap(bitmap)
        if (bitmap == null) {
            bitmapWidth = 0
            bitmapHeight = 0
            return
        }
        bitmapWidth = bitmap.width
        bitmapHeight = bitmap.height

        if (width > 0 && height > 0) {
            fitToScreen()
        } else {
            post { fitToScreen() }
        }
    }

    fun fitToScreen() {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || width <= 0 || height <= 0) return

        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()

        val scaleX = viewWidth / bitmapWidth.toFloat()
        val scaleY = viewHeight / bitmapHeight.toFloat()
        fitScale = minOf(scaleX, scaleY)
        currentScaleFactor = 1.0f

        matrixInstance.reset()
        matrixInstance.postScale(fitScale, fitScale)

        val scaledW = bitmapWidth * fitScale
        val scaledH = bitmapHeight * fitScale
        val dx = (viewWidth - scaledW) / 2f
        val dy = (viewHeight - scaledH) / 2f
        matrixInstance.postTranslate(dx, dy)

        imageMatrix = matrixInstance
        invalidate()
    }

    fun zoomIn(stepFactor: Float = 1.35f) {
        val prev = currentScaleFactor
        currentScaleFactor = (currentScaleFactor * stepFactor).coerceAtMost(maxScale)
        val actual = currentScaleFactor / prev

        val cx = width / 2f
        val cy = height / 2f
        matrixInstance.postScale(actual, actual, cx, cy)
        checkBoundsAndCenter()
        imageMatrix = matrixInstance
        invalidate()
    }

    fun zoomOut(stepFactor: Float = 1.35f) {
        val prev = currentScaleFactor
        currentScaleFactor = (currentScaleFactor / stepFactor).coerceAtLeast(minScale)
        val actual = currentScaleFactor / prev

        val cx = width / 2f
        val cy = height / 2f
        matrixInstance.postScale(actual, actual, cx, cy)
        checkBoundsAndCenter()
        imageMatrix = matrixInstance
        invalidate()
    }

    fun resetZoom() {
        fitToScreen()
    }

    fun getCurrentScale(): Float = currentScaleFactor

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && bitmapWidth > 0 && bitmapHeight > 0) {
            fitToScreen()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (bitmapWidth <= 0 || bitmapHeight <= 0) {
            return super.onTouchEvent(event)
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                swipeHandled = false
                multiTouchOccurred = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                multiTouchOccurred = true
            }
        }

        val scaleHandled = scaleDetector.onTouchEvent(event)
        val gestureHandled = gestureDetector.onTouchEvent(event)

        // Handle deliberate horizontal swipe when finger is lifted
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            if (!swipeHandled && !multiTouchOccurred && !isZoomed() &&
                (System.currentTimeMillis() - lastScaleEndTime > 300L)
            ) {
                val diffX = event.x - downX
                val diffY = event.y - downY
                val deliberateDistance = (width * 0.22f).coerceAtLeast(minSwipeDistance)
                if (Math.abs(diffX) > Math.abs(diffY) * 1.3f && Math.abs(diffX) >= deliberateDistance) {
                    swipeHandled = true
                    if (diffX < 0) {
                        onSwipeNext?.invoke()
                    } else {
                        onSwipePrevious?.invoke()
                    }
                }
            }
        }

        // When zoomed in, disallow parent containers from stealing touch gestures
        if (isZoomed()) {
            parent?.requestDisallowInterceptTouchEvent(true)
        } else {
            parent?.requestDisallowInterceptTouchEvent(false)
        }

        return true
    }

    private fun checkBoundsAndCenter() {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || width <= 0 || height <= 0) return

        val rect = RectF(0f, 0f, bitmapWidth.toFloat(), bitmapHeight.toFloat())
        matrixInstance.mapRect(rect)

        var deltaX = 0f
        var deltaY = 0f

        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()

        // Horizontal checking
        if (rect.width() <= viewWidth) {
            deltaX = (viewWidth - rect.width()) / 2f - rect.left
        } else {
            if (rect.left > 0f) {
                deltaX = -rect.left
            } else if (rect.right < viewWidth) {
                deltaX = viewWidth - rect.right
            }
        }

        // Vertical checking
        if (rect.height() <= viewHeight) {
            deltaY = (viewHeight - rect.height()) / 2f - rect.top
        } else {
            if (rect.top > 0f) {
                deltaY = -rect.top
            } else if (rect.bottom < viewHeight) {
                deltaY = viewHeight - rect.bottom
            }
        }

        matrixInstance.postTranslate(deltaX, deltaY)
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            multiTouchOccurred = true
            return super.onScaleBegin(detector)
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val scaleFactor = detector.scaleFactor
            val prev = currentScaleFactor
            currentScaleFactor = (currentScaleFactor * scaleFactor).coerceIn(minScale, maxScale)
            val actual = currentScaleFactor / prev

            matrixInstance.postScale(actual, actual, detector.focusX, detector.focusY)
            checkBoundsAndCenter()
            imageMatrix = matrixInstance
            invalidate()
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            super.onScaleEnd(detector)
            lastScaleEndTime = System.currentTimeMillis()
        }
    }

    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean {
            return true
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (isZoomed()) {
                fitToScreen()
            } else {
                val targetScale = 2.5f
                val factor = targetScale / currentScaleFactor
                currentScaleFactor = targetScale

                matrixInstance.postScale(factor, factor, e.x, e.y)
                checkBoundsAndCenter()
                imageMatrix = matrixInstance
                invalidate()
            }
            return true
        }

        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float
        ): Boolean {
            // When zoomed in, dragging pans around the PDF page
            if (isZoomed()) {
                matrixInstance.postTranslate(-distanceX, -distanceY)
                checkBoundsAndCenter()
                imageMatrix = matrixInstance
                invalidate()
                return true
            }
            return false
        }

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float
        ): Boolean {
            // NEVER trigger page swipe when zoomed in or during/immediately after pinch scaling
            if (isZoomed() || scaleDetector.isInProgress || multiTouchOccurred ||
                (System.currentTimeMillis() - lastScaleEndTime < 300L)
            ) {
                return false
            }
            if (e1 == null) return false

            val diffX = e2.x - e1.x
            val diffY = e2.y - e1.y

            // Horizontal swipe detection
            if (Math.abs(diffX) > Math.abs(diffY) * 1.25f) {
                if (Math.abs(diffX) >= minSwipeDistance && Math.abs(velocityX) >= minFlingVelocity) {
                    swipeHandled = true
                    if (diffX < 0) {
                        onSwipeNext?.invoke()
                    } else {
                        onSwipePrevious?.invoke()
                    }
                    return true
                }
            }
            return false
        }
    }
}
