package com.anothernop.mkroot.ui.theme.tokens

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

@Immutable
class FolkPalette internal constructor(

    val groupedBackground: Color,

    val groupedSurface: Color,

    val groupedInset: Color,

    val separator: Color,
    val positive: Color,
    val caution: Color,
    val critical: Color,
    val neutral: Color,

    val onCustomBackground: Boolean,
) {
    companion object {
        fun from(scheme: ColorScheme): FolkPalette {
            val background = scheme.background

            val onCustomBackground = background.alpha < 0.99f

            return FolkPalette(
                groupedBackground = if (onCustomBackground) Color.Transparent else scheme.surfaceContainer,
                groupedSurface = scheme.surfaceBright,
                groupedInset = scheme.surfaceContainerHigh,
                separator = scheme.outlineVariant,
                positive = scheme.primary,
                caution = scheme.tertiary,
                critical = scheme.error,
                neutral = scheme.onSurfaceVariant,
                onCustomBackground = onCustomBackground,
            )
        }
    }
}

object FolkTheme {
    val palette: FolkPalette
        @Composable
        get() {
            val scheme = MaterialTheme.colorScheme
            return remember(scheme) { FolkPalette.from(scheme) }
        }
}
