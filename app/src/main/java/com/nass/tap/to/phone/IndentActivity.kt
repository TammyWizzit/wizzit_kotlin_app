package com.nass.tap.to.phone

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class IndentActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        println("CHECKPOINT INDENT ACTIVITY IN PAYMENT APP LAUNCHED")
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_indent)
//        IndentTransaction.registerListener("IndentActivity", this)

        when (intent.action) {
            "com.wizzitdigital.emv.sdk.EMVTX" -> {
                //the intent this app was launched with was a get content request from another app
                println("CHECKPOINT Receiver app called from another app for content")

                if (IndentState.InTransaction) {
                    val returnIntent = Intent()
                    returnIntent.putExtra(
                        "exception",
                        "Transaction handler processing another transaction"
                    )
                    setResult(RESULT_OK, returnIntent)
                    finish()

                    IndentState.ReturningResult = true

                    val switchActivityIntent = Intent(this, MainActivity::class.java)
                    switchActivityIntent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(switchActivityIntent)
                }

                //first, extract all the parameters sent through
                val txParameters = mutableMapOf<String, Any>()
                val bundle = intent.extras
                if (bundle != null) {
                    val keys = bundle.keySet()
                    for (key in keys) {
                        val value = bundle.get(key)
                        println("CHECKPOINT Payment app received $key: $value")
                        txParameters[key] = value as Any
                    }
                }

                IndentState.TransactionParams = txParameters.toMap()
                IndentState.InTransaction = true

                val switchActivityIntent = Intent(this, MainActivity::class.java)
                switchActivityIntent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(switchActivityIntent)

            }
            "com.wizzitdigital.emv.sdk.EMVCONFIG" -> {

                var exception: String? = null

                //the intent this app was launched with was a get content request from another app
                println("CHECKPOINT Receiver app called from another app for result")

                try {

                    //Extract all the parameters sent through
                    val extras = intent.extras
                    if (extras != null) {
                        val keys = extras.keySet()
                        for (key in keys) {
                            val value = extras.get(key) as Any
                            println("CHECKPOINT Payment app received $key: $value")
                            EMVAdapterProxy.setConfig(key,value,this)
                        }
                    }
                } catch (ex: Exception) {
                    println("CHECKPOINT Payment app exception in config ${ex.toString()}")
                    exception = ex.toString()
                }

                println("CHECKPOINT Finishing configuration")
                val returnIntent = Intent()

                if (exception != null) {
                    returnIntent.putExtra("exception", exception.toString())
                } else {
                    returnIntent.putExtra("success", true)
                }

                setResult(RESULT_OK, returnIntent)
                finish()

                IndentState.ReturningResult = true

                val switchActivityIntent = Intent(this, MainActivity::class.java)
                switchActivityIntent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(switchActivityIntent)

            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (IndentState.ReturningResult) {
            IndentState.ReturningResult = false
            val returnIntent = Intent()
            for ((key, value) in TransactionResult.toMap()) {
                println("CHECKPOINT IndentActivity returning $key: ${value.toString()}")
                returnIntent.putExtra(key, value)
            }
            setResult(RESULT_OK, returnIntent)
            finish()
        }
    }

    private fun Intent.putExtra(key: String, value: Any) {
        when (value) {
            is String ->
                putExtra(key, value.toString())
            is Int ->
                putExtra(key, value.toInt())
            is Byte ->
                putExtra(key, value.toByte())
            is Char ->
                putExtra(key, value.toChar())
            is Short ->
                putExtra(key, value.toShort())
            is Double ->
                putExtra(key, value.toDouble())
            is Boolean ->
                putExtra(key, value)
        }
    }

}