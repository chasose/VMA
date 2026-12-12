package sk.vma.pitnyrezim

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import sk.vma.pitnyrezim.ui.AppNavigation
import sk.vma.pitnyrezim.ui.theme.PitnyRezimTheme

class MainActivity : ComponentActivity() {
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* appka funguje ďalej aj bez povolenia */ }

    /** P8: na Androide 13+ iba pri novom spustení (nie pri otočení), ak povolenie chýba. */
    private fun requestNotificationPermissionIfMissing() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requestNotificationPermissionIfMissing()
        setContent {
            PitnyRezimTheme {
                AppNavigation()
            }
        }
    }
}
