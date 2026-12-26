package com.librebuds.libredial

import org.junit.Assert.assertEquals
import org.junit.Test

class TileJsonTest {
    private val tiles = Method.entries.mapIndexed { i, m -> Tile(i.toLong(), "Żaneta \"$i\"", "content://x/$i", "+48 50$i", m) }

    @Test fun roundTrip() = assertEquals(tiles, TileJson.decode(TileJson.encode(tiles)))
    @Test fun unknownMethodIsSkipped() =
        assertEquals(tiles.drop(1), TileJson.decode(TileJson.encode(tiles).replace("\"PHONE\"", "\"FAX\"")))
    @Test fun mergeSkipsDuplicatesAndKeepsIdsUnique() {
        val merged = TileJson.merge(tiles.take(2), tiles.map { it.copy(id = 1) })
        assertEquals(tiles.map { it.copy(id = 0) }, merged.map { it.copy(id = 0) })
        assertEquals(merged.size, merged.map { it.id }.toSet().size)
    }
    @Test fun photoSurvivesSaveButNotImport() {
        val own = tiles.first().copy(photo = 7)
        assertEquals(listOf(own), TileJson.decode(TileJson.encode(listOf(own))))
        assertEquals(listOf(own), TileJson.merge(listOf(own), listOf(own.copy(id = 99, photo = 0))))
        assertEquals(0L, TileJson.merge(emptyList(), listOf(own)).single().photo)
    }
    @Test fun readsTilesSavedByVersion1() = assertEquals(tiles, TileJson.decode(TileJson.encode(tiles).replace(",\"photo\":0", "")))
}
