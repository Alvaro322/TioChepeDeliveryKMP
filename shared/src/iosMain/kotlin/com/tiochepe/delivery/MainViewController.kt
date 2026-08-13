package com.tiochepe.delivery

import androidx.compose.ui.window.ComposeUIViewController
import com.tiochepe.delivery.di.AppDependencies

fun MainViewController() = ComposeUIViewController {
    // Appetize/iOS simulator uses demo repositories until Firebase iOS is implemented.
    App(dependencies = AppDependencies.fake())
}
