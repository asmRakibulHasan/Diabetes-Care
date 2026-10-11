package com.example.diabetescare

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.diabetescare.ui.navigation.AppNavHost
import com.example.diabetescare.ui.theme.DiabetesCareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is light-only, so always use dark system bar icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // A reminder notification asks to open Log glucose; ignore it when restoring after rotation.
        val openLog = savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_LOG, false)
        setContent {
            DiabetesCareTheme {
                AppNavHost(openLog = openLog)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_LOG = "open_log"
    }
}
