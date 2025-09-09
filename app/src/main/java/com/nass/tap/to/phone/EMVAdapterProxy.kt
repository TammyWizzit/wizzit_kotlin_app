package com.nass.tap.to.phone

import android.app.Activity
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.wizzitdigital.emv.sdk.EMVAdapter
import com.wizzitdigital.emv.sdk.EMVAdapterListener
import com.wizzitdigital.emv.sdk.EMVKeypadStyle
import java.util.*

object EMVAdapterProxy : EMVAdapterListener {

    private var emvAdapter: EMVAdapter? = null
    private val listeners = mutableMapOf<String, EMVAdapterListener>()
    private val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);

    override fun onDeviceUnRegistrationComplete(p0: Boolean, p1: String) {
//        TODO("Not yet implemented")
    }

    fun createAdapter(activity: Activity, listenerName: String, listener: EMVAdapterListener) {
        println("CHECKPOINT CREATING ADAPTER")
        emvAdapter = EMVAdapter(activity, this)
        registerListener(listenerName, listener)
        getConfigs()
    }

    fun dispose() {
        emvAdapter?.dispose()
    }

    fun setAdapterActivity(activity: Activity) {
        emvAdapter?.setAdapterActivity(activity)
    }

    fun initAdapter() {
//        println("CHECKPOINT - in initAdapter")
        emvAdapter?.initAdapter()
    }

    fun registerDevice(otp: String?, merchantId: String?, terminalId: String?) {
        emvAdapter?.registerDevice(otp, merchantId, terminalId)
    }

    fun checkDeviceRegistration() {
        emvAdapter?.checkDeviceRegistration()
    }

    fun getConfigs() {
        println("CHECKPOINT GETTING CONFIG FROM CONFIG FILE")
        val sharedPreferences = EncryptedSharedPreferences.create(
            "com_wizzidigital_emv_sdk_mobile_pay",
            masterKeyAlias,
            emvAdapter!!.activity,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val configs = sharedPreferences.all
        for ((key, value) in configs) {
            if (value != null) {
                println("CHECKPOINT SETTING CONFIG FROM CONFIG FILE $key:${value.toString()}")
                val configValue =
                    if (value is String && value.startsWith("{double}:"))
                        value.split(":")[1].toDouble()
                    else
                        value
                emvAdapter!!.setConfig(key, configValue)
            }
        }
    }

    fun setConfig(key: String, value: Any, activity: Activity) {
        if (emvAdapter != null) {
            println("CHECKPOINT SETTING CONFIG $key:$value")
            emvAdapter!!.setConfig(key, value)
        }
        val sharedPreferences = EncryptedSharedPreferences.create(
            "com_wizzidigital_emv_sdk_mobile_pay",
            masterKeyAlias,
            activity,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        println("CHECKPOINT WRITING CONFIG TO CONFIG FILE $key:$value")
        val editor = sharedPreferences.edit()
        editor.put(key, value)
        editor.commit()
    }

    fun setKeypadStyle(keypadStyle: EMVKeypadStyle) {
        emvAdapter?.setKeypadStyle(keypadStyle)
    }

    fun initSession(merchantToken: String, reference: String, amount: Int) {
        emvAdapter?.initSession(merchantToken, reference, amount)
    }

    fun initSession(merchantToken: String, reference: String, amount: Int, callbackURL: String) {
        emvAdapter?.initSession(merchantToken, reference, amount, callbackURL)
    }

    fun initSession(
        merchantToken: String,
        reference: String,
        amount: Int,
        meta: Map<String, String>
    ) {
        println("CHECKPOINT INITIALIZING ADAPTER EMVADAPTER NOT NULL? ${(emvAdapter != null).toString()}")
        emvAdapter?.initSession(merchantToken, reference, amount, meta)
    }

    fun initSession(
        merchantToken: String,
        reference: String,
        amount: Int,
        callbackURL: String,
        txDateTime: Date,
        meta: Map<String, String>
    ) {
        emvAdapter?.initSession(merchantToken, reference, amount, callbackURL, txDateTime, meta)
    }

    fun cancelSession() {
        emvAdapter?.cancelSession()
    }


    fun registerListener(name: String, listener: EMVAdapterListener) {
        println("CHECKPOINT REGISTERING LISTENER ${name}")
//        if (!listeners.containsKey(name)) {
            listeners[name] = listener
//        }
    }

    override fun onAdapterInitComplete(isInitialized: Boolean, reason: String) {
        println("CHECKPOINT onAdapterInitComplete")
        for ((_, listener) in listeners) {
            listener.onAdapterInitComplete(isInitialized, reason)
        }
    }

    override fun onAdapterInitializing() {
        println("CHECKPOINT onAdapterInitializing")
        for ((_, listener) in listeners) {
            listener.onAdapterInitializing()
        }
    }

    override fun onCardProcessing() {
        println("CHECKPOINT onCardProcessing")
        for ((_, listener) in listeners) {
            listener.onCardProcessing()
        }
    }

    override fun onCardProcessingComplete() {
        println("CHECKPOINT onCardProcessingComplete")
        for ((_, listener) in listeners) {
            listener.onCardProcessingComplete()
        }
    }

    override fun onCardProcessingNotify(message: String) {
        println("CHECKPOINT onCardProcessingNotify")
        for ((_, listener) in listeners) {
            listener.onCardProcessingNotify(message)
        }
    }

    override fun onCardRemoved() {
        println("CHECKPOINT onCardRemoved")
        for ((_, listener) in listeners) {
            listener.onCardRemoved()
        }
    }

    override fun onCheckDeviceRegistrationComplete(
        isRegistered: Boolean,
        reason: String,
        merchantId: String,
        merchantCode: String,
        merchantName: String,
        terminalId: String
    ) {
        println("CHECKPOINT onCheckDeviceRegistrationComplete")
        for ((name, listener) in listeners) {
            listener.onCheckDeviceRegistrationComplete(
                isRegistered,
                reason,
                merchantId,
                merchantCode,
                merchantName,
                terminalId
            )
        }
    }

    override fun onDeviceRegistrationComplete(isRegistered: Boolean, reason: String) {
        println("CHECKPOINT onDeviceRegistrationComplete")
        for ((name, listener) in listeners) {
            println("CHECKPOINT SENDING DEVICE REGISTRATION COMPLETE TO LISTENER $name")
            listener.onDeviceRegistrationComplete(isRegistered, reason)
        }
    }

    override fun onSessionComplete(
        isSuccessful: Boolean,
        statusCode: String,
        reason: String,
        sessionData: Map<String, String>
    ) {
        println("CHECKPOINT onSessionComplete")
        for ((_, listener) in listeners) {
            listener.onSessionComplete(
                isSuccessful,
                statusCode,
                reason,
                sessionData
            )
        }
    }

    override fun onSessionCountdown(remainingSeconds: Int) {
        println("CHECKPOINT onSessionCountdown")
        for ((_, listener) in listeners) {
            listener.onSessionCountdown(remainingSeconds)
        }
    }

    override fun onSessionInitComplete(isInitialized: Boolean, reason: String) {
        println("CHECKPOINT onSessionInitComplete")
        for ((_, listener) in listeners) {
            println("CHECKPOINT CALLING LISTENER")
            listener.onSessionInitComplete(isInitialized, reason)
        }
    }

    override fun onSessionTimeout() {
        println("CHECKPOINT onSessionTimeout")
        for ((_, listener) in listeners) {
            listener.onSessionTimeout()
        }
    }

    fun SharedPreferences.Editor.put(key: String, value: Any): Any = run {
        when (value) {
            is String -> {
                putString(key, value as String)
            }
            is Boolean -> {
                putBoolean(key, value as Boolean)
            }
            is Int -> {
                putInt(key, value as Int)
            }
            is Float -> {
                putFloat(key, value as Float)
            }
            is Double -> {
                putString(key, "{double}:$value")
            }
            else -> {
            }
        }
    }


    fun SharedPreferences.Editor.putDouble(key: String, double: Double): SharedPreferences.Editor =
        putLong(key, java.lang.Double.doubleToRawLongBits(double))

    fun SharedPreferences.getDouble(key: String, default: Double) =
        java.lang.Double.longBitsToDouble(
            getLong(
                key,
                java.lang.Double.doubleToRawLongBits(default)
            )
        )
}

