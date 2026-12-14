package com.anothernop.mkroot.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.vector.ImageVector
import com.anothernop.mkroot.R

enum class BottomBarDestination(
    @StringRes val labelRes: Int,
    val iconSelected: ImageVector,
    val iconNotSelected: ImageVector,
) {
    Home(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    Distro(R.string.nav_distro, Icons.Filled.Extension, Icons.Outlined.Extension),
    Terminal(R.string.nav_terminal, Icons.Filled.Terminal, Icons.Outlined.Terminal),
    Root(R.string.nav_root, Icons.Filled.Shield, Icons.Outlined.Shield),
    Settings(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}
