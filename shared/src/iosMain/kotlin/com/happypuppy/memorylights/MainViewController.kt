package com.happypuppy.memorylights

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import com.happypuppy.memorylights.di.initIosKoin
import com.happypuppy.memorylights.ui.screens.MemoryLightsGame
import com.happypuppy.memorylights.ui.theme.MyApplicationTheme
import com.happypuppy.memorylights.ui.viewmodels.SimonGameViewModel
import org.koin.compose.viewmodel.koinViewModel
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    initIosKoin()
    return ComposeUIViewController {
        val viewModel: SimonGameViewModel = koinViewModel()
        val uiState by viewModel.uiState.collectAsState()

        DisposableEffect(viewModel) {
            val nc = NSNotificationCenter.defaultCenter
            val resignObserver = nc.addObserverForName(
                name = UIApplicationWillResignActiveNotification,
                `object` = null,
                queue = null,
            ) { _ ->
                viewModel.onAppBackground()
            }
            val activeObserver = nc.addObserverForName(
                name = UIApplicationDidBecomeActiveNotification,
                `object` = null,
                queue = null,
            ) { _ ->
                viewModel.onAppForeground()
            }
            onDispose {
                nc.removeObserver(resignObserver)
                nc.removeObserver(activeObserver)
            }
        }

        MyApplicationTheme(
            themeMode = uiState.themeMode,
            hapticsEnabled = uiState.vibrateEnabled,
        ) {
            MemoryLightsGame(viewModel)
        }
    }
}
