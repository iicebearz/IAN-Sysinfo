package com.ian.sysinfo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ian.sysinfo.R

private val Ubuntu = FontFamily(
    Font(R.font.ubuntu_regular, FontWeight.Normal),
    Font(R.font.ubuntu_medium, FontWeight.Medium),
    Font(R.font.ubuntu_bold, FontWeight.Bold),
)

private fun TextStyle.withUbuntu() = copy(fontFamily = Ubuntu)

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

private val IanTypography = Typography(
    displayLarge = Typography().displayLarge.withUbuntu(),
    displayMedium = Typography().displayMedium.withUbuntu(),
    displaySmall = Typography().displaySmall.withUbuntu(),
    headlineLarge = Typography().headlineLarge.withUbuntu(),
    headlineMedium = Typography().headlineMedium.withUbuntu(),
    headlineSmall = Typography().headlineSmall.withUbuntu(),
    titleLarge = Typography().titleLarge.withUbuntu(),
    titleMedium = Typography().titleMedium.withUbuntu(),
    titleSmall = Typography().titleSmall.withUbuntu(),
    bodyLarge = Typography().bodyLarge.withUbuntu(),
    bodyMedium = Typography().bodyMedium.withUbuntu(),
    bodySmall = Typography().bodySmall.withUbuntu(),
    labelLarge = Typography().labelLarge.withUbuntu(),
    labelMedium = Typography().labelMedium.withUbuntu(),
    labelSmall = Typography().labelSmall.withUbuntu(),
)

@Composable
fun IanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Dark,
        typography = IanTypography,
        content = content
    )
}
