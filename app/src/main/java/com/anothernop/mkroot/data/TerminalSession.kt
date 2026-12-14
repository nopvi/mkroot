package com.anothernop.mkroot.data

import com.anothernop.mkroot.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

private val ANSI_REGEX = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]|\u001B\\][^\u0007\u001B]*(?:\u0007|\u001B\\\\)|\u001B[@-Z\\\\-_]")
private val CR_REGEX = Regex("\r(?!\n)")

class TerminalSession(
    val id: String = UUID.randomUUID().toString(),
    val distroId: String,
    initialName: String,
    private val getString: (Int, Array<out Any>) -> String = { _, _ -> "" },
) {
    private val _name = MutableStateFlow(initialName)
    val name: StateFlow<String> = _name.asStateFlow()
    fun rename(newName: String) {
        if (newName.isNotBlank()) _name.value = newName.trim()
    }

    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    @Volatile private var process: Process? = null
    @Volatile private var stdin: OutputStreamWriter? = null
    private val alive = AtomicBoolean(false)
    private val bufferLock = Any()
    private val sb = StringBuilder()

    @Volatile private var dirty = false
    @Volatile private var lastPublishAt = 0L
    @Volatile private var flushing = false


    @Volatile var lastCommand: String = ""


    private val _fetchFailedEvent = MutableStateFlow(0L)
    val fetchFailedEvent: StateFlow<Long> = _fetchFailedEvent.asStateFlow()

    @Volatile private var lastFetchWarnAt = 0L

    init {
        Thread {
            while (true) {
                try { Thread.sleep(40) } catch (_: InterruptedException) { break }
                if (flushing && dirty && System.currentTimeMillis() - lastPublishAt >= 50) {
                    synchronized(bufferLock) { publishLocked() }
                }
            }
        }.apply { isDaemon = true; name = "mkroot-flusher" }.start()
    }

    private fun publishLocked() {
        _output.value = sb.toString()
        lastPublishAt = System.currentTimeMillis()
        dirty = false
    }


    fun appendLocal(text: String) = append(text, immediate = true)

    fun start(enterScript: String) {
        stopProcessOnly()
        clear()
        appendLocal(getString(R.string.session_connecting, arrayOf(distroId)) + "\n")
        try {
            val proc = ProcessBuilder("su", "-c", enterScript)
                .redirectErrorStream(true)
                .start()
            process = proc
            stdin = OutputStreamWriter(proc.outputStream, Charsets.UTF_8)
            alive.set(true)
            flushing = true
            _running.value = true
            Thread {
                try {
                    val reader = proc.inputStream.reader(Charsets.UTF_8)
                    val chunk = CharArray(4096)
                    while (true) {
                        val n = reader.read(chunk)
                        if (n < 0) break
                        if (n > 0) append(String(chunk, 0, n))
                    }
                } catch (_: Exception) {
                } finally {
                    val wasAlive = alive.getAndSet(false)
                    _running.value = false
                    if (wasAlive) {
                        val exitCode = runCatching { proc.exitValue() }.getOrDefault(-1)
                        append("\n" + getString(R.string.session_ended, arrayOf(exitCode)) + "\n", immediate = true)
                    }
                    flushing = false
                    synchronized(bufferLock) { publishLocked() }
                }
            }.apply { isDaemon = true; name = "mkroot-$distroId" }.start()
        } catch (e: Exception) {
            _running.value = false
            flushing = false
            appendLocal(getString(R.string.session_su_failed, arrayOf(e.message ?: "")) + "\n")
        }
    }

    fun sendCommand(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isNotEmpty()) lastCommand = trimmed
        if (!alive.get()) {
            append(getString(R.string.session_not_connected, emptyArray()) + "\n", immediate = true)
            return
        }
        writeRaw(cmd + "\n")
    }

    fun sendRaw(text: String) {
        if (!alive.get()) return
        writeRaw(text)
    }

    private fun writeRaw(text: String) {
        try {
            stdin?.apply { write(text); flush() }
        } catch (e: Exception) {
            append(getString(R.string.session_send_failed, arrayOf(e.message ?: "")) + "\n")
        }
    }

    fun clear() {
        synchronized(bufferLock) {
            sb.clear()
            publishLocked()
        }
    }

    fun stop() {
        alive.set(false)
        flushing = false
        stopProcessOnly()
        _running.value = false
    }

    private fun stopProcessOnly() {
        try { stdin?.close() } catch (_: Exception) {}
        stdin = null
        try { process?.destroy() } catch (_: Exception) {}
        process = null
    }

    private enum class EraseKind { Display, Line, None }


    private fun appendPlainSegment(rawText: String, immediate: Boolean) {
        val withoutAnsi: String = ANSI_REGEX.replace(rawText, "")
        var cleaned: String = CR_REGEX.replace(withoutAnsi, "")
        if (cleaned.isEmpty()) return
        val rawLines = cleaned.lines()
        if (rawLines.any { line -> JOB_CONTROL_WARNINGS.any { warning -> line.contains(warning) } }) {
            val kept = rawLines.filterNot { line -> JOB_CONTROL_WARNINGS.any { warning -> line.contains(warning) } }
            cleaned = kept.joinToString("\n") + if (cleaned.endsWith("\n") && kept.isNotEmpty()) "\n" else ""
            if (cleaned.isBlank()) return
        }
        detectFetchFailure(cleaned)
        synchronized(bufferLock) {
            if ('\b' in cleaned) {
                for (ch in cleaned) {
                    if (ch == '\b') {
                        if (sb.isNotEmpty() && sb[sb.length - 1] != '\n') sb.deleteCharAt(sb.length - 1)
                    } else {
                        sb.append(ch)
                    }
                }
            } else {
                sb.append(cleaned)
            }
            if (sb.length > 400_000) sb.delete(0, sb.length - 400_000)
            if (immediate) publishLocked() else dirty = true
        }
    }

    private fun append(raw: String, immediate: Boolean = false) {
        val plain = StringBuilder()
        val flushPlain: () -> Boolean = {
            val endedWithBackspace = plain.isNotEmpty() && plain[plain.length - 1] == '\b'
            if (plain.isNotEmpty()) {
                appendPlainSegment(plain.toString(), immediate)
                plain.clear()
            }
            endedWithBackspace
        }

        var index = 0
        while (index < raw.length) {
            val esc = raw.indexOf('\u001B', index)
            if (esc < 0) {
                plain.append(raw, index, raw.length)
                break
            }
            plain.append(raw, index, esc)
            val end = escapeSequenceEnd(raw, esc)
            if (end <= esc) {
                index = esc + 1
                continue
            }
            when (eraseKindOf(raw.substring(esc, end))) {
                EraseKind.Display -> {
                    flushPlain()
                    synchronized(bufferLock) {
                        sb.clear()
                        if (immediate) publishLocked() else dirty = true
                    }
                }
                EraseKind.Line -> {
                    val afterBackspace = flushPlain()
                    if (!afterBackspace) {
                        synchronized(bufferLock) {
                            val lastNewline = sb.lastIndexOf('\n')
                            if (lastNewline >= 0) sb.delete(lastNewline + 1, sb.length) else sb.clear()
                            if (immediate) publishLocked() else dirty = true
                        }
                    }
                }
                EraseKind.None -> Unit
            }
            index = end
        }
        flushPlain()
    }


    private fun escapeSequenceEnd(s: String, esc: Int): Int {
        if (esc + 1 >= s.length) return -1
        return when (s[esc + 1]) {
            '[' -> {
                var i = esc + 2
                while (i < s.length && s[i] in ' '..'?') i++
                if (i < s.length && s[i] in '@'..'~') i + 1 else -1
            }
            ']' -> {
                var i = esc + 2
                while (i < s.length) {
                    if (s[i] == '\u0007') return i + 1
                    if (s[i] == '\u001B' && i + 1 < s.length && s[i + 1] == '\\') return i + 2
                    i++
                }
                -1
            }
            else -> esc + 2
        }
    }

    private fun eraseKindOf(seq: String): EraseKind {
        if (seq == "\u001Bc") return EraseKind.Display
        if (seq.length >= 3 && seq[1] == '[') {
            return when (seq.last()) {
                'J' -> EraseKind.Display
                'K' -> EraseKind.Line
                else -> EraseKind.None
            }
        }
        return EraseKind.None
    }


    private fun detectFetchFailure(cleanText: String) {
        if (cleanText.contains("[Mikaroot]")) return
        val lower = cleanText.lowercase()
        val hit = FETCH_FAILURE_PATTERNS.any { it in lower }
        if (!hit) return
        val now = System.currentTimeMillis()
        if (now - lastFetchWarnAt < 10_000) return
        lastFetchWarnAt = now
        _fetchFailedEvent.value = now
    }

    companion object {
        val JOB_CONTROL_WARNINGS = listOf(
            "cannot set terminal process group",
            "no job control in this shell",
            "can't access tty",
            "job control turned off",
            "can't set tty",
            "Welcome to fish",
        )

        val FETCH_FAILURE_PATTERNS = listOf(
            "failed to fetch",
            "temporary failure in name resolution",
            "temporary failure resolving",
            "could not resolve",
            "certificate verification failed",
            "network is unreachable",
            "failed to connect",
            "name or service not known",
            "hash sum mismatch",
            "release file is expired",
            "certificate has expired",
            "invalid date",
        )
    }
}

class TerminalSessionManager(
    private val getString: (Int, Array<out Any>) -> String = { _, _ -> "" },
) {
    private val _sessions = MutableStateFlow<List<TerminalSession>>(emptyList())
    val sessions: StateFlow<List<TerminalSession>> = _sessions.asStateFlow()

    private val _selectedId = MutableStateFlow<String?>(null)
    val selectedId: StateFlow<String?> = _selectedId.asStateFlow()

    val selected: TerminalSession?
        get() = _sessions.value.firstOrNull { it.id == _selectedId.value }
            ?: _sessions.value.firstOrNull()

    fun create(distroId: String, enterScript: String): TerminalSession {
        val existingForDistro = _sessions.value.count { it.distroId == distroId }
        val name = if (existingForDistro == 0) distroId else "$distroId (${existingForDistro + 1})"
        val session = TerminalSession(distroId = distroId, initialName = name, getString = getString)
        _sessions.update { it + session }
        _selectedId.value = session.id
        session.start(enterScript)
        return session
    }

    fun select(id: String) {
        if (_sessions.value.any { it.id == id }) _selectedId.value = id
    }


    fun close(id: String): String? {
        val session = _sessions.value.firstOrNull { it.id == id } ?: return null
        session.stop()
        _sessions.update { list -> list.filterNot { it.id == id } }
        if (_selectedId.value == id) {
            _selectedId.value = _sessions.value.firstOrNull()?.id
        }
        return session.distroId
    }

    fun hasOtherSessionForDistro(distroId: String, exceptId: String? = null): Boolean =
        _sessions.value.any { it.distroId == distroId && it.id != exceptId }

    fun runningCount(): Int = _sessions.value.count { it.running.value }

    fun stopAll() {
        _sessions.value.forEach { it.stop() }
        _sessions.value = emptyList()
        _selectedId.value = null
    }
}
