package com.writingprompts

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.writingprompts.db.DriverFactory

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "WritingPrompts"
    ) {
        App(DriverFactory())
    }
}
