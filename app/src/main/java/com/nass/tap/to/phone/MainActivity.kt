package com.nass.tap.to.phone

//import com.wizzitdigital.emv.sdk.EMVKeypadStyle

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.nfc.NfcAdapter
import android.Manifest
import android.R.attr.delay
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.util.Patterns
import android.util.TypedValue
import android.view.*
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel


import com.wizzitdigital.emv.sdk.EMVAdapter
import com.wizzitdigital.emv.sdk.EMVAdapterListener
import com.wizzitdigital.emv.sdk.EMVCfgVars
import com.wizzitdigital.emv.sdk.absapay.Beeper
//import kotlinx.android.synthetic.main.activity_transaction_history.*
import com.nass.tap.to.phone.databinding.ActivityTransactionHistoryBinding // ✅ Added for View Binding
import org.json.JSONObject
import java.io.IOException
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.*
import kotlin.concurrent.schedule
import android.widget.ImageView
import kotlin.math.min
import kotlin.math.abs

import androidx.activity.result.contract.ActivityResultContracts
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.google.android.gms.tasks.OnCompleteListener
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.RemoteMessage
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import com.wizzitdigital.emv.sdk.notifications.EmvNotificationsPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.sql.DriverManager.println
import com.wizzitdigital.emv.sdk.notifications.EmvMessagingListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.coroutines.withContext


class MainActivity : AppCompatActivity(), EMVAdapterListener,
    View.OnTouchListener, FirebaseListener {

    private lateinit var binding: ActivityTransactionHistoryBinding // ✅ Added binding reference

    private var day = 0
    private var month = 0
    private var year = 0
    private var hour = 0
    private var minute = 0
    private var userRef = ""
    private var deviceTimezone = TimeZone.getDefault().id

    private var retryCardTap = false;

//    private var txRef = 0

    //    private val merchantId = "696f32e0-b020-11ec-bcfd-a91e9911d187" //qa
    private var androidId = ""

    private var qrMsisdn = ""

    private val ISABSA = "isAbsa"
    private lateinit var emvAdapter: EMVAdapter

    private var isCurrentActivity = false
    private val merchantToken = "1234567788="
    private var ref_id = ""
    private var txDateAndTime = ""
    private var txType = "Purchase"
    private var otpMessage = ""
    private var amount = "0"
    private var sb = StringBuilder()


    private var mTimeoutTimer: CountDownTimer? = null
    private var mProgressWheel: ProgressWheel? = null

    private var mWheelColorRed = 0
    private var mWheelColorOrange = 0
    private var mWheelColorGreen = 0
    private var isRefundPayment = false


    private var initCount = 0
    private var sessionInitialized = false
    private var merchantDetailJson = JSONObject()
    private var deviceId: String = ""

    private var merchantName: String = ""

    private var trxAmount: String = ""
    private var keypadBounds = RectF(0f, 0f, 0f, 0f)
    private var inputString = ""
    private val CLEAR = "clear"
    private val NOBUTTON = ""
    private val SUBMIT = "submit"
    private var txReport = TxReport(this)
    private var meta = mutableMapOf<String, String>()
    private val MERCHANT_NAME = "WIZZITPay"
    private var inIndentTrans: Boolean = false


    private val currencySymbol = "IQD"
    private val currencyExponent = 3

    private val currencyFormat = "0.${"0".repeat(currencyExponent)}"
    private val currencyDivisor = Math.pow(10.00, currencyExponent.toDouble())

    private var minAmount = 0
    private var maxAmount = 100000000000

    private val appName = "NASS"

    private var transType = "Purchase"
    // Declare the launcher at the top of your Activity/Fragment:
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            // FCM SDK (and your app) can post notifications.
        } else {
            // TODO: Inform user that that your app will not show notifications.
        }
    }

    enum class CurrentView {
        TRANSACTION_HISTORY, TRANSACTION
    }

    private var currentView: CurrentView = CurrentView.TRANSACTION

    enum class InputStep {
        SETUP_SUPERVISOR_PIN, SUPERVISOR_PIN, OTP, PURCHASE_TIP, PURCHASE, SMS, REFUND, QRCODE
    }

    enum class DateField {
        TXREPORTFROM, TXREPORTTO
    }

    private var dateField: DateField = DateField.TXREPORTFROM

    var currentInputStep = InputStep.PURCHASE

    var created = false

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

//    override fun onCreate(savedInstanceState: Bundle?) {
//        println("CHECKPOINT MAINACTIVITY ONCREATE")
//
//        handlePaymentLink()
//
//        if (!created) {
//            emvAdapter = EMVAdapter(this, null)
//
//            created = true
//            super.onCreate(savedInstanceState)
//
//            val window: Window = getWindow()
//
//            PopupKeypad.activity = this
//
//            val androidId = emvAdapter.mobileDeviceId
//
//            SupervisorPinClient.androidId = androidId
//            EmailClient.androidId = androidId
//            HelpClient.androidId = androidId
//
//
//            window.setFlags(
//                WindowManager.LayoutParams.FLAG_SECURE,
//                WindowManager.LayoutParams.FLAG_SECURE
//            );
//
//            setContentView(R.layout.init_adapter)
//
//            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
//            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
//            supportActionBar?.hide()
//
//            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
//
//            if (IndentState.AdapterInitialized) {
//                emvAdapter.setAdapterActivity(this)
//            } else {
//                emvAdapter.setConfig(EMVCfgVars.PIN_REQUIREMENT, 1)
//                emvAdapter.setConfig(EMVCfgVars.SIGNATURE_FLAG, 1)
//                emvAdapter.setConfig(EMVCfgVars.CURRENCY_EXPONENT, 3)
//                emvAdapter.setConfig(EMVCfgVars.CURRENCY_CODE, "0368")
//                emvAdapter.setConfig(EMVCfgVars.COUNTRY_CODE, "0368")
//                emvAdapter.setConfig(EMVCfgVars.READER_LIMIT, 99999.999)
//                emvAdapter.setConfig(EMVCfgVars.TX_TYPE, "00")
//                emvAdapter.setConfig(EMVCfgVars.OVERRIDE_MASTERCARD_PROFILE_CONFIG, true)
//                emvAdapter.setConfig(EMVCfgVars.MOCK_AUTH_CODE, "00")
//                emvAdapter.setConfig(ISABSA, true)
//                emvAdapter.setConfig(EMVCfgVars.REQUEST_TIMEOUT, 25)
//                txType = "Purchase"
//
//
//                initCount = 0
//                deviceId = emvAdapter.mobileDeviceId
//                isRegistered()
//
//                updateInitText(resources.getString(R.string.checkingDeviceReg))
//                var registered = emvAdapter.checkDeviceRegistration()
//            }
//        }
//    }

    private fun askNotificationPermission() {
        // This is only necessary for API level >= 33 (TIRAMISU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // FCM SDK (and your app) can post notifications.
            } else if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                // TODO: display an educational UI explaining to the user the features that will be enabled
                //       by them granting the POST_NOTIFICATION permission. This UI should provide the user
                //       "OK" and "No thanks" buttons. If the user selects "OK," directly request the permission.
                //       If the user selects "No thanks," allow the user to continue without notifications.
            } else {
                // Directly ask for the permission
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var ret = -1
    var tag = "WizzitPrintTest"

    //  c
    var firebaseID: String = ""
    private var notifications: EmvNotificationsPlatform = EmvNotificationsPlatform.getInstance()

    //GOT THIS WHILE APP WAS RUNNING
    private val messageReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent) {
            // text_view_notification.text = intent.extras?.getString("message")
            println("CHECKPOINT FB MSG RECEIVED ${intent.extras?.toString()}")
        }
    }

    override fun onStart() {
        super.onStart()
        LocalBroadcastManager.getInstance(this)
            .registerReceiver(messageReceiver, IntentFilter("MyData"))
    }

    override fun onStop() {
        super.onStop()
        LocalBroadcastManager.getInstance(this).unregisterReceiver(messageReceiver)
    }



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityTransactionHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        supportActionBar?.hide()
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)

        println("CHECKPOINT MAINACTIVITY ONCREATE")
        initNetworkCheck()

        if (MainActivity.isPushNotification == true) {
            waitForAdapterAndHandlePush() // ✅ safer call
        }
    }


    companion object {
        private var created = false
        private lateinit var txType: String
        private var initCount = 0
        private lateinit var deviceId: String
        var isPushNotification: Boolean = false


    }


    private fun waitForAdapterAndHandlePush() {
        GlobalScope.launch(Dispatchers.Main) {
            var retries = 0
            while (!IndentState.AdapterInitialized && retries < 50) {
                delay(100)
                retries++
            }

            if (IndentState.AdapterInitialized) {
                println("CHECKPOINT Adapter Ready—Handling Push")
                handlePaymentLink()
            } else {
                println("CHECKPOINT Timeout waiting for adapter initialization")
            }
        }
    }

    private fun isNfcEnabled(context: Context): Boolean {
        // Get the NFC adapter
        val nfcAdapter: NfcAdapter = NfcAdapter.getDefaultAdapter(context) ?: return false

        // Check if NFC is supported
        return if (nfcAdapter.isEnabled) {
            true
        } else {
            val intent = Intent(android.provider.Settings.ACTION_NFC_SETTINGS)
            context.startActivity(intent)
            false
        }
    }

    private fun initNetworkCheck() {
        var isNFCSupported = isNfcEnabled(this)
        if (NetworkUtils.isInternetAvailable(this) && isNFCSupported) {
            handlePaymentLink()

            if (!created) {
                created = true
                val window: Window = getWindow()
                PopupKeypad.activity = this
                setContentView(R.layout.init_adapter)

                window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                supportActionBar?.hide()

                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                initCount = 0


                if (ActivityCompat.checkSelfPermission(
                        applicationContext,
                        Manifest.permission.CAMERA
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    println("CHECKPOINT Camera permissions")
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 10)
                } else {
                    println("CHECKPOINT have camera  permissions")
                    updateInitText("Checking device registration")
                    initAdapter()
                }
            }

        } else {

            var title = "No internet connection"
            var message = "Please check your internet connection and reconnect or enable your data, then try again."

            if(!isNFCSupported){
                Toast.makeText(this, "Enable NFC make Contactless Payments.", Toast.LENGTH_SHORT).show()
                title = "NFC not enabled"
                message = "Please check your NFC settings and enable your NFC, then try again."
            }

            val builder = AlertDialog.Builder(this)

            builder.setTitle(title)
            builder.setMessage(message)
            builder.setPositiveButton("Try Again") { _dialog, which -> initNetworkCheck() }
//            builder.setNegativeButton("Close APP") { dialog, which -> exitProcess(0) }

            val dialog: AlertDialog = builder.create()
            dialog.show()

        }
    }

    fun initAdapter() {
        emvAdapter = EMVAdapter(this, null)
        var androidId = emvAdapter.mobileDeviceId
        //HelpClient.androidId = androidId

        SupervisorPinClient.androidId = androidId
        EmailClient.androidId = androidId
        HelpClient.androidId = androidId
        androidId = emvAdapter.mobileDeviceId
        MyFirebaseService.deviceId = androidId

        Firebase.crashlytics.setUserId(emvAdapter.mobileDeviceId)
        println("CCHECKPOINT deviceid $androidId")
//        window.setFlags(
//            WindowManager.LayoutParams.FLAG_SECURE,
//            WindowManager.LayoutParams.FLAG_SECURE
//        );
        if (IndentState.AdapterInitialized) {
            emvAdapter.setAdapterActivity(this)
        } else {
            emvAdapter.setConfig(EMVCfgVars.PIN_REQUIREMENT, 1)
                emvAdapter.setConfig(EMVCfgVars.SIGNATURE_FLAG, 1)
                emvAdapter.setConfig(EMVCfgVars.CURRENCY_EXPONENT, 3)
                emvAdapter.setConfig(EMVCfgVars.CURRENCY_CODE, "0368")
                emvAdapter.setConfig(EMVCfgVars.COUNTRY_CODE, "0368")
                emvAdapter.setConfig(EMVCfgVars.READER_LIMIT, 99999.999)
                emvAdapter.setConfig(EMVCfgVars.TX_TYPE, "00")
                emvAdapter.setConfig(EMVCfgVars.OVERRIDE_MASTERCARD_PROFILE_CONFIG, true)
                emvAdapter.setConfig(EMVCfgVars.MOCK_AUTH_CODE, "00")
                emvAdapter.setConfig(ISABSA, true)
                emvAdapter.setConfig(EMVCfgVars.REQUEST_TIMEOUT, 25)
                txType = "Purchase"


            initCount = 0
                deviceId = emvAdapter.mobileDeviceId
                isRegistered()

                updateInitText(resources.getString(R.string.checkingDeviceReg))
            var registered = emvAdapter.checkDeviceRegistration()
            //            contractButton!!.visibility = View.INVISIBLE
            FirebaseApp.initializeApp(this)
            FirebaseMessaging.getInstance().token.addOnCompleteListener(OnCompleteListener { task ->
                if (!task.isSuccessful) {
                    return@OnCompleteListener
                }
                val token = task.result
                firebaseID = token.toString()
                val httpResponse = HTTPSClient.httpsJSONRequest(
                    URLs.UPDATE_FIREBASE_URL,
                    mapOf(
                        "deviceid" to deviceId,
                        "firebase_id" to firebaseID
                    )
                )
                println("CHECKPOINT FIREBASE TOKEN MAIN ACTIVITY '" + firebaseID + "'")
            })
            handlePaymentLink()

            askNotificationPermission()


        }
    }


    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            10 -> {
                // If request is cancelled, the result arrays are empty.
                if ((grantResults.isNotEmpty() &&
                            grantResults[0] == PackageManager.PERMISSION_GRANTED)
                ) {
                    updateInitText("Checking device registration")
                    initAdapter()
                } else {
                    Toast.makeText(
                        applicationContext,
                        "Cannot Continue. This application needs camera permissions to prevent card recording.",
                        Toast.LENGTH_LONG
                    )
                }
                return
            }

            else -> {
                println("CHECKPOINT requestCode $requestCode")
            }

            // Add other 'when' lines to check for other
            // permissions this app might request.
        }
    }



    private fun handlePaymentLink() {
        if (!::emvAdapter.isInitialized) {
            println("CHECKPOINT emvAdapter not initialized — skipping handlePaymentLink")
            return
        }

        val action: String? = intent?.action
        val data: Uri? = intent?.data

        val outer = this
        CoroutineScope(Dispatchers.IO).launch {
            notifications.startSubscription(
                URLs.WSURL,
                emvAdapter.mobileDeviceId,
                listener = object : EmvMessagingListener() {
                    override fun onPaymentSession(payment: Any) {
                        outer.onPaymentSession(payment)
                    }

                    override fun onError(error: Any) {
                        outer.onError(error)
                    }

                    override fun onSubscription(subscribed: Boolean, subscriptionId: String) {
                        outer.onSubscription(subscribed, subscriptionId)
                    }
                }
            )
        }
    }


    private fun onSubscription(subscribed: Boolean, subscriptionId: String) {
        if (subscribed == true) {
            println("MainActivity CHECKPOINT SUBSCRIBED TO NOTIFICATIONS")
        } else {
            println("MainActivity CHECKPOINT FAILED TO SUBSCRIBE TO NOTIFICATIONS")
        }
    }


    private fun onError(error: Any) {

    }

    private fun onPaymentSession(payment: Any) {
        println("MainActivity CHECKPOINT onPaymentSession(${payment.toString().trim()})")
        runOnUiThread {
            val httpResponse = HTTPSClient.httpsJSONRequest(
                URLs.CPSESSIONURL,
                mapOf(
                    "receipt" to "true",
                    "session_id" to payment.toString().trim(),
                ),
                mapOf(
                    "Authorization" to AuthHeaders.BASICAUTHHEADERAREEBA,
                    "Content-Type" to "application/json",
                )
            )
            val json = Json.parseToJsonElement(httpResponse.content.toString())
            val data = json.jsonObject.toMap()
            println("MainActivity: data: $data")

            amount =  json.jsonObject.get("session_data")?.jsonObject?.get("amount").toString();
            ref_id = json.jsonObject.get("session_data")?.jsonObject?.get("ref_id").toString().trim('"')
            userRef = ref_id

            IndentState.TransactionParams = mapOf(
                "amount" to amount,
                "ref_id" to ref_id
            )
//            IndentState.AdapterInitialized = false
            IndentState.InTransaction = true


            println("IndentState.TransactionParams = ${IndentState.TransactionParams.toString()}")

            val ownReference = findViewById<EditText>(R.id.editRef)
            if (IndentState.TransactionParams.get("ref_id") != null && ownReference != null) {
                ownReference.setText(
                    IndentState.TransactionParams.get("ref_id").toString().trim('"')
                )
            }
            if (IndentState.TransactionParams.get("amount") != null && findViewById<TextView>(R.id.txtInput) != null) {
                findViewById<TextView>(R.id.txtInput).text = formatInputString()
            }
            inIndentTrans = true
//            showKeypad(InputStep.PURCHASE)
            doConditionalTipStep()

        }
    }


    private fun isRegistered(): Map<String, Boolean> {
        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.CHECKREGISTRATIONURL,
            mapOf(
                "device_id" to deviceId
            )
        )

        println("Checkpoint isRegistered httpResponse $httpResponse")

        if (httpResponse.hasException) {
            return mapOf("isError" to true, "isRegistered" to false)
        }
        val json = JSONObject(httpResponse.content.toString())
        println("Checkpoint isRegistered json $json")
        merchantDetailJson = json

        return mapOf("isError" to false, "isRegistered" to json.getBoolean("is_registered"))
    }

    private fun initApp() {
        showInitProgress()

        runOnUiThread {
            Handler().postDelayed({
                emvAdapter.initAdapter()
            }, 200)
        }
    }

    private fun updateInitText(text: String) {
        runOnUiThread() {
            (findViewById<TextView>(R.id.txtStage)).text = text
        }
    }

    private fun showInitProgress() {
        runOnUiThread() {
            if (sessionInitialized) return@runOnUiThread
            try {
                val txtInit = (findViewById<TextView>(R.id.txtStage))
                when (initCount) {
                    0 -> {
                        txtInit.text = resources.getString(R.string.initServerDialog)
                    }

                    1 -> {
                        txtInit.text = resources.getString(R.string.checkDevInt)
                    }

                    2 -> {
                        txtInit.text = resources.getString(R.string.verifyDevID)
                    }

                    3 -> {
                        txtInit.text = resources.getString(R.string.estSecCha)
                    }
                }
                initCount++
                if (initCount < 4) {
                    Timer().schedule(1500) {
                        showInitProgress()
                    }
                }
            } catch (ex: Exception) {
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (retryCardTap) return

        println("CHECKPOINT ONRESUME ${IndentState.AdapterInitialized}")
        isCurrentActivity = true

        if (IndentState.AdapterInitialized) {
            if (IndentState.ReturningResult) {
                println("CHECKPOINT RETURNING RESULT")
                IndentState.ReturningResult = false
                this.moveTaskToBack(true)
            } else {
                println("CHECKPOINT CALLING doFirstTxStep() from onResume()")
                emvAdapter.cancelSession()
                doFirstTxStep()
            }

            // ✅ Push notification flow
            if (MainActivity.isPushNotification == true && ::emvAdapter.isInitialized) {
                println("CHECKPOINT PUSH NOTIFICATION FLOW TRIGGERED")
                handlePaymentLink()
                MainActivity.isPushNotification = false
            }
        }

        // ✅ Indent transaction block
        if (inIndentTrans) {
            inIndentTrans = false
            println("CHECKPOINT IN INDENT TRANSACTION ${IndentState.AdapterInitialized}")
            try {
                emvAdapter.setConfig(EMVCfgVars.TX_TYPE, "00")
                val ref = IndentState.TransactionParams.get("ref_id").toString().trim('"')
                meta.put("reference", ref)
                initSession()
            } catch (ex: Exception) {
                println("CHECKPOINT EXCEPTION IN INDENT BLOCK: ${ex.message}")
            }
        }
    }

    override fun onPause() {
        super.onPause()
        isCurrentActivity = false
    }


    private fun handleIndentTransaction() {
        if (inIndentTrans) {
            inIndentTrans = false
            println("CHECKPOINT IN INDENT TRANSACTION ${IndentState.AdapterInitialized}")
            try {
                emvAdapter.setConfig(EMVCfgVars.TX_TYPE, "00")
                val ref = IndentState.TransactionParams.get("ref_id").toString().trim('"')
                meta.put("reference", ref)

                // ✅ Added as requested
                initSession()

            } catch (ex: Exception) {
                println("CHECKPOINT EXCEPTION IN INDENT BLOCK: ${ex.message}")
            }
        }
    }


    private fun initSession() {
        println("CHECKPOINT INIT SESSION (ISCURRENTACTIVITY $isCurrentActivity)")
        try {
            runOnUiThread {
                val currentTime = Calendar.getInstance().timeInMillis
                ref_id =
                    if (IndentState.InTransaction && IndentState.TransactionParams.containsKey("ref_id"))
                        IndentState.TransactionParams["ref_id"] as String
                    else
                        currentTime.toString()

                if (isCurrentActivity) {
                    try {
                        txType = "Purchase"
                        emvAdapter.setConfig(EMVCfgVars.TX_TYPE, "00")
                        meta.put("reference", userRef)

                        emvAdapter.initSession(
                            merchantToken,
                            ref_id,
                            amount.toInt(10),
                            meta
                        )
                    } catch (ex: Exception) {
                        println("CHECKPOINT EXCEPTION IN INITSESSION INNER: ${ex.message}")
                    }
                } else {
                    Timer().schedule(5000) {
                        initSession()
                    }
                }
            }
        } catch (ex: Exception) {
            println("CHECKPOINT EXCEPTION IN INITSESSION OUTER: ${ex.message}")
        }
    }

    private fun initRefundSession(txId: String, amount: Long) = try {
        runOnUiThread {
            isRefundPayment = true
            val currentTime = Calendar.getInstance().timeInMillis
            ref_id =
                if (IndentState.InTransaction && IndentState.TransactionParams.containsKey("ref_id"))
                    IndentState.TransactionParams["ref_id"] as String
                else
                    currentTime.toString()
            if (isCurrentActivity) {
                try {
                    txType = "Refund"
                    emvAdapter.setConfig(EMVCfgVars.PIN_REQUIREMENT, 1)
                    emvAdapter.setConfig(EMVCfgVars.TX_TYPE, "20")
                    transType = "Refund"
                    this.amount = amount.toString()
                    emvAdapter.initSession(
                        merchantToken,
                        ref_id,
                        amount,
                        mapOf(
                            "payment_tx_log_id" to txId
                        )
                    ) //, "http://d7048b11.ngrok.io"
                } catch (ex: Exception) {
                    // println("EXEPTION INITSESIOIN ${ex.printStackTrace()}")
                }
            } else {
                Timer().schedule(5000) {
                    initSession()
                }
            }
        }
    } catch (_: Exception) {
    }

    fun cancelSessionClicked(view: View) {
        runOnUiThread {
            try {
                emvAdapter.cancelSession()
                inIndentTrans = false
                amount =  "0"
                ref_id = ""
                userRef = ""
                IndentState.TransactionParams = mapOf()
                showKeypad(InputStep.PURCHASE)
            } catch (e: Exception) {
            }
//            setContentView(R.layout.activity_main)
//                mTimeoutTimer!!.cancel()
//            amount = "0"
        }
    }

    fun cancelInputClicked(view: View) {
        when (currentInputStep) {
            InputStep.OTP -> {

            }

            InputStep.PURCHASE -> {
                //do nothing, cancel button not visible on amount capture
            }

            InputStep.SMS -> {
                showReceipt()
            }

            InputStep.QRCODE -> {
                showReceipt()
            }

            else -> {
                showReceipt()
            }
        }
    }

    private fun showInputProgressWheel() {
        runOnUiThread {
            findViewById<Button>(R.id.btnNextInput).visibility = View.GONE
            findViewById<ProgressBar>(R.id.progressInput2).visibility = View.VISIBLE
        }
    }

    private fun hideInputProgressWheel() {
        runOnUiThread {
            findViewById<Button>(R.id.btnNextInput).visibility = View.VISIBLE
            findViewById<ProgressBar>(R.id.progressInput2).visibility = View.GONE
        }
    }


    fun submitInputClicked(view: View) {
        when (currentInputStep) {
            InputStep.SETUP_SUPERVISOR_PIN -> {
                showInputProgressWheel()
                setupSupervisorPin()
            }

            InputStep.OTP -> {
                showInputProgressWheel()
                submitOTP(view)
            }

            InputStep.PURCHASE -> {
                if (inputString.isNotEmpty()) {
                    amount = inputString
                    // Configure DecimalFormat for commas as decimal separators
                    val decimalFormatSymbols = DecimalFormatSymbols(Locale.FRANCE).apply {
                        decimalSeparator = '.'
                        groupingSeparator = ','
                    }
                    val decim = DecimalFormat("#,##0.000", decimalFormatSymbols)
                    // Get Reference to cancel button; and show button.
                    var cancelButton = findViewById<Button>(R.id.btnCancelInput)
                    var editRef = findViewById<EditText>(R.id.editRef)
                    userRef = editRef.text.toString()
                    cancelButton.visibility = View.GONE
                    cancelButton.setOnClickListener {
                        emvAdapter.cancelSession()
                    }
                    println("ST:   Amount ${amount.length} ")


                    if (amount.toLong() < minAmount) {
                        runOnUiThread {
                            var numericAmount = minAmount.toDouble() / currencyDivisor
                            var toast = Toast.makeText(
                                this,
                                "Minimum amount of $currencySymbol ${decim.format(numericAmount)} required",
                                Toast.LENGTH_SHORT
                            )
                            toast.setGravity(Gravity.CENTER_VERTICAL, 0, 0)
                            toast.show()
                        }
                    } else if (amount.toLong() > maxAmount) {
                        runOnUiThread {
                            var numericAmount = maxAmount.toDouble() / currencyDivisor
                            var toast = Toast.makeText(
                                this,
                                "Maxium amount $currencySymbol ${decim.format(numericAmount)} exceeded",
                                Toast.LENGTH_SHORT
                            )
                            toast.setGravity(Gravity.CENTER_VERTICAL, 0, 0)
                            toast.show()
                        }
                    } else {
//                        setText("11")
                        println("CHECKPOINT AMOUNT SUBMITTED")
//                        setText("12")
                        showInputProgressWheel()
//                        setText("13")
//                        setText("14")
                        doConditionalTipStep()
                    }
                }
            }

            InputStep.PURCHASE_TIP -> {
                if (inputString.isNotEmpty()) {
                    meta.put("tip", inputString)
                    showInputProgressWheel()
                    println("CHECKPOINT TIP SUBMITTED")
                    initSession()
                }
            }

            InputStep.SMS -> {
                showInputProgressWheel()
                submitReceiptSMS()
            }

            InputStep.QRCODE -> {
                showInputProgressWheel()
                qrMsisdn = inputString
                showQRCode()
            }

            InputStep.SUPERVISOR_PIN -> TODO()
            InputStep.REFUND -> TODO()
        }
    }

    override fun onDeviceUnRegistrationComplete(p0: Boolean, p1: String) {
//        TODO("Not yet implemented")
    }

    private fun submitReceiptSMS() {

        if (inputString.isEmpty()) {
            Toast.makeText(this@MainActivity, "Please enter a Mobile Number", Toast.LENGTH_LONG)
                .show()
            hideInputProgressWheel()
        } else {
            if ((Patterns.PHONE.matcher(inputString).matches())
                && (inputString.length > 9)
                && (inputString.length < 13)
            ) {
                runOnUiThread {
                    (findViewById<TextView>(R.id.txtInputPrompt)).text =
                        resources.getString(R.string.sendingSMS)
                    (findViewById<Button>(R.id.btnCancelInput)).visibility = View.INVISIBLE
                    (findViewById<ImageView>(R.id.keypadImage)).visibility = View.INVISIBLE
                    (findViewById<Button>(R.id.btnNextInput)).visibility = View.INVISIBLE
                    val card = if (TransactionResult.sessionData.containsKey("binId"))
                        TransactionResult.sessionData["binId"] + " **** " + TransactionResult.sessionData["panId"]
                    else
                        "**** **** **** ****"
                    var trxSymbol = ""
                    Handler().postDelayed({
                        val success =
                            when (txType) {
                                "Purchase" -> {
                                    if (TransactionResult.isSuccessful) resources.getString(R.string.paymentApr) else resources.getString(
                                        R.string.paymentFai
                                    )
                                }

                                else -> {
                                    trxSymbol = "-"
                                    if (TransactionResult.isSuccessful) resources.getString(R.string.refApr) else resources.getString(
                                        R.string.refFai
                                    )
                                }
                            }
                        var useUserRef = if (userRef == "") ""
                        else resources.getString(R.string.referenceNum) + ": $userRef \n"
                        val message = "NASS  \n" +
                                useUserRef +
                                resources.getString(R.string.merchant) + ": ${
                            merchantDetailJson.getString(
                                "merchant_name"
                            )
                        }\n" +
                                resources.getString(R.string.amount) + ": $currencySymbol ${trxSymbol}$trxAmount\n" +
                                resources.getString(R.string.status) + ": $success\n" +
                                resources.getString(R.string.dateTime) + ": $txDateAndTime \n" +
                                resources.getString(R.string.card) + ": $card \n" +
                                resources.getString(R.string.mid) + ": ${TransactionResult.sessionData["mid"].toString()}  \n" +
                                resources.getString(R.string.authCode) + " ${TransactionResult.statusCode}\n" +
                                "RRN:       ${TransactionResult.sessionData["rrn"].toString()}"
//                    resources.getString(R.string.responseCode) + ": $txCode"
                        SMSClient.submitSMS(inputString, message) { httpResponse -> {} }
                        showReceipt()
                    }, 500)
                }
            } else {
                Toast.makeText(
                    this@MainActivity,
                    "Please enter valid Mobile Number",
                    Toast.LENGTH_LONG
                ).show()
                hideInputProgressWheel()
            }
        }
    }


    fun showQRCode() {
        runOnUiThread {
            setContentView(R.layout.activity_qrcode)
            val response = CardNotPresentClient.getSession(
                amount,
                qrMsisdn,
                ref_id
            )
            val txtQRCodeError = findViewById<TextView>(R.id.txtQRCodeError)
            val btnCloseQRCode = findViewById<Button>(R.id.btnCloseQRCode)
            val imgQRCode = findViewById<ImageView>(R.id.imgQRCode)
            if (response.hasException) {
                txtQRCodeError.text = if (response.exception != null) {
                    response.exception!!.message.toString()
                } else {
                    if (response.statusCode == 401) {
                        resources.getString(R.string.unauthed)
                    } else {
                        resources.getString(R.string.errorServ)
                    }
                }
            } else {
                val displayMetrics = resources.displayMetrics

                val size = displayMetrics.widthPixels.coerceAtMost(displayMetrics.heightPixels)
                val bitmap = response.link.encodeAsQrCodeBitmap(size, null)
                imgQRCode.setImageBitmap(bitmap)
                txtQRCodeError.text = ""
            }
            btnCloseQRCode.setOnClickListener {
                showKeypad(InputStep.PURCHASE)
            }
        }
    }

    fun receiptDone(view: View) {

        if (IndentState.InTransaction) {
            IndentState.InTransaction = false
            IndentState.ReturningResult = true
            showIndent()
            //return result
            val switchActivityIntent = Intent(this, IndentActivity::class.java)
            switchActivityIntent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            startActivity(switchActivityIntent)
        } else {
            doFirstTxStep()
        }
    }

    private fun sendSMSClicked() {
        showKeypad(InputStep.SMS)
//        runOnUiThread {
//            setContentView(R.layout.activity_sms)
//            amount = "0"
//        }
    }

    private fun checkSupervisorPinRequirement() {
        val pinRequirement = SupervisorPinClient.requiresSupervisorPin()
        if (pinRequirement.requiresSupervisorPin && !pinRequirement.hasSupervisorPin) {
            showKeypad(InputStep.SETUP_SUPERVISOR_PIN)
        } else {
            initApp()
        }
    }

    private fun setupSupervisorPin() {
        val insertPinResponse = SupervisorPinClient.insertSupervisorPin(inputString)
        if (insertPinResponse.isInserted) {
            initApp()
        } else {
            showKeypad(InputStep.SETUP_SUPERVISOR_PIN)
            Toast.makeText(
                getApplicationContext(),
                "PIN creation failed: ${insertPinResponse.reason}",
                Toast.LENGTH_SHORT
            ).show();
        }
    }

    fun submitOTP(view: View) {
        var otp = inputString
        emvAdapter.registerDevice(inputString, null, androidId)
    }

    private fun stopTimer() {
        if (mTimeoutTimer != null) {
            mTimeoutTimer!!.cancel()
        }
    }

    private fun resetRefundText() {
        isRefundPayment = false  // Reset refund flag

        runOnUiThread {
            val txtPaymentTextView = findViewById<TextView>(R.id.txtTapTitle)
            txtPaymentTextView?.text = "Payment Amount"  // Update UI immediately
        }
    }

    private fun doFirstTxStep() {
        println("CHECKPOINT doFirstTxStep. IndentState: ${IndentState.toString()}")

        if (IndentState.InTransaction) {
            meta.clear()
            for ((key, value) in IndentState.TransactionParams) {
                if (key != "amount" && key != "acquireTip" && key != "transactionType") {
                    meta.put(key, value.toString())
                }
            }
            if (IndentState.TransactionParams.containsKey("amount")) {
                amount = IndentState.TransactionParams.get("amount").toString()
                doConditionalTipStep()
            } else {
                showKeypad(InputStep.PURCHASE)
            }
        } else {
            if (IndentState.IndentOnlyApplication) {
                showIndent()
            } else {
                showKeypad(InputStep.PURCHASE)
            }
        }
    }

    fun doConditionalTipStep() {
        if (IndentState.InTransaction) {
            println("CHECKPOINT IN TRANSACTION")
            if (IndentState.TransactionParams.containsKey("tip")) {
                initSession()
            } else {
                if (IndentState.TransactionParams.containsKey("acquireTip")
                    && IndentState.TransactionParams.get("acquireTip") as Boolean
                ) {
                    showKeypad(InputStep.PURCHASE_TIP)
                } else {
                    initSession()
                }
            }
        } else {
            println("CHECKPOINT STARTING PAYMENT")
            IndentState.InTransaction = true
            initSession()
        }
    }

    override fun onAdapterInitComplete(isInitialized: Boolean, reason: String) {
        if (isInitialized) {
            IndentState.AdapterInitialized = true
            sessionInitialized = true
            println("CHECKPOINT CALLING doFirstTxStep() from onAdapterInitComplete()")
            doFirstTxStep()
            if (IndentState.ReturningResult == true) {
                println("CHECKPOINT RETURNING RESULT")
                IndentState.ReturningResult = false
                this.moveTaskToBack(true);
            }
        }
    }


    override fun onAdapterInitializing() {
        //do nothing
    }

    override fun onCardProcessing() {
        println("CHECKPOINT CARD PROCESSING")
        runOnUiThread {
            findViewById<TextView>(R.id.txtTapTitle)?.text = resources.getString(R.string.plsWait)

            findViewById<TextView>(R.id.txtTapDescription)?.apply {
                text = resources.getString(R.string.processingCard)
                visibility = View.VISIBLE  // Ensure "Processing Card" is shown
                setPadding(
                    0,
                    20,
                    0,
                    0
                )  // Add padding (top space between "Please Wait" and "Processing Card")
            }

            findViewById<TextView>(R.id.txtinstruction)?.visibility =
                View.GONE  // Hide instructions
        }
    }


    @SuppressLint("WrongConstant")
    override fun onCardProcessingComplete() {
        println("CHECKPOINT CARD complete")

        runOnUiThread {
            try {
                stopTimer()
                (findViewById<TextView>(R.id.txtTapTitle)).text =
                    resources.getString(R.string.removeCard)
                (findViewById<TextView>(R.id.txtTapDescription)).text =
                    resources.getString(R.string.plsRemoveCard)
                (findViewById<TextView>(R.id.txtConfirmAmt)).text = ""
                (findViewById<Button>(R.id.btnCancel)).isEnabled = false
                (findViewById<TextView>(R.id.txtTapStatus)).text = ""
                Beeper.beep(300)
            } catch (ex: Exception) {
            }
        }
    }

    override fun onCardProcessingNotify(message: String) {
        println("CHECKPOINT CARD NOTIFY '$message'")
        when ( message) {
            "See Phone" -> {
                runOnUiThread {
                    try {
                        retryCardTap = true
                        (findViewById<TextView>(R.id.txtTapTitle)).text = "Remove Card"
                        (findViewById<TextView>(R.id.txtTapDescription)).text =
                            resources.getString(R.string.plsReferToDevice)
                        (findViewById<TextView>(R.id.txtConfirmAmt)).text = ""
                        (findViewById<Button>(R.id.btnCancel)).isEnabled = false
                        (findViewById<TextView>(R.id.txtTapStatus)).text = ""
                        Beeper.beep(300)
                    } catch (ex: Exception) {
                        println("CHECKPOINT ERROR IN CARD NOTIFY: ${ex.toString()}")
                    }
                }
            }

            else -> {
                runOnUiThread {
                    try {
                        (findViewById<TextView>(R.id.txtTapTitle)).text = "Retap Card"
                        (findViewById<TextView>(R.id.txtTapDescription)).text =
                            resources.getString(R.string.plsReferToDevice)
                        (findViewById<TextView>(R.id.txtConfirmAmt)).text = ""
                        (findViewById<Button>(R.id.btnCancel)).isEnabled = false
                        (findViewById<TextView>(R.id.txtTapStatus)).text = ""
                        Beeper.beep(300)
                    } catch (ex: Exception) {
                        println("CHECKPOINT ERROR IN CARD NOTIFY: ${ex.toString()}")
                    }
                }

            }
            //  stopTimer()
        }

        }

        override fun onCardRemoved() {
            println("CHECKPOINT CARD REMOVED")

            runOnUiThread {
                setContentView(R.layout.activity_wait)
            }
        }

        override fun onCheckDeviceRegistrationComplete(
            isRegistered: Boolean,
            reason: String,
            merchantId: String,
            merchantCode: String,
            merchantName: String,
            terminalId: String,


            ) {
            try {
                if (isRegistered) {
                    merchantDetailJson.put("merchant_name", merchantName)
                    merchantDetailJson.put("merchant_code", merchantCode)
                    merchantDetailJson.put("terminal_id", terminalId)

                    println("CHECKPOINT DEVICE REGISTRATION CHECK COMPLETE - INITIALIZING APP")
                    checkSupervisorPinRequirement()
                } else {
                    println("CHECKPOINT DEVICE REGISTRATION CHECK COMPLETE - FAILED REGISTRATION CHECK")
                    updateInitText(resources.getString(R.string.regiteringDev))
                    showKeypad(InputStep.OTP)
                }
            } catch (
                ex: Exception
            ) {
                println("CHECKPOINT ERROR IN ONCHECKDEVICEREGISTRATION COMPLETE: ${ex.toString()}")
            }
        }

        override fun onDeviceRegistrationComplete(isRegistered: Boolean, reason: String) {
            if (isRegistered) {
                println("CHECKPOINT DEVICE REGISTRATION COMPLETE - INITIALIZING APP")
                emvAdapter.checkDeviceRegistration()
            } else {
                println("CHECKPOINT DEVICE REGISTRATION COMPLETE - FAILED REGISTRATION")

                val ss = reason.substring(0, 16)
                val inputText = findViewById<TextView>(R.id.txtInput)
                val currentOTP = inputText.length()

                when (ss) {
                    "No device found:" -> {
                        otpMessage = "Invalid OTP:"
                    }

                    else -> {
                        if (currentOTP == 8) {
                            otpMessage = reason
                        } else otpMessage = "OTP is invalid:"
                    }
                }
                showKeypad(InputStep.OTP)
            }
        }

        override fun onSessionComplete(
            isSuccessful: Boolean,
            statusCode: String,
            reason: String,
            sessionData: Map<String, String>
        ) {
            println("CHECKPOINT CARD complete")

            val resultSessionData = sessionData.toMutableMap()
            if (BuildConfig.DEBUG) {
                resultSessionData["merchantName"] = "WIZZITPay"
                resultSessionData["mid"] = "000000000001"
                resultSessionData["tid"] = "000000000001"
            }
            TransactionResult.isSuccessful = isSuccessful
            TransactionResult.statusCode = statusCode
            TransactionResult.reason = reason
            TransactionResult.sessionData = resultSessionData

            txDateAndTime =
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(Date())

            txDateAndTime =
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(Date())

            showReceipt()
        }

        private fun showReceipt() {
            runOnUiThread {
                setContentView(R.layout.activity_receipt)
                val btnEmailReceipt = findViewById<Button>(R.id.btnEmailReceipt)
                val btnSMSReceipt = findViewById<Button>(R.id.btnSMSReceipt)
                val btnDownloadPDF = findViewById<Button>(R.id.btnPDFReceipt)
                val merchantName = merchantDetailJson.getString("merchant_name")
                val rrn = TransactionResult.sessionData["rrn"].toString()
                (findViewById<TextView>(R.id.txtMerchantName)).text = merchantName
                (findViewById<TextView>(R.id.txtTrxTime)).text = txDateAndTime
                // Customize DecimalFormatSymbols to use commas for decimals
                val symbols = DecimalFormatSymbols(Locale.US).apply {
                    decimalSeparator = '.' // Set decimal separator to a comma
                }
                val decim = DecimalFormat("#,##${currencyFormat}", symbols)
                var numericAmount = amount.toDouble() / currencyDivisor

                if (meta.containsKey("tip"))
                    numericAmount += ((meta["tip"] as String).toDouble() / currencyDivisor)
                (findViewById<TextView>(R.id.txtRecieptAmount)).text =
                    "$currencySymbol " + decim.format(numericAmount)


                (findViewById<TextView>(R.id.txtRefNumber)).text =
                    TransactionResult.sessionData["rrn"].toString()

                (findViewById<TextView>(R.id.txtUserRef)).text = userRef

                if (userRef == "")
                    (findViewById<TableRow>(R.id.ReceiptReference)).visibility = View.GONE
                val useRRN = if (TransactionResult.sessionData.containsKey("rrn"))
                    TransactionResult.sessionData["rrn"].toString()
                else
                    ref_id

                (findViewById<TextView>(R.id.txtMerchantID)).text =
                    if (TransactionResult.sessionData.containsKey("mid"))
                        TransactionResult.sessionData["mid"].toString()
                    else
                        ""
                (findViewById<TextView>(R.id.txtTerminalID)).text =
                    if (TransactionResult.sessionData.containsKey("tid"))
                        TransactionResult.sessionData["tid"].toString()
                    else
                        ""
                (findViewById<TextView>(R.id.txtCardNum)).text =
                    if (TransactionResult.sessionData.containsKey("binId"))
                        TransactionResult.sessionData["binId"] + " **** " + TransactionResult.sessionData["panId"]
                    else
                        "**** **** **** ****"
                (findViewById<TextView>(R.id.txtCardType)).text =
                    TransactionResult.sessionData["issuer"].toString()
                (findViewById<TextView>(R.id.txtAuthCode)).text = TransactionResult.statusCode

                val txtResult = findViewById<TextView>(R.id.txtResult)
                val txtReason = findViewById<TextView>(R.id.txtReason)
                trxAmount = decim.format(numericAmount)
                if (TransactionResult.isSuccessful) {
                    (findViewById<ImageView>(R.id.imgStatus)).setImageResource(
                        R.drawable.success_nika
                    )
                    txtResult.text = resources.getString(R.string.approved)
                    if (txType == "Refund") {
                        txtReason.text = "TRANSACTION REFUNDED"
                    } else {
                        txtReason.text = resources.getString(R.string.transSuccessful)
                    }
                } else {
                    (findViewById<ImageView>(R.id.imgStatus)).setImageResource(
                        R.drawable.fail_nika
                    )
                    txtResult.text = resources.getString(R.string.failed)
                    txtReason.text = TransactionResult.reason
                }
                btnEmailReceipt.setOnClickListener {
                    if (!TransactionResult.isSuccessful) {
                        Toast.makeText(
                            this,
                            "Transaction has not been processed",
                            Toast.LENGTH_SHORT
                        )
                            .show()
                        return@setOnClickListener
                    }

                    var trxSymbol = ""
                    val success =
                        when (txType) {
                            "Purchase" -> {
                                if (TransactionResult.isSuccessful) resources.getString(R.string.paymentApr) else resources.getString(
                                    R.string.paymentFai
                                )
                            }

                            else -> {
                                var trxSymbol = ""
                                if (TransactionResult.isSuccessful) resources.getString(R.string.refApr) else resources.getString(
                                    R.string.refFai
                                )
                            }
                        }
                    val card = if (TransactionResult.sessionData.containsKey("binId"))
                        TransactionResult.sessionData["binId"] + " **** " + TransactionResult.sessionData["panId"]
                    else
                        "**** **** **** ****"

                    var useuserReuseuserReff = if (userRef == "") ""
                    else resources.getString(R.string.referenceNum) + ": $userRef \n"
                    val message = " NASS \n" +
                            useuserReuseuserReff +
                            resources.getString(R.string.merchant) + ": ${merchantName} \n" +
                            resources.getString(R.string.amount) + ": $currencySymbol ${trxSymbol}${
                        decim.format(
                            numericAmount
                        )
                    } \n" +
                            resources.getString(R.string.status) + ": $success \n" +
                            resources.getString(R.string.dateTime) + ": $txDateAndTime \n" +
                            resources.getString(R.string.card) + ": $card \n" +
                            resources.getString(R.string.mid) + ": ${TransactionResult.sessionData["mid"].toString()} \n" +
                            resources.getString(R.string.authCode) + " ${TransactionResult.statusCode}\n" +
                            resources.getString(R.string.rrn) + "  ${rrn}"
//                        resources.getString(R.string.responseCode) + ":$txCode"
                    val html = "<html><body>${message.replace("\n", "<br/>")}</body></html>"
                    val emailExtraParams = mapOf(
                        "merchant_name" to merchantName,
                        "trx_type" to if (txType == "Purchase") 0 else 3,
                        "rrn" to rrn,
                    )
                    println("emailExtraParams $emailExtraParams")
                    EmailClient.inputMail(
                        this,
                        "NASS Transaction Receipt",
                        message,
                        html,
                        emailExtraParams
                    ) {
                    }
                }
                btnSMSReceipt.setOnClickListener {
                    sendSMSClicked()
                }
                btnDownloadPDF.setOnClickListener {
                    println("Checkpoint setOnClickListener rrn ${rrn}")

//                    findViewById<Button>(R.id.btnPDFReceipt).visibility = View.GONE
//                    findViewById<ProgressBar>(R.id.progressPdf2).visibility = View.VISIBLE
                    val trxTypePDF = if (txType == "Purchase") "0" else "3"


                    if (rrn == null || rrn == "") {
                        Toast.makeText(
                            this,
                            "Transaction has not been processed.",
                            Toast.LENGTH_SHORT
                        )
                            .show()
                    } else {
                        val pdfUrl =
                            URLs.PDFURL + "rrn=${rrn}&trx_type=${trxTypePDF}&time_zone=${deviceTimezone}"
                        val httpResponse = HTTPSClient.httpsJSONGetRequest(pdfUrl)

                        if (httpResponse.hasException) {
                            Toast.makeText(
                                this,
                                "Failed to download PDF receipt.",
                                Toast.LENGTH_SHORT
                            )
                                .show()
                        } else {
                            val json = JSONObject(httpResponse.content.toString())
                            val filePath = json.getString("url")
                            val pdfIntent = Intent(Intent.ACTION_VIEW)
                            pdfIntent.setDataAndType(Uri.parse(filePath), "application/pdf")
                            pdfIntent.flags = Intent.FLAG_ACTIVITY_NO_HISTORY
                            startActivity(pdfIntent)

                        }


                    }
                }
            }
        }


        override fun onSessionCountdown(remainingSeconds: Int) {
            try {
                (findViewById<TextView>(R.id.txtTapStatus)).text =
                    "$remainingSeconds " + resources.getString(R.string.secondsLeft)
                println("Remaining seconds till session ends: $remainingSeconds")
            } catch (_: Exception) {
            }
        }

    override fun onSessionInitComplete(isInitialized: Boolean, reason: String) {
        println("CHECKPOINT RECEIVED ONSESSIONINITCOMPLETE (ISINITIALIZED: $isInitialized REASON: $reason)")
        if (isInitialized) {
            runOnUiThread {
                try {
                    println("CHECKPOINT SHOWING CARD ACTIVITY")
                    setContentView(R.layout.activity_card)
                    val decim =
                        DecimalFormat("#,##${currencyFormat}", DecimalFormatSymbols(Locale.US))
                    var numericAmount = amount.toDouble() / currencyDivisor
                    if (meta.containsKey("tip"))
                        numericAmount += ((meta["tip"] as String).toDouble() / currencyDivisor)
                    (findViewById<TextView>(R.id.txtConfirmAmt)).text =
                        "$currencySymbol " + decim.format(numericAmount)
                    (findViewById<TextView>(R.id.txtTapStatus)).text =
                        "30 " + resources.getString(R.string.secondsLeft)
                    findViewById<TextView>(R.id.txtReferenceTapCard).text = ref_id
                    findViewById<TextView>(R.id.txtMerchantTapCard).text = merchantDetailJson.getString(
                        "merchant_name"
                    )
                    (findViewById<Button>(R.id.btnCardNotPresent)).setOnClickListener {
                        emvAdapter.cancelSession()
                        showKeypad(InputStep.QRCODE)
                    }
                    println("CHECKPOINT SHOWED CARD ACTIVITY")
                } catch (ex: Exception) {
                    println("CHECKPOINT ERROR IN ONSESSIONCOMPLETE: ${ex.message}")
                }
            }
        }
    }


    override fun onSessionTimeout() {
            println("CHECKPOINT CARD SESSION TIMED OUT")
            println("Session timed out")
        }

        private fun showIndent() {
            runOnUiThread {
                setContentView(R.layout.init_adapter)
                val txtStage = findViewById<TextView>(R.id.txtStage)
                txtStage.text = "Awaiting Transaction"
            }
        }

        private fun showKeypad(inputStep: InputStep) {
            runOnUiThread {
                inputString = ""
                currentInputStep = inputStep
                setContentView(R.layout.activity_input)
                hideInputProgressWheel()

                val prompt = findViewById<TextView>(R.id.txtInputPrompt)
                val cancelButton = findViewById<Button>(R.id.btnCancelInput)
                val nextButton = findViewById<Button>(R.id.btnNextInput)
                val keypadImage = findViewById<ImageView>(R.id.keypadImage)
                val inputText = findViewById<TextView>(R.id.txtInput)
                val ownReference = findViewById<EditText>(R.id.editRef)
                val vto: ViewTreeObserver = keypadImage.viewTreeObserver
                vto.addOnGlobalLayoutListener { keypadBounds = getImageBounds(keypadImage) }
                keypadImage.setOnTouchListener(this)
                findViewById<TextView>(R.id.txtInput).text = formatInputString()
                findViewById<EditText>(R.id.editRef)
                when (inputStep) {
                    InputStep.SETUP_SUPERVISOR_PIN -> {
                        currentView = CurrentView.TRANSACTION
                        //title.text = ""
                        prompt.text = resources.getString(R.string.supervisorPIN)
                        nextButton.visibility = View.VISIBLE
                        ownReference.visibility = View.GONE
                        cancelButton.visibility = View.GONE
                        inputText.hint = ""
                    }

                    InputStep.SUPERVISOR_PIN -> {
                        currentView = CurrentView.TRANSACTION
                        //title.text = ""
                        prompt.text = resources.getString(R.string.plsEnterSupPIN)
                        nextButton.visibility = View.VISIBLE
                        ownReference.visibility = View.GONE
                        cancelButton.visibility = View.VISIBLE
                        inputText.hint = ""
                    }

                    InputStep.OTP -> {
                        currentView = CurrentView.TRANSACTION
                        prompt.text = "$otpMessage ${resources.getString(R.string.enterOTP)}"
                        nextButton.visibility = View.VISIBLE
                        ownReference.visibility = View.GONE
                        cancelButton.visibility = View.GONE
                        inputText.hint = ""
                    }

                    InputStep.PURCHASE -> {
                        currentView = CurrentView.TRANSACTION
                        setupmenuButton()
                        prompt.text = resources.getString(R.string.enterAmount)
                        nextButton.visibility = View.VISIBLE
                        ownReference.visibility = View.VISIBLE
                        cancelButton.visibility = View.GONE

                        userRef = ""
                        if (IndentState.InTransaction) {
                            if (IndentState.TransactionParams.containsKey("acquireTip") &&
                                IndentState.TransactionParams["acquireTip"] as Boolean &&
                                !IndentState.TransactionParams.containsKey("tip")
                            ) {

                            } else {

                            }
                        } else {

                        }
                        inputText.hint = "$currencySymbol 0,00"
                    }

                    InputStep.PURCHASE_TIP -> {
                        currentView = CurrentView.TRANSACTION
                        setupmenuButton()
                        prompt.text = resources.getString(R.string.plsEnterTip)
                        nextButton.visibility = View.VISIBLE
                        ownReference.visibility = View.GONE
                        cancelButton.visibility = View.GONE

                        if (!IndentState.TransactionParams.containsKey("amount")) {

                        } else {

                        }
                        inputText.hint = "${currencySymbol} 0,00"
                    }

                    InputStep.SMS -> {
                        currentView = CurrentView.TRANSACTION
                        prompt.text = resources.getString(R.string.plsEnterMobile)
                        nextButton.visibility = View.VISIBLE
                        ownReference.visibility = View.GONE
                        cancelButton.visibility = View.VISIBLE
                        inputText.hint = ""
                    }

                    InputStep.QRCODE -> {
                        currentView = CurrentView.TRANSACTION
                        prompt.text = resources.getString(R.string.plsEnterMobile)
                        nextButton.visibility = View.VISIBLE
                        ownReference.visibility = View.GONE
                        cancelButton.visibility = View.VISIBLE
                        inputText.hint = ""
                    }

                    InputStep.REFUND -> TODO()
                }
            }
        }

    override fun onTouch(v: View?, m: MotionEvent?): Boolean {
        if (v == null || m == null) return true
        if (v.id == R.id.keypadImage && m.action == MotionEvent.ACTION_DOWN) {
            val left = keypadBounds.left.toInt()
            val top = keypadBounds.top.toInt()
            val right = left + keypadBounds.right.toInt()
            val bottom = top + keypadBounds.bottom.toInt()
            val divX = keypadBounds.right / 3
            val divY = keypadBounds.bottom / 4

            if (m.x < left || m.x > right || m.y < top || m.y > bottom) return true

            val imageX = m.x - left
            val imageY = m.y - top

            // Calculate button position
            val col = (imageX / divX).toInt()
            val row = (imageY / divY).toInt()

            // Ensure touch is inside the button (prevent in-between touches)
            val buttonCenterX = (col * divX) + (divX / 2)
            val buttonCenterY = (row * divY) + (divY / 2)
            val touchMargin = min(divX, divY) * 0.3 // 30% buffer zone

            if (abs(imageX - buttonCenterX) > touchMargin || abs(imageY - buttonCenterY) > touchMargin) {
                return true // Ignore touches near the edges
            }

            val buttonPoint = Point(
                Math.ceil((imageX / divX).toDouble()).toInt(),
                Math.ceil((imageY / divY).toDouble()).toInt()
            )
            val decimalFormatSymbols = DecimalFormatSymbols(Locale.FRANCE).apply {
                decimalSeparator = '.'
                groupingSeparator = ','
            }
            val decim = DecimalFormat("#,##0.000", decimalFormatSymbols)

            // Get the button value
            val buttonValue = keypadButtonValues[buttonPoint] ?: return true

            // Prevent input when max amount is reached
            val potentialInput = "$inputString$buttonValue"
            val potentialAmount = potentialInput.toLongOrNull() ?: 0L

            if (potentialAmount > maxAmount) {
                runOnUiThread {
                    val numericAmount = maxAmount.toDouble() / currencyDivisor
                    val toast = Toast.makeText(
                        v.context,
                        "Maximum amount $currencySymbol ${decim.format(numericAmount)} reached",
                        Toast.LENGTH_SHORT
                    )
                    toast.setGravity(Gravity.CENTER_VERTICAL, 0, 0)
                    toast.show()
                }
                return true // 🚀 Prevent extra input
            }

            when (buttonValue) {
                CLEAR -> {
                    if (inputString.isNotEmpty()) {
                        inputString =
                            if (inputString.length == 1) "" else inputString.dropLast(1)
                        findViewById<TextView>(R.id.txtInput).text = formatInputString()
                    }
                }

                NOBUTTON -> {} // Do nothing
                else -> { // Number buttons
                    inputString += buttonValue
                    findViewById<TextView>(R.id.txtInput).text = formatInputString()
                }
            }
        }
        return true
    }



    private fun formatInputString(): String {
            return when (currentInputStep) {
                InputStep.PURCHASE, InputStep.PURCHASE_TIP -> {
                    val amt = if (inputString.isNotEmpty()) inputString.toDouble() else 0.00
                    val symbols = DecimalFormatSymbols(Locale.US).apply {
                        decimalSeparator = '.' // Set the decimal separator to a comma
                    }
                    val decim = DecimalFormat("${currencySymbol} #,##${currencyFormat}", symbols)
                    decim.format(amt / currencyDivisor)

                }

                else -> inputString
            }
        }


        override fun onBackPressed() {
            when (currentView) {
                CurrentView.TRANSACTION_HISTORY ->
                    showKeypad(InputStep.PURCHASE)

                CurrentView.TRANSACTION -> {
                    super.onBackPressed()
                    showKeypad(InputStep.PURCHASE)
                }
            }
        }


        private fun getImageBounds(imageView: ImageView): RectF {
            var left = 0f
            var top: Float = 0f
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
            val ratio = if (heightRatio <= widthRatio) heightRatio else widthRatio
            height = (imageHeight.toDouble() * ratio).toFloat()
            width = (imageWidth.toDouble() * ratio).toFloat()
            top = ((viewHeight - height).toDouble() / 2).toFloat()
            left = ((viewWidth - width).toDouble() / 2).toFloat()
            return RectF(left, top, width, height)
        }


        private fun applyCustomColor(text: String, colorHex: String): SpannableString {
            val spannableString = SpannableString(text)
            val color = Color.parseColor(colorHex)
            spannableString.setSpan(
                ForegroundColorSpan(color),
                0,
                spannableString.length,
                SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            return spannableString
        }


        private fun setupmenuButton() {
            val menuButton = findViewById<ImageView>(R.id.ivPopupMenu)

            menuButton.isClickable = true
            menuButton.visibility = View.VISIBLE
            menuButton.setOnClickListener {
                val popupMenu = PopupMenu(this, it)
                // Add menu items
                val purchaseItem =
                    popupMenu.menu.add(0, 0, 0, resources.getString(R.string.purchase))
                val transHistoryItem =
                    popupMenu.menu.add(0, 2, 1, resources.getString(R.string.transHistory))
                val helpItem = popupMenu.menu.add(0, 3, 2, resources.getString(R.string.help))

                // Apply custom text color (#4E4E4F) to menu items
                purchaseItem.title = applyCustomColor(purchaseItem.title.toString(), "#4E4E4F")
                transHistoryItem.title =
                    applyCustomColor(transHistoryItem.title.toString(), "#4E4E4F")
                helpItem.title = applyCustomColor(helpItem.title.toString(), "#4E4E4F")

                // Set background drawable
                val popupBackground: Drawable? =
                    ContextCompat.getDrawable(this, R.drawable.tx_log_entry_bg)
                popupMenu.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        0 -> {
                            println("CHECKPOINT MENU PURCHASE SELECTED")
                            showKeypad(InputStep.PURCHASE)
                            true
                        }

                        1 -> {
                            println("CHECKPOINT MENU REFUND SELECTED")
                            true
                        }

                        2 -> {
                            println("CHECKPOINT MENU TX HISTORY SELECTED")
                            showTxHistory()
                            true
                        }

                        3 -> {
                            println("CHECKPOINT MENU HELP SELECTED")
                            HelpClient.showHelp(this, merchantDetailJson)
                            true
                        }

                        else -> {
                            println("CHECKPOINT MENU HELP SELECTED")
                            true
                        }
                    }
                }
                popupMenu.show()
            }
        }


        fun Float.toDips() =
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, this, resources.displayMetrics)
                .toInt()

        fun newTxField(
            text: String,
            layoutWidth: Float? = null,
            textSize: Float? = null,
            typeFace: Int? = null,
            textAlignment: Int? = null
        ): TextView {
            val tv = TextView(this)
            if (layoutWidth != null) tv.width = layoutWidth.toDips()
            if (textSize != null) tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize!!)
            if (typeFace != null) tv.setTypeface(null, typeFace!!)
            if (textAlignment != null) tv.gravity = textAlignment
            tv.text = text
            return tv
        }


        private fun subtractFromToday(option: String): LocalDate {
            val today = LocalDate.now()
            return when (option) {
                "Week" -> today.minusWeeks(1)
                "Month" -> today.minusMonths(1)
                "Year" -> today.minusYears(1)
                else -> today // If no valid option is selected, return today's date
            }
        }


        @SuppressLint("SuspiciousIndentation")
        private fun showTxHistory() {
            val activity = this
            runOnUiThread {
                currentView = CurrentView.TRANSACTION_HISTORY
                setContentView(R.layout.activity_transaction_history)
                txReport = TxReport(this)
                txReport.androidID = emvAdapter.mobileDeviceId
                val view = window.decorView.rootView

                setupmenuButton()

                //populate spinners from enums
                val spMerchantOrDevice: Spinner = findViewById(R.id.spMerchantOrDevice)
                spMerchantOrDevice.onItemSelectedListener =
                    object : AdapterView.OnItemSelectedListener {
                        override fun onItemSelected(
                            parentView: AdapterView<*>?,
                            selectedItemView: View?,
                            position: Int,
                            id: Long
                        ) {
                            val item: TxReport.TxSource =
                                spMerchantOrDevice.selectedItem as TxReport.TxSource
                            txReport.parameters.source = item
                        }

                        override fun onNothingSelected(parentView: AdapterView<*>?) {
                        }
                    }

                val spDateRange: Spinner = findViewById(R.id.spDateRange);
                spMerchantOrDevice.adapter = ArrayAdapter<TxReport.TxSource>(
                    this,
                    android.R.layout.simple_spinner_item,
                    TxReport.TxSource.values()
                );

                spDateRange.adapter = ArrayAdapter<TxReport.TxDateRange>(
                    this,
                    android.R.layout.simple_spinner_item,
                    TxReport.TxDateRange.values()
                )

                spDateRange.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parentView: AdapterView<*>?,
                        selectedItemView: View?,
                        position: Int,
                        id: Long
                    ) {
                        val item: TxReport.TxDateRange =
                            spDateRange.selectedItem as TxReport.TxDateRange
                        txReport.parameters.dateRange = item
                        binding.tvFromDateValue.text =
                            txReport.toDateTimeString2(txReport.parameters.dateFrom)
                        binding.tvToDateValue.text = txReport.toDateTimeString2(txReport.parameters.dateTo)
                    }

                    override fun onNothingSelected(parentView: AdapterView<*>?) {
                        //
                    }
                }

                var tvFromDateValue = findViewById<TextView>(R.id.tvFromDateValue)
                tvFromDateValue.text = txReport.toDateTimeString2(txReport.parameters.dateFrom)
                tvFromDateValue.setOnClickListener {
                    dateField = DateField.TXREPORTFROM
                    year = txReport.datePart(txReport.parameters.dateFrom, Calendar.YEAR)
                    month = txReport.datePart(txReport.parameters.dateFrom, Calendar.MONTH)
                    day = txReport.datePart(txReport.parameters.dateFrom, Calendar.DAY_OF_MONTH)
                    hour = txReport.datePart(txReport.parameters.dateFrom, Calendar.HOUR_OF_DAY)
                    minute = txReport.datePart(txReport.parameters.dateFrom, Calendar.MINUTE)
                    val datePicker = DatePickerDialog(
                        activity,
                        AlertDialog.THEME_HOLO_LIGHT,
                        { _, year, month, dayOfMonth ->
                            val timePickerDialog =
                                TimePickerDialog(
                                    activity,
                                    AlertDialog.THEME_HOLO_LIGHT,
                                    { _, hourOfDay, minute ->
                                        txReport.parameters.dateFrom =
                                            txReport.toDateTime(
                                                year,
                                                month,
                                                dayOfMonth,
                                                hourOfDay,
                                                minute
                                            )
                                        tvFromDateValue =
                                            findViewById<TextView>(R.id.tvFromDateValue)
                                        tvFromDateValue.text =
                                            txReport.toDateTimeString2(txReport.parameters.dateFrom)
                                        spDateRange.setSelection(4)
                                    }, hour, minute, true
                                )
                            timePickerDialog.setMessage("From Time")
                            timePickerDialog.show()
                        },
                        year, month, day
                    )
                    datePicker.setMessage("From Date")
                    datePicker.show()
                }


                var tvToDateValue = findViewById<TextView>(R.id.tvToDateValue)
                tvToDateValue.text = txReport.toDateTimeString2(txReport.parameters.dateTo)
                tvToDateValue.setOnClickListener {
                    dateField = DateField.TXREPORTTO
                    year = txReport.datePart(txReport.parameters.dateTo, Calendar.YEAR)
                    month = txReport.datePart(txReport.parameters.dateTo, Calendar.MONTH)
                    day = txReport.datePart(txReport.parameters.dateTo, Calendar.DAY_OF_MONTH)
                    hour = txReport.datePart(txReport.parameters.dateTo, Calendar.HOUR_OF_DAY)
                    minute = txReport.datePart(txReport.parameters.dateTo, Calendar.MINUTE)
                    val datePicker =
                        DatePickerDialog(
                            this,
                            AlertDialog.THEME_HOLO_LIGHT,
                            { _, year, month, dayOfMonth ->
                                val timePickerDialog =
                                    TimePickerDialog(
                                        activity,
                                        AlertDialog.THEME_HOLO_LIGHT,
                                        { _, hourOfDay, minute ->
                                            txReport.parameters.dateTo =
                                                txReport.toDateTime(
                                                    year,
                                                    month,
                                                    dayOfMonth,
                                                    hourOfDay,
                                                    minute
                                                )
                                            println("CHECKPOINT DATETO ${txReport.parameters.dateTo.toString()}")
                                            tvToDateValue =
                                                findViewById<TextView>(R.id.tvToDateValue)
                                            tvToDateValue.text =
                                                txReport.toDateTimeString2(txReport.parameters.dateTo)
                                            spDateRange.setSelection(4)
                                        }, hour, minute, true
                                    )
                                //                            timePickerDialog.getWindow()?.setBackgroundDrawableResource(android.R.color.transparent);
                                timePickerDialog.setMessage("To Time")
                                timePickerDialog.show()
                            },
                            year, month, day
                        )
                    datePicker.setMessage("To Date")
                    datePicker.show()

                }

                findViewById<Button>(R.id.btnExportTransactionsExcel).setOnClickListener {

                    try {
                        val reportResultTmp = txReport.query_EXCEL()
                        val browserIntent =
                            Intent(Intent.ACTION_VIEW, Uri.parse(reportResultTmp.url))
                        startActivity(browserIntent)

                    } catch (e: IOException) {
                        e.printStackTrace()
                    }

                }

                findViewById<Button>(R.id.btnExportTransactionsCSV).setOnClickListener {

                    try {
                        val reportResultTmp = txReport.query_CSV()
                        val browserIntent =
                            Intent(Intent.ACTION_VIEW, Uri.parse(reportResultTmp.url))
                        startActivity(browserIntent)

                    } catch (e: IOException) {
                        e.printStackTrace()
                    }

                }


                val btnFetchTransactions = findViewById<Button>(R.id.btnFetchTransactions)
                btnFetchTransactions.setOnClickListener {
                    val tblTxReport = findViewById<TableLayout>(R.id.tblTxReport)
                    tblTxReport.removeAllViews()
                    findViewById<Button>(R.id.btnExportTransactionsCSV).visibility = View.VISIBLE
                    findViewById<Button>(R.id.btnExportTransactionsExcel).visibility = View.VISIBLE

                    val txReportResult = txReport.query()
                    val serverTime = txReportResult.serverTime
                    var settlementTime =
                        Date(serverTime.year, serverTime.month, serverTime.date, 0, 0)

                    if (txReportResult.error) {
                        val errorRow = TableRow(this)
                        errorRow.addView(
                            newTxField(
                                "Error fetching transactions: ${txReportResult.reason}",
                                255f,
                                null,
                                Typeface.BOLD_ITALIC,
                                Gravity.LEFT
                            )
                        )
                        tblTxReport.addView(errorRow)
                    } else {
                        //insert header row
                        val headerRow = TableRow(this)
                        val tableRowLayoutParams = TableLayout.LayoutParams(
                            TableRow.LayoutParams.MATCH_PARENT,
                            TableRow.LayoutParams.WRAP_CONTENT
                        )
                        tableRowLayoutParams.setMargins(2, 2, 2, 2)
                        headerRow.layoutParams = TableRow.LayoutParams(

                            TableRow.LayoutParams.MATCH_PARENT,
                            TableRow.LayoutParams.WRAP_CONTENT
                        )
                        headerRow.setBackgroundColor(Color.parseColor("#192851"))
                        headerRow.layoutParams = tableRowLayoutParams

                        headerRow.addView(
                            newTxField(
                                "Date",
                                115f,
                                null,
                                Typeface.BOLD
                            ).apply { setTextColor(Color.WHITE) })
                        headerRow.addView(
                            newTxField(
                                "PAN",
                                45f,
                                null,
                                Typeface.BOLD
                            ).apply { setTextColor(Color.WHITE) })
                        headerRow.addView(
                            newTxField(
                                "Code",
                                40f,
                                null,
                                Typeface.BOLD
                            ).apply { setTextColor(Color.WHITE) })
                        headerRow.addView(
                            newTxField(
                                "Success",
                                55f,
                                null,
                                Typeface.BOLD
                            ).apply { setTextColor(Color.WHITE) })
                        headerRow.addView(
                            newTxField(
                                "TT",
                                30f,
                                null,
                                Typeface.BOLD
                            ).apply { setTextColor(Color.WHITE) })

                        //final field as wide as remaining space on the screen
                        val displayMetrics = resources.displayMetrics
                        val dpWidth = displayMetrics.widthPixels / displayMetrics.density
                        var amountColumnWidth =
                            dpWidth - 325f //285 = sum of width of other columns, plus 20dp margins
                        if (amountColumnWidth < 60f) amountColumnWidth = 60f
                        headerRow.addView(
                            newTxField(
                                "Amount",
                                amountColumnWidth,
                                null,
                                Typeface.BOLD,
                                Gravity.RIGHT
                            ).apply { setTextColor(Color.WHITE) }
                        )
                        tblTxReport.addView(headerRow)
                        //insert data rows
                        var transactionTotal = 0.0;
                        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss.SSS");


                        // Configure DecimalFormat for commas as decimal separators
                        val decimalFormatSymbols = DecimalFormatSymbols(Locale.FRANCE).apply {
                            decimalSeparator = '.'
                            groupingSeparator = ','
                        }
                        val decimalFormat = DecimalFormat("#,##0.000", decimalFormatSymbols)

                        for (i in 0 until txReportResult.rows.size) {
                            val row = txReportResult.rows[i]

                            val paymentTxLogiId = row[0]
                            val dataRow = TableRow(this)

                            // Set background color for zebra effect
                            if (i % 2 == 0) {
                                dataRow.setBackgroundColor(Color.parseColor("#F0F0F0")) // Light gray for even rows
                            } else {
                                dataRow.setBackgroundColor(Color.WHITE) // White for odd rows
                            }

                            val rrnTx = row[13]
                            val meta = JSONObject(row[20])
                            val authCode = row[14]
                            var userReference = if (meta.has("reference"))
                                meta.getString("reference")
                            else ""
                            val dateString = row[3]
                            var txTime = dateFormat.parse(dateString)
                            val isPayment = (row[1] == "payment")
                            var txSettled = txTime.before(settlementTime)

                            val txDate = dateString.substring(0, 6) + dateString.substring(8, 16)
                            dataRow.addView(newTxField(txDate).apply { setTextColor(Color.GRAY) }) //date
                            dataRow.addView(newTxField(row[11].substring(15)).apply {
                                setTextColor(
                                    Color.GRAY
                                )
                            }) //pan
                            var txCode = row[12].trim()
                            if (txCode == "null") txCode = "--"
                            dataRow.addView(newTxField(txCode).apply { setTextColor(Color.GRAY) }) //Result Code
                            val txTypeShort = row[1].substring(0, 1).toUpperCase()
                            val txSuccess = if (txCode == "00") "Y" else "N"
                            var txAmt = row[10].toFloat() / currencyDivisor.toFloat()



                            dataRow.addView(newTxField(txSuccess).apply { setTextColor(Color.GRAY) })
                            val txAmountMinor = row.getOrNull(10)?.toLongOrNull() ?: 0
                            var txAmount = row[10].toFloat() / (currencyDivisor.toFloat())
                            var txShortTypeDesc = ""
                            when (txTypeShort) {
                                "P" -> txShortTypeDesc = "PUR"
                                "V" -> txShortTypeDesc = "REV"
                                "R" -> txShortTypeDesc = "REF"
                                else -> txShortTypeDesc = ""
                            }

                            dataRow.addView(newTxField(txShortTypeDesc).apply { setTextColor(Color.GRAY) })
                            if (txTypeShort != "P") txAmount = -txAmount
                            if (txSuccess == "Y") transactionTotal += txAmount
                            val txAmountString = decimalFormat.format(txAmount)
                            val txRRN = row[13]
                            val txTID = row[8]
                            val txAuthCode = row[14]
                            val txLogId = row[0]
                            val mID = row[15]
                            val pan = row[11]


                            dataRow.addView(
                                newTxField(
                                    txAmountString,
                                    null,
                                    null,
                                    null,
                                    Gravity.RIGHT
                                ).apply { setTextColor(Color.GRAY) }
                            ) //amount
                            //
                            //add the entire row as a tag to the table row so that we can retrieve the information
                            //when users tap that row for refunds
                            //
                            dataRow.setTag(row)
                            //
                            //set the on click behaviour so tapping a row gives the user a popup with options
                            //
                            dataRow.setOnClickListener {
                                //Unhighlight any previously highlighted row and highlight the tapped row
//                            if (tblTxReport.tag != null) {
//                                (tblTxReport.tag as View).setBackgroundColor(Color.rgb(55, 55, 55))
//                            }
//                            tblTxReport.setTag(it)
//                            it.setBackgroundColor(Color.rgb(55, 55, 55))
                                // inflate the layout of the popup window

                                // Inflate the layout of the popup window
                                val inflater =
                                    getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
                                val popupView: View =
                                    inflater.inflate(R.layout.popup_tx_log_entry, null)
// Set up DecimalFormat for custom number formatting

                                val width = LinearLayout.LayoutParams.MATCH_PARENT
                                val height = LinearLayout.LayoutParams.WRAP_CONTENT
                                val focusable = true // Lets taps outside the popup also dismiss it

                                val popupWindow = PopupWindow(
                                    popupView,
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                                )
                                popupWindow.isFocusable = true

// Show the popup window
                                popupWindow.showAtLocation(view, Gravity.CENTER, 0, 0)

// Set dim background effect (90% opacity of black) for the entire window
                                val container = popupWindow.contentView.parent as View
                                val windowManager =
                                    getSystemService(WINDOW_SERVICE) as WindowManager
                                val layoutParams =
                                    container.layoutParams as WindowManager.LayoutParams

                                layoutParams.flags = WindowManager.LayoutParams.FLAG_DIM_BEHIND
                                layoutParams.dimAmount = 0.9f  // 90% black opacity background
                                windowManager.updateViewLayout(container, layoutParams)


                                val txtTxLogId = popupView.findViewById<TextView>(R.id.txtTxLogId)
                                val txtTxLogType =
                                    popupView.findViewById<TextView>(R.id.txtTxLogType)
                                val txtTxDateTime =
                                    popupView.findViewById<TextView>(R.id.txtTxDateTime)
                                val txtTxRRN = popupView.findViewById<TextView>(R.id.txtTxRRN)
                                val txtTxTID = popupView.findViewById<TextView>(R.id.txtTxTID)
                                val txtTxAmount = popupView.findViewById<TextView>(R.id.txtTxAmount)
                                val txtTxPan = popupView.findViewById<TextView>(R.id.txtTxPan)
                                val btnEmailTx = popupView.findViewById<Button>(R.id.btnEmailTx)
                                val btnPDFReceipt =
                                    popupView.findViewById<Button>(R.id.btnPDFReceipt)
                                val btnRefundTx = popupView.findViewById<Button>(R.id.btnRefundTx)
                                val btnVoidTx = popupView.findViewById<Button>(R.id.btnVoidTx)
                                val txtTxCode = popupView.findViewById<TextView>(R.id.txtTxCode)
                                val btnCloseTxLogEntry =
                                    popupView.findViewById<Button>(R.id.btnCloseTxLogEntry)
                                val txtUserRef = popupView.findViewById<TextView>(R.id.txtUserRef)
                                val txtAuthCode =
                                    popupView.findViewById<TextView>(R.id.txtTxLogAuthCode)
                                val authCodeRow = popupView.findViewById<TableRow>(R.id.AuthCodeID)
                                val referenceRow = popupView.findViewById<TableRow>(R.id.tbR)


                                txtTxLogId.text = txLogId
                                txtTxLogType.text = row[1].toString()
                                txtTxDateTime.text = txDate
                                txtTxAmount.text = currencySymbol + " " + txAmountString
                                txtTxPan.text = pan
                                txtTxRRN.text = txRRN
                                txtTxTID.text = txTID
                                txtAuthCode.text = authCode

                                if (authCode == "")
                                    authCodeRow.visibility = View.GONE


                                txtTxCode.text = txCode
                                txtUserRef.text = userReference
                                if (userReference == "")
                                    referenceRow.visibility = View.GONE
                                var includeRef = ""
                                includeRef =
                                    if (userReference != "") resources.getString(R.string.referenceNum) + ": $userReference \n"
                                    else ""

                                when (txSuccess) {
                                    "Y" -> {
//                                        btnRefundTx.visibility = View.VISIBLE
//                                        btnVoidTx.visibility = View.VISIBLE
                                        btnRefundTx.visibility =if(isPayment && txSettled)  View.VISIBLE else View.GONE
                                    btnVoidTx.visibility =if (isPayment && !txSettled) View.VISIBLE else View.GONE
                                    }

                                    else -> {
                                        btnRefundTx.visibility = View.GONE
                                        btnVoidTx.visibility = View.GONE
                                    }
                                }
                                val success =
                                    when (txTypeShort) {
                                        "P" -> {
                                            if (txSuccess == "Y") resources.getString(R.string.paymentApr) else resources.getString(
                                                R.string.paymentFai
                                            )
                                        }

                                        "V" -> {
                                            if (txSuccess == "Y") resources.getString(R.string.revApr) else resources.getString(
                                                R.string.revFai
                                            )
                                        }

                                        else -> {
                                            if (txSuccess == "Y") resources.getString(R.string.refApr) else resources.getString(
                                                R.string.refFai
                                            )
                                        }
                                    }
                                btnEmailTx.setOnClickListener {

                                    // Dismiss the previous popup as soon as the button is clicked
                                    popupWindow.dismiss()

                                    // Prepare the message to send via email
                                    var message = "NASS\n" +
                                            includeRef +
                                            resources.getString(R.string.merchant) + ": ${
                                        merchantDetailJson.getString(
                                            "merchant_name"
                                        )
                                    } \n" +
                                            resources.getString(R.string.amount) + ": $currencySymbol ${txAmountString} \n" +
                                            resources.getString(R.string.txStatus) + ": $success\n" +
                                            resources.getString(R.string.dateTime) + ": ${txDate}\n" +
                                            resources.getString(R.string.card) + ": ${pan}\n" +
                                            resources.getString(R.string.mid) + ": ${mID}\n" +
                                            "RRN:       $txRRN"
                                    if (authCode != "") message += "\n" + resources.getString(R.string.authCode) + " $authCode"

                                    val html =
                                        "<html><body>${
                                            message.replace(
                                                "\n",
                                                "<br/>"
                                            )
                                        }</body></html>"
                                    val emailExtraParams = mapOf(
                                        "merchant_name" to merchantName,
                                        "payment_tx_log_id" to paymentTxLogiId
                                    )
                                    // Handle email logic
                                    EmailClient.inputMail(
                                        this,
                                        "NASS Transaction Receipt",
                                        message,
                                        html,
                                        emailExtraParams
                                    ) {
                                        // Once the email is sent, dismiss the popup
                                        popupWindow.dismiss()


                                    }
                                }

                                btnPDFReceipt.setOnClickListener {
//                                    findViewById<Button>(R.id.btnPDFReceipt).visibility = View.GONE
//                                    findViewById<ProgressBar>(R.id.progressPdf2).visibility = View.VISIBLE
                                    popupWindow.dismiss()

                                    println("CHECKPOINT setOnClickListener ${txRRN}")
                                    println("CHECKPOINT setOnClickListener ${txRRN}")
                                    if (txRRN == null) {
                                        Toast.makeText(
                                            this,
                                            "Transaction has not been processed.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        val pdfUrl =
                                            URLs.PDFURL + "payment_tx_log_id=${paymentTxLogiId}&time_zone=${deviceTimezone}"
                                        val httpResponse = HTTPSClient.httpsJSONGetRequest(pdfUrl)

                                        println("CHECKPOINT setOnClickListener ${httpResponse}")
                                        if (httpResponse.hasException) {
                                            Toast.makeText(
                                                this,
                                                "Failed to download PDF receipt.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            val json = JSONObject(httpResponse.content.toString())
                                            val filePath = json.getString("url")
                                            val pdfIntent = Intent(Intent.ACTION_VIEW)
                                            pdfIntent.setDataAndType(
                                                Uri.parse(filePath),
                                                "application/pdf"
                                            )
                                            pdfIntent.flags = Intent.FLAG_ACTIVITY_NO_HISTORY
                                            startActivity(pdfIntent)
                                        }
                                    }
                                }


                                btnRefundTx.setOnClickListener {
                                    popupWindow.dismiss()

                                    SupervisorPinClient.verifySuperVisorPinMT(
                                        this,
                                        resources.getString(R.string.authRefPIN)
                                    ) { verified ->
                                        if (verified) {
                                            initRefundSession(txLogId, txAmountMinor)
                                            println("CHECKPOINT am here ${txAmountMinor}")
                                            popupWindow.dismiss()
                                        } else {
                                            popupWindow.dismiss()
                                        }
                                    }
                                }
                                btnVoidTx.setOnClickListener {
                                    popupWindow.dismiss()

                                    btnVoidTx.visibility = View.GONE
                                    btnEmailTx.visibility = View.GONE
                                    btnRefundTx.visibility = View.GONE
                                    btnCloseTxLogEntry.visibility = View.GONE

                                    SupervisorPinClient.verifySuperVisorPinMT(
                                        this,
                                        resources.getString(R.string.authVoidPIN)
                                    ) { verified ->
                                        if (verified) {
                                            val voidResponse =
                                                VoidTransactionClient.voidTransaction(
                                                    paymentTxLogiId,
                                                    txLogId,
                                                    txDate,
                                                    txAmountString,
                                                    pan
                                                )
                                            voidResponse.tid = txTID
                                            voidResponse.rrn = txRRN
                                            voidResponse.mid = mID
                                            voidResponse.cardNumber = pan
                                            popupWindow.dismiss()
                                            showVoidResult(voidResponse)
                                        } else {
                                            popupWindow.dismiss()
                                        }
                                    }
                                }
                                btnCloseTxLogEntry.setOnClickListener {
                                    popupWindow.dismiss()
                                }
                            }
                            //
                            // Add the table row to the report table
                            //
                            tblTxReport.addView(dataRow)
                        }
                        val dRow = TableRow(this)

                        dRow.addView(
                            newTxField(
                                "TOTAL",
                                null,
                                null,
                                Typeface.BOLD
                            ).apply { setTextColor(Color.GRAY) })
                        dRow.addView(newTxField(""))
                        dRow.addView(newTxField(""))
                        dRow.addView(newTxField(""))
                        dRow.addView(newTxField(""))
                        var txTotalString = decimalFormat.format(transactionTotal)
                        dRow.addView(
                            newTxField(
                                txTotalString,
                                null,
                                null,
                                Typeface.BOLD,
                                Gravity.RIGHT
                            ).apply { setTextColor(Color.GRAY) }
                        )
                        tblTxReport.addView(dRow)

                    }
                }
            }
        }


        private fun showVoidResult(voidResponse: VoidResponse) {
            runOnUiThread {
                setContentView(R.layout.activity_void)
                val imgStatusVoid = findViewById<ImageView>(R.id.imgStatusVoid)
                val txtResultVoid = findViewById<TextView>(R.id.txtResultVoid)
                val txtReasonVoid = findViewById<TextView>(R.id.txtReasonVoid)
                val txtTrxTimeVoid = findViewById<TextView>(R.id.txtTrxTimeVoid)
                val txtAmountVoid = findViewById<TextView>(R.id.txtAmountVoid)
                val btnDoneVoid = findViewById<Button>(R.id.btnDoneVoid)
                val txtRefNumber = findViewById<TextView>(R.id.txtRefNumber)
                val txtMerchantId = findViewById<TextView>(R.id.txtMerchantID)
                val txtTerminalId = findViewById<TextView>(R.id.txtTerminalID)
                val txtCardNum = findViewById<TextView>(R.id.txtCardNum)
                val txtAuthCode = findViewById<TextView>(R.id.txtAuthCode)
                val txtCode = findViewById<TextView>(R.id.txtCode)

                if (voidResponse.success) {
                    imgStatusVoid.setImageResource(
                        R.drawable.success_nika
                    )
                    txtResultVoid.text = resources.getString(R.string.voidSuc)
                    txtReasonVoid.text = resources.getString(R.string.voidSucMsg)
                } else {
                    imgStatusVoid.setImageResource(
                        R.drawable.fail_nika
                    )
                    txtResultVoid.text = resources.getString(R.string.voidFail)
                    txtReasonVoid.text = voidResponse.description
                }

                txtTrxTimeVoid.text = SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(Date())
                txtAmountVoid.text = currencySymbol + " " + voidResponse.amount

                txtRefNumber.text = voidResponse.rrn
                txtMerchantId.text = voidResponse.mid
                txtTerminalId.text = voidResponse.tid
                txtCardNum.text = voidResponse.cardNumber
                txtAuthCode.text = voidResponse.code

                btnDoneVoid.setOnClickListener {
                    showKeypad(InputStep.PURCHASE)
                }
            }
        }

        @Throws(WriterException::class)
        fun String.encodeAsQrCodeBitmap(
            dimension: Int,
            overlayBitmap: Bitmap? = null,
            color1: Int = Color.BLACK,
            color2: Int = Color.WHITE
        ): Bitmap? {

            val result: BitMatrix
            try {
                result = MultiFormatWriter().encode(
                    this,
                    BarcodeFormat.QR_CODE,
                    dimension,
                    dimension,
                    hashMapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H)
                )
            } catch (e: IllegalArgumentException) {
                // Unsupported format
                return null
            }

            val w = result.width
            val h = result.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (result.get(x, y)) color1 else color2
                }
            }
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, dimension, 0, 0, w, h)

            return if (overlayBitmap != null) {
                bitmap.addOverlayToCenter(overlayBitmap)
            } else {
                bitmap
            }
        }

        private fun Bitmap.addOverlayToCenter(overlayBitmap: Bitmap): Bitmap {

            val bitmap2Width = overlayBitmap.width
            val bitmap2Height = overlayBitmap.height
            val marginLeft = (this.width * 0.5 - bitmap2Width * 0.5).toFloat()
            val marginTop = (this.height * 0.5 - bitmap2Height * 0.5).toFloat()
            val canvas = Canvas(this)
            canvas.drawBitmap(this, Matrix(), null)
            canvas.drawBitmap(overlayBitmap, marginLeft, marginTop, null)
            return this
        }

    override fun onNewToken(token: String) {
        HTTPSClient.httpsJSONRequest(
            URLs.SUBMITOTPURL,
            mapOf(
                "deviceid" to deviceId,
                "firebase_id" to token
            )
        )
        println("CHECKPOINT FIREBASE TOKEN ${token}")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        println("CHECKPOINT FIREBASE MESSAGE ${message.data}")
    }
//
//    companion object {
//
//        var isPushNotification: Boolean = false
//    }
    }