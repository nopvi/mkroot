package com.anothernop.mkroot.data

import android.content.Context
import android.net.ConnectivityManager
import androidx.annotation.StringRes
import com.anothernop.mkroot.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.BufferedInputStream
import java.io.InputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface InstallProgress {
    data class Downloading(val distroId: String, val percent: Int, val downloadedBytes: Long, val totalBytes: Long) : InstallProgress
    data class Extracting(val distroId: String, val message: String) : InstallProgress
    data class Done(val distroId: String) : InstallProgress
    data class Failed(val distroId: String, val message: String) : InstallProgress
}

class ChrootManager(private val context: Context, private val prefs: Prefs) {

    @Volatile var cancelRequested: Boolean = false

    private fun str(@StringRes id: Int, vararg args: Any?): String =
        Prefs.localized(context, prefs).getString(id, *args)

    private val downloadDir: File get() = File(context.filesDir, "downloads").apply { mkdirs() }
    private fun stagingDir(distroId: String): File = File(context.filesDir, "staging-$distroId")

    fun rootfsPath(distroId: String): String = "${prefs.installBaseDir}/$distroId"
    fun archiveFile(source: DistroSource): File =
        File(downloadDir, source.url.substringAfterLast('/'))

    fun downloadedSize(distroId: String, source: DistroSource): Long =
        archiveFile(source).takeIf { it.exists() }?.length() ?: 0L

    fun isDownloaded(source: DistroSource): Boolean {
        val f = archiveFile(source)
        if (!f.exists() || f.length() == 0L) return false
        val actual = sha256File(f)
        return listOfNotNull(source.sha256.ifBlank { null }, source.fallbackSha256?.ifBlank { null })
            .any { it.equals(actual, ignoreCase = true) }
    }

    fun needsRootForBase(): Boolean = !isAppInternalPath(prefs.installBaseDir)

    fun isAppInternalPath(path: String): Boolean =
        path.startsWith(context.filesDir.absolutePath)

    suspend fun isInstalled(distroId: String): Boolean = withContext(Dispatchers.IO) {
        val root = rootfsPath(distroId)
        if (isAppInternalPath(root)) {
            File("$root/etc").exists() && (File("$root/bin/sh").exists() || File("$root/bin/bash").exists())
        } else {
            val r = RootShell.runBlocking(
                "test -d ${RootShell.q("$root/etc")} && (test -x ${RootShell.q("$root/bin/sh")} || test -x ${RootShell.q("$root/bin/bash")}) && echo MKROOT_OK || echo MKROOT_NO"
            )
            r.output.contains("MKROOT_OK")
        }
    }

    suspend fun installedSizeLabel(distroId: String): String = withContext(Dispatchers.IO) {
        val root = rootfsPath(distroId)
        if (isAppInternalPath(root)) {
            val size = File(root).walkTopDown().filter { it.isFile }.sumOf { it.length() }
            formatBytes(size)
        } else {
            val r = RootShell.runBlocking("du -sh ${RootShell.q(root)} 2>/dev/null | cut -f1")
            r.output.trim().ifBlank { "?" }
        }
    }

    suspend fun freeSpaceLabel(): String = withContext(Dispatchers.IO) {
        val base = prefs.installBaseDir
        if (isAppInternalPath(base)) {
            val st = android.os.StatFs(context.filesDir.absolutePath)
            formatBytes(st.availableBytes)
        } else {
            val r = RootShell.runBlocking(
                "df -k ${RootShell.q(base)} 2>/dev/null | tail -1 | awk '{print $4*1024}'"
            )
            val bytes = r.output.trim().toLongOrNull()
            if (bytes != null) formatBytes(bytes) else "?"
        }
    }


    suspend fun downloadAndInstall(
        distro: Distro,
        source: DistroSource,
        onProgress: (InstallProgress) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        cancelRequested = false
        val archive = archiveFile(source)

        if (!isDownloaded(source)) {
            val urls = listOf(
                source.url to source.sha256,
            ) + listOfNotNull(source.fallbackUrl?.let { it to (source.fallbackSha256 ?: "") })
            var lastError: Exception? = null
            var ok = false
            for ((url, sha) in urls) {
                try {
                    downloadTo(url, archive) { percent, done, total ->
                        onProgress(InstallProgress.Downloading(distro.id, percent, done, total))
                    }
                    val expected = sha.ifBlank { null }
                    if (expected != null && !expected.equals(sha256File(archive), ignoreCase = true)) {
                        lastError = IllegalStateException(str(R.string.hash_mismatch, url))
                        archive.delete()
                        continue
                    }
                    ok = true
                    break
                } catch (e: Exception) {
                    lastError = e
                    archive.delete()
                    if (cancelRequested) throw e
                }
            }
            if (!ok) throw IllegalStateException(str(R.string.download_failed, distro.name, lastError?.message ?: str(R.string.no_mirror_worked)))
        } else {
            onProgress(InstallProgress.Downloading(distro.id, 100, archive.length(), archive.length()))
        }

        val rootfs = rootfsPath(distro.id)
        onProgress(InstallProgress.Extracting(distro.id, str(R.string.extracting_to, rootfs)))
        extractAsRootOrFallback(archive, rootfs, distro.id, onProgress)
        if (!isInstalled(distro.id)) {
            throw IllegalStateException(str(R.string.extract_invalid_rootfs))
        }
        if (!prefs.keepDownload) archive.delete()
        onProgress(InstallProgress.Done(distro.id))
        str(R.string.install_done, distro.name, rootfs)
    }

    suspend fun removeDistro(distroId: String): String = withContext(Dispatchers.IO) {
        val root = rootfsPath(distroId)
        val base = prefs.installBaseDir.trimEnd('/')
        require(root.startsWith("$base/") && distroId.matches(Regex("[a-z0-9_-]+"))) { str(R.string.unsafe_delete_path, root) }
        if (isAppInternalPath(root)) {
            val f = File(root)
            check(!f.exists() || f.deleteRecursively()) { str(R.string.delete_failed_path, root) }
        } else {
            unmountScript(root).let { RootShell.runBlocking(it, 120) }
            val r = RootShell.runBlocking("rm -rf ${RootShell.q(root)} && echo MKROOT_RM_OK")
            check(r.output.contains("MKROOT_RM_OK")) { str(R.string.delete_root_failed, r.output.trim()) }
        }
        File(context.filesDir, "staging-$distroId").deleteRecursively()
        str(R.string.distro_deleted, distroId)
    }

    private fun downloadTo(url: String, dest: File, onProgress: (Int, Long, Long) -> Unit) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 30_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", "Mikaroot/1.0 (Android chroot installer)")
        }
        val code = conn.responseCode
        check(code in 200..299) { str(R.string.http_error, code, url) }
        val total = conn.contentLengthLong.coerceAtLeast(0L)
        dest.parentFile?.mkdirs()
        conn.inputStream.use { input ->
            FileOutputStream(dest).use { out ->
                val buf = ByteArray(256 * 1024)
                var done = 0L
                while (true) {
                    if (cancelRequested) throw IllegalStateException(str(R.string.cancelled_by_user))
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    val pct = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else -1
                    onProgress(pct, done, total)
                }
            }
        }
        conn.disconnect()
    }

    private suspend fun extractAsRootOrFallback(
        archive: File, rootfsPath: String, distroId: String, onProgress: (InstallProgress) -> Unit,
    ) {
        val isInternal = isAppInternalPath(rootfsPath)
        if (!isInternal) {
            val inline = """
                ROOT=${RootShell.q(rootfsPath)}
                mkdir -p "${'$'}ROOT"
                if tar -xJf ${RootShell.q(archive.absolutePath)} -C "${'$'}ROOT" 2>&1 || tar -xf ${RootShell.q(archive.absolutePath)} -C "${'$'}ROOT" 2>&1; then
                  if [ ! -d "${'$'}ROOT/etc" ]; then
                    for d in "${'$'}ROOT"/*; do
                      if [ -d "${'$'}d/etc" ]; then mv "${'$'}d"/. "${'$'}ROOT"/ 2>/dev/null; rmdir "${'$'}d" 2>/dev/null; fi
                    done
                  fi
                  chmod -R u+rwX "${'$'}ROOT" 2>/dev/null
                  echo MKROOT_TAR_OK
                else
                  echo MKROOT_TAR_FAIL
                fi
            """.trimIndent()
            val r = RootShell.runBlocking(inline, 3600)
            if (r.output.contains("MKROOT_TAR_OK")) return
            onProgress(InstallProgress.Extracting(distroId, str(R.string.tar_no_xz_fallback)))
        }

        val staging = stagingDir(distroId)
        staging.deleteRecursively()
        staging.mkdirs()
        extractTarXzJava(archive, staging) { msg -> onProgress(InstallProgress.Extracting(distroId, msg)) }
        val effective = normalizeStaging(staging)
        if (isInternal) {
            val dest = File(rootfsPath)
            dest.parentFile?.mkdirs()
            dest.deleteRecursively()
            effective.copyRecursively(dest, overwrite = true)
        } else {
            val cp = RootShell.runBlocking(
                """
                ROOT=${RootShell.q(rootfsPath)}
                mkdir -p "${'$'}ROOT"
                rm -rf "${'$'}ROOT"/* "${'$'}ROOT"/.[!.]* 2>/dev/null
                cp -a ${RootShell.q(effective.absolutePath)}/. "${'$'}ROOT"/ && chown -R 0:0 "${'$'}ROOT" && echo MKROOT_CP_OK
                """.trimIndent(),
                3600,
            )
            check(cp.output.contains("MKROOT_CP_OK")) { str(R.string.rootfs_copy_failed, cp.output.trim()) }
        }
        staging.deleteRecursively()
    }


    private fun normalizeStaging(staging: File): File {
        if (File(staging, "etc").exists()) return staging
        val only = staging.listFiles()?.singleOrNull()
        return if (only != null && only.isDirectory && File(only, "etc").exists()) only else staging
    }

    private fun extractTarXzJava(archive: File, destDir: File, log: (String) -> Unit) {
        val destCanon = destDir.canonicalPath
        var entries = 0L
        BufferedInputStream(FileInputStream(archive)).use { raw ->
            raw.mark(8)
            val header = ByteArray(6)
            val readCount = raw.read(header)
            raw.reset()
            val decompressed: InputStream = when {
                readCount >= 6 && header[0] == 0xFD.toByte() && header[1] == '7'.code.toByte() &&
                    header[2] == 'z'.code.toByte() && header[3] == 'X'.code.toByte() ->
                    XZCompressorInputStream(raw)
                readCount >= 2 && header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte() ->
                    GzipCompressorInputStream(raw)
                else -> raw
            }
            decompressed.use { stream ->
                TarArchiveInputStream(stream).use { tar ->
                    var entry: TarArchiveEntry?
                    while (tar.nextTarEntry.also { entry = it } != null) {
                        val e = entry!!
                        val outFile = File(destDir, e.name)
                        require(outFile.canonicalPath.startsWith(destCanon)) { "Entri tar tidak aman: ${e.name}" }
                        when {
                            e.isSymbolicLink -> {
                                outFile.parentFile?.mkdirs()
                                outFile.delete()
                                runCatching { android.system.Os.symlink(e.linkName, outFile.absolutePath) }
                            }
                            e.isLink -> {
                                outFile.parentFile?.mkdirs()
                                val target = File(destDir, e.linkName)
                                if (target.exists()) runCatching { target.copyTo(outFile, overwrite = true) }
                            }
                            e.isDirectory -> outFile.mkdirs()
                            else -> {
                                outFile.parentFile?.mkdirs()
                                outFile.outputStream().use { tar.copyTo(it) }
                                runCatching { outFile.setExecutable(e.mode and 0b000100000 != 0, false) }
                                runCatching { outFile.setReadable(e.mode and 0b100000000 != 0, false) }
                                runCatching { outFile.setWritable(e.mode and 0b010000000 != 0, false) }
                                entries++
                                if (entries % 5000L == 0L) log(str(R.string.extracting_files, entries))
                            }
                        }
                    }
                }
            }
        }
    }

    fun mountScript(rootfsPath: String, bindSdcard: Boolean = prefs.bindSdcard, bindMedia: Boolean = prefs.bindMedia): String {
        val root = RootShell.q(rootfsPath)
        val sdcardBlock = if (bindSdcard) """
            mkdir -p "${'$'}ROOT/sdcard" 2>/dev/null
            grep -qs " ${'$'}ROOT/sdcard " /proc/mounts || mount --bind /storage/emulated/0 "${'$'}ROOT/sdcard" 2>/dev/null || mount --bind /sdcard "${'$'}ROOT/sdcard" 2>/dev/null || true
        """.trimIndent() else ""
        val mediaBlock = if (bindMedia) """
            mkdir -p "${'$'}ROOT/data/media" 2>/dev/null
            grep -qs " ${'$'}ROOT/data/media " /proc/mounts || mount --bind /data/media "${'$'}ROOT/data/media" 2>/dev/null || true
        """.trimIndent() else ""
        return """
            ROOT=$root
            mkdir -p "${'$'}ROOT/proc" "${'$'}ROOT/sys" "${'$'}ROOT/dev/pts" "${'$'}ROOT/dev/shm" "${'$'}ROOT/etc"
            grep -qs " ${'$'}ROOT/proc " /proc/mounts || mount -t proc proc "${'$'}ROOT/proc" 2>/dev/null || true
            grep -qs " ${'$'}ROOT/sys " /proc/mounts || mount --bind /sys "${'$'}ROOT/sys" 2>/dev/null || mount -t sysfs sysfs "${'$'}ROOT/sys" 2>/dev/null || true
            grep -qs " ${'$'}ROOT/dev " /proc/mounts || mount --bind /dev "${'$'}ROOT/dev" 2>/dev/null || true
            mkdir -p "${'$'}ROOT/dev/pts" "${'$'}ROOT/dev/shm"
            grep -qs " ${'$'}ROOT/dev/pts " /proc/mounts || mount -t devpts -o ptmxmode=000 devpts "${'$'}ROOT/dev/pts" 2>/dev/null || true
            ${dnsSetupBlock()}
            $sdcardBlock
            $mediaBlock
            echo MKROOT_MOUNT_DONE
        """.trimIndent()
    }

    fun unmountScript(rootfsPath: String): String {
        val root = RootShell.q(rootfsPath)
        return """
            ROOT=$root
            for p in data/media sdcard dev/shm dev/pts dev sys proc; do
              umount -l "${'$'}ROOT/${'$'}p" 2>/dev/null || umount "${'$'}ROOT/${'$'}p" 2>/dev/null || true
            done
            echo MKROOT_UNMOUNT_DONE
        """.trimIndent()
    }


    fun deviceDnsServers(): List<String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return emptyList()
        val network = runCatching { cm.activeNetwork }.getOrNull() ?: return emptyList()
        val props = runCatching { cm.getLinkProperties(network) }.getOrNull() ?: return emptyList()
        return props.dnsServers
            .mapNotNull { it.hostAddress }
            .filter { isUsableDnsServer(it) }
            .distinct()
            .take(4)
    }

    private fun isUsableDnsServer(ip: String): Boolean {
        if (!ip.matches(Regex("[0-9a-fA-F:.%]+"))) return false
        if (ip == "::1" || ip == "0.0.0.0") return false
        if (ip.startsWith("127.")) return false
        if (ip.startsWith("fe80", ignoreCase = true)) return false
        return true
    }


    private fun rawDeviceDnsServers(): List<String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return emptyList()
        val network = runCatching { cm.activeNetwork }.getOrNull() ?: return emptyList()
        val props = runCatching { cm.getLinkProperties(network) }.getOrNull() ?: return emptyList()
        return props.dnsServers.mapNotNull { it.hostAddress }.distinct()
    }


    private fun androidFileDnsServers(): List<String> = runCatching {
        File("/etc/resolv.conf").readLines()
            .mapNotNull { line ->
                val t = line.trim()
                if (t.startsWith("nameserver")) t.split(Regex("\\s+")).getOrNull(1) else null
            }
            .filter { it.matches(Regex("[0-9a-fA-F:.%]+")) }
            .distinct()
    }.getOrDefault(emptyList())

    private fun savedGoodDnsServers(): List<String> =
        prefs.goodDnsServers.split(',').map { it.trim() }.filter { it.isNotEmpty() }


    fun dnsCandidates(): List<String> {
        val rawDevice = rawDeviceDnsServers()
        val candidates = mutableListOf<String>()
        candidates += savedGoodDnsServers()
        candidates += rawDevice.filter { isUsableDnsServer(it) }
        candidates += listOf("8.8.8.8", "1.1.1.1", "9.9.9.9", "8.8.4.4")
        candidates += rawDevice.filter { !isUsableDnsServer(it) }
        candidates += androidFileDnsServers()
        candidates += "127.0.0.1"
        return candidates.distinct().take(10)
    }


    fun networkProbeScript(rootfsPath: String): String {
        val root = RootShell.q(rootfsPath)
        val candidateList = dnsCandidates().joinToString(" ")
        return """
            ROOT=$root
            echo ${RootShell.q(str(R.string.dns_probe_echo))}
            for dns in $candidateList; do
              printf "nameserver %s\noptions timeout:2 attempts:1\n" "${'$'}dns" > "${'$'}ROOT/etc/resolv.conf" 2>/dev/null
              if chroot "${'$'}ROOT" /bin/sh -c 'getent hosts deb.debian.org >/dev/null 2>&1 || nslookup deb.debian.org >/dev/null 2>&1' 2>/dev/null; then
                echo "DNS_BAIK ${'$'}dns"
              else
                echo "DNS_GAGAL ${'$'}dns"
              fi
            done
            echo MKROOT_PROBE_DONE
        """.trimIndent()
    }

    private fun dnsSetupBlock(): String {
        val saved = savedGoodDnsServers()
        val servers = (saved + deviceDnsServers() + listOf("8.8.8.8", "1.1.1.1", "9.9.9.9", "8.8.4.4"))
            .distinct()
            .take(5)
            .ifEmpty { listOf("8.8.8.8", "1.1.1.1") }
        val lines = mutableListOf(
            "rm -f \"\$ROOT/etc/resolv.conf\"",
            "touch \"\$ROOT/etc/resolv.conf\" 2>/dev/null || true",
        )
        for (server in servers) {
            lines += "grep -qx \"nameserver $server\" \"\$ROOT/etc/resolv.conf\" 2>/dev/null || echo \"nameserver $server\" >> \"\$ROOT/etc/resolv.conf\""
        }
        lines += "echo \"options timeout:2 attempts:3 rotate\" >> \"\$ROOT/etc/resolv.conf\" 2>/dev/null || true"
        lines += "touch \"\$ROOT/etc/hosts\" 2>/dev/null || true"
        lines += "grep -qx \"127.0.0.1 localhost\" \"\$ROOT/etc/hosts\" 2>/dev/null || echo \"127.0.0.1 localhost\" >> \"\$ROOT/etc/hosts\""
        lines += "grep -q \"ip6-localhost\" \"\$ROOT/etc/hosts\" 2>/dev/null || echo \"::1 ip6-localhost ip6-loopback\" >> \"\$ROOT/etc/hosts\""
        return lines.joinToString("\n")
    }


    fun networkFixScript(rootfsPath: String): String {
        val root = RootShell.q(rootfsPath)
        return """
            ROOT=$root
            mkdir -p "${'$'}ROOT/etc"
            ${dnsSetupBlock()}
            echo ${RootShell.q(str(R.string.netfix_resolv_header))}
            cat "${'$'}ROOT/etc/resolv.conf" 2>/dev/null
            if [ -s "${'$'}ROOT/etc/ssl/certs/ca-certificates.crt" ]; then echo ${RootShell.q(str(R.string.netfix_ca_ok))}; else echo ${RootShell.q(str(R.string.netfix_ca_missing))}; fi
            echo ${RootShell.q(str(R.string.netfix_date_header))}
            chroot "${'$'}ROOT" /bin/sh -c 'date -u' 2>/dev/null || echo ${RootShell.q(str(R.string.date_unavailable))}
            echo ${RootShell.q(str(R.string.netfix_dns_header))}
            for h in deb.debian.org archive.ubuntu.com dl-cdn.alpinelinux.org mirrors.edge.kernel.org; do
              if chroot "${'$'}ROOT" /bin/sh -c "getent hosts ${'$'}h" >/dev/null 2>&1; then echo "${str(R.string.dns_ok_host, "${'$'}h")}"; else echo "${str(R.string.dns_fail_host, "${'$'}h")}"; fi
            done
            # Bersihkan lock apt yang tertinggal dari percobaan gagal sebelumnya (aman saat apt tidak berjalan).
            rm -f "${'$'}ROOT/var/lib/apt/lists/lock" "${'$'}ROOT/var/cache/apt/archives/lock" "${'$'}ROOT/var/lib/dpkg/lock-frontend" "${'$'}ROOT/var/lib/dpkg/lock" 2>/dev/null || true
            echo ${RootShell.q(str(R.string.apt_lock_cleaned))}
            echo MKROOT_NET_OK
        """.trimIndent()
    }


    fun enterScript(rootfsPath: String): String {
        val root = RootShell.q(rootfsPath)
        val preferred = prefs.preferredShell
        val shellPick = if (preferred.isNotBlank()) {
            "SHELL_BIN=${RootShell.q(preferred)}"
        } else """
            SHELL_BIN=/bin/sh
            for s in /bin/bash /usr/bin/bash /bin/zsh /usr/bin/fish /bin/ash /bin/sh; do
              if [ -x "${'$'}ROOT${'$'}s" ]; then SHELL_BIN="${'$'}s"; break; fi
            done
        """.trimIndent()
        return """
            ${mountScript(rootfsPath)}
            ROOT=$root
            export TERM=xterm-256color
            export HOME=/root
            export USER=root
            export LOGNAME=root
            export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
            export PWD=/
            $shellPick
            echo "${str(R.string.enter_chroot_echo, "${'$'}ROOT", "${'$'}SHELL_BIN")}"
            cd "${'$'}ROOT" 2>/dev/null || true
            exec chroot "${'$'}ROOT" /usr/bin/env -i TERM=xterm-256color HOME=/root USER=root LOGNAME=root PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin "${'$'}SHELL_BIN" -l -i
        """.trimIndent()
    }

    fun sha256File(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(256 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes < 0) return "?"
            val units = listOf("B", "KB", "MB", "GB", "TB")
            var v = bytes.toDouble()
            var i = 0
            while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
            return if (i == 0) "${bytes} B" else "%.1f %s".format(v, units[i])
        }
    }
}
