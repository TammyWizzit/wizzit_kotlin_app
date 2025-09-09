package com.nass.tap.to.phone

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Point
import android.graphics.RectF
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

@SuppressLint("StaticFieldLeak")
object PopupKeypad: View.OnTouchListener  {

    private var inputString = ""
    private var keypadBounds = RectF(0f, 0f, 0f, 0f)

    private val CLEAR = "clear"
    private val NOBUTTON = ""
    private val SUBMIT = "submit"

    val keypadButtonValues = mapOf<Point, String>(
        Point(1, 1) to "1",
        Point(2, 1) to "2",
        Point(3, 1) to "3",
        Point(1, 2) to "4",
        Point(2, 2) to "5",
        Point(3, 2) to "6",
        Point(1, 3) to "7",
        Point(2, 3) to "8",
        Point(3, 3) to "9",
        Point(1, 4) to NOBUTTON,
        Point(2, 4) to "0",
        Point(3, 4) to CLEAR
    )

    var popupView: View? =null
    var popupWindow: PopupWindow?=null
    var activity: Activity? = null
    var callback: ((inputText: String, canceled:Boolean) -> Unit)? = null
    var hasPasswordChar=false
    var passwordString = "********************"

    fun input(
        activity: Activity,
        prompt: String,
        cancelText: String,
        nextText: String,
        inputText: String,
        hint: String,
        passwordChar: Char?,
        callback: (inputText: String, canceled:Boolean) -> Unit
    ): String {

        this.activity= activity
        this.callback=callback
        this.hasPasswordChar= (passwordChar!=null)
        if (hasPasswordChar) {
            this.passwordString = passwordChar.toString().repeat(20)
        }

        println("CHECKPOINT HASPASSWORDCHAR: $hasPasswordChar")

        val view = activity!!.getWindow().getDecorView().getRootView()
        // inflate the layout of the popup window
        val inflater = activity!!.getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        popupView = inflater.inflate(R.layout.activity_input, null)

        // inflate the layout of the popup window

        val width = LinearLayout.LayoutParams.MATCH_PARENT
        val height = LinearLayout.LayoutParams.MATCH_PARENT
        val focusable = true // lets taps outside the popup also dismiss it

        popupWindow = PopupWindow(popupView, width, height, focusable)

        // show the popup window
        // which view you pass in doesn't matter, it is only used for the window tolken
        popupWindow!!.showAtLocation(view, Gravity.CENTER, 0, 0)

        val txtInputPrompt = popupView!!.findViewById<TextView>(R.id.txtInputPrompt)

        val btnCancelInput = popupView!!.findViewById<Button>(R.id.btnCancelInput)
        val btnNextInput = popupView!!.findViewById<Button>(R.id.btnNextInput)
        val keypadImage = popupView!!.findViewById<ImageView>(R.id.keypadImage)
        val txtInput = popupView!!.findViewById<TextView>(R.id.txtInput)
        val vto: ViewTreeObserver = keypadImage.viewTreeObserver



        txtInputPrompt.text = prompt
        btnCancelInput.text = cancelText
        btnNextInput.text = nextText
        txtInput.text = inputText
        txtInput.hint = hint

        vto.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                keypadBounds = getImageBounds(keypadImage)
            }
        })
        keypadImage.setOnTouchListener(this)
        btnNextInput.setOnClickListener {
            this.callback!!(inputString,false)
        }
        btnCancelInput.setOnClickListener {
            println("CHECKPOINT CANCEL BUTTON CLICKED")
            this.callback!!(inputString,true)
        }
        return ""
    }

    fun dismiss() {
        popupWindow?.dismiss()
    }

    private fun getImageBounds(imageView: ImageView): RectF {
        var left = 0f
        var top = 0f
        var height = 0f
        var width = 0f
        val viewHeight = imageView.measuredHeight               //height of ImageView
        val viewWidth = imageView.measuredWidth                 //width of ImageView
        val imageHeight =
            imageView.drawable.intrinsicHeight                  //original height of image in ImageView
        val imageWidth =
            imageView.drawable.intrinsicWidth                   //original width of image in ImageView
        val heightRatio = viewHeight.toDouble() / imageHeight.toDouble()
        val widthRatio = viewWidth.toDouble() / imageWidth.toDouble()
        var ratio = if (heightRatio <= widthRatio) heightRatio else widthRatio
        height = (imageHeight.toDouble() * ratio).toFloat()
        width = (imageWidth.toDouble() * ratio).toFloat()
        top = ((viewHeight - height).toDouble() / 2).toFloat()
        left = ((viewWidth - width).toDouble() / 2).toFloat()
        return RectF(left, top, width, height)
    }

    override fun onTouch(v: View?, m: MotionEvent?): Boolean {
        if (v == null || m == null) return true
        if (v.id == R.id.keypadImage && m.action === MotionEvent.ACTION_DOWN) {
            var left = keypadBounds.left.toInt()
            var top = keypadBounds.top.toInt()
            var right = left + keypadBounds.right.toInt()
            var bottom = top + keypadBounds.bottom.toInt()
            var divX = keypadBounds.right.toFloat() / 3
            var divY = keypadBounds.bottom.toFloat() / 4
            if (m.x < left || m.x > right || m.y < top || m.y > bottom) return true
            var imageX = m.x - left
            var imageY = m.y - top
            val buttonPoint = Point(
                Math.ceil((imageX / divX).toDouble()).toInt(),
                Math.ceil((imageY / divY).toDouble()).toInt()
            )
            val buttonValue = keypadButtonValues[buttonPoint]
            if (buttonValue == null) return true
            when (buttonValue) {
                CLEAR -> {
                    if (inputString.isNotEmpty()) {
                        if (inputString.length == 1)
                            inputString = ""
                        else
                            inputString = inputString.slice(0 until inputString.length - 1)
                        popupView!!.findViewById<TextView>(R.id.txtInput).text = formatInputString(inputString)
                    }
                }
                NOBUTTON -> {
                }

                else -> { //All number buttons
                    inputString += buttonValue
                    popupView!!.findViewById<TextView>(R.id.txtInput).text = formatInputString(inputString)
                }
            }
        }
        return true
    }

    fun setPrompt(prompt: String) {
        val txtInputPrompt = popupView!!.findViewById<TextView>(R.id.txtInputPrompt)
        txtInputPrompt.text=prompt
    }

    fun setInputText(text: String) {
        val txtInput = popupView!!.findViewById<TextView>(R.id.txtInput)
        inputString=text
        txtInput.text=formatInputString(inputString)
    }

    private fun formatInputString(plaintText: String): String {
        return if (!this.hasPasswordChar) plaintText else passwordString.substring(0,plaintText.length)
    }
}