package com.anothernop.mkroot

import com.anothernop.mkroot.data.computeTypedEdit
import org.junit.Assert.assertEquals
import org.junit.Test

class TerminalInputTest {
    @Test
    fun typingAtEndInsertsOnlyNewText() {
        assertEquals(com.anothernop.mkroot.data.TypedEdit(0, "c"), computeTypedEdit("ab", "abc"))
        assertEquals(com.anothernop.mkroot.data.TypedEdit(0, "ls -la"), computeTypedEdit("", "ls -la"))
    }

    @Test
    fun backspaceDeletesOnlyRemovedText() {
        assertEquals(com.anothernop.mkroot.data.TypedEdit(1, ""), computeTypedEdit("abc", "ab"))
        assertEquals(com.anothernop.mkroot.data.TypedEdit(3, ""), computeTypedEdit("abc", ""))
    }

    @Test
    fun middleReplacementUsesPrefixAndSuffix() {
        assertEquals(com.anothernop.mkroot.data.TypedEdit(0, ""), computeTypedEdit("aXc", "aXc"))
        assertEquals(com.anothernop.mkroot.data.TypedEdit(1, "Y"), computeTypedEdit("abc", "aYc"))
    }
}
