package com.anothernop.mkroot.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.anothernop.mkroot.ui.theme.tokens.FolkDimens
import com.anothernop.mkroot.ui.theme.tokens.FolkShape

@Composable
fun FolkBottomBar(
    destinations: List<BottomBarDestination>,
    selectedIndex: Int,
    badges: Map<BottomBarDestination, Int>,
    onSelect: (BottomBarDestination, Int) -> Unit,
    lastValidSelection: MutableState<Int> = mutableStateOf(0),
    modifier: Modifier = Modifier,
) {
    if (selectedIndex in destinations.indices) lastValidSelection.value = selectedIndex
    val effectiveSelectedIndex = if (selectedIndex in destinations.indices) {
        selectedIndex
    } else {
        lastValidSelection.value.coerceIn(0, (destinations.size - 1).coerceAtLeast(0))
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val itemSize = when {
        screenWidthDp < 300 -> FolkDimens.Size44
        screenWidthDp < 340 -> FolkDimens.Size48
        else -> FolkDimens.Size56
    }
    val itemSpacing = if (screenWidthDp < 340) FolkDimens.Size2 else FolkDimens.Size4
    val containerPadding = if (screenWidthDp < 340) FolkDimens.Size6 else FolkDimens.Size8
    val barHeight = if (itemSize == FolkDimens.Size56) FolkDimens.Size72 else FolkDimens.Size64

    val animatedSelectedIndex = remember { Animatable(effectiveSelectedIndex.toFloat()) }
    LaunchedEffect(effectiveSelectedIndex) {
        animatedSelectedIndex.animateTo(
            targetValue = effectiveSelectedIndex.toFloat(),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    val navBarWidth = itemSize * destinations.size + itemSpacing * (destinations.size - 1) + containerPadding * 2
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier.fillMaxWidth().padding(bottom = bottomInset),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.padding(horizontal = FolkDimens.Size16, vertical = FolkDimens.Size16),
            shape = FolkShape.Corner28,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = FolkDimens.Size0,
            shadowElevation = FolkDimens.Size0,
        ) {
            Box(Modifier.width(navBarWidth).height(barHeight)) {
                val density = LocalDensity.current
                val itemSizePx = with(density) { itemSize.toPx() }
                val itemSpacingPx = with(density) { itemSpacing.toPx() }
                val indicatorOffset = (itemSizePx + itemSpacingPx) * animatedSelectedIndex.value

                Box(
                    Modifier
                        .fillMaxHeight()
                        .padding(top = FolkDimens.Size8, bottom = FolkDimens.Size8, start = containerPadding)
                        .offset { IntOffset(x = indicatorOffset.toInt(), y = 0) }
                        .width(itemSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.secondaryContainer, FolkShape.Corner24),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = containerPadding)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    destinations.forEachIndexed { index, destination ->
                        val isSelected = index == effectiveSelectedIndex
                        val badgeCount = badges[destination] ?: 0
                        Box(
                            Modifier
                                .size(itemSize)
                                .clip(CircleShape)
                                .selectable(selected = isSelected, role = Role.Tab) {
                                    onSelect(destination, index)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            BadgedBox(
                                badge = {
                                    if (badgeCount > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                            androidx.compose.material3.Text(badgeCount.toString())
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (isSelected) destination.iconSelected else destination.iconNotSelected,
                                    contentDescription = androidx.compose.ui.res.stringResource(destination.labelRes),
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
