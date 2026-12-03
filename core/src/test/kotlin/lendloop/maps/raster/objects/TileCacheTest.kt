package lendloop.maps.raster.objects

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class TileCacheTest {
    @get:Rule val folder = TemporaryFolder()
    private val image = byteArrayOf(1, 2, 3)

    @Test fun cacheSurvivesRestartWithoutNetwork() {
        var requests = 0
        val cache = TileCache(folder.root, { requests++; image }, { it.contentEquals(image) })
        assertArrayEquals(image, cache.get("15/17806/11583"))
        assertArrayEquals(image, cache.get("15/17806/11583"))
        val restarted = TileCache(folder.root, { error("Network must not be used") }, { it.contentEquals(image) })
        assertArrayEquals(image, restarted.get("15/17806/11583"))
        assertEquals(1, requests)
    }

    @Test fun corruptCacheIsReplaced() {
        val target = File(folder.root, "15/1/2.tile")
        target.parentFile.mkdirs()
        target.writeBytes(byteArrayOf(0))
        var requests = 0
        val cache = TileCache(folder.root, { requests++; image }, { it.contentEquals(image) })
        assertArrayEquals(image, cache.get("15/1/2"))
        assertArrayEquals(image, target.readBytes())
        assertEquals(1, requests)
    }

    @Test fun invalidResponseIsNotCached() {
        val cache = TileCache(folder.root, { byteArrayOf(0) }, { it.contentEquals(image) })
        try {
            cache.get("15/1/2")
            fail("Expected an invalid tile to fail")
        } catch (_: IOException) { }
        assertFalse(File(folder.root, "15/1/2.tile").exists())
    }

    @Test fun missingTileFailsOfflineWithoutDamagingCachedTiles() {
        TileCache(folder.root, { image }, { true }).get("15/1/2")
        val offline = TileCache(folder.root, { throw IOException("Offline") }, { true })
        try {
            offline.get("15/1/3")
            fail("Expected network failure")
        } catch (_: IOException) { }
        assertArrayEquals(image, offline.get("15/1/2"))
        assertFalse(File(folder.root, "15/1/3.tile").exists())
    }
}
