package sk.vma.pitnyrezim.haptics

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator

interface Haptics {
    fun goalReached()
}

/** Jedna vibrácia na 300 ms (V6). */
class VibratorHaptics(context: Context) : Haptics {
    private val vibrator: Vibrator? = context.applicationContext.getSystemService(Vibrator::class.java)

    override fun goalReached() {
        vibrator?.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
