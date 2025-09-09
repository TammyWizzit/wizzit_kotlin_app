package com.nass.tap.to.phone

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

object QRCodeHelper {

    fun textToQRCodeEncode(Value: String): Bitmap? {
        var QRcodeWidth=500
        val bitMatrix: BitMatrix
        bitMatrix = try {
            MultiFormatWriter().encode(
                Value,
                BarcodeFormat.DATA_MATRIX,
                QRcodeWidth, QRcodeWidth, null
            )
        } catch (Illegalargumentexception: IllegalArgumentException) {
            return null
        }
        val bitMatrixWidth: Int = bitMatrix.getWidth()
        val bitMatrixHeight: Int = bitMatrix.getHeight()
        val pixels = IntArray(bitMatrixWidth * bitMatrixHeight)
        for (y in 0 until bitMatrixHeight) {
            val offset = y * bitMatrixWidth
            for (x in 0 until bitMatrixWidth) {
                pixels[offset + x] = if (bitMatrix.get(
                        x,
                        y
                    )
                ) 0x000000 else 0xFFFFFF
            }
        }
        val bitmap = Bitmap.createBitmap(bitMatrixWidth, bitMatrixHeight, Bitmap.Config.ARGB_4444)
        bitmap.setPixels(pixels, 0, 500, 0, 0, bitMatrixWidth, bitMatrixHeight)
        return bitmap
    }
}