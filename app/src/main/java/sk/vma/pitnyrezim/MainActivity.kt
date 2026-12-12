package sk.vma.pitnyrezim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import sk.vma.pitnyrezim.ui.AppNavigation
import sk.vma.pitnyrezim.ui.theme.PitnyRezimTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PitnyRezimTheme {
                AppNavigation()
            }
        }
    }
}
