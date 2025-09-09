package com.nass.tap.to.phone

object IndentState {
    var IndentOnlyApplication = false
    var AdapterInitialized = false
    var ReturningResult = false
    var InTransaction = false
    var LinkTransaction = false
    var TransactionParams = mapOf<String, Any>()

    fun toMap(): Map<String, Any> {
        return mapOf<String, Any>(
            "IndentOnlyApplication" to IndentOnlyApplication,
            "AdapterInitialized" to AdapterInitialized,
            "ReturningResult" to ReturningResult,
            "InTransaction" to InTransaction,
            "LinkTransaction" to LinkTransaction,
            "TransactionParams" to TransactionParams
        )
    }

    override fun toString():String {
        return toMap().toString()
    }
}