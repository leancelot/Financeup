package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ai.configureAppCheck
import com.example.ui.FinanceUpRoot
import com.example.ui.FinanceViewModel

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()

    val app = application as FinanceUpApp
    val factory = FinanceViewModel.Factory(this, app.container)

    setContent {
      val vm: FinanceViewModel = viewModel(factory = factory)
      FinanceUpRoot(viewModel = vm)
    }
  }
}
