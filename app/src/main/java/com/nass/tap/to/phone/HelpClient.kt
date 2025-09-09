package com.nass.tap.to.phone

import android.app.Activity
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

object HelpClient {
    var androidId = ""
    fun showHelp(activity: Activity, merchantDetailJson: JSONObject) {
        val view = activity!!.getWindow().getDecorView().getRootView()
        // inflate the layout of the popup window
        val inflater = activity!!.getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        var popupView = inflater.inflate(R.layout.activity_help, null)

        // inflate the layout of the popup window

        val width = LinearLayout.LayoutParams.MATCH_PARENT
        val height = LinearLayout.LayoutParams.MATCH_PARENT
        val focusable = true // lets taps outside the popup also dismiss it

        var popupWindow = PopupWindow(popupView, width, height, focusable)

        // show the popup window
        // which view you pass in doesn't matter, it is only used for the window tolken
        popupWindow.showAtLocation(view, Gravity.CENTER, 0, 0)

        val merchantCode = merchantDetailJson.getString("merchant_code").toString()
        val terminalId = merchantDetailJson.getString("bank_terminal_id").toString()

        popupView.findViewById<TextView>(R.id.txtMerchantID).text = merchantCode
        popupView.findViewById<TextView>(R.id.txtTerminalID).text = terminalId

//        val txtMerchantID = popupView.findViewById<TextView>(R.id.txtDeviceID)
//        txtDeviceID.text = androidId

//        val txtAppVersionNum = popupView.findViewById<TextView>(R.id.txtAppVersionNum)
//        txtAppVersionNum.text = BuildConfig.VERSION_NAME;

        val btnHelpClose = popupView.findViewById<Button>(R.id.btnHelpClose)

        btnHelpClose.setOnClickListener {
            popupWindow.dismiss()
        }
    }
}