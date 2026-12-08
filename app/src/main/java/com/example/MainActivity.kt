package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FinanceUpRoot
import com.example.ui.FinanceViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val app = application as FinanceUpApp
    val factory = FinanceViewModel.Factory(this, app.container)

    setContent {
      val vm: FinanceViewModel = viewModel(factory = factory)
      FinanceUpRoot(viewModel = vm)
    }
  }
}
