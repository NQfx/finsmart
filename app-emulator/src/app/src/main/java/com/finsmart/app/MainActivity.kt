package com.finsmart.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.finsmart.app.core.AppContainer
import com.finsmart.app.ui.navigation.FinSmartNavHost
import com.finsmart.app.ui.theme.FinSmartTheme

class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container = (application as FinSmartApplication).container

        setContent {
            FinSmartTheme {
                FinSmartNavHost(container = container)
            }
        }
    }
}
