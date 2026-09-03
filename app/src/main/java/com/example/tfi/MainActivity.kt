package com.example.tfi

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.tfi.features.auth.ui.SplashScreen
import com.example.tfi.ui.theme.TFITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TFITheme {
                SplashScreen(
                    onSplashFinished = {
                        // TODO: aca va a ir la navegacion real hacia login, esta pendiente
                        Log.d("SplashScreen", "Splash terminado, aca se navegaria al login")
                    }
                )
            }
        }
    }
}