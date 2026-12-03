package com.example.creditflow

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.creditflow.ui.navigation.CreditFlowApp
import com.example.creditflow.ui.theme.CreditFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Match edge-to-edge system bars to CreditFlow's warm beige surface with dark icons
        val beigeBarColor = Color.rgb(0xE8, 0xDD, 0xC8)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = beigeBarColor,
                darkScrim = beigeBarColor
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = Color.rgb(0xF0, 0xE4, 0xCF),
                darkScrim = Color.rgb(0xF0, 0xE4, 0xCF)
            )
        )

        val app = application as CreditFlowApplication
        setContent {
            CreditFlowTheme {
                CreditFlowApp(application = app)
            }
        }
    }
}
