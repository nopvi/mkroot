package com.anothernop.mkroot.ui.theme.tokens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp

object FolkType {
    val CodeSize = 12.sp


    val Title: TextStyle
        @Composable get() = MaterialTheme.typography.bodyLarge.merge(TitleMetrics)


    val Summary: TextStyle
        @Composable get() = MaterialTheme.typography.bodyLarge.merge(SummaryMetrics)


    val Caption: TextStyle
        @Composable get() = MaterialTheme.typography.bodyLarge.merge(CaptionMetrics)


    val Numeral: TextStyle
        @Composable get() = MaterialTheme.typography.bodyLarge.merge(NumeralMetrics)


    val Machine: TextStyle
        @Composable get() = MaterialTheme.typography.bodyLarge.merge(MachineMetrics)
}

internal val TitleMetrics = TextStyle(
    fontSize = 17.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.sp,
    lineBreak = LineBreak.Heading,
    hyphens = Hyphens.Auto,
)

internal val SummaryMetrics = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.sp,
    lineBreak = LineBreak.Paragraph,
    hyphens = Hyphens.Auto,
)

internal val CaptionMetrics = TextStyle(
    fontSize = 14.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.sp,
    lineBreak = LineBreak.Paragraph,
    hyphens = Hyphens.Auto,
)

internal val NumeralMetrics = SummaryMetrics.copy(fontFeatureSettings = "tnum")

internal val MachineMetrics = CaptionMetrics.copy(
    fontFeatureSettings = "tnum",
    hyphens = Hyphens.None,
    lineBreak = LineBreak.Heading,
)

fun TextStyle.wrapAware(lineBreak: LineBreak = LineBreak.Paragraph): TextStyle = copy(
    lineBreak = lineBreak,
    hyphens = Hyphens.Auto,
)
