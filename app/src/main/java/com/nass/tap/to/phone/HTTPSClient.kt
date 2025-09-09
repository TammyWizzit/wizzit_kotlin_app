package com.nass.tap.to.phone

import okhttp3.*
import okhttp3.Headers.Companion.toHeaders
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
//import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException


object HTTPSClient {

    fun mapToJson(
        params:Map<String,Any>
    ):JSONObject {
        val json=JSONObject()
        params.forEach() {
            if (it.value is Map<*, *>)
                json.put(it.key, mapToJson(it.value as Map<String, Any>))
            else
                json.put(it.key,it.value)
        }
        return json
    }

    fun httpsJSONRequest(
        url: String,
        params: Map<String, Any>,
        headers: Map<String, String> = mapOf<String,String>()
    ): HTTPResponse {

        var httpResponse = HTTPResponse(false, null, -1, mapOf<String, String>(), null)


        val t = Thread(Runnable {
            try {

                var requestHeaders=headers
                if (!headers.containsKey("Authorization")){
                    var newHeaders= headers.toMutableMap<String,String>()
                    newHeaders.put("Authorization",AuthHeaders.BASICAUTHHEADERAREEBA)
                    requestHeaders=newHeaders.toMap<String,String>()
                }

                val json = mapToJson(params)

                val JSON: MediaType = "application/json; charset=utf-8".toMediaType()
                val jsonString = json.toString()
                val okhttp3Headers = requestHeaders.toHeaders()

                val client = OkHttpClient.Builder()
                    .build()

                val request: Request = Request.Builder()
                    .url(url)
                    .headers(okhttp3Headers)
                    .post(jsonString.toRequestBody(JSON))
                    .build()

                client.newCall(request).execute().use { res ->
                    val body = if (res.body != null) res.body!!.string() else null
                    if (res.code != 200) {
                        httpResponse.hasException = true
                        httpResponse.exception = Exception("Reporting service returned HTTP status ${res.code.toString()}")
                    }
                    httpResponse.statusCode = res.code
                    httpResponse.headers = res.headers.toMap()
                    httpResponse.content = body
                }
                return@Runnable
            } catch (ex: Exception) {
                httpResponse.hasException = true;
                httpResponse.exception = ex;
                return@Runnable
            }
        })

        t.start(); // spawn thread

        t.join();  // wait for thread to finish

        return httpResponse

    }

    fun downloadPdf(url: String, outputFilePath: String) {
        val client = OkHttpClient()

        val request = Request.Builder()
            .url(url)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Unexpected code $response")

            // Save the PDF file locally
            val file = File(outputFilePath)
            val fos = FileOutputStream(file)
            fos.write(response.body?.bytes())
            fos.close()

            println("PDF downloaded successfully to $outputFilePath")
        }
    }

    fun httpsJSONGetRequest(
        url: String,
        headers: Map<String, String> = mapOf<String,String>()
    ): HTTPResponse {

        var httpResponse = HTTPResponse(false, null, -1, mapOf<String, String>(), null)


        val t = Thread(Runnable {
            try {

                var requestHeaders=headers
                if (!headers.containsKey("Authorization")){
                    var newHeaders= headers.toMutableMap<String,String>()
                    newHeaders.put("Authorization",AuthHeaders.BASICAUTHHEADERAREEBA)
                    requestHeaders=newHeaders.toMap<String,String>()
                }


                val okhttp3Headers = requestHeaders.toHeaders()

                val client = OkHttpClient.Builder()
                    .build()

                val request: Request = Request.Builder()
                    .url(url)
                    .headers(okhttp3Headers)
                    .get()
                    .build()

                client.newCall(request).execute().use { res ->
                    val body = if (res.body != null) res.body!!.string() else null
                    if (res.code != 200) {
                        httpResponse.hasException = true
                        httpResponse.exception = Exception("Reporting service returned HTTP status ${res.code.toString()}")
                    }
                    httpResponse.statusCode = res.code
                    httpResponse.headers = res.headers.toMap()
                    httpResponse.content = body
                }
                return@Runnable
            } catch (ex: Exception) {
                httpResponse.hasException = true;
                httpResponse.exception = ex;
                return@Runnable
            }
        })

        t.start(); // spawn thread

        t.join();  // wait for thread to finish

        return httpResponse

    }

}