package com.mypractice.patients.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val colors = lightColorScheme(
    primary = Color(0xFF1565C0),
    secondary = Color(0xFF00897B),
    error = Color(0xFFC62828),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    // ponytail: light scheme only, add dark colors when someone actually asks
    MaterialTheme(colorScheme = colors, content = content)
}
