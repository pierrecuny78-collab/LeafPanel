package com.leafvibe.leafpanel
import org.junit.Assert.*
import org.junit.Test
class LogicTest {
    @Test fun catalogueBlocs() {
        assertEquals(21, BLOCK_CATALOG.size)
        assertEquals(BLOCK_CATALOG.size, BLOCK_CATALOG.map { it.id }.distinct().size)
        assertTrue(DEFAULT_BLOCKS.all { id -> BLOCK_CATALOG.any { it.id == id } })
        assertTrue("clock" in DEFAULT_BLOCKS && "library" in DEFAULT_BLOCKS)
        for ((_, preset) in PANEL_PRESETS)
            assertTrue(preset.all { id -> BLOCK_CATALOG.any { it.id == id } })
    }
    @Test fun depotsLeaf() {
        assertEquals(25, LEAF_REPOS.size)
        assertTrue("LeafPanel" in LEAF_REPOS)
        assertEquals(LEAF_REPOS.size, LEAF_REPOS.distinct().size)
        for (repo in listOf("LeafAlarm", "LeafAnecdote", "LeafGeometry", "LeafConvert",
            "LeafPinterestRecovery", "LeafLauncherOS", "LeafLock"))
            assertTrue(repo in LEAF_REPOS)
    }
}
