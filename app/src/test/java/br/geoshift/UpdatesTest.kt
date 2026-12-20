package br.geoshift

import org.junit.Test
import org.junit.Assert.*

class UpdatesTest {
    @Test fun detectsUpgrades() {
        assertTrue(Updates.newer("v1.0.10","1.0.9"))
        assertTrue(Updates.newer("1.1.0","1.0.99"))
        assertTrue(Updates.newer("2.0.0","1.99.99"))
    }
    @Test fun rejectsOtherTags() {
        listOf("1.0.2","v1.0.1","v2.0.0-beta","latest","1.0","https://example.org").forEach {
            assertFalse(Updates.newer(it,"1.0.2"))
        }
    }
}
