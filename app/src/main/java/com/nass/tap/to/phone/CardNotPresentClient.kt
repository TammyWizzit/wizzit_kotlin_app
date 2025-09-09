package com.nass.tap.to.phone

import org.json.JSONObject

object CardNotPresentClient {

    var deviceId=""

    fun getSession(amount:String, msisdn: String, refId:String):CardNotPresentResponse {
        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.GETQRCODELINKURL,
            mapOf(
                    "operation" to "pay",
                    "amount" to 100,
                    "mobile_device_id" to deviceId,
                    "ref_id" to refId,
                    "ttl" to 120,
                    "msisdn" to msisdn
            ),
            mapOf(
                "Authorization" to AuthHeaders.BASICAUTHHEADERAREEBA
            )
        )
        var response = CardNotPresentResponse()
        if (httpResponse.hasException) {
            response.hasException=true
            response.exception=httpResponse.exception
            response.statusCode=httpResponse.statusCode
        } else {
            response.hasException=false
            response.statusCode=httpResponse.statusCode
            val json = JSONObject(httpResponse.content)
            response.link=json.getString("url")
        }
        return response
    }
}