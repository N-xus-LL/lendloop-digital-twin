package lendloop.maps.raster.objects

import java.io.File

object MapApiKeys {
    // IntelliJ may start in the project root; Gradle run starts in assets/.
    fun read(name: String, directory: File = File(System.getProperty("user.dir")),
             environment: String? = System.getenv(name)): String {
        if (!environment.isNullOrBlank()) return environment.trim()
        val files = listOf(File(directory, ".env"), File(directory.parentFile, ".env"))
        for (file in files) {
            if (!file.isFile) continue
            for (line in file.readLines()) {
                val parts = line.trim().split("=", limit = 2)
                if (parts.size == 2 && parts[0].trim() == name) {
                    return parts[1].trim().removeSurrounding("\"").removeSurrounding("'")
                }
            }
        }
        return ""
    }
}
