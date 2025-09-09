package com.nass.tap.to.phone

object TransactionResult {
    var isSuccessful = false
    var statusCode = ""
    var reason = "No transaction"
    var sessionData =mutableMapOf<String, String>()

    fun toMap(): Map<String, Any> {
        var map = mutableMapOf<String,Any>(
            "isSuccessful" to isSuccessful,
            "statusCode" to statusCode,
            "reason" to reason
        )
        for ((key, value) in sessionData) {
            map.put("sessionData:$key", value)
        }
        for ((key, value) in map) {
            println("CHECKPOINT TransactionResult $key:${value.toString()}")
        }
        return map.toMap()
    }
}