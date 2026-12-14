package com.anothernop.mkroot.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.anothernop.mkroot.ui.theme.tokens.FolkShape
import com.anothernop.mkroot.ui.theme.tokens.FolkTheme

@Composable
fun TonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    shape: Shape = FolkShape.Corner24,
    onClick: (() -> Unit)? = null,
    flat: Boolean = true,
    content: @Composable () -> Unit,
) {
    val fill = containerColor ?: FolkTheme.palette.groupedSurface
    val foreground = contentColor ?: contentColorFor(fill)
    val colors = if (flat) {
        CardDefaults.cardColors(containerColor = fill, contentColor = foreground)
    } else {
        CardDefaults.elevatedCardColors(containerColor = fill, contentColor = foreground)
    }
    val cardModifier = modifier.fillMaxWidth()
    if (onClick == null) {
        Card(modifier = cardModifier, colors = colors, shape = shape, content = { content() })
    } else {
        Card(modifier = cardModifier, colors = colors, shape = shape, onClick = onClick, content = { content() })
    }
}

@Composable
fun TopLevelPageTitle(title: String) {
    androidx.compose.material3.Text(
        text = title,
        style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
    )
}
