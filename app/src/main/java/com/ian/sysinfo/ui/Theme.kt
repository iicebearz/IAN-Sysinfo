package com.ian.sysinfo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ian.sysinfo.R

private val Ubuntu = FontFamily(
    Font(R.font.ubuntu_regular, FontWeight.Normal),
    Font(R.font.ubuntu_medium, FontWeight.Medium),
    Font(R.font.ubuntu_bold, FontWeight.Bold),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF39D353),
    onPrimary = Color(0xFF0B0F16),
    secondary = Color(0xFF9AA4AF),
    tertiary = Color(0xFFFFB547),
    error = Color(0xFFFF5A5A),
    background = Color(0xFF0B0F16),
    surface = Color(0xFF1D232D),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF161B22),
    onSurfaceVariant = Color(0xFF9AA4AF),
    outline = Color(0xFF2A2F38),
)

@Composable
fun IanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Dark,
        typography = MaterialTheme.typography.copy(
            displayLarge = MaterialTheme.typography.displayLarge.copy(fontFamily = Ubuntu),
            displayMedium = MaterialTheme.typography.displayMedium.copy(fontFamily = Ubuntu),
            displaySmall = MaterialTheme.typography.displaySmall.copy(fontFamily = Ubuntu),
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontFamily = Ubuntu),
            headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontFamily = Ubuntu),
            headlineSmall = MaterialTheme.typography.headlineSmall.copy(fontFamily = Ubuntu),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = Ubuntu),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = Ubuntu),
            titleSmall = MaterialTheme.typography.titleSmall.copy(fontFamily = Ubuntu),
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = Ubuntu),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = Ubuntu),
            bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = Ubuntu),
            labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = Ubuntu),
            labelMedium = MaterialTheme.typography.labelMedium.copy(fontFamily = Ubuntu),
            labelSmall = MaterialTheme.typography.labelSmall.copy(fontFamily = Ubuntu),
        ),
        content = content
    )
}
