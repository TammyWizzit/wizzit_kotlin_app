package com.nass.tap.to.phone

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.util.AttributeSet
import android.view.View

class ProgressWheel(
    context: Context,
    attrs: AttributeSet?
) :
    View(context, attrs) {
    //Paints
    private val barPaint = Paint()
    private val circlePaint = Paint()
    private val rimPaint = Paint()
    private val textPaint = Paint()
    private val contourPaint = Paint()

    //Sizes (with defaults)
    private var layout_height = 0
    private var layout_width = 0
    private var fullRadius = 100
    var circleRadius = 80
    var barLength = 60
    var barWidth = 20
    var rimWidth = 20
    var textSize = 20
    private var contourSize = 0f

    //Padding (with defaults)
    private var paddingTop = 5
    private var paddingBottom = 5
    private var paddingLeft = 5
    private var paddingRight = 5

    //Colors (with defaults)
    private var barColor = -0x56000000
    private var contourColor = -0x56000000
    private var circleColor = 0x00000000
    private var rimColor = -0x55222223
    private var textColor = -0x1000000

    //Rectangles
    private var rectBounds = RectF()
    private var circleBounds = RectF()
    private var circleOuterContour = RectF()
    private var circleInnerContour = RectF()

    //Animation
    //The amount of pixels to move the bar by on each draw
    var spinSpeed = 2

    //The number of milliseconds to wait in-between each draw
    var delayMillis = 0
    private var progress = 360
    private var isSpinning = false
    private val spinHandler =
        Handler(
            Handler.
                /**
                 * This is the code that will increment the progress variable
                 * and so spin the wheel
                 */
                /**
                 * This is the code that will increment the progress variable
                 * and so spin the wheel
                 */
            Callback {
                invalidate()
                if (isSpinning) {
                    progress += spinSpeed
                    if (progress > 360) {
                        progress = 0
                    }
                    this.handler.sendEmptyMessage(0)
                }
                true
            })

    //Other
    private var text: String? = ""
    private var splitText = arrayOf<String>()
    //----------------------------------
    //Setting up stuff
    //----------------------------------
    /**
     * Parse the attributes passed to the view from the XML
     *
     * @param a the attributes to parse
     */
    private fun parseAttributes(a: TypedArray) {
        barWidth =
            a.getDimension(R.styleable.ProgressWheel_wheelBarWidth, barWidth.toFloat()).toInt()
        rimWidth = a.getDimension(R.styleable.ProgressWheel_rimWidth, rimWidth.toFloat()).toInt()
        spinSpeed = a.getDimension(R.styleable.ProgressWheel_spinSpeed, spinSpeed.toFloat()).toInt()
        delayMillis = a.getInteger(R.styleable.ProgressWheel_delayMillis, delayMillis)
        if (delayMillis < 0) {
            delayMillis = 0
        }
        barColor = a.getColor(R.styleable.ProgressWheel_barColor, barColor)
        barLength =
            a.getDimension(R.styleable.ProgressWheel_wheelBarLength, barLength.toFloat()).toInt()
        textSize = a.getDimension(R.styleable.ProgressWheel_textSize, textSize.toFloat()).toInt()
        textColor = a.getColor(R.styleable.ProgressWheel_textColor, textColor)

        //if the text is empty , so ignore it
        if (a.hasValue(R.styleable.ProgressWheel_text)) {
            setText(a.getString(R.styleable.ProgressWheel_text))
        }
        rimColor = a.getColor(R.styleable.ProgressWheel_rimColor, rimColor)
        circleColor = a.getColor(R.styleable.ProgressWheel_circleColor, circleColor)
        contourColor = a.getColor(R.styleable.ProgressWheel_contourColor, contourColor)
        contourSize = a.getDimension(R.styleable.ProgressWheel_contourSize, contourSize)


        // Recycle
        a.recycle()
    }

    /**
     * Set the text in the progress bar
     * Doesn't invalidate the view
     *
     * @param text the text to show ('\n' constitutes a new line)
     */
    fun setText(text: String?) {
        this.text = text
        splitText = this.text!!.split("\n").toTypedArray()
    }

    /**
     * Use onSizeChanged instead of onAttachedToWindow to get the dimensions of the view,
     * because this method is called after measuring the dimensions of MATCH_PARENT & WRAP_CONTENT.
     * Use this dimensions to setup the bounds and paints.
     */
    override fun onSizeChanged(
        w: Int,
        h: Int,
        oldWidth: Int,
        oldHeight: Int
    ) {
        super.onSizeChanged(w, h, oldWidth, oldHeight)

        // Share the dimensions
        layout_width = w
        layout_height = h
        setupBounds()
        setupPaints()
        invalidate()
    }

    /**
     * Set the bounds of the component
     */
    private fun setupBounds() {
        // Width should equal to Height, find the min value to setup the circle
        val minValue = Math.min(layout_width, layout_height)

        // Calc the Offset if needed
        val xOffset = layout_width - minValue
        val yOffset = layout_height - minValue

        // Add the offset
        paddingTop = getPaddingTop() + yOffset / 2
        paddingBottom = getPaddingBottom() + yOffset / 2
        paddingLeft = getPaddingLeft() + xOffset / 2
        paddingRight = getPaddingRight() + xOffset / 2
        rectBounds = RectF(
            paddingLeft.toFloat(),
            paddingTop.toFloat(),
            (this.layoutParams.width - paddingRight).toFloat(),
            (this.layoutParams.height - paddingBottom).toFloat()
        )
        circleBounds = RectF(
            (paddingLeft + barWidth).toFloat(),
            (paddingTop + barWidth).toFloat(),
            (this.layoutParams.width - paddingRight - barWidth).toFloat(),
            (this.layoutParams.height - paddingBottom - barWidth).toFloat()
        )
        circleInnerContour = RectF(
            circleBounds.left + rimWidth / 2.0f + contourSize / 2.0f,
            circleBounds.top + rimWidth / 2.0f + contourSize / 2.0f,
            circleBounds.right - rimWidth / 2.0f - (contourSize
                    / 2.0f),
            circleBounds.bottom - rimWidth / 2.0f - (contourSize
                    / 2.0f)
        )
        circleOuterContour = RectF(
            circleBounds.left - rimWidth / 2.0f - contourSize / 2.0f,
            circleBounds.top - rimWidth / 2.0f - contourSize / 2.0f,
            circleBounds.right + rimWidth / 2.0f + (contourSize
                    / 2.0f),
            circleBounds.bottom + rimWidth / 2.0f + (contourSize
                    / 2.0f)
        )
        fullRadius = (this.layoutParams.width - paddingRight - barWidth) / 2
        circleRadius = fullRadius - barWidth + 1
    }
    //----------------------------------
    //Animation stuff
    //----------------------------------
    /**
     * Set the properties of the paints we're using to
     * draw the progress wheel
     */
    private fun setupPaints() {
        barPaint.color = barColor
        barPaint.isAntiAlias = true
        barPaint.style = Paint.Style.STROKE
        barPaint.strokeWidth = barWidth.toFloat()
        rimPaint.color = rimColor
        rimPaint.isAntiAlias = true
        rimPaint.style = Paint.Style.STROKE
        rimPaint.strokeWidth = rimWidth.toFloat()
        circlePaint.color = circleColor
        circlePaint.isAntiAlias = true
        circlePaint.style = Paint.Style.FILL
        textPaint.color = textColor
        textPaint.style = Paint.Style.FILL
        textPaint.isAntiAlias = true
        textPaint.textSize = textSize.toFloat()
        contourPaint.color = contourColor
        contourPaint.isAntiAlias = true
        contourPaint.style = Paint.Style.STROKE
        contourPaint.strokeWidth = contourSize
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        //Draw the rim
        canvas.drawArc(circleBounds, 360f, 360f, false, rimPaint)
        canvas.drawArc(circleOuterContour, 360f, 360f, false, contourPaint)
        canvas.drawArc(circleInnerContour, 360f, 360f, false, contourPaint)
        //Draw the bar
        if (isSpinning) {
            canvas.drawArc(
                circleBounds, progress - 90.toFloat(), barLength.toFloat(), false,
                barPaint
            )
        } else {
            canvas.drawArc(circleBounds, -90f, progress.toFloat(), false, barPaint)
        }
        //Draw the inner circle
        canvas.drawCircle(
            circleBounds.width() / 2 + rimWidth + paddingLeft,
            circleBounds.height() / 2 + rimWidth + paddingTop,
            circleRadius.toFloat(),
            circlePaint
        )
        //Draw the text (attempts to center it horizontally and vertically)
        val textHeight = textPaint.descent() - textPaint.ascent()
        val verticalTextOffset = textHeight / 2 - textPaint.descent()
        for (s in splitText) {
            val horizontalTextOffset = textPaint.measureText(s) / 2
            canvas.drawText(
                s, this.width / 2 - horizontalTextOffset,
                this.height / 2 + verticalTextOffset, textPaint
            )
        }
    }

    override fun getPaddingTop(): Int {
        return paddingTop
    }

    fun setPaddingTop(paddingTop: Int) {
        this.paddingTop = paddingTop
    }

    override fun getPaddingBottom(): Int {
        return paddingBottom
    }

    fun setPaddingBottom(paddingBottom: Int) {
        this.paddingBottom = paddingBottom
    }

    //----------------------------------
    //Getters + setters
    //----------------------------------
    override fun getPaddingLeft(): Int {
        return paddingLeft
    }

    fun setPaddingLeft(paddingLeft: Int) {
        this.paddingLeft = paddingLeft
    }

    override fun getPaddingRight(): Int {
        return paddingRight
    }

    fun setPaddingRight(paddingRight: Int) {
        this.paddingRight = paddingRight
    }

    /**
     * Reset the count (in increment mode)
     */
    fun resetCount() {
        progress = 0
        setText("0%")
        invalidate()
    }

    /**
     * Turn off spin mode
     */
    fun stopSpinning() {
        isSpinning = false
        progress = 0
        spinHandler.removeMessages(0)
    }

    /**
     * Puts the view on spin mode
     */
    fun spin() {
        isSpinning = true
        spinHandler.sendEmptyMessage(0)
    }

    /**
     * Increment the progress by 1 (of 360)
     */
    fun incrementProgress() {
        isSpinning = false
        progress++
        if (progress > 360) {
            progress = 0
        }
        spinHandler.sendEmptyMessage(0)
    }

    /**
     * Set the progress to a specific value
     */
    fun setProgress(i: Int) {
        isSpinning = false
        progress = i
        spinHandler.sendEmptyMessage(0)
    }

    fun getBarColor(): Int {
        return barColor
    }

    fun setBarColor(barColor: Int) {
        this.barColor = barColor
        barPaint.color = this.barColor
    }

    fun getCircleColor(): Int {
        return circleColor
    }

    fun setCircleColor(circleColor: Int) {
        this.circleColor = circleColor
        circlePaint.color = this.circleColor
    }

    fun getRimColor(): Int {
        return rimColor
    }

    fun setRimColor(rimColor: Int) {
        this.rimColor = rimColor
        rimPaint.color = this.rimColor
    }

    fun getContourColor(): Int {
        return contourColor
    }

    fun setContourColor(contourColor: Int) {
        this.contourColor = contourColor
        contourPaint.color = this.contourColor
    }

    var rimShader: Shader?
        get() = rimPaint.shader
        set(shader) {
            rimPaint.shader = shader
        }

    fun getTextColor(): Int {
        return textColor
    }

    fun setTextColor(textColor: Int) {
        this.textColor = textColor
        textPaint.color = this.textColor
    }

    /**
     * The constructor for the ProgressWheel
     *
     * @param context current context
     * @param attrs   xml attributes
     */
    init {
        parseAttributes(
            context.obtainStyledAttributes(
                attrs,
                R.styleable.ProgressWheel
            )
        )
    }
}