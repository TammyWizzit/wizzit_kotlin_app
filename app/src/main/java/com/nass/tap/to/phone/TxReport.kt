package com.nass.tap.to.phone

import android.annotation.SuppressLint
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.*

class TxReport(val context: Context) {

    //WIZZITPAY merchant_id:password 762e55e0-a29f-11eb-bf92-653a08269d89:66E7EDD61C4137F0
    //Base64 NzYyZTU1ZTAtYTI5Zi0xMWViLWJmOTItNjUzYTA4MjY5ZDg5OjY2RTdFREQ2MUM0MTM3RjA=
    //AREEBA merchant_id:password ec1e6b20-161a-11ec-9faa-ffdbb9934d0c:12D677D35B0E3E01
    //Base64 ZWMxZTZiMjAtMTYxYS0xMWVjLTlmYWEtZmZkYmI5OTM0ZDBjOjEyRDY3N0QzNUIwRTNFMDE=

    // PROD
//        val txReportURL = "https://akentest.wizzitdigital.com:4051/api/v1/reports/tx_log"
    //STAGING
    val txReportURL = URLs.TXREPORTURL
    var androidID =""
    //    val auth_header = "Basic NzYyZTU1ZTAtYTI5Zi0xMWViLWJmOTItNjUzYTA4MjY5ZDg5OjY2RTdFREQ2MUM0MTM3RjA="
    // PROD
//        val auth_header = "Basic NzEwOWZjYTAtNjNmNS0xMWVjLWEzNzItOTc2NWM5MGEzMDk4OkUxMTAwNDM3RTNFNUE5NUI="
    // STAGING
    val auth_header = AuthHeaders.BASICAUTHHEADERAREEBA
    var parameters = TxParameters()

    fun toDateTimeString(dateTime: Date): String {
        val cal = Calendar.getInstance()
        cal.time = dateTime
        return cal.get(Calendar.YEAR).toString().padStart(4, '0') + "/" +
                (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0') + "/" +
                cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0') + " " +
                cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0') + ":" +
                cal.get(Calendar.MINUTE).toString().padStart(2, '0') + ":" +
                cal.get(Calendar.SECOND).toString().padStart(2, '0')
    }

    fun toDateTimeString2(dateTime: Date): String {
        val cal = Calendar.getInstance()
        cal.time = dateTime
        return cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0') + "/" +
                (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0') + "/" +
                cal.get(Calendar.YEAR).toString().padStart(4, '0') + " " +
                cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0') + ":" +
                cal.get(Calendar.MINUTE).toString().padStart(2, '0') + ":" +
                cal.get(Calendar.SECOND).toString().padStart(2, '0')
    }

    fun toDateTime(
        year: Int = 1900,
        month: Int = 1,
        day: Int = 1,
        hour: Int = 0,
        minute: Int = 0,
        second: Int = 0,
        millisecond: Int = 0
    ): Date {
        val cal = Calendar.getInstance()
        cal.set(year, month, day, hour, minute, second)
        return cal.time
    }

    fun datePart(dateTime: Date, datePart: Int): Int {
        val cal = Calendar.getInstance()
        cal.time = dateTime
        return (cal.get(datePart))
    }

    @SuppressLint("HardwareIds")
    fun query_CSV(): TxReportSessionResult {
        val deviceMerchant = (parameters.source == TxSource.Merchant);
        val androidId = androidID
        val response =  TxReportSessionResult()

        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.TXREPORTSESSIONURL,
            mapOf(
                "filter" to mapOf(
                    "device_merchant" to deviceMerchant,
                    "mobile_device_id" to androidId,
                    "datetime_from" to toDateTimeString(parameters.dateFrom),
                    "datetime_to" to toDateTimeString(parameters.dateTo)
                ),
                "sort" to mapOf(
                    "tx_date_time" to 0
                ),
                "row_mode" to "array",
                "time_zone" to "Asia/Baghdad",
                "additional_return_fields" to "common",
                "amnt_format" to "decimal",
                "output_format" to "csv"
            ),
            mapOf(
                "Authorization" to auth_header
            )
        )
        if (httpResponse.hasException) {
            response.error = true;
            response.reason = httpResponse.exception!!.message!!
        } else
        {
            var jsonResult = JSONObject(httpResponse.content)
            response.error = jsonResult.getBoolean("error")
            response.reason =  jsonResult.getString("reason")
            response.url = jsonResult.getString("url")
        }
        return response
    }

    fun query_EXCEL(): TxReportSessionResult {
        val deviceMerchant = (parameters.source == TxSource.Merchant);
        val androidId = androidID
        val response =  TxReportSessionResult()

        val httpResponse = HTTPSClient.httpsJSONRequest(
            URLs.TXREPORTSESSIONURL,
            mapOf(
                "filter" to mapOf(
                    "device_merchant" to deviceMerchant,
                    "mobile_device_id" to androidId,
                    "datetime_from" to toDateTimeString(parameters.dateFrom),
                    "datetime_to" to toDateTimeString(parameters.dateTo)
                ),
                "sort" to mapOf(
                    "tx_date_time" to 0
                ),
                "row_mode" to "array",
                "additional_return_fields" to "common",
                "amnt_format" to "decimal",
                "output_format" to "excel"
            ),
            mapOf(
                "Authorization" to auth_header
            )
        )
        if (httpResponse.hasException) {
            response.error = true;
            response.reason = httpResponse.exception!!.message!!
        } else
        {
            var jsonResult = JSONObject(httpResponse.content)
            response.error = jsonResult.getBoolean("error")
            response.reason =  jsonResult.getString("reason")
            response.url = jsonResult.getString("url")
        }
        return response
    }

    fun query(): TxReportResult {
        val deviceMerchant = (parameters.source == TxSource.Merchant);
        val androidId =androidID
        val httpResponse = HTTPSClient.httpsJSONRequest(
            txReportURL,
            mapOf(
                "filter" to mapOf(
                    "device_merchant" to deviceMerchant,
                    "mobile_device_id" to androidId,
                    "datetime_from" to toDateTimeString(parameters.dateFrom),
                    "datetime_to" to toDateTimeString(parameters.dateTo)
                ),
                "sort" to mapOf(
                    "tx_date_time" to 0
                ),
                "row_mode" to "array",
                "additional_return_fields" to "common",
                "time_zone" to "Asia/Baghdad",
                "amnt_format" to "decimal"


                ),
            mapOf(
                "Authorization" to AuthHeaders.BASICAUTHHEADERAREEBA
            )
        )

        println("CHECKPOINT TXREPORT httpResponse ${httpResponse}")
        var result = TxReportResult()
        if (httpResponse.hasException) {
            result.error = true;
            result.reason = httpResponse.exception!!.message!!
            println("CHECKPOINT TXREPORT httpResponse has error")
        } else {
            var jsonResult = JSONObject(httpResponse.content)
            result.error = jsonResult.getBoolean("error")
            result.reason = jsonResult.getString("reason")
            result.rowCount = jsonResult.getInt("row_count")
            var fieldArray = jsonResult.getJSONArray("fields")
            for (i in 0 until fieldArray.length()) {
                val field = fieldArray.getString(i)
                result.fields.add(field)
            }
            var rowArray = jsonResult.getJSONArray("rows")
            for (i1 in 0 until rowArray.length()) {
                val row = rowArray[i1] as JSONArray
                val rowList = mutableListOf<String>()
                for (i2 in 0 until row.length()) {
                    val rowValue = row.get(i2)
                    rowList.add(rowValue.toString())
                }
                result.rows.add(rowList)
            }
            println("CHECKPOINT TXREPORT Done forming response")
        }
        return result
    }

    enum class TxSource(val label: String) {
        Device("Device Transactions"),
        Merchant("Merchant Transactions");

        override fun toString(): String {
            return label
        }
    }

    enum class TxDateRange(val label: String) {
        Today("Today"),
        ThisWeek("Week To Date"),
        ThisMonth("Month To Date"),
        ThisYear("Year To Date"),
        CustomRange("Custom Range");

        override fun toString(): String {
            return label
        }
    }

    class TxParameters {

        fun startOfDay(dateTime: Date): Date {
            val cal = Calendar.getInstance()
            cal.time = dateTime
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.time
        }

        fun endOfDay(dateTime: Date): Date {
            val cal = Calendar.getInstance()
            cal.time = dateTime
            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            cal.set(Calendar.SECOND, 59)
            cal.set(Calendar.MILLISECOND, 999)
            return cal.time
        }


        var source = TxSource.Device

        var dateRange = TxDateRange.Today
            get() {
                return field
            }
            set(value) {
                val cal = Calendar.getInstance()
                when (value) {
                    TxDateRange.Today -> {
                        dateTo = endOfDay(cal.time)
                        dateFrom = startOfDay(dateTo)
                    }
                    TxDateRange.ThisWeek -> {
                        dateTo = endOfDay(cal.time)
                        cal.add(Calendar.DAY_OF_YEAR, -7)
                        dateFrom = startOfDay(cal.time)
                    }
                    TxDateRange.ThisMonth -> {
                        dateTo = endOfDay(cal.time)
                        cal.add(Calendar.DAY_OF_YEAR, -31)
                        dateFrom = startOfDay(cal.time)
                    }
                    TxDateRange.ThisYear -> {
                        dateTo = endOfDay(cal.time)
                        cal.add(Calendar.DAY_OF_YEAR, -366)
                        dateFrom = startOfDay(cal.time)
                    }
                    TxDateRange.CustomRange -> {
                        // Leave dateFrom and dateTo unchanged
                        // Or optionally log/debug: println("Custom range selected")
                    }
                }
            }


        var dateFrom: Date = Calendar.getInstance().time
            get() {
                return field
            }
            set(value) {
                if (value.after(dateTo)) {
                    val cal = Calendar.getInstance()
                    cal.time = value
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    dateTo = cal.time
                }
                field = value
            }
        var dateTo: Date = Calendar.getInstance().time
            get() {
                return field
            }
            set(value) {
                if (value.before(dateFrom)) {
                    val cal = Calendar.getInstance()
                    cal.time = value
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    dateFrom = cal.time
                }
                field = value
            }

        init {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            dateFrom = cal.time
            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            cal.set(Calendar.SECOND, 59)
            dateTo = cal.time
        }
    }
}

class TxReportResult() {
    var error = false
    var reason = ""
    var serverTime = Date()
    val fields = mutableListOf<String>()
    var rowCount = 0
    val rows = mutableListOf<MutableList<String>>()
}

class TxReportSessionResult() {
    var error = false
    var reason = ""
    var url = ""
}