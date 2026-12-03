package lendloop.maps.raster.objects

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Persistent cache. Only complete, validated images become cache entries. */
class TileCache(
    private val directory: File,
    private val download: (String) -> ByteArray,
    private val validate: (ByteArray) -> Boolean
) {
    @Synchronized
    fun get(path: String): ByteArray {
        require(Regex("\\d+/\\d+/\\d+").matches(path))
        val target = File(directory, "$path.tile")
        if (target.isFile) {
            val cached = try { target.readBytes() } catch (_: IOException) { null }
            if (cached != null && validate(cached)) return cached
        }

        val bytes = download(path)
        if (!validate(bytes)) throw IOException("Invalid map tile: $path")
        Files.createDirectories(target.parentFile.toPath())
        val temporary = Files.createTempFile(target.parentFile.toPath(), "tile-", ".tmp")
        try {
            Files.write(temporary, bytes)
            Files.move(temporary, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
        return bytes
    }
}
