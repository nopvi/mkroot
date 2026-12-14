package com.anothernop.mkroot.ui.screen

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import com.anothernop.mkroot.R
import com.anothernop.mkroot.data.ChrootManager
import com.anothernop.mkroot.data.Distro
import com.anothernop.mkroot.data.DistroCatalog
import com.anothernop.mkroot.data.InstallProgress
import com.anothernop.mkroot.ui.MikarootViewModel
import com.anothernop.mkroot.ui.component.TonalCard
import com.anothernop.mkroot.ui.component.TopLevelPageTitle
import com.anothernop.mkroot.ui.theme.tokens.FolkDimens
import com.anothernop.mkroot.ui.theme.tokens.FolkShape
import com.anothernop.mkroot.ui.theme.tokens.FolkTheme
import com.anothernop.mkroot.ui.theme.tokens.FolkType

@Composable
fun DistroScreen(vm: MikarootViewModel, openTerminal: (String) -> Unit) {
    val installed by vm.installed.collectAsState()
    val busyDistro by vm.busyDistro.collectAsState()
    val progress by vm.progress.collectAsState()
    var query by remember { mutableStateOf("") }
    var confirmInstall by remember { mutableStateOf<Distro?>(null) }
    var confirmRemove by remember { mutableStateOf<Distro?>(null) }

    val list = DistroCatalog.all.filter {
        query.isBlank() || it.name.contains(query, true) || it.comment.contains(query, true) || it.id.contains(query, true)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = FolkDimens.Size16)) {
        Spacer(Modifier.height(FolkDimens.Size16))
        TopLevelPageTitle(stringResource(R.string.nav_distro))
        Spacer(Modifier.height(FolkDimens.Size12))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_distro_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.clear_search_desc)) }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = FolkShape.Corner28,
        )
        Spacer(Modifier.height(FolkDimens.Size12))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(list) { distro ->
                val info = installed[distro.id]
                val isInstalled = info?.installed == true
                val supported = distro.sourceFor(vm.prefs.deviceArch) != null
                val isBusy = busyDistro == distro.id
                val palette = FolkTheme.palette

                TonalCard(flat = true) {
                    Column(
                        Modifier.fillMaxWidth().padding(FolkDimens.Size20),
                        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size8),
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Surface(shape = FolkShape.Corner12, color = palette.groupedInset) {
                                Box(Modifier.size(FolkDimens.Size48), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Extension, null, Modifier.size(FolkDimens.Size24))
                                }
                            }
                            Spacer(Modifier.width(FolkDimens.Size16))
                            Column(Modifier.weight(1f)) {
                                Text(distro.name, style = FolkType.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    when {
                                        !supported -> stringResource(R.string.arch_not_supported, vm.prefs.deviceArch)
                                        isInstalled -> stringResource(
                                            R.string.installed_size,
                                            info?.sizeLabel?.ifBlank { stringResource(R.string.rootfs_valid) }
                                                ?: stringResource(R.string.rootfs_valid),
                                        )
                                        else -> stringResource(R.string.not_installed_archs, distro.sources.keys.joinToString(", "))
                                    },
                                    style = FolkType.Machine,
                                    color = if (isInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (isBusy) {
                            when (val p = progress) {
                                is InstallProgress.Downloading -> {
                                    if (p.percent >= 0) {
                                        LinearProgressIndicator(progress = { p.percent / 100f }, Modifier.fillMaxWidth())
                                        val totalText = if (p.totalBytes > 0) " / ${ChrootManager.formatBytes(p.totalBytes)}" else ""
                                        Text(
                                            stringResource(R.string.downloading_pct, p.percent, ChrootManager.formatBytes(p.downloadedBytes), totalText),
                                            style = FolkType.Caption,
                                        )
                                    } else {
                                        LinearProgressIndicator(Modifier.fillMaxWidth())
                                        Text(stringResource(R.string.downloading_size, ChrootManager.formatBytes(p.downloadedBytes)), style = FolkType.Caption)
                                    }
                                }
                                is InstallProgress.Extracting -> {
                                    LinearProgressIndicator(Modifier.fillMaxWidth())
                                    Text(p.message, style = FolkType.Caption)
                                }
                                else -> LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size8)) {
                            if (isInstalled) {
                                Button(onClick = { openTerminal(distro.id) }, enabled = busyDistro == null) {
                                    Icon(Icons.Filled.Terminal, null, Modifier.size(FolkDimens.Size18))
                                    Spacer(Modifier.width(FolkDimens.Size6))
                                    Text(stringResource(R.string.terminal_btn))
                                }
                                OutlinedButton(onClick = { confirmRemove = distro }, enabled = busyDistro == null) {
                                    Icon(Icons.Filled.Delete, null, Modifier.size(FolkDimens.Size18))
                                    Spacer(Modifier.width(FolkDimens.Size6))
                                    Text(stringResource(R.string.delete_btn))
                                }
                            } else {
                                Button(onClick = { confirmInstall = distro }, enabled = supported && busyDistro == null) {
                                    Icon(Icons.Filled.Download, null, Modifier.size(FolkDimens.Size18))
                                    Spacer(Modifier.width(FolkDimens.Size6))
                                    Text(stringResource(R.string.download_install_btn))
                                }
                            }
                            if (isBusy) {
                                OutlinedButton(onClick = { vm.cancelInstall() }) {
                                    Icon(Icons.Filled.Close, null, Modifier.size(FolkDimens.Size18))
                                    Spacer(Modifier.width(FolkDimens.Size6))
                                    Text(stringResource(R.string.cancel_btn))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(FolkDimens.Size110)) }
        }
    }

    confirmInstall?.let { distro ->
        val source = distro.sourceFor(vm.prefs.deviceArch)
        AlertDialog(
            onDismissRequest = { confirmInstall = null },
            title = { Text(stringResource(R.string.install_title, distro.name)) },
            text = {
                Column {
                    Text(stringResource(R.string.arch_line, vm.prefs.deviceArch))
                    Text(stringResource(R.string.destination_line, vm.manager.rootfsPath(distro.id)), fontFamily = FontFamily.Monospace, fontSize = FolkType.CodeSize)
                    Spacer(Modifier.height(FolkDimens.Size4))
                    Text(source?.url ?: "-", fontFamily = FontFamily.Monospace, fontSize = FolkType.CodeSize)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmInstall = null
                    vm.installDistro(distro.id)
                }) { Text(stringResource(R.string.download_install_btn)) }
            },
            dismissButton = { TextButton(onClick = { confirmInstall = null }) { Text(stringResource(R.string.cancel_btn)) } },
        )
    }

    confirmRemove?.let { distro ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(stringResource(R.string.remove_title, distro.name)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = null
                    vm.removeDistro(distro.id)
                }) { Text(stringResource(R.string.delete_btn)) }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = null }) { Text(stringResource(R.string.cancel_btn)) } },
        )
    }
}
