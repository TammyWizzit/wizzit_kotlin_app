package com.nass.tap.to.phone

import android.app.Activity
import org.json.JSONObject

object SupervisorPinClient {

    //This must be set in MainActivity with the following code for the client to work
    //SupervisorPinClient.androidId= Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID)
    var androidId = ""

    fun requiresSupervisorPin(): RequiresSupervisorPinResponse {
        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.REQIRESSUPERVISORPINURL,
            mapOf(
                "mobile_device_id" to androidId
            )
        )
        println("CHECKPOINT HTTP RESPONSE $httpResponse")
        val json = JSONObject(httpResponse.content)
        val requiresSupervisorPin = json.getBoolean("requires_supervisor_pin")
        val hasSupervisorPin = json.getBoolean("has_supervisor_pin")
        return RequiresSupervisorPinResponse(requiresSupervisorPin, hasSupervisorPin)
    }

    fun insertSupervisorPin(pin: String): InsertSupervisorPinResponse {
        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.INSERTSUPERVISORPINURL,
            mapOf(
                "mobile_device_id" to androidId,
                "pin" to pin,
                "name" to "Default Supervisor"
            )
        )
        val json = JSONObject(httpResponse.content)
        val isInserted = json.getBoolean("is_inserted")
        val reason = json.getString("reason")
        val supervisorPinId = json.getString("supervisor_pin_id")
        val merchantId = json.getString("merchant_id")
        val name = json.getString("name")
        return InsertSupervisorPinResponse(isInserted, reason, supervisorPinId, merchantId, name)
    }

    fun verifySuperVisorPin(activity: Activity, verifySuperVisorPinResult: (verified: Boolean) -> Unit) {
        PopupKeypad.input(
            activity,
            "Authorize Refund: Enter Supervisor PIN",
            "Cancel",
            "Submit",
            "",
            "",
            '*'
        ) { inputText,canceled ->
            if (canceled) {
                PopupKeypad.setInputText("")
                PopupKeypad.dismiss()
                verifySuperVisorPinResult(false)
            } else {
                PopupKeypad.setInputText("")
                if (verifySupervisorPinRequest(inputText)) {
                    PopupKeypad.dismiss()
                    verifySuperVisorPinResult(true)
                } else {
                    PopupKeypad.setPrompt(activity.resources.getString(R.string.invalidSupPIN))
                    PopupKeypad.setInputText("")
                }
            }
        }
    }


    fun verifySuperVisorPinMT(activity: Activity, promptStr:String, verifySuperVisorPinResult: (verified: Boolean) -> Unit) {
        PopupKeypad.input(
            activity,
            promptStr,
            activity.resources.getString(R.string.done2),
            activity.resources.getString(R.string.submit),
            "",
            "",
            '*'
        ) { inputText,canceled ->
            if (canceled) {
                PopupKeypad.setInputText("")
                PopupKeypad.dismiss()
                verifySuperVisorPinResult(false)
            } else {
                PopupKeypad.setInputText("")

                if (verifySupervisorPinRequest(inputText)) {
                    PopupKeypad.dismiss()
                    verifySuperVisorPinResult(true)

                } else {
                    PopupKeypad.setPrompt(activity.resources.getString(R.string.invalidSupPIN))
                    PopupKeypad.setInputText("")
                    // verifySuperVisorPinResult(false)
                }
            }
        }
    }

    fun verifySupervisorPinRequest(pin: String): Boolean {
        if (pin == "") return false
        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.VERIFYSUPERVISORPINURL,
            mapOf(
                "mobile_device_id" to androidId,
                "pin" to pin
            )
        )
        val json = JSONObject(httpResponse.content)
        return json.getBoolean("pin_verified")
    }
}