package com.anothernop.mkroot.ui.screen

import android.os.Build
import android.system.Os
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.anothernop.mkroot.R
import com.anothernop.mkroot.data.DistroCatalog
import com.anothernop.mkroot.ui.MikarootViewModel
import com.anothernop.mkroot.ui.component.FolkInfoItem
import com.anothernop.mkroot.ui.component.TonalCard
import com.anothernop.mkroot.ui.navigation.BottomBarDestination
import com.anothernop.mkroot.ui.theme.tokens.FolkDimens
import com.anothernop.mkroot.ui.theme.tokens.FolkShape
import com.anothernop.mkroot.ui.theme.tokens.FolkTheme
import com.anothernop.mkroot.ui.theme.tokens.FolkType

@Composable
fun HomeScreen(
    vm: MikarootViewModel,
    onNavigate: (BottomBarDestination) -> Unit,
    openTerminal: (String) -> Unit,
) {
    val root by vm.rootInfo.collectAsState()
    val checking by vm.checkingRoot.collectAsState()
    val installed by vm.installed.collectAsState()
    val sessions by vm.terminalSessions.sessions.collectAsState()
    val freeSpace by vm.freeSpace.collectAsState()
    val mounted by vm.mounted.collectAsState()

    val installedList = DistroCatalog.all.filter { installed[it.id]?.installed == true }
    val runningSessions = sessions.count { it.running.value }
    val lastDistro = vm.prefs.lastDistroId?.let { id -> installedList.firstOrNull { it.id == id } }
        ?: installedList.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolkDimens.Size16),
        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16),
    ) {
        Spacer(Modifier.height(FolkDimens.Size16))

        val isRoot = root?.available == true
        val cardFill = FolkTheme.palette.groupedSurface
        val heroBitmap by vm.wallpaperBitmap.collectAsState()
        val heroWallpaperOn by vm.wallpaperEnabled.collectAsState()
        val heroDim by vm.wallpaperDim.collectAsState()
        Card(
            modifier = Modifier.fillMaxWidth().clip(FolkShape.Corner20),
            shape = FolkShape.Corner20,
            colors = CardDefaults.cardColors(
                containerColor = cardFill,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            onClick = { if (!checking) vm.checkRoot() },
        ) {
            Box {
                if (heroWallpaperOn && heroBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = heroBitmap!!.asImageBitmap(),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        Modifier.matchParentSize().background(
                            androidx.compose.ui.graphics.Color.Black.copy(alpha = (heroDim / 100f).coerceIn(0f, 0.8f))
                        ),
                    )
                }
            Column(
                modifier = Modifier.fillMaxWidth().padding(FolkDimens.Size24),
                verticalArrangement = Arrangement.spacedBy(FolkDimens.Size20),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (checking) {
                        CircularProgressIndicator(Modifier.size(FolkDimens.Size32))
                    } else {
                        Icon(
                            imageVector = if (isRoot) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(FolkDimens.Size32),
                            tint = if (isRoot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(Modifier.width(FolkDimens.Size16))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = when {
                                checking -> stringResource(R.string.root_checking)
                                isRoot -> stringResource(R.string.root_active)
                                else -> stringResource(R.string.root_not_detected)
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (isRoot || checking) {
                            Text(
                                text = when {
                                    isRoot -> (root?.uidOutput?.ifBlank { null } ?: "uid=0") + " · ${root?.manager ?: ""}"
                                    else -> stringResource(R.string.root_check_cmd)
                                },
                                style = FolkType.Machine,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (LocalConfiguration.current.screenWidthDp < 360) {
                    Column(verticalArrangement = Arrangement.spacedBy(FolkDimens.Size8)) {
                        if (lastDistro != null) {
                            Button(onClick = { openTerminal(lastDistro.id) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Terminal, null, Modifier.size(FolkDimens.Size18))
                                Spacer(Modifier.width(FolkDimens.Size8))
                                Text(stringResource(R.string.enter_terminal, lastDistro.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Button(onClick = { onNavigate(BottomBarDestination.Distro) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Extension, null, Modifier.size(FolkDimens.Size18))
                                Spacer(Modifier.width(FolkDimens.Size8))
                                Text(stringResource(R.string.install_distro_btn))
                            }
                        }
                        OutlinedButton(onClick = { vm.checkRoot() }, enabled = !checking, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.request_root_btn))
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size12)) {
                        if (lastDistro != null) {
                            Button(onClick = { openTerminal(lastDistro.id) }) {
                                Icon(Icons.Filled.Terminal, null, Modifier.size(FolkDimens.Size18))
                                Spacer(Modifier.width(FolkDimens.Size8))
                                Text(stringResource(R.string.enter_terminal, lastDistro.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Button(onClick = { onNavigate(BottomBarDestination.Distro) }) {
                                Icon(Icons.Filled.Extension, null, Modifier.size(FolkDimens.Size18))
                                Spacer(Modifier.width(FolkDimens.Size8))
                                Text(stringResource(R.string.install_distro_btn))
                            }
                        }
                        OutlinedButton(onClick = { vm.checkRoot() }, enabled = !checking) {
                            Text(stringResource(R.string.request_root_btn))
                        }
                    }
                }
            }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size16)) {
            HomeCountCard(
                icon = Icons.Filled.Extension,
                label = stringResource(R.string.installed_distros_label),
                count = installedList.size,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(BottomBarDestination.Distro) },
            )
            HomeCountCard(
                icon = Icons.Filled.Terminal,
                label = stringResource(R.string.terminal_sessions_label),
                count = runningSessions,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(BottomBarDestination.Terminal) },
            )
        }

        TonalCard(flat = true) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size24),
                verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16),
            ) {
                FolkInfoItem(Icons.Filled.Smartphone, stringResource(R.string.device_label), "${Build.MANUFACTURER} ${Build.MODEL}")
                FolkInfoItem(Icons.Filled.Memory, stringResource(R.string.rootfs_arch_label), vm.prefs.deviceArch)
                FolkInfoItem(Icons.Filled.DeveloperBoard, stringResource(R.string.kernel_label), runCatching { Os.uname().release }.getOrDefault("—"))
                FolkInfoItem(Icons.Filled.Code, stringResource(R.string.root_manager_label), "${root?.manager ?: "…"}${root?.suPath?.let { " · $it" } ?: ""}")
                FolkInfoItem(Icons.Filled.Folder, stringResource(R.string.install_folder_label), vm.prefs.installBaseDir)
                val mountedCount = mounted.values.count { it }
                FolkInfoItem(
                    Icons.Filled.Terminal,
                    stringResource(R.string.mount_status_label),
                    if (mountedCount > 0) stringResource(R.string.mounts_active, mountedCount) else stringResource(R.string.no_active_mount),
                )
            }
        }

        TonalCard(flat = true) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size24),
                verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SdStorage, null, Modifier.size(FolkDimens.Size20), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(FolkDimens.Size16))
                    Text(stringResource(R.string.storage_label), style = FolkType.Title)
                }
                FolkInfoItem(Icons.Filled.SdStorage, stringResource(R.string.free_space_label, vm.prefs.installBaseDir), freeSpace)
                if (installedList.isNotEmpty()) {
                    Text(
                        stringResource(R.string.installed_list_label, installedList.joinToString(", ") { it.name }),
                        style = FolkType.Summary,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        TonalCard(flat = true, onClick = { onNavigate(BottomBarDestination.Root) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size24),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Info, null, Modifier.size(FolkDimens.Size20), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(FolkDimens.Size16))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.learn_root_title), style = FolkType.Title)
                }
            }
        }

        Spacer(Modifier.height(FolkDimens.Size110))
    }
}

@Composable
private fun HomeCountCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val supporting = MaterialTheme.colorScheme.onSurfaceVariant
    TonalCard(modifier = modifier, onClick = onClick, flat = true) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size16),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, Modifier.size(FolkDimens.Size20), tint = supporting)
                Spacer(Modifier.width(FolkDimens.Size16))
                Column {
                    Text(label, style = FolkType.Caption, color = supporting, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(FolkDimens.Size4))
                    Text(count.toString(), style = FolkType.Title, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
