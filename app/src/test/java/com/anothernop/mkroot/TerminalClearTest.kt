package com.anothernop.mkroot

import com.anothernop.mkroot.data.TerminalSession
import org.junit.Assert.assertEquals
import org.junit.Test

class TerminalClearTest {

    @Test
    fun clearSequenceErasesPreviousText() {
        val session = TerminalSession(distroId = "debian", initialName = "debian")
        session.appendLocal("baris lama 1\nbaris lama 2\n")
        session.appendLocal("\u001B[H\u001B[2J\u001B[3Jroot@debian:~# ")
        assertEquals("root@debian:~# ", session.output.value)
    }

    @Test
    fun eraseBelowSequenceAlsoClears() {
        val session = TerminalSession(distroId = "alpine", initialName = "alpine")
        session.appendLocal("semua teks lama\n")
        session.appendLocal("\u001B[H\u001B[J~# ")
        assertEquals("~# ", session.output.value)
    }

    @Test
    fun eraseLineRemovesOnlyCurrentLine() {
        val session = TerminalSession(distroId = "ubuntu", initialName = "ubuntu")
        session.appendLocal("baris pertama\nbaris kedua")
        session.appendLocal("\u001B[2Kbaris baru\n")
        assertEquals("baris pertama\nbaris baru\n", session.output.value)
    }

    @Test
    fun interactiveShellJobControlWarningsAreFilteredButPromptRemains() {
        val session = TerminalSession(distroId = "debian", initialName = "debian")
        session.appendLocal("bash: cannot set terminal process group (4242): Inappropriate ioctl for device\n")
        session.appendLocal("bash: no job control in this shell\n")
        session.appendLocal("root@phone:~# ")
        assertEquals("root@phone:~# ", session.output.value)
        session.appendLocal("su - bob\nbob@phone:~\$ ")
        assertEquals("root@phone:~# su - bob\nbob@phone:~\$ ", session.output.value)
    }

    @Test
    fun shellBackspaceEchoDeletesOneCharOnly() {
        val session = TerminalSession(distroId = "debian", initialName = "debian")
        session.appendLocal("root@debian:~# clear")
        session.appendLocal("\b\u001B[K")
        assertEquals("root@debian:~# clea", session.output.value)
        session.appendLocal("\b\u001B[K")
        assertEquals("root@debian:~# cle", session.output.value)
    }

    @Test
    fun normalOutputStillAppends() {
        val session = TerminalSession(distroId = "debian", initialName = "debian")
        session.appendLocal("halo ")
        session.appendLocal("dunia\n")
        assertEquals("halo dunia\n", session.output.value)
    }
}
