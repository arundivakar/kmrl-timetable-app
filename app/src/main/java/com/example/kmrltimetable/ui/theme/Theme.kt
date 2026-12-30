package com.example.kmrltimetable.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle

// The surfaceContainer* and *Container roles are set explicitly because Material 3 components
// (dialogs, date picker, chips, menus) otherwise fall back to the default purple baseline palette.
val KmrlLightColorScheme = lightColorScheme(
    primary = KmrlTeal,
    onPrimary = Color.White,
    primaryContainer = KmrlTeal.copy(alpha = 0.1f),
    onPrimaryContainer = KmrlTeal,
    secondary = KmrlLime,
    onSecondary = TextDark,
    secondaryContainer = KmrlTeal.copy(alpha = 0.14f).compositeOver(CardLight),
    onSecondaryContainer = TextDark,
    background = BgLight,
    surface = CardLight,
    surfaceVariant = SurfaceLight,
    surfaceTint = KmrlTeal,
    surfaceContainerLowest = CardLight,
    surfaceContainerLow = CardLight,
    surfaceContainer = CardLight,
    surfaceContainerHigh = CardLight,
    surfaceContainerHighest = SurfaceLight,
    onBackground = TextDark,
    onSurface = TextDark,
    onSurfaceVariant = TextGrey,
    outline = BorderGrey,
    outlineVariant = BorderGrey
)

val KmrlDarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = KmrlTeal,
    onPrimary = Color.White,
    primaryContainer = KmrlTeal.copy(alpha = 0.2f),
    onPrimaryContainer = KmrlTeal,
    secondary = KmrlLime,
    onSecondary = TextDark,
    secondaryContainer = KmrlTeal.copy(alpha = 0.24f).compositeOver(SurfaceDark),
    onSecondaryContainer = TextLight,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    surfaceTint = KmrlTeal,
    surfaceContainerLowest = BgDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceDark,
    surfaceContainerHighest = SurfaceVariantDark,
    onBackground = TextLight,
    onSurface = TextLight,
    onSurfaceVariant = TextGreyDark,
    outline = BorderGreyDark,
    outlineVariant = BorderGreyDark
)

val ColorScheme.isDark: Boolean
    get() = background.luminance() < 0.5f

/** Lime accent that stays readable as text or an icon on the current theme's surfaces. */
val ColorScheme.limeAccent: Color
    get() = if (isDark) KmrlLime else KmrlLimeDeep

/** Fixed-width digits, so timings line up in lists and countdowns do not shift every second. */
private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

private val KmrlTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.tabular(),
        titleLarge = titleLarge.tabular(),
        titleMedium = titleMedium.tabular(),
        titleSmall = titleSmall.tabular(),
        bodyLarge = bodyLarge.tabular(),
        bodyMedium = bodyMedium.tabular(),
        bodySmall = bodySmall.tabular(),
        labelLarge = labelLarge.tabular(),
        labelMedium = labelMedium.tabular(),
        labelSmall = labelSmall.tabular()
    )
}

@Composable
fun KmrlTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KmrlDarkColorScheme else KmrlLightColorScheme
    
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KmrlTypography,
        content = content
    )
}
