package sk.vma.pitnyrezim.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import sk.vma.pitnyrezim.PitnyRezimApp

/** P12, P13: akcia „+250 ml“ v pripomienke, aktivita sa neotvára. */
class AddWaterReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ADD_250) return
        val container = (context.applicationContext as PitnyRezimApp).container
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                container.quickAdd.addFromReminder()
            } catch (e: Exception) {
                Log.w("AddWaterReceiver", "Pridanie z pripomienky zlyhalo", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_ADD_250 = "sk.vma.pitnyrezim.ADD_250"
    }
}
