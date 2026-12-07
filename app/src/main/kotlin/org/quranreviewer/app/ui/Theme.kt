package org.quranreviewer.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Word colors in the report. Chosen to stay distinguishable for common color blindness. */
object ReportColors {
    val correct = Color(0xFF1F7A4D)
    val wrong = Color(0xFFC0392B)
    val skipped = Color(0xFF7D3C98)
    val added = Color(0xFFD68910)
    val notRecited = Color(0xFF9E9E9E)
    val pronunciation = Color(0xFF2471A3)
}

private val Light = lightColorScheme(
    primary = Color(0xFF1F5F4A),
    onPrimary = Color.White,
    secondary = Color(0xFFB08D3C),
    background = Color(0xFFFDFBF6),
    surface = Color(0xFFFDFBF6),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF7CC4A6),
    secondary = Color(0xFFE9C46A),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
