package com.anothernop.mkroot.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class ShellResult(val exitCode: Int, val output: String) {
    val success: Boolean get() = exitCode == 0
}

data class RootInfo(
    val available: Boolean,
    val uidOutput: String = "",
    val suPath: String = "",
    val manager: String = "",
    val detail: String = "",
)

object RootShell {

    private val suCandidates = listOf(
        "/data/adb/ap/bin/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/magisk/su",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/su/bin/su",
    )

    fun findSuFile(): String? =
        suCandidates.firstOrNull { File(it).canExecute() } ?: which("su")

    private fun which(name: String): String? {
        val pathEnv = System.getenv("PATH") ?: "/sbin:/system/bin:/system/xbin"
        return pathEnv.split(':').firstOrNull { dir -> File(dir, name).canExecute() }
            ?.let { File(it, name).absolutePath }
    }


    fun q(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    suspend fun run(script: String, timeoutSec: Long = 1800): ShellResult =
        withContext(Dispatchers.IO) { runBlocking(script, timeoutSec) }

    fun runBlocking(script: String, timeoutSec: Long = 1800): ShellResult {
        return try {
            val proc = ProcessBuilder("su", "-c", script)
                .redirectErrorStream(true)
                .start()
            val out = StringBuilder()
            val reader = Thread {
                proc.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line -> synchronized(out) { out.append(line).append('\n') } }
                }
            }.apply { isDaemon = true; start() }
            val done = proc.waitFor(timeoutSec, TimeUnit.SECONDS)
            if (!done) {
                proc.destroyForcibly()
                ShellResult(-1, out.toString() + "\n[timeout]")
            } else {
                reader.join(500)
                ShellResult(proc.exitValue(), synchronized(out) { out.toString() })
            }
        } catch (e: Exception) {
            ShellResult(-1, "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    fun runWithoutRootBlocking(script: String, timeoutSec: Long = 60): ShellResult {
        return try {
            val proc = ProcessBuilder("sh", "-c", script).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            val done = proc.waitFor(timeoutSec, TimeUnit.SECONDS)
            ShellResult(if (done) proc.exitValue() else -1, out)
        } catch (e: Exception) {
            ShellResult(-1, "${e.javaClass.simpleName}: ${e.message}")
        }
    }


    suspend fun checkRoot(): RootInfo = withContext(Dispatchers.IO) {
        val suPath = findSuFile() ?: ""
        val probe = runBlocking("id; command -v su; ls -d /data/adb/ap /data/adb/ksu /data/adb/magisk 2>/dev/null; getprop ro.boot.verifiedbootstate 2>/dev/null", 30)
        val out = probe.output
        val isRoot = probe.success && out.contains("uid=0")
        val manager = when {
            File("/data/adb/ap").exists() || suPath.contains("/ap/") -> "APatch"
            File("/data/adb/ksu").exists() || suPath.contains("ksu") -> "KernelSU"
            File("/data/adb/magisk").exists() || suPath.contains("magisk") -> "Magisk"
            !isRoot -> ""
            else -> "su"
        }
        RootInfo(
            available = isRoot,
            uidOutput = out.lineSequence().firstOrNull { it.contains("uid=") } ?: "",
            suPath = suPath,
            manager = manager,
            detail = out.trim(),
        )
    }
}
