package com.inuka.smseditor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    background        = Background,
    surface           = Surface,
    surfaceVariant    = SurfaceVariant,
    primary           = Accent,
    onPrimary         = TextPrimary,
    onBackground      = TextPrimary,
    onSurface         = TextPrimary,
    outline           = Border,
    outlineVariant    = BorderFaint,
)

@Composable
fun SmsEditorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = Typography,
        content     = content
    )
}
