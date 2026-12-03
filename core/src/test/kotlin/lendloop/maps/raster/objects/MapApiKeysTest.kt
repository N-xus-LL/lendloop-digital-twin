package lendloop.maps.raster.objects

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MapApiKeysTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun readsFromProjectRootWithoutExposingTheKey() {
        File(folder.root, ".env").writeText("# comment\nGEOAPIFY_API_KEY=\"test-value\"\n")
        assertEquals("test-value", MapApiKeys.read("GEOAPIFY_API_KEY", folder.root, null))
    }

    @Test fun readsFromParentWhenLaunchedInAssets() {
        val assets = folder.newFolder("assets")
        File(folder.root, ".env").writeText("GEOAPIFY_API_KEY='test-value'")
        assertEquals("test-value", MapApiKeys.read("GEOAPIFY_API_KEY", assets, null))
    }

    @Test fun environmentTakesPriority() {
        File(folder.root, ".env").writeText("GEOAPIFY_API_KEY=file-value")
        assertEquals("environment-value", MapApiKeys.read("GEOAPIFY_API_KEY", folder.root, "environment-value"))
    }

    @Test fun missingKeyDoesNotInventCredentials() {
        assertEquals("", MapApiKeys.read("GEOAPIFY_API_KEY", folder.root, null))
    }
}
