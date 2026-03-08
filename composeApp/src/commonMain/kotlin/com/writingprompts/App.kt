package com.writingprompts

import androidx.compose.runtime.*
import com.writingprompts.db.DriverFactory
import com.writingprompts.db.WritingPromptsDb
import com.writingprompts.ui.AppViewModel
import com.writingprompts.ui.WritingScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Composable
fun App(driverFactory: DriverFactory) {
    val viewModel = remember {
        val driver = driverFactory.createDriver()
        val db = WritingPromptsDb(driver)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        AppViewModel(db, scope).also { it.init() }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.cleanup() }
    }

    WritingScreen(viewModel)
}
