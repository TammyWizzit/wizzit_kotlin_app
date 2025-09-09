package com.nass.tap.to.phone

import java.lang.Exception

data class HTTPResponse(
    var hasException: Boolean = false,
    var exception: Exception? = null,
    var statusCode: Int = -1,
    var headers: Map<String, String> = mapOf(),
    var content: String? = null
) {
    // Initialize isSuccessful based on the statusCode
    val isSuccessful: Boolean
        get() = statusCode in 200..299
}
