package com.anothernop.mkroot.ui.screen

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.stringResource
import com.anothernop.mkroot.R
import com.anothernop.mkroot.data.DistroCatalog
import com.anothernop.mkroot.ui.MikarootViewModel
import com.anothernop.mkroot.ui.component.FolkGroupCard
import com.anothernop.mkroot.ui.component.FolkGroupDivider
import com.anothernop.mkroot.ui.component.FolkInfoItem
import com.anothernop.mkroot.ui.component.TonalCard
import com.anothernop.mkroot.ui.component.TopLevelPageTitle
import com.anothernop.mkroot.ui.theme.tokens.FolkDimens
import com.anothernop.mkroot.ui.theme.tokens.FolkType

@Composable
fun RootScreen(vm: MikarootViewModel) {
    val root by vm.rootInfo.collectAsState()
    val checking by vm.checkingRoot.collectAsState()
    val installed by vm.installed.collectAsState()
    val mounted by vm.mounted.collectAsState()
    val installedList = DistroCatalog.all.filter { installed[it.id]?.installed == true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolkDimens.Size16),
        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16),
    ) {
        Spacer(Modifier.height(FolkDimens.Size16))
        TopLevelPageTitle(stringResource(R.string.root_mount_title))

        TonalCard(flat = true) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size24),
                verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (checking) {
                        CircularProgressIndicator(Modifier.size(FolkDimens.Size32))
                    } else {
                        Icon(
                            imageVector = if (root?.available == true) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(FolkDimens.Size32),
                            tint = if (root?.available == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(Modifier.width(FolkDimens.Size16))
                    Column {
                        Text(
                            when {
                                checking -> stringResource(R.string.root_checking)
                                root?.available == true -> stringResource(R.string.root_active)
                                else -> stringResource(R.string.root_not_detected)
                            },
                            style = FolkType.Title,
                        )
                        Text(
                            root?.manager?.ifBlank { null } ?: "—",
                            style = FolkType.Caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FolkInfoItem(Icons.Filled.Code, stringResource(R.string.su_id_output_label), root?.uidOutput?.ifBlank { stringResource(R.string.not_checked_yet) } ?: stringResource(R.string.not_checked_yet))
                FolkInfoItem(Icons.Filled.Shield, stringResource(R.string.su_path_label), root?.suPath?.ifBlank { stringResource(R.string.su_not_found) } ?: "—")
                Row(horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size12)) {
                    Button(onClick = { vm.checkRoot() }, enabled = !checking) {
                        Icon(Icons.Filled.Refresh, null, Modifier.size(FolkDimens.Size18))
                        Spacer(Modifier.width(FolkDimens.Size6))
                        Text(stringResource(if (root?.available == true) R.string.check_root_again_btn else R.string.request_root_btn))
                    }
                    OutlinedButton(onClick = { vm.refreshMounts() }) { Text(stringResource(R.string.refresh_mounts_btn)) }
                }
            }
        }

        FolkGroupCard {
            Column(Modifier.padding(vertical = FolkDimens.Size8)) {
                Text(
                    stringResource(R.string.mount_distro_label),
                    style = FolkType.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size8),
                )
                if (installedList.isNotEmpty()) {
                    installedList.forEachIndexed { index, distro ->
                        if (index > 0) FolkGroupDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size14),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Extension, null, Modifier.size(FolkDimens.Size22))
                            Spacer(Modifier.width(FolkDimens.Size16))
                            Column(Modifier.weight(1f)) {
                                Text(distro.name, style = FolkType.Title)
                                Text(
                                    stringResource(if (mounted[distro.id] == true) R.string.mounted_word else R.string.not_mounted_word),
                                    style = FolkType.Caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (mounted[distro.id] == true) {
                                OutlinedButton(onClick = { vm.unmountDistro(distro.id) }) { Text(stringResource(R.string.unmount_btn)) }
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = { vm.unmountAll() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.unmount_all_btn))
        }
        Spacer(Modifier.height(FolkDimens.Size110))
    }
}
