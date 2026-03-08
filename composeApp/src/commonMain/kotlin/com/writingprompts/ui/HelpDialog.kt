package com.writingprompts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Shortcuts", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            HelpRow("Ctrl + \u2190/\u2192", "Switch prompts")
            HelpRow("Ctrl + Shift + \u2190/\u2192", "Browse completed")
            HelpRow("Ctrl + D", "Mark prompt completed")
            HelpRow("Swipe L/R", "Switch prompts (mobile)")
            HelpRow("Esc", "Close this dialog")
        }
    }
}

@Composable
private fun HelpRow(shortcut: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Text(shortcut, color = Color.White.copy(alpha = 0.7f), fontFamily = FontFamily.Monospace, fontSize = 14.sp, modifier = Modifier.width(200.dp))
        Text(description, color = Color.White.copy(alpha = 0.5f), fontFamily = FontFamily.Monospace, fontSize = 14.sp)
    }
}
