package com.leancelot.financeup

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leancelot.financeup.core.ai.configureAppCheck
import com.leancelot.financeup.ui.FinanceUpRoot
import com.leancelot.financeup.ui.FinanceViewModel

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    requestHighRefreshRateIfSupported()

    val app = application as FinanceUpApp
    val factory = FinanceViewModel.Factory(this, app.container)

    setContent {
      val vm: FinanceViewModel = viewModel(factory = factory)
      FinanceUpRoot(viewModel = vm)
    }
  }

  private fun requestHighRefreshRateIfSupported() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val currentDisplay = display ?: return
      val currentMode = currentDisplay.mode ?: return
      val bestMode = currentDisplay.supportedModes
        .filter {
          it.physicalWidth == currentMode.physicalWidth &&
            it.physicalHeight == currentMode.physicalHeight
        }
        .maxByOrNull { it.refreshRate }
      if (bestMode != null && bestMode.refreshRate > currentMode.refreshRate) {
        val params = window.attributes
        params.preferredDisplayModeId = bestMode.modeId
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          params.preferredRefreshRate = bestMode.refreshRate
        }
        window.attributes = params
      } else {
        val params = window.attributes
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.attributes = params
      }
    }
  }
}
