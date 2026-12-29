package com.tuempresa.avisapago

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.tuempresa.avisapago.ui.navigation.AppNavGraph
import com.tuempresa.avisapago.ui.navigation.routeForSession
import com.tuempresa.avisapago.ui.theme.AvisaPagoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialRoute = routeForSession(
            context = this,
            session = AvisaPagoApp.instance.sessionStore.getSession()
        )

        setContent {
            AvisaPagoTheme {
                AppNavGraph(
                    startDestination = initialRoute,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
