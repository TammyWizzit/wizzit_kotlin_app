package com.nass.tap.to.phone

import org.json.JSONObject

object Link2PayClient {
    var deviceId=""

    fun getSession(sessionId:String):Link2PayResponse {
        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.CPSESSIONURL,
            mapOf(
                "session_id" to sessionId
            ),
            mapOf(
                "Authorization" to AuthHeaders.BASICAUTHHEADERAREEBA
            )
        )
        println("CHECKPOINT Link2Pay Response ${httpResponse}")
        var response = Link2PayResponse()
        if (httpResponse.hasException) {
            response.hasException=true
            response.exception=httpResponse.exception
            response.statusCode=httpResponse.statusCode
        } else {
            response.hasException=false
            response.statusCode=httpResponse.statusCode
            val json = JSONObject(httpResponse.content)
            val sessionJson=json.getJSONObject("session_data").getJSONObject("session")
            response.meta=sessionJson.getJSONObject("meta")
            response.amount=sessionJson.getInt("amount")
            response.refId=sessionJson.getString("ref_id")
            response.msisdnTo=sessionJson.getString("msisdn_to")
            response.merchantId=sessionJson.getString("merchant_id")
        }
        return response
    }
}