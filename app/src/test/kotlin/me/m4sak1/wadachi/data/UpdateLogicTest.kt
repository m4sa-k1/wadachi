package me.m4sak1.wadachi.data

import me.m4sak1.wadachi.data.update.UpdateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {
    @Test fun compare() {
        assertTrue(UpdateLogic.isNewer("v1.0.1", "1.0.0"))
        assertTrue(UpdateLogic.isNewer("v1.10.0", "1.9.9"))
        assertTrue(UpdateLogic.isNewer("2.0", "1.9.9"))
        assertFalse(UpdateLogic.isNewer("v1.0.0", "1.0.0"))
        assertFalse(UpdateLogic.isNewer("v1.0", "1.0.0"))
        assertFalse(UpdateLogic.isNewer("v0.9.0", "1.0.0"))
        assertFalse(UpdateLogic.isNewer("latest", "1.0.0"))
        // ハイフン付きは、その版より前の試験版
        assertTrue(UpdateLogic.isNewer("v0.1.0", "0.1.0-11"))
        assertFalse(UpdateLogic.isNewer("v0.1.0-11", "0.1.0"))
        assertTrue(UpdateLogic.isNewer("v0.1.0-11", "0.1.0-2"))
        assertFalse(UpdateLogic.isNewer("v0.1.0-2", "0.1.0-11"))
        assertTrue(UpdateLogic.isNewer("v0.1.1", "0.1.0"))
        assertFalse(UpdateLogic.isNewer("v0.1.0", "0.1.0"))
    }

    @Test fun release() {
        val r = UpdateLogic.parseRelease("""{"tag_name":"v1.2.0","html_url":"https://github.com/m4sa-k1/wadachi/releases/tag/v1.2.0","draft":false,"prerelease":false}""")
        assertEquals("v1.2.0", r?.version)
        assertNull(UpdateLogic.parseRelease("""{"tag_name":"v2","html_url":"x","prerelease":true}"""))
        assertNull(UpdateLogic.parseRelease("broken"))
    }
}
