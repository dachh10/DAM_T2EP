package com.example.dam_t2ep

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.dam_t2ep.ui.navigation.AppNavigation
import com.example.dam_t2ep.ui.theme.CryoCustodyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The CryoCustody design system is light-only, so the system bars must
        // always use dark icons — even when the device is in dark mode.
        // Otherwise the icons would turn white on our light background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            CryoCustodyTheme {
                AppNavigation(onCloseApp = { finish() })
            }
        }
    }
}
