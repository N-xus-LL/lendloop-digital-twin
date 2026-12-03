package lendloop.maps.input

import com.badlogic.gdx.graphics.OrthographicCamera
import org.junit.Assert.*
import org.junit.Test

class CameraControllerTest {
    private fun controller(camera: OrthographicCamera) = CameraController(
        camera, worldWidth = 5632f, worldHeight = 5632f, clickDragThresholdPx = 8f
    )

    @Test fun cameraCannotLeaveTheLoadedSquare() {
        val camera = OrthographicCamera().apply {
            viewportWidth = 1000f
            viewportHeight = 800f
            zoom = 0.75f
        }
        val controller = controller(camera)
        controller.setLoadedBounds(1536f, 1536f, 4096f, 4096f)
        for (x in listOf(-10000f, 10000f)) {
            for (y in listOf(-10000f, 10000f)) {
                camera.position.set(x, y, 0f)
                controller.clampPosition()
                assertViewportInside(camera, 1536f, 4096f)
            }
        }
    }

    @Test fun expandingTheLoadedAreaDoesNotMoveTheView() {
        val camera = OrthographicCamera().apply {
            viewportWidth = 900f
            viewportHeight = 900f
            zoom = 0.75f
            position.set(2816f, 2816f, 0f)
        }
        val controller = controller(camera)
        controller.setLoadedBounds(1536f, 1536f, 4096f, 4096f)
        controller.setLoadedBounds(0f, 0f, 5632f, 5632f)
        assertEquals(2816f, camera.position.x, 0f)
        assertEquals(2816f, camera.position.y, 0f)
        assertEquals(0.75f, camera.zoom, 0f)
    }

    @Test fun resizingAndZoomingOutCannotExposeUnloadedTiles() {
        val camera = OrthographicCamera().apply {
            viewportWidth = 10000f
            viewportHeight = 8000f
            zoom = 10f
            position.set(-10000f, 10000f, 0f)
        }
        val controller = controller(camera)
        controller.setLoadedBounds(1536f, 1536f, 4096f, 4096f)
        assertTrue(camera.zoom < 0.4f)
        assertViewportInside(camera, 1536f, 4096f)
    }

    @Test fun squareWindowAllowsTheSameTravelOnBothAxes() {
        val camera = OrthographicCamera().apply {
            viewportWidth = 900f
            viewportHeight = 900f
            zoom = 0.75f
            position.set(10000f, 10000f, 0f)
        }
        controller(camera).clampPosition()
        assertEquals(camera.position.x, camera.position.y, 0f)
        assertViewportInside(camera, 0f, 5632f)
    }

    private fun assertViewportInside(camera: OrthographicCamera, low: Float, high: Float) {
        val halfWidth = camera.viewportWidth * camera.zoom / 2f
        val halfHeight = camera.viewportHeight * camera.zoom / 2f
        assertTrue(camera.position.x - halfWidth >= low - 0.001f)
        assertTrue(camera.position.y - halfHeight >= low - 0.001f)
        assertTrue(camera.position.x + halfWidth <= high + 0.001f)
        assertTrue(camera.position.y + halfHeight <= high + 0.001f)
    }
}
