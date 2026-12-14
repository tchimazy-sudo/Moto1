package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import com.moto1.rig.ui.MotoStudioScreen
import com.moto1.rig.viewmodel.RigViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.parseColor("#111111")),
      navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#111111")),
    )
    setContent {
      val rigViewModel: RigViewModel = viewModel()
      val state by rigViewModel.uiState.collectAsStateWithLifecycle()
      MyApplicationTheme(darkTheme = state.appSettings.isDarkMode) {
        MotoStudioScreen(viewModel = rigViewModel)
      }
    }
  }
}
