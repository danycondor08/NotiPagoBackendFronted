package com.tuempresa.avisapago

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tuempresa.avisapago.ui.navigation.AvisaPagoApp
import com.tuempresa.avisapago.ui.theme.AvisaPagoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AvisaPagoTheme {
                AvisaPagoApp()
            }
        }
    }
}