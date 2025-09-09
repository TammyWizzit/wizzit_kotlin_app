package com.nass.tap.to.phone

data class InsertSupervisorPinResponse(
    val isInserted: Boolean,
    val reason: String,
    val supervisorPinId: String,
    val merchantId: String,
    val name: String) {
}