package lee.project.dronegcs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import lee.project.dronegcs.core.ui.theme.DroneTheme
import lee.project.dronegcs.nav.AppNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DroneTheme {
                AppNavHost()
            }
        }
    }
}