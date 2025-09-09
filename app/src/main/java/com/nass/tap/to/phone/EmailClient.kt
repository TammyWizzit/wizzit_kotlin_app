package com.nass.tap.to.phone

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.util.Patterns
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity.LAYOUT_INFLATER_SERVICE
import java.util.TimeZone


@SuppressLint("StaticFieldLeak")
object EmailClient {

    var androidId: String = ""

    var popupView: View? = null
    var popupWindow: PopupWindow? = null

    fun inputMail(
        activity: Activity,
        subject: String = "no subject",
        text: String = "",
        html: String = "",
        emailExtraParams: Map<String, Any> = mapOf(),
        response: (httpResponse: HTTPResponse) -> Unit
    ) {

        println("CHECKPOINT OPENING EMAIL POPUP")


        val view = activity.window.decorView.rootView
        val inflater = activity.getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val popupView = inflater.inflate(R.layout.popup_email, null)

        val popupWindow = PopupWindow(
            popupView,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        popupWindow.isFocusable = true
        popupWindow.showAtLocation(view, Gravity.CENTER, 0, 0)

        val container = popupWindow.contentView.parent as View
        val windowManager = activity.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val layoutParams = container.layoutParams as WindowManager.LayoutParams
        layoutParams.flags = WindowManager.LayoutParams.FLAG_DIM_BEHIND
        layoutParams.dimAmount = 0.9f
        windowManager.updateViewLayout(container, layoutParams)

        val btnSendEmail = popupView.findViewById<Button>(R.id.btnSendEmail)
        val btnCancelEmail = popupView.findViewById<Button>(R.id.btnCancelEmail)
        val txtEmailAddress = popupView.findViewById<EditText>(R.id.txtEmailAddress)
        val progressWheel =
            popupView.findViewById<ProgressBar>(R.id.progressEmail) // Replace with ProgressWheel if needed
        txtEmailAddress.setText("")

        btnSendEmail.setOnClickListener {
            val emailAddress = txtEmailAddress.text.toString()
            if (isValidEmail(emailAddress)) {
                // Show progress wheel and hide the send button
                btnSendEmail.visibility = View.GONE
                progressWheel.visibility = View.VISIBLE

                // Use submitMail instead of sendEmailRequest
                submitMail(emailAddress, subject, text, html, emailExtraParams) { httpResponse ->
                    println("CHECKPOINT submitMail RESPONSE $httpResponse")

                    // Hide progress wheel and show send button
                    progressWheel.visibility = View.GONE
                    btnSendEmail.visibility = View.VISIBLE

                    if (httpResponse.isSuccessful) {
                        popupWindow.dismiss()
                        showEmailSentPopup(activity)
                    } else {
                        Toast.makeText(
                            activity,
                            "Failed to send email. Please try again.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } else {
                Toast.makeText(activity, "Please enter a valid Email Address", Toast.LENGTH_LONG)
                    .show()
            }
        }

        btnCancelEmail.setOnClickListener {
            popupWindow.dismiss()
        }
        println("CHECKPOINT FINISHED SHOWING EMAIL POPUP")
    }

    fun submitMail(
        recipient: String,
        subject: String = "no subject",
        text: String = "",
        html: String = "",
        emailExtraParams: Map<String, Any> = mapOf(),
        response: (httpResponse: HTTPResponse) -> Unit
    ) {
        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.EMAILURL,
            mapOf(
                "mobile_device_id" to androidId,
                "to" to recipient,
                "subject" to subject,
                "text" to text,
                "html" to html,
                "emailProvider" to "nass",
                "time_zone" to TimeZone.getDefault().id
            ) + emailExtraParams
        ) as HTTPResponse  // Cast or convert the response to an HTTPResponse type if needed

        response(httpResponse)
    }

    fun isValidEmail(email: String): Boolean {
        return email.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }


    fun showEmailSentPopup(activity: Activity) {
        val inflater = activity.getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val popupView = inflater.inflate(R.layout.popup_email_sent, null)

        val sentPopupWindow = PopupWindow(
            popupView,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        sentPopupWindow.isFocusable = true

        val view = activity.window.decorView.rootView
        sentPopupWindow.showAtLocation(view, Gravity.CENTER, 0, 0)

        // Dim the background for the popup
        val container = sentPopupWindow.contentView.parent as View
        val windowManager = activity.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val layoutParams = container.layoutParams as WindowManager.LayoutParams
        layoutParams.flags = WindowManager.LayoutParams.FLAG_DIM_BEHIND
        layoutParams.dimAmount = 0.9f
        windowManager.updateViewLayout(container, layoutParams)

        // Dismiss popup when "OK" button is clicked
        val btnOk = popupView.findViewById<Button>(R.id.btnDone)
        btnOk.setOnClickListener {
            sentPopupWindow.dismiss()
        }
    }
}