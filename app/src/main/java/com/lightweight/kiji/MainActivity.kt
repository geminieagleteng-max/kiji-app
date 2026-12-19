package com.lightweight.kiji

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lightweight.kiji.ui.KijiScreen
import com.lightweight.kiji.ui.KijiViewModel
import com.lightweight.kiji.ui.theme.LightweightSeriesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: KijiViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            LightweightSeriesTheme(accent = state.accent) {
                KijiScreen(viewModel = vm)
            }
        }
    }
}
