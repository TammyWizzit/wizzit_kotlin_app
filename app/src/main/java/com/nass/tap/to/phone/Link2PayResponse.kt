
package com.nass.tap.to.phone

import org.json.JSONObject
import java.lang.Exception

class Link2PayResponse {
    var hasException: Boolean = false
    var exception: Exception? = null
    var statusCode: Int = -1
    var meta: JSONObject = JSONObject()
    var amount: Int = 0
    var refId: String = ""
    var msisdnTo: String = ""
    var merchantId: String = ""

    fun toMap(): Map<String, Any> {
        return mapOf<String, Any>(
            "hasException" to hasException,
            "exception" to exception.toString(),
            "statusCode" to statusCode,
            "meta" to meta,
            "amount" to amount,
            "refId" to refId,
            "msisdnTo" to msisdnTo,
            "merchantId" to merchantId
        )
    }

    override fun toString(): String {
        return toMap().toString()
    }
}