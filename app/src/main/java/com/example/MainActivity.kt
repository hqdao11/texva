package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.TexvaScreen
import com.example.ui.TexvaViewModel
import com.example.ui.theme.TexvaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TexvaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = state.darkThemeOverride ?: systemDark

            TexvaTheme(darkTheme = useDark) {
                TexvaScreen(
                    state = state,
                    isDarkTheme = useDark,
                    viewModel = viewModel,
                )
            }
        }
    }
}
