package com.anothernop.mkroot.ui.screen

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.anothernop.mkroot.R
import com.anothernop.mkroot.data.FolkSeeds
import com.anothernop.mkroot.data.Prefs
import com.anothernop.mkroot.ui.MikarootViewModel
import com.anothernop.mkroot.ui.component.FolkGroupCard
import com.anothernop.mkroot.ui.component.FolkGroupDivider
import com.anothernop.mkroot.ui.component.FolkSettingItem
import com.anothernop.mkroot.ui.component.FolkSwitchItem
import com.anothernop.mkroot.ui.component.TopLevelPageTitle
import com.anothernop.mkroot.ui.theme.tokens.FolkDimens
import com.anothernop.mkroot.ui.theme.tokens.FolkType

@Composable
fun SettingsScreen(vm: MikarootViewModel) {
    val context = LocalContext.current
    val internalDir = remember { "${context.filesDir.absolutePath}/chroots" }

    var baseDir by remember { mutableStateOf(vm.prefs.installBaseDir) }
    var shell by remember { mutableStateOf(vm.prefs.preferredShell) }
    var bindSdcard by remember { mutableStateOf(vm.prefs.bindSdcard) }
    var bindMedia by remember { mutableStateOf(vm.prefs.bindMedia) }
    var keepDownload by remember { mutableStateOf(vm.prefs.keepDownload) }
    var followSystem by remember { mutableStateOf(vm.prefs.followSystemTheme) }
    var amoled by remember { mutableStateOf(vm.prefs.amoledTheme) }
    var dynamicColor by remember { mutableStateOf(vm.prefs.dynamicColor) }
    var autoHideBar by remember { mutableStateOf(vm.prefs.floatingBarAutoHide) }

    val wallpaperBitmap by vm.wallpaperBitmap.collectAsState()
    val wallpaperOn by vm.wallpaperEnabled.collectAsState()
    val wallpaperSeedOn by vm.wallpaperSeedEnabled.collectAsState()
    val wallpaperDim by vm.wallpaperDim.collectAsState()
    val wallpaperOpacity by vm.wallpaperOpacity.collectAsState()
    val customColorName by vm.customColorName.collectAsState()

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { vm.setWallpaperFromUri(it) }
    }

    var editBaseDir by remember { mutableStateOf(false) }
    var editShell by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(vm.prefs.language) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolkDimens.Size16),
        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16),
    ) {
        Spacer(Modifier.height(FolkDimens.Size16))
        TopLevelPageTitle(stringResource(R.string.nav_settings))

        Column(verticalArrangement = Arrangement.spacedBy(FolkDimens.Size8)) {
            GroupLabel(stringResource(R.string.group_chroot))
            FolkGroupCard {
                FolkSettingItem(
                    icon = Icons.Filled.Folder,
                    title = stringResource(R.string.install_folder_label),
                    value = baseDir,
                    onClick = { editBaseDir = true },
                )
                FolkGroupDivider()
                FolkSettingItem(
                    icon = Icons.Filled.Code,
                    title = stringResource(R.string.shell_in_chroot),
                    value = shell.ifBlank { stringResource(R.string.auto_word) },
                    onClick = { editShell = true },
                )
                FolkGroupDivider()
                FolkSwitchItem(
                    icon = Icons.Filled.SdCard,
                    title = stringResource(R.string.bind_sdcard),
                    checked = bindSdcard,
                ) { bindSdcard = it; vm.prefs.bindSdcard = it }
                FolkGroupDivider()
                FolkSwitchItem(
                    icon = Icons.Filled.Storage,
                    title = stringResource(R.string.bind_data_media),
                    checked = bindMedia,
                ) { bindMedia = it; vm.prefs.bindMedia = it }
                FolkGroupDivider()
                FolkSwitchItem(
                    icon = Icons.Filled.Terminal,
                    title = stringResource(R.string.keep_download_files),
                    checked = keepDownload,
                ) { keepDownload = it; vm.prefs.keepDownload = it }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(FolkDimens.Size8)) {
            GroupLabel(stringResource(R.string.group_display))
            FolkGroupCard {
                FolkSwitchItem(
                    icon = Icons.Filled.Bedtime,
                    title = stringResource(R.string.follow_system_dark),
                    checked = followSystem,
                ) { followSystem = it; vm.prefs.followSystemTheme = it }
                FolkGroupDivider()
                FolkSwitchItem(
                    icon = Icons.Filled.Palette,
                    title = stringResource(R.string.dynamic_color),
                    checked = dynamicColor,
                ) { dynamicColor = it; vm.prefs.dynamicColor = it }
                FolkGroupDivider()
                FolkSwitchItem(
                    icon = Icons.Filled.Bedtime,
                    title = stringResource(R.string.amoled_theme),
                    checked = amoled,
                ) { amoled = it; vm.prefs.amoledTheme = it }
                FolkGroupDivider()
                FolkSwitchItem(
                    icon = Icons.Filled.Visibility,
                    title = stringResource(R.string.auto_hide_bar),
                    checked = autoHideBar,
                ) { autoHideBar = it; vm.prefs.floatingBarAutoHide = it }
                FolkGroupDivider()
                FolkSettingItem(
                    icon = Icons.Filled.Image,
                    title = stringResource(R.string.app_wallpaper),
                    value = stringResource(if (wallpaperBitmap != null) R.string.wallpaper_set_value else R.string.wallpaper_not_set_value),
                    onClick = { wallpaperPicker.launch("image/*") },
                )
                if (wallpaperBitmap != null) {
                    FolkSwitchItem(
                        icon = Icons.Filled.Image,
                        title = stringResource(R.string.show_wallpaper),
                        checked = wallpaperOn,
                    ) { vm.setWallpaperEnabled(it) }
                    FolkGroupDivider()
                    FolkSwitchItem(
                        icon = Icons.Filled.Palette,
                        title = stringResource(R.string.wallpaper_theme_color),
                        checked = wallpaperSeedOn,
                    ) { vm.setWallpaperSeedEnabled(it) }
                    FolkGroupDivider()
                    WallpaperSliderItem(
                        title = stringResource(R.string.wallpaper_dim),
                        valuePercent = wallpaperDim,
                        valueRange = 0f..80f,
                        onValueChange = { vm.setWallpaperDim(it) },
                    )
                    FolkGroupDivider()
                    WallpaperSliderItem(
                        title = stringResource(R.string.wallpaper_opacity),
                        valuePercent = wallpaperOpacity,
                        valueRange = 10f..100f,
                        onValueChange = { vm.setWallpaperOpacity(it) },
                    )
                    FolkGroupDivider()
                    FolkSettingItem(
                        icon = Icons.Filled.Delete,
                        title = stringResource(R.string.remove_wallpaper),
                        onClick = { vm.clearWallpaper() },
                    )
                }
            }
            Spacer(Modifier.height(FolkDimens.Size4))
            Text(
                stringResource(R.string.theme_color_label),
                style = FolkType.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = FolkDimens.Size4),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size8)) {
                items(FolkSeeds.presets.entries.toList()) { (name, _) ->
                    FilterChip(
                        selected = customColorName == name,
                        onClick = { vm.setCustomColorName(name) },
                        label = { Text(name.replaceFirstChar { it.uppercase() }) },
                        enabled = !dynamicColor && !(wallpaperSeedOn && wallpaperBitmap != null),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(FolkDimens.Size8)) {
            GroupLabel(stringResource(R.string.group_others))
            FolkGroupCard {
                FolkSettingItem(
                    icon = Icons.Filled.Language,
                    title = stringResource(R.string.language_title),
                    value = stringResource(if (language == "en") R.string.lang_name_en else R.string.lang_name_id),
                    onClick = { showLanguage = true },
                )
                FolkGroupDivider()
                FolkSettingItem(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.unmount_all_title),
                    onClick = { vm.unmountAll() },
                )
                FolkGroupDivider()
                FolkSettingItem(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.about_title),
                    onClick = { showAbout = true },
                )
            }
        }

        Spacer(Modifier.height(FolkDimens.Size110))
    }

    if (editBaseDir) {
        var text by remember { mutableStateOf(baseDir) }
        AlertDialog(
            onDismissRequest = { editBaseDir = false },
            title = { Text(stringResource(R.string.install_folder_label)) },
            text = {
                Column {
                    OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text(stringResource(R.string.absolute_path_label)) })
                    Spacer(Modifier.height(FolkDimens.Size8))
                    TextButton(onClick = { text = Prefs.DEFAULT_INSTALL_DIR }) { Text(Prefs.DEFAULT_INSTALL_DIR) }
                    TextButton(onClick = { text = internalDir }) { Text(stringResource(R.string.app_internal_preset)) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.prefs.installBaseDir = text
                    baseDir = vm.prefs.installBaseDir
                    editBaseDir = false
                    vm.refreshInstalled()
                    vm.showMessage(vm.str(R.string.install_folder_label) + ": " + vm.prefs.installBaseDir)
                }) { Text(stringResource(R.string.save_btn)) }
            },
            dismissButton = { TextButton(onClick = { editBaseDir = false }) { Text(stringResource(R.string.cancel_btn)) } },
        )
    }

    if (editShell) {
        var text by remember { mutableStateOf(shell) }
        AlertDialog(
            onDismissRequest = { editShell = false },
            title = { Text(stringResource(R.string.shell_in_chroot)) },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text(stringResource(R.string.shell_path_label)) })
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.prefs.preferredShell = text
                    shell = vm.prefs.preferredShell
                    editShell = false
                }) { Text(stringResource(R.string.save_btn)) }
            },
            dismissButton = { TextButton(onClick = { editShell = false }) { Text(stringResource(R.string.cancel_btn)) } },
        )
    }

    if (showLanguage) {
        fun pick(code: String) {
            vm.prefs.language = code
            language = code
            showLanguage = false
            (context as? Activity)?.recreate()
        }
        AlertDialog(
            onDismissRequest = { showLanguage = false },
            title = { Text(stringResource(R.string.language_title)) },
            text = {
                Column {
                    Row(
                        Modifier.fillMaxWidth().clickable { pick("id") },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language == "id", onClick = { pick("id") })
                        Text(stringResource(R.string.lang_name_id))
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable { pick("en") },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language == "en", onClick = { pick("en") })
                        Text(stringResource(R.string.lang_name_en))
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showLanguage = false }) { Text(stringResource(R.string.cancel_btn)) } },
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(R.string.about_title)) },
            text = {
                Text(stringResource(R.string.about_version), style = FolkType.Summary)
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text(stringResource(R.string.close_btn)) } },
        )
    }
}

@Composable
private fun WallpaperSliderItem(
    title: String,
    valuePercent: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size12),
        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size4),
    ) {
        androidx.compose.foundation.layout.Row {
            Text(title, style = FolkType.Title, modifier = Modifier.weight(1f))
            Text(
                "${valuePercent.toInt()}%",
                style = FolkType.Numeral,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(value = valuePercent, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = FolkType.Caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = FolkDimens.Size4),
    )
}
