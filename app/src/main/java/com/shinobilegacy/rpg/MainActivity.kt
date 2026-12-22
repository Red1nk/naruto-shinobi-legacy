package com.shinobilegacy.rpg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.shinobilegacy.rpg.ui.navigation.ShinobiNavHost
import com.shinobilegacy.rpg.ui.theme.ShinobiLegacyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ShinobiLegacyApp).container

        setContent {
            val textScale by container.settingsRepository.textScale.collectAsState()
            ShinobiLegacyTheme(textScale = textScale.multiplier) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    ShinobiNavHost(
                        navController = navController,
                        container = container
                    )
                }
            }
        }
    }
}
