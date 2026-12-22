package com.rafeek.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafeek.app.core.theme.RafeekTheme
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.navigation.RafeekRootScaffold
import com.rafeek.app.ui.screens.LockScreen

class MainActivity : FragmentActivity() {

    private val vm: RafeekViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val openWave = intent.getBooleanExtra(EXTRA_OPEN_WAVE, false)

        setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            val toast by vm.toastMessage.collectAsStateWithLifecycle()
            var unlocked by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) { vm.markActiveToday() }

            LaunchedEffect(state.prefs.flagSecure) {
                if (state.prefs.flagSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                RafeekTheme(darkTheme = state.prefs.darkTheme) {
                    if (state.prefs.pinEnabled && !unlocked) {
                        LockScreen(
                            pinHash = state.prefs.pinHash,
                            pinSalt = state.prefs.pinSalt,
                            biometricEnabled = state.prefs.biometricEnabled,
                            onUnlock = { unlocked = true },
                            onTriggerBiometric = { promptBiometric { unlocked = true } }
                        )
                    } else {
                        RafeekRootScaffold(
                            state = state,
                            vm = vm,
                            toastMessage = toast,
                            openWaveImmediately = openWave
                        )
                    }
                }
            }
        }
    }

    private fun promptBiometric(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val canAuth = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) return
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("فتح رفيق")
            .setSubtitle("تأكيد الهوية للدخول")
            .setNegativeButtonText("استخدم PIN")
            .build()
        prompt.authenticate(info)
    }

    companion object {
        const val EXTRA_OPEN_WAVE = "extra_open_wave"
    }
}
