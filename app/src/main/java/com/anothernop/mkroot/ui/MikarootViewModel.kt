package com.anothernop.mkroot.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anothernop.mkroot.R
import com.anothernop.mkroot.data.ChrootManager
import com.anothernop.mkroot.data.DistroCatalog
import com.anothernop.mkroot.data.InstallProgress
import com.anothernop.mkroot.data.Prefs
import com.anothernop.mkroot.data.RootInfo
import com.anothernop.mkroot.data.RootShell
import com.anothernop.mkroot.data.TerminalSession
import com.anothernop.mkroot.data.TerminalSessionManager
import com.anothernop.mkroot.data.WallpaperStore
import com.anothernop.mkroot.data.toStoredArgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class InstalledInfo(val installed: Boolean, val sizeLabel: String = "")

class MikarootViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)
    val manager = ChrootManager(app, prefs)
    val terminalSessions = TerminalSessionManager { id, args -> str(id, *args) }

    fun str(@StringRes id: Int, vararg args: Any?): String =
        Prefs.localized(getApplication(), prefs).getString(id, *args)

    private val _rootInfo = MutableStateFlow<RootInfo?>(null)
    val rootInfo: StateFlow<RootInfo?> = _rootInfo.asStateFlow()

    private val _checkingRoot = MutableStateFlow(false)
    val checkingRoot: StateFlow<Boolean> = _checkingRoot.asStateFlow()

    private val _installed = MutableStateFlow<Map<String, InstalledInfo>>(emptyMap())
    val installed: StateFlow<Map<String, InstalledInfo>> = _installed.asStateFlow()

    private val _progress = MutableStateFlow<InstallProgress?>(null)
    val progress: StateFlow<InstallProgress?> = _progress.asStateFlow()

    private val _busyDistro = MutableStateFlow<String?>(null)
    val busyDistro: StateFlow<String?> = _busyDistro.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _freeSpace = MutableStateFlow("?")
    val freeSpace: StateFlow<String> = _freeSpace.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _wallpaperBitmap = MutableStateFlow<Bitmap?>(null)
    val wallpaperBitmap: StateFlow<Bitmap?> = _wallpaperBitmap.asStateFlow()

    private val _wallpaperSeed = MutableStateFlow<Color?>(null)
    val wallpaperSeed: StateFlow<Color?> = _wallpaperSeed.asStateFlow()

    private val _wallpaperEnabled = MutableStateFlow(prefs.wallpaperEnabled)
    val wallpaperEnabled: StateFlow<Boolean> = _wallpaperEnabled.asStateFlow()

    private val _wallpaperDim = MutableStateFlow(prefs.wallpaperDimPercent)
    val wallpaperDim: StateFlow<Float> = _wallpaperDim.asStateFlow()

    private val _wallpaperOpacity = MutableStateFlow(prefs.wallpaperOpacityPercent)
    val wallpaperOpacity: StateFlow<Float> = _wallpaperOpacity.asStateFlow()

    private val _wallpaperSeedEnabled = MutableStateFlow(prefs.wallpaperSeedEnabled)
    val wallpaperSeedEnabled: StateFlow<Boolean> = _wallpaperSeedEnabled.asStateFlow()

    private val _customColorName = MutableStateFlow(prefs.customColorName)
    val customColorName: StateFlow<String> = _customColorName.asStateFlow()

    private val _retryingNetwork = MutableStateFlow(false)
    val retryingNetwork: StateFlow<Boolean> = _retryingNetwork.asStateFlow()

    init {
        refreshAll()
        loadWallpaper()
    }

    fun loadWallpaper() {
        viewModelScope.launch {
            val bmp = WallpaperStore.loadBitmap(getApplication())
            _wallpaperBitmap.value = bmp
            val seed = bmp?.let { WallpaperStore.extractSeedColor(it) }
            if (seed != null) {
                _wallpaperSeed.value = seed
                prefs.wallpaperSeedArgb = seed.toStoredArgb()
            } else if (prefs.wallpaperSeedArgb != 0) {
                _wallpaperSeed.value = Color(prefs.wallpaperSeedArgb)
            }
        }
    }

    fun setWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val ok = WallpaperStore.importFromUri(getApplication(), uri)
            if (ok) {
                prefs.wallpaperEnabled = true
                _wallpaperEnabled.value = true
                loadWallpaper()
                showMessage(str(R.string.wallpaper_applied))
            } else {
                showMessage(str(R.string.wallpaper_read_failed))
            }
        }
    }

    fun clearWallpaper() {
        WallpaperStore.delete(getApplication())
        _wallpaperBitmap.value = null
        _wallpaperSeed.value = null
        prefs.wallpaperSeedArgb = 0
        prefs.wallpaperEnabled = false
        _wallpaperEnabled.value = false
        showMessage(str(R.string.wallpaper_removed))
    }

    fun setWallpaperEnabled(v: Boolean) { prefs.wallpaperEnabled = v; _wallpaperEnabled.value = v }
    fun setWallpaperDim(v: Float) { prefs.wallpaperDimPercent = v; _wallpaperDim.value = prefs.wallpaperDimPercent }
    fun setWallpaperOpacity(v: Float) { prefs.wallpaperOpacityPercent = v; _wallpaperOpacity.value = prefs.wallpaperOpacityPercent }
    fun setWallpaperSeedEnabled(v: Boolean) { prefs.wallpaperSeedEnabled = v; _wallpaperSeedEnabled.value = v }
    fun setCustomColorName(v: String) { prefs.customColorName = v; _customColorName.value = v }


    fun fixNetworkAndRetry(session: TerminalSession) {
        if (_retryingNetwork.value) return
        _retryingNetwork.value = true
        viewModelScope.launch {
            try {
                session.appendLocal("\n" + str(R.string.net_fixing) + "\n")
                val probe = RootShell.run(manager.networkProbeScript(manager.rootfsPath(session.distroId)), 300)
                session.appendLocal(probe.output.trim().ifBlank { str(R.string.dns_probe_empty) } + "\n")
                val workingDns = probe.output.lineSequence()
                    .map { it.trim() }
                    .filter { it.startsWith("DNS_BAIK ") }
                    .map { it.removePrefix("DNS_BAIK ").trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .toList()
                if (workingDns.isNotEmpty()) {
                    prefs.goodDnsServers = workingDns.joinToString(",")
                    session.appendLocal(str(R.string.dns_working_saved, workingDns.joinToString(", ")) + "\n")
                } else {
                    session.appendLocal(str(R.string.dns_none_found) + "\n")
                }
                val r = RootShell.run(manager.networkFixScript(manager.rootfsPath(session.distroId)), 180)
                session.appendLocal(r.output.trim().ifBlank { str(R.string.net_fix_empty) } + "\n")
                val cmd = session.lastCommand
                if (cmd.isBlank()) {
                    session.appendLocal(str(R.string.retry_no_last_cmd) + "\n")
                    return@launch
                }
                session.appendLocal(str(R.string.retry_fixed_msg) + "\n")
                for (attempt in 1..3) {
                    val waitMs = if (attempt == 1) 1500L else 3000L * attempt
                    session.appendLocal(str(R.string.retry_attempt, attempt, waitMs / 1000, cmd) + "\n")
                    kotlinx.coroutines.delay(waitMs)
                    val beforeLen = session.output.value.length
                    val beforeEvent = session.fetchFailedEvent.value
                    session.sendCommand(cmd)
                    kotlinx.coroutines.delay(9000)
                    val tail = session.output.value.drop(beforeLen.coerceAtMost(session.output.value.length)).lowercase()
                    val failedAgain = session.fetchFailedEvent.value != beforeEvent ||
                        TerminalSession.FETCH_FAILURE_PATTERNS.any { it in tail }
                    if (!failedAgain) {
                        session.appendLocal(str(R.string.retry_success, attempt) + "\n")
                        break
                    }
                    if (attempt == 3) {
                        session.appendLocal(str(R.string.retry_still_failed) + "\n" + str(R.string.retry_advice) + "\n")
                    }
                }
            } finally {
                _retryingNetwork.value = false
            }
        }
    }

    fun showMessage(msg: String?) { _message.value = msg }

    fun refreshAll() {
        checkRoot()
        refreshInstalled()
        refreshMounts()
        viewModelScope.launch { _freeSpace.value = manager.freeSpaceLabel() }
    }

    fun checkRoot() {
        if (_checkingRoot.value) return
        _checkingRoot.value = true
        viewModelScope.launch {
            try {
                _rootInfo.value = RootShell.checkRoot()
            } finally {
                _checkingRoot.value = false
            }
        }
    }

    fun refreshInstalled() {
        if (_refreshing.value) return
        _refreshing.value = true
        viewModelScope.launch {
            try {
                val arch = prefs.deviceArch
                val result = mutableMapOf<String, InstalledInfo>()
                val base = prefs.installBaseDir
                if (manager.isAppInternalPath(base)) {
                    for (d in DistroCatalog.all) {
                        val root = File(manager.rootfsPath(d.id))
                        val ok = File(root, "etc").exists() &&
                            (File(root, "bin/sh").exists() || File(root, "bin/bash").exists())
                        val size = if (ok) {
                            ChrootManager.formatBytes(
                                root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                            )
                        } else ""
                        result[d.id] = InstalledInfo(ok, size)
                    }
                } else {
                    val ids = DistroCatalog.all.map { it.id }
                    val script = buildString {
                        append("BASE=${RootShell.q(base)}\n")
                        for (id in ids) {
                            append(
                                "if [ -d \"\$BASE/${id}/etc\" ]; then " +
                                    "echo \"MK_INSTALLED ${id} \$(du -sh \"\$BASE/${id}\" 2>/dev/null | cut -f1)\"; " +
                                    "else echo \"MK_MISSING ${id}\"; fi\n"
                            )
                        }
                    }
                    val r = RootShell.run(script, 300)
                    for (line in r.output.lineSequence()) {
                        val parts = line.trim().split(Regex("\\s+"))
                        if (parts.size >= 2 && parts[0] == "MK_INSTALLED") {
                            result[parts[1]] = InstalledInfo(true, parts.getOrNull(2) ?: "")
                        } else if (parts.size >= 2 && parts[0] == "MK_MISSING") {
                            result[parts[1]] = InstalledInfo(false)
                        }
                    }
                    for (d in DistroCatalog.all) result.putIfAbsent(d.id, InstalledInfo(false))
                }
                _installed.value = result
                if (prefs.lastDistroId == null && arch.isNotBlank()) {
                    prefs.lastDistroId = result.entries.firstOrNull { it.value.installed }?.key
                }
            } finally {
                _refreshing.value = false
            }
            _freeSpace.value = manager.freeSpaceLabel()
        }
    }

    fun installDistro(distroId: String) {
        if (_busyDistro.value != null) return
        val distro = DistroCatalog.byId(distroId) ?: return
        val source = distro.sourceFor(prefs.deviceArch)
        if (source == null) {
            showMessage(str(R.string.install_no_arch, distro.name, prefs.deviceArch))
            return
        }
        _busyDistro.value = distroId
        viewModelScope.launch {
            try {
                _progress.value = InstallProgress.Extracting(distroId, str(R.string.preparing_msg))
                val msg = manager.downloadAndInstall(distro, source) { p ->
                    _progress.value = p
                }
                prefs.lastDistroId = distroId
                showMessage(msg)
            } catch (e: Exception) {
                _progress.value = InstallProgress.Failed(distroId, e.message ?: "")
                showMessage(str(R.string.failed_install, distro.name, e.message ?: ""))
            } finally {
                _busyDistro.value = null
                refreshInstalled()
            }
        }
    }

    fun cancelInstall() {
        manager.cancelRequested = true
    }

    fun removeDistro(distroId: String) {
        if (_busyDistro.value != null) return
        _busyDistro.value = distroId
        viewModelScope.launch {
            try {
                terminalSessions.sessions.value
                    .filter { it.distroId == distroId }
                    .forEach { terminalSessions.close(it.id) }
                val msg = manager.removeDistro(distroId)
                showMessage(msg)
            } catch (e: Exception) {
                showMessage(str(R.string.failed_remove, distroId, e.message ?: ""))
            } finally {
                _busyDistro.value = null
                refreshInstalled()
            }
        }
    }

    fun createSession(distroId: String) {
        DistroCatalog.byId(distroId) ?: return
        prefs.lastDistroId = distroId
        terminalSessions.create(distroId, manager.enterScript(manager.rootfsPath(distroId)))
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000)
            refreshMounts()
        }
    }

    fun closeSession(sessionId: String) {
        val distroId = terminalSessions.selected?.takeIf { it.id == sessionId }?.distroId
            ?: terminalSessions.sessions.value.firstOrNull { it.id == sessionId }?.distroId
        val closedDistro = terminalSessions.close(sessionId)
        val target = closedDistro ?: distroId ?: return
        viewModelScope.launch {
            if (!terminalSessions.hasOtherSessionForDistro(target)) {
                RootShell.run(manager.unmountScript(manager.rootfsPath(target)), 120)
            }
            refreshMounts()
        }
    }

    fun selectSession(sessionId: String) = terminalSessions.select(sessionId)


    fun openDistroSession(distroId: String) {
        val existing = terminalSessions.sessions.value.lastOrNull { it.distroId == distroId }
        if (existing != null) {
            terminalSessions.select(existing.id)
        } else {
            createSession(distroId)
        }
    }

    fun renameSession(sessionId: String, newName: String) {
        terminalSessions.sessions.value.firstOrNull { it.id == sessionId }?.rename(newName)
    }

    private val _mounted = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val mounted: StateFlow<Map<String, Boolean>> = _mounted.asStateFlow()

    fun refreshMounts() {
        viewModelScope.launch {
            val base = prefs.installBaseDir
            if (manager.isAppInternalPath(base)) {
                _mounted.value = emptyMap()
                return@launch
            }
            val ids = _installed.value.filterValues { it.installed }.keys.ifEmpty {
                DistroCatalog.all.map { it.id }.toSet()
            }
            val script = buildString {
                for (id in ids) {
                    append("if grep -qs \" ${base}/${id}/proc \" /proc/mounts; then echo \"MK_MOUNTED ${id}\"; else echo \"MK_UNMOUNTED ${id}\"; fi\n")
                }
            }
            val r = RootShell.run(script, 120)
            val result = mutableMapOf<String, Boolean>()
            for (line in r.output.lineSequence()) {
                val p = line.trim().split(Regex("\\s+"))
                if (p.size >= 2 && p[0] == "MK_MOUNTED") result[p[1]] = true
                else if (p.size >= 2 && p[0] == "MK_UNMOUNTED") result[p[1]] = false
            }
            _mounted.value = result
        }
    }

    fun unmountDistro(distroId: String) {
        viewModelScope.launch {
            terminalSessions.sessions.value
                .filter { it.distroId == distroId }
                .forEach { terminalSessions.close(it.id) }
            RootShell.run(manager.unmountScript(manager.rootfsPath(distroId)), 120)
            showMessage(str(R.string.distro_unmounted, distroId))
            refreshMounts()
        }
    }

    fun unmountAll() {
        viewModelScope.launch {
            terminalSessions.stopAll()
            val script = buildString {
                for ((id, info) in _installed.value) {
                    if (info.installed) {
                        append(manager.unmountScript(manager.rootfsPath(id)))
                        append("\n")
                    }
                }
            }
            if (script.isNotBlank()) RootShell.run(script, 300)
            showMessage(str(R.string.all_mounts_unmounted))
            refreshMounts()
        }
    }
}
