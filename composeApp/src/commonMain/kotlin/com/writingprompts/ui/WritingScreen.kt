package com.writingprompts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WritingScreen(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsState()
    val focusRequester = remember { FocusRequester() }
    var dragAccumulator by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        event.isCtrlPressed && event.isShiftPressed && event.key == Key.DirectionLeft -> {
                            if (state.browseMode != BrowseMode.COMPLETED) viewModel.toggleBrowseMode()
                            viewModel.navigateLeft()
                            true
                        }
                        event.isCtrlPressed && event.isShiftPressed && event.key == Key.DirectionRight -> {
                            if (state.browseMode != BrowseMode.COMPLETED) viewModel.toggleBrowseMode()
                            viewModel.navigateRight()
                            true
                        }
                        event.isCtrlPressed && event.key == Key.DirectionLeft -> {
                            viewModel.navigateLeft(); true
                        }
                        event.isCtrlPressed && event.key == Key.DirectionRight -> {
                            viewModel.navigateRight(); true
                        }
                        event.isCtrlPressed && event.key == Key.D -> {
                            viewModel.markCurrentCompleted(); true
                        }
                        event.key == Key.Escape -> {
                            if (state.showHelp) { viewModel.toggleHelp(); true } else false
                        }
                        else -> false
                    }
                } else false
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccumulator > 100f) viewModel.navigateLeft()
                        else if (dragAccumulator < -100f) viewModel.navigateRight()
                        dragAccumulator = 0f
                    },
                    onDragCancel = { dragAccumulator = 0f }
                ) { _, dragAmount ->
                    dragAccumulator += dragAmount
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                if (state.currentPrompt != null) {
                    Text(
                        text = state.currentPrompt!!.title,
                        color = Color.White.copy(alpha = 0.8f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    )
                } else {
                    Text(
                        text = "No prompts yet. Syncing...",
                        color = Color.White.copy(alpha = 0.4f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp
                    )
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                Spacer(Modifier.height(16.dp))

                BasicTextField(
                    value = state.storyTextFieldValue,
                    onValueChange = { viewModel.onTextChanged(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .focusRequester(focusRequester),
                    textStyle = TextStyle(
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    ),
                    cursorBrush = SolidColor(Color.White)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (state.browseMode == BrowseMode.COMPLETED) "\u2713 completed" else "\u2713",
                    color = Color.White.copy(alpha = 0.3f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { viewModel.toggleBrowseMode() }
                )
                Text(
                    text = "?",
                    color = Color.White.copy(alpha = 0.3f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { viewModel.toggleHelp() }
                )
            }
        }

        if (state.showHelp) {
            HelpDialog(onDismiss = { viewModel.toggleHelp() })
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
