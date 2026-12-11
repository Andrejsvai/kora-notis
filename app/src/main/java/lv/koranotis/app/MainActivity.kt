package lv.koranotis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import lv.koranotis.app.ui.navigation.KoraNavHost
import lv.koranotis.app.ui.theme.KoraNotisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoraNotisTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    KoraNavHost()
                }
            }
        }
    }
}
