package com.nass.tap.to.phone

class EMVTxResponse {
    var isSuccessful: Boolean = false
    var statusCode: String = "0"
    var reason: String = ""
    var sessionData = mapOf<String, String>()
}