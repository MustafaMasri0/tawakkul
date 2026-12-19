package app.tawakkul

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import app.tawakkul.core.designsystem.theme.TawakkulTheme
import app.tawakkul.navigation.TawakkulNavDisplay
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            TawakkulTheme {
                TawakkulNavDisplay()
            }
        }
    }
}
