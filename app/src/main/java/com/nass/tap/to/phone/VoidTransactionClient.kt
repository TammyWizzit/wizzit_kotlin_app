package com.nass.tap.to.phone

import org.json.JSONObject

object VoidTransactionClient {
    fun voidTransaction(paymentTxLogId: String, rrn: String, dateAndTime: String, amount: String, cardNumber: String): VoidResponse {
        var response = VoidResponse()
        response.txLogId=rrn
        response.dateAndTime=dateAndTime
        response.amount=amount
        response.cardNumber=cardNumber
        try {
            val httpResponse = HTTPSClient.httpsJSONRequest(
                URLs.VOIDTRANSACTIONURL,
                mapOf(
                    "payment_tx_log_id" to paymentTxLogId
                ),
                mapOf(
                    "Authorization" to AuthHeaders.BASICAUTHHEADERAREEBA
                )
            )
            if (httpResponse.hasException) {
                response.code="999"
                response.success = false
                response.description= "Error voiding transaction: Server not responding"
            } else {
                val json = JSONObject(httpResponse.content)
//                println("CHECKPOINT VOID RESPONSE: ${json.toString()}")
                if (!json.has("success") || !json.has("auth_code") || !json.has("description")) {
                    response.code = "998"
                    response.success = false
                    response.description = "Malformed response from server"
                } else {
                    response.code = json.getString("auth_code")
                    response.success = json.getBoolean("success")
                    response.description = json.getString("description")
                }
            }
        } catch (ex:Exception) {
            response.code="999"
            response.success = false
            response.description= "Error voiding transaction: ${ex.message}"
        }
        return response
    }
}