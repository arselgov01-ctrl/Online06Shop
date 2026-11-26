package ru.online06.shop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = BrandGreen,
    onPrimary = Color.White,
    primaryContainer = BrandGreenContainer,
    onPrimaryContainer = OnBrandGreenContainer,
    secondary = BrandFuchsia,
    onSecondary = Color.White,
    secondaryContainer = BrandFuchsiaContainer,
    onSecondaryContainer = OnBrandFuchsiaContainer,
    tertiary = BrandGreen,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = LightError,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = DarkGreen,
    onPrimary = Color(0xFF062B15),
    primaryContainer = DarkGreenContainer,
    onPrimaryContainer = Color(0xFFC6F1D3),
    secondary = DarkFuchsia,
    onSecondary = Color(0xFF2B001E),
    secondaryContainer = DarkFuchsiaContainer,
    onSecondaryContainer = Color(0xFFFFD7EE),
    tertiary = DarkGreen,
    onTertiary = Color(0xFF062B15),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = DarkError,
    onError = Color(0xFF2B0000)
)

/** Локальный доступ к нестандартным цветам бренда: `MaterialTheme.extended.price`. */
val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.extended: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

/**
 * Единая тема приложения.
 *
 * darkTheme=true включает тёмную палитру; по умолчанию берётся системная настройка.
 * Динамические цвета Android 12+ сознательно отключены: они ломают брендовые
 * зелёный/фуксию, а магазину важна узнаваемость. При желании легко включить.
 */
@Composable
fun Online06Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
