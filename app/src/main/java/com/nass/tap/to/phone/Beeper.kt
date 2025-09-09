package com.wizzitdigital.emv.sdk.absapay

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

object Beeper
{
    fun beep(durationMS: Int)
    {
        val toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, durationMS)
        val handler = Handler(Looper.getMainLooper())
        handler.postDelayed({
            toneGenerator.release()
        }, (durationMS + 50).toLong())
    }
}