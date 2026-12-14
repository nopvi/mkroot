package com.anothernop.mkroot

import com.anothernop.mkroot.data.DistroCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DistroCatalogTest {
    @Test
    fun catalogHasMainTermuxDistros() {
        val ids = DistroCatalog.all.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf("debian", "ubuntu", "alpine", "archlinux", "fedora", "void", "manjaro")))
    }

    @Test
    fun everySourceHasHttpsAndSha() {
        for (d in DistroCatalog.all) {
            for ((arch, s) in d.sources) {
                assertTrue("$arch url", s.url.startsWith("https://"))
                assertEquals("sha $arch", 64, s.sha256.length)
                assertTrue("sha hex $arch", s.sha256.all { it in '0'..'9' || it in 'a'..'f' })
                if (s.fallbackUrl != null) {
                    assertTrue(s.fallbackUrl.startsWith("https://"))
                    assertEquals(64, (s.fallbackSha256 ?: "").length)
                }
            }
        }
    }

    @Test
    fun securityDistrosExist() {
        val ids = DistroCatalog.all.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf("parrot", "blackarch")))
        assertNotNull(DistroCatalog.byId("parrot")!!.sourceFor("aarch64"))
        assertNotNull(DistroCatalog.byId("parrot")!!.sourceFor("x86_64"))
        assertNotNull(DistroCatalog.byId("blackarch")!!.sourceFor("aarch64"))
    }

    @Test
    fun debianAarch64Exists() {
        val d = DistroCatalog.byId("debian")
        assertNotNull(d)
        assertNotNull(d!!.sourceFor("aarch64"))
    }
}
