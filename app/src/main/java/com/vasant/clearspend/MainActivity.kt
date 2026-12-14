package com.vasant.clearspend

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.vasant.clearspend.security.SecurityManager
import com.vasant.clearspend.ui.ClearSpendApp
import com.vasant.clearspend.ui.ClearSpendViewModel
import com.vasant.clearspend.ui.theme.ClearSpendTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: ClearSpendViewModel by viewModels {
        val app = application as ClearSpendApplication
        ClearSpendViewModel.Factory(app.repository, app.preferencesRepository)
    }

    private var isAppLocked by mutableStateOf(false)
    private var lastBackgroundedAtMillis: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        lifecycleScope.launch {
            val settings = (application as ClearSpendApplication).preferencesRepository.settingsFlow.first()
            if (settings.appLockEnabled && settings.hasPinConfigured) {
                isAppLocked = true
            }
        }

        setContent {
            ClearSpendTheme {
                ClearSpendApp(
                    viewModel = viewModel,
                    isLocked = isAppLocked,
                    onRequestBiometric = {
                        SecurityManager.promptBiometricUnlock(
                            activity = this@MainActivity,
                            onSuccess = { isAppLocked = false },
                            onError = { /* User can fall back to PIN entry */ }
                        )
                    },
                    onUnlocked = { isAppLocked = false }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundedAtMillis = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (lastBackgroundedAtMillis > 0L) {
            lifecycleScope.launch {
                val settings = (application as ClearSpendApplication).preferencesRepository.settingsFlow.first()
                if (settings.appLockEnabled && settings.hasPinConfigured && settings.lockOnReopen) {
                    val elapsedSec = (System.currentTimeMillis() - lastBackgroundedAtMillis) / 1000L
                    if (elapsedSec >= settings.autoLockTimeoutSeconds) {
                        isAppLocked = true
                    }
                }
            }
        }
    }
}
