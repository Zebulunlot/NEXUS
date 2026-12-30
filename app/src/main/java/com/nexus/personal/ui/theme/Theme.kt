package com.nexus.personal.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

private fun NexusSemanticColors.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSubtle,
        onPrimaryContainer = accent,
        secondary = textSecondary,
        onSecondary = background,
        secondaryContainer = surfaceSubtle,
        onSecondaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceSubtle,
        onSurfaceVariant = textSecondary,
        outline = hairlineStrong,
        outlineVariant = hairline,
        error = destructive,
        onError = background,
        errorContainer = destructiveSubtle,
        onErrorContainer = destructive
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSubtle,
        onPrimaryContainer = accent,
        secondary = textSecondary,
        onSecondary = surface,
        secondaryContainer = surfaceSubtle,
        onSecondaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceSubtle,
        onSurfaceVariant = textSecondary,
        outline = hairlineStrong,
        outlineVariant = hairline,
        error = destructive,
        onError = surface,
        errorContainer = destructiveSubtle,
        onErrorContainer = destructive
    )
}

object NexusTheme {
    val colors: NexusSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNexusColors.current
}

@Composable
fun NexusTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }

    val semanticColors = if (useDark) NexusDarkSemanticColors else NexusLightSemanticColors
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> semanticColors.toMaterialColorScheme()
    }

    CompositionLocalProvider(LocalNexusColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexusTypography,
            shapes = NexusShapes,
            content = content
        )
    }
}
