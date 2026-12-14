package com.anothernop.mkroot.ui.theme

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.anothernop.mkroot.data.FolkSeeds
import com.anothernop.mkroot.ui.theme.tokens.FolkShape

private val LightScheme = lightColorScheme(
    primary = Color(0xFF4F46C8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E0FF),
    onPrimaryContainer = Color(0xFF1B1464),
    secondary = Color(0xFF60636E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E4F5),
    onSecondaryContainer = Color(0xFF2A2C3A),
    tertiary = Color(0xFF7A4E00),
    tertiaryContainer = Color(0xFFFFDEB3),
    background = Color(0xFFF3F3F8),
    onBackground = Color(0xFF17171C),
    surface = Color.White,
    onSurface = Color(0xFF17171C),
    surfaceVariant = Color(0xFFE3E3EC),
    onSurfaceVariant = Color(0xFF52525F),
    surfaceContainer = Color(0xFFF3F3F8),
    surfaceContainerHigh = Color(0xFFECECF2),
    surfaceContainerHighest = Color(0xFFE3E3EC),
    surfaceBright = Color.White,
    outline = Color(0xFF757684),
    outlineVariant = Color(0xFFC6C6D2),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFB9BAFF),
    onPrimary = Color(0xFF1B1464),
    primaryContainer = Color(0xFF35328F),
    onPrimaryContainer = Color(0xFFE4E1FF),
    secondary = Color(0xFFC1C4D4),
    onSecondary = Color(0xFF232531),
    secondaryContainer = Color(0xFF383B4C),
    onSecondaryContainer = Color(0xFFE2E4F5),
    tertiary = Color(0xFFFFC15C),
    tertiaryContainer = Color(0xFF5C4300),
    background = Color(0xFF101016),
    onBackground = Color(0xFFE4E4EA),
    surface = Color(0xFF17171F),
    onSurface = Color(0xFFE4E4EA),
    surfaceVariant = Color(0xFF23232E),
    onSurfaceVariant = Color(0xFFC1C4D4),
    surfaceContainer = Color(0xFF101016),
    surfaceContainerHigh = Color(0xFF1A1A23),
    surfaceContainerHighest = Color(0xFF23232F),
    surfaceBright = Color(0xFF1E1E28),
    outline = Color(0xFF8B8C9C),
    outlineVariant = Color(0xFF454753),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
)

private fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = Color(0xFF020202),
    surfaceVariant = Color(0xFF080808),
    surfaceContainerHigh = Color(0xFF080808),
    surfaceContainerHighest = Color(0xFF0C0C0C),
    surfaceBright = Color(0xFF101010),
)

private val DarkRippleAlpha = RippleAlpha(
    draggedAlpha = 0.32f,
    focusedAlpha = 0.24f,
    hoveredAlpha = 0.16f,
    pressedAlpha = 0.24f,
)

private fun schemeFromSeed(seed: Color, dark: Boolean): ColorScheme {
    val hsl = FloatArray(3)
    val argb = seed.toArgb()
    androidx.core.graphics.ColorUtils.colorToHSL(argb, hsl)
    val h = hsl[0]
    val s = hsl[1].coerceIn(0.18f, 0.8f)
    fun c(sat: Float, light: Float) = Color.hsl(h, sat.coerceIn(0f, 1f), light.coerceIn(0f, 1f))
    fun ct(rot: Float, sat: Float, light: Float) =
        Color.hsl((h + rot).mod(360f), sat.coerceIn(0f, 1f), light.coerceIn(0f, 1f))

    return if (!dark) {
        lightColorScheme(
            primary = c(s, 0.46f),
            onPrimary = Color.White,
            primaryContainer = c(s * 0.55f, 0.90f),
            onPrimaryContainer = c(s, 0.18f),
            secondary = c(s * 0.45f, 0.40f),
            onSecondary = Color.White,
            secondaryContainer = c(s * 0.30f, 0.90f),
            onSecondaryContainer = c(s * 0.5f, 0.16f),
            tertiary = ct(60f, s * 0.6f, 0.42f),
            tertiaryContainer = ct(60f, s * 0.45f, 0.88f),
            background = c(s * 0.10f, 0.96f),
            onBackground = c(s * 0.12f, 0.10f),
            surface = c(s * 0.06f, 0.99f),
            onSurface = c(s * 0.12f, 0.10f),
            surfaceVariant = c(s * 0.18f, 0.90f),
            onSurfaceVariant = c(s * 0.18f, 0.34f),
            surfaceContainer = c(s * 0.10f, 0.96f),
            surfaceContainerHigh = c(s * 0.12f, 0.93f),
            surfaceContainerHighest = c(s * 0.16f, 0.89f),
            surfaceBright = c(s * 0.05f, 0.99f),
            outline = c(s * 0.15f, 0.55f),
            outlineVariant = c(s * 0.18f, 0.82f),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
        )
    } else {
        darkColorScheme(
            primary = c(s * 0.85f, 0.74f),
            onPrimary = c(s, 0.16f),
            primaryContainer = c(s * 0.7f, 0.30f),
            onPrimaryContainer = c(s * 0.6f, 0.90f),
            secondary = c(s * 0.35f, 0.74f),
            onSecondary = c(s * 0.3f, 0.16f),
            secondaryContainer = c(s * 0.3f, 0.28f),
            onSecondaryContainer = c(s * 0.3f, 0.90f),
            tertiary = ct(60f, s * 0.55f, 0.78f),
            tertiaryContainer = ct(60f, s * 0.5f, 0.32f),
            background = c(s * 0.12f, 0.08f),
            onBackground = c(s * 0.10f, 0.90f),
            surface = c(s * 0.10f, 0.11f),
            onSurface = c(s * 0.10f, 0.90f),
            surfaceVariant = c(s * 0.12f, 0.18f),
            onSurfaceVariant = c(s * 0.14f, 0.74f),
            surfaceContainer = c(s * 0.12f, 0.08f),
            surfaceContainerHigh = c(s * 0.12f, 0.12f),
            surfaceContainerHighest = c(s * 0.14f, 0.17f),
            surfaceBright = c(s * 0.10f, 0.15f),
            outline = c(s * 0.15f, 0.58f),
            outlineVariant = c(s * 0.16f, 0.32f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MikarootTheme(
    wallpaperSeed: Color? = null,
    wallpaperActive: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("mikaroot", android.content.Context.MODE_PRIVATE)
    }

    var followSystem by remember { mutableStateOf(prefs.getBoolean("night_mode_follow_sys", true)) }
    var amoled by remember { mutableStateOf(prefs.getBoolean("amoled_theme", false)) }
    var dynamic by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                prefs.getBoolean("use_system_color_theme", false)
        )
    }
    var customColor by remember { mutableStateOf(prefs.getString("custom_color", "indigo") ?: "indigo") }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "night_mode_follow_sys" -> followSystem = prefs.getBoolean(key, true)
                "amoled_theme" -> amoled = prefs.getBoolean(key, false)
                "use_system_color_theme" -> dynamic =
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.getBoolean(key, false)
                "custom_color" -> customColor = prefs.getString(key, "indigo") ?: "indigo"
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val darkTheme = if (followSystem) isSystemInDarkTheme() else false
    val base = when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        wallpaperSeed != null -> schemeFromSeed(wallpaperSeed, darkTheme)
        else -> schemeFromSeed(FolkSeeds.colorFor(customColor), darkTheme)
    }
    val withAmoled = if (amoled && darkTheme) base.toAmoled() else base
    val scheme = if (wallpaperActive) {
        withAmoled.copy(background = Color.Transparent, surfaceContainer = Color.Transparent)
    } else {
        withAmoled
    }

    val rippleConfiguration = if (darkTheme) {
        RippleConfiguration(rippleAlpha = DarkRippleAlpha)
    } else {
        LocalRippleConfiguration.current
    }

    CompositionLocalProvider(LocalRippleConfiguration provides rippleConfiguration) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = FolkShape.materialShapes,
            content = content,
        )
    }
}
