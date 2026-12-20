package com.leafvibe.leafpanel
import org.junit.Assert.*
import org.junit.Test
class LogicTest {
    @Test fun catalogueBlocs() {
        assertEquals(13, BLOCK_CATALOG.size)
        assertEquals(BLOCK_CATALOG.size, BLOCK_CATALOG.map { it.id }.distinct().size)
        assertTrue(DEFAULT_BLOCKS.all { id -> BLOCK_CATALOG.any { it.id == id } })
        assertTrue("clock" in DEFAULT_BLOCKS && "library" in DEFAULT_BLOCKS)
    }
    @Test fun depotsLeaf() {
        assertTrue("LeafPanel" in LEAF_REPOS)
        assertEquals(LEAF_REPOS.size, LEAF_REPOS.distinct().size)
    }
}
