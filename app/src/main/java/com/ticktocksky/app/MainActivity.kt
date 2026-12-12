package com.ticktocksky.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ticktocksky.app.ui.screens.TickTockSkyScreen
import com.ticktocksky.app.ui.theme.TickTockSkyTheme
import com.ticktocksky.app.viewmodel.ClockViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ClockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TickTockSkyTheme {
                TickTockSkyScreen(viewModel = viewModel)
            }
        }
    }
}
