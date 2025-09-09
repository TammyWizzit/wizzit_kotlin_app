package com.nass.tap.to.phone

import java.lang.Exception

class CardNotPresentResponse {
    var hasException: Boolean = false
    var exception: Exception? = null
    var statusCode: Int = -1
    var link=""
}