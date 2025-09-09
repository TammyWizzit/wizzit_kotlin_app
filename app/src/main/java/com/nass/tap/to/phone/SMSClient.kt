package com.nass.tap.to.phone

import android.app.Activity
import android.util.Patterns
import android.widget.Toast

object SMSClient {

    var inputString = ""

    fun inputMSISDN(activity: Activity, message: String, response: (httpResponse: HTTPResponse) -> Unit): String {
        PopupKeypad.input(
            activity,
            activity.resources.getString(R.string.plsEnterMobile),
            activity.resources.getString(R.string.cancel),
            activity.resources.getString(R.string.submit),
            "",
            "",
            null
        ) { inputText, canceled ->
            PopupKeypad.setInputText("")

            if (canceled) {
                PopupKeypad.dismiss()
                response(HTTPResponse(false, null, -1, mapOf<String, String>(), ""))
            } else {
                if(inputText.isEmpty())
                {
                    Toast.makeText(activity, "Please enter Mobile Number", Toast.LENGTH_LONG).show()
                }
                else
                {
                    if(Patterns.PHONE.matcher(inputText).matches()
                        && (inputText.length > 9)
                        && (inputText.length < 13))
                    {
                        PopupKeypad.dismiss()
                        submitSMS(inputText, message) { httpResponse ->
                            response(httpResponse)
                        }
                    }
                    else {
                        Toast.makeText(activity, "Please enter valid Mobile Number", Toast.LENGTH_LONG).show()

                    }
                }
            }
        }
        return ""
    }

    fun submitSMS(msisdn: String, message: String, response: (httpResponse: HTTPResponse) -> Unit) {
        println("CHECKPOINT SUBMITTING SMS: $msisdn $message")
        var httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.SMSURL,
            mapOf(
                "msisdn" to msisdn,
                "message" to message
            )
        )
        println("CHECKPOINT HTTPRESPONSE: ${httpResponse.toString()}")
        response(httpResponse)
    }
}