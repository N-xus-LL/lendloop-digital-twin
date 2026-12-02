package lendloop.core.locker

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import lendloop.core.assets.AssetDescriptors
import lendloop.maps.raster.dataclasses.ZoomXY
import lendloop.maps.raster.objects.MapRasterTiles

class LockerMarkerRenderer(private val shapes: ShapeRenderer, assetManager: AssetManager, private val batch: SpriteBatch, private val camera: OrthographicCamera) {

    var stations: List<LockerStation> = emptyList()
    private set

    private val mapAtlas: TextureAtlas? = assetManager.get(AssetDescriptors.MAP)

    fun setStations(newStations: List<LockerStation>?) {
        stations = newStations ?: emptyList()
    }

    fun render(beginTile: ZoomXY) {
        if (stations.isEmpty()) return

        batch.projectionMatrix = camera.combined
        batch.begin()
        for (s in stations) {
            val pos = MapRasterTiles.getPixelPosition(
                s.latitude, s.longitude, beginTile.x, beginTile.y
            )
            batch.draw(
                mapAtlas!!.findRegion(s.status.regionName), pos.x, pos.y,
                (25f + s.lockerCount.coerceAtMost(10) * 25f * 0.1f) * camera.zoom,
                (41f + s.lockerCount.coerceAtMost(10) * 41f * 0.1f) * camera.zoom
            )
        }

        batch.end()
    }
}
