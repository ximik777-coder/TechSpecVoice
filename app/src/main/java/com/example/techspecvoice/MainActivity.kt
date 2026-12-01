package com.example.techspecvoice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.example.techspecvoice.ui.screens.AiScreen
import com.example.techspecvoice.ui.screens.HistoryScreen
import com.example.techspecvoice.ui.screens.MainScreen
import com.example.techspecvoice.ui.theme.TechSpecVoiceTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val aiViewModel: AiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TechSpecVoiceTheme {
                val screen by viewModel.screen.collectAsState()
                when (screen) {
                    Screen.Main -> MainScreen(viewModel)
                    Screen.History -> HistoryScreen(viewModel)
                    Screen.Assistant -> AiScreen(
                        viewModel = aiViewModel,
                        onBack = { viewModel.navigateTo(Screen.Main) }
                    )
                }
            }
        }
    }
}
