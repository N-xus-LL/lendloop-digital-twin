package lendloop.maps.raster

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.InputProcessor
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.Touchable
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.ui.TextField
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.viewport.FitViewport
import com.badlogic.gdx.utils.viewport.ScreenViewport
import com.badlogic.gdx.utils.viewport.Viewport
import lendloop.core.assets.AssetDescriptors
import lendloop.core.locker.LockerLayer
import lendloop.core.ui.StageManager
import lendloop.maps.input.CameraController
import lendloop.maps.raster.dataclasses.Geolocation
import lendloop.maps.raster.dataclasses.ZoomXY
import lendloop.maps.raster.objects.Constants
import lendloop.maps.raster.objects.MapRasterTiles
import java.util.concurrent.Executors
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.ConnectException

class RasterMap : ApplicationAdapter(), InputProcessor {
    private lateinit var shapeRenderer: ShapeRenderer
    private lateinit var tiledMap: TiledMap
    private lateinit var tiledMapRenderer: OrthogonalTiledMapRenderer
    private lateinit var camera: OrthographicCamera
    private lateinit var cameraController: CameraController
    private var viewport: Viewport? = null
    private var uiViewport: Viewport? = null
    private var stageManager: StageManager? = null
    private val mapTiles = mutableListOf<Texture>()
    private val tileLoader = Executors.newSingleThreadExecutor { task ->
        Thread(task, "map-tile-preload").apply { isDaemon = true }
    }
    @Volatile private var disposed = false
    private lateinit var beginTile: ZoomXY
    private val centerGeolocation = Geolocation(46.557636388845836, 15.64567869106685)
    private val markerPosition = Vector2() // Reused per frame to avoid allocation in drawMarkers().
    private lateinit var lockerLayer: LockerLayer
    private var assetManager: AssetManager? = null
    private var batch: SpriteBatch? = null
    private var mapReady = false
    private lateinit var loadingLabel: Label

    override fun create() {
        shapeRenderer = ShapeRenderer()
        camera = OrthographicCamera().apply {
            position.set(Constants.MAP_WIDTH / 2f, Constants.MAP_HEIGHT / 2f, 0f)
            zoom = 0.75f
            update()
        }

        assetManager = AssetManager()
        assetManager!!.load(AssetDescriptors.MAP)
        assetManager!!.load(AssetDescriptors.UI_SKIN)
        assetManager!!.load("skin/uiskin.json", Skin::class.java)
        assetManager!!.finishLoading()

        batch = SpriteBatch()

        viewport = ScreenViewport(camera)
        uiViewport = ScreenViewport()

        cameraController = CameraController(camera)

        val centerTile = MapRasterTiles.getTileNumber(
            centerGeolocation.lat, centerGeolocation.lng, Constants.ZOOM
        )
        beginTile = ZoomXY(
            Constants.ZOOM,
            centerTile.x - (Constants.TILE_COLUMNS - 1) / 2,
            centerTile.y - (Constants.TILE_ROWS - 1) / 2
        )

        tiledMap = TiledMap()
        val layer = TiledMapTileLayer(
            Constants.TILE_COLUMNS, Constants.TILE_ROWS,
            MapRasterTiles.TILE_SIZE, MapRasterTiles.TILE_SIZE
        )

        tiledMap.layers.add(layer)

        tiledMapRenderer = OrthogonalTiledMapRenderer(tiledMap)

        lockerLayer = LockerLayer(shapeRenderer, "http://127.0.0.1:8080", assetManager!!, batch!!, camera)
        lockerLayer.load()

        stageManager = StageManager(Stage(uiViewport, batch), assetManager!!, lockerLayer)
        stageManager?.createStage()
        loadingLabel = Label("Nalaganje zemljevida...", assetManager!!.get("skin/uiskin.json", Skin::class.java))
        loadingLabel.setWrap(true)
        loadingLabel.setAlignment(Align.center)
        val loadingTable = Table().apply {
            setFillParent(true)
            top().padTop(110f).padLeft(24f).padRight(24f)
            touchable = Touchable.disabled
            add(loadingLabel).growX()
        }
        stageManager!!.stage.addActor(loadingTable)
        preloadTiles(layer)

        val inputMultiplexer = InputMultiplexer()

        inputMultiplexer.addProcessor(stageManager!!.stage)
        inputMultiplexer.addProcessor(this)

        Gdx.input.inputProcessor = inputMultiplexer
    }

    private fun preloadTiles(layer: TiledMapTileLayer) {
        val center = Constants.TILE_COLUMNS / 2
        Gdx.app.log("RasterMap", "Tile cache: ${MapRasterTiles.cacheDirectory}")
        tileLoader.submit {
            // Finish each square before unlocking it: no camera access to holes.
            for (radius in Constants.INITIAL_TILE_SIZE / 2..center) {
                val first = center - radius
                val last = center + radius
                for (column in first..last) {
                    for (row in first..last) {
                        // Inner tiles were already loaded in the previous square.
                        if (radius > Constants.INITIAL_TILE_SIZE / 2 &&
                            column > first && column < last && row > first && row < last) continue
                        if (disposed || Thread.currentThread().isInterrupted) return@submit
                        val path = "${beginTile.zoom}/${beginTile.x + column}/${beginTile.y + row}"
                        try {
                            val bytes = MapRasterTiles.fetchTileByteArray(path)
                            Gdx.app.postRunnable {
                                if (!disposed) addTile(layer, column, row, bytes)
                            }
                        } catch (error: Exception) {
                            // Never print exception URLs: they may contain the API key.
                            val reason = when (error) {
                                is SocketTimeoutException -> "Cas za prenos je potekel. Poskusite znova."
                                is UnknownHostException, is ConnectException -> "Povezava ni uspela. Preverite internetno povezavo."
                                is IOException -> if (error.message?.contains("https:") == true)
                                    "Prenos zemljevida ni uspel." else error.message ?: "Prenos zemljevida ni uspel."
                                else -> "Ploscice zemljevida ni mogoce naloziti."
                            }
                            Gdx.app.error("RasterMap", "Ploščica $path: $reason")
                            Gdx.app.postRunnable {
                                if (!disposed) loadingLabel.setText(
                                    if (mapReady) "$reason Prikazano je ze nalozeno obmocje."
                                    else reason
                                )
                            }
                            return@submit
                        }
                    }
                }
                // FIFO render-thread callbacks ensure all textures exist before these bounds expand.
                Gdx.app.postRunnable {
                    if (!disposed) {
                        val tileSize = MapRasterTiles.TILE_SIZE.toFloat()
                        cameraController.setLoadedBounds(
                            first * tileSize, first * tileSize,
                            (last + 1) * tileSize, (last + 1) * tileSize
                        )
                        camera.update()
                        mapReady = true
                        loadingLabel.setText(if (radius < center) "Nalaganje okolice..." else "")
                    }
                }
            }
            Gdx.app.log("RasterMap", "Preloaded ${Constants.TILE_COLUMNS * Constants.TILE_ROWS} tiles")
        }
    }

    // Only called on the render thread, where creating GPU textures is safe.
    private fun addTile(layer: TiledMapTileLayer, column: Int, row: Int, bytes: ByteArray) {
        val texture = MapRasterTiles.getTexture(bytes)
        mapTiles.add(texture)
        val cell = TiledMapTileLayer.Cell()
        cell.tile = StaticTiledMapTile(TextureRegion(texture))
        // Download coordinates count rows from the top; libGDX counts from the bottom.
        layer.setCell(column, Constants.TILE_ROWS - 1 - row, cell)
    }

    override fun render() {
        ScreenUtils.clear(0.16f, 0.18f, 0.20f, 1f)
        val delta = Gdx.graphics.deltaTime

        if (mapReady) {
            viewport?.apply()
            cameraController.update(delta)
            camera.update()
            tiledMapRenderer.setView(camera)
            tiledMapRenderer.render()
            lockerLayer.render(camera, beginTile)
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) lockerLayer.toggleAvailabilityFilter()

        uiViewport?.apply()
        stageManager?.render(delta)
    }

    override fun resize(width: Int, height: Int) {
        viewport?.update(width, height, false)
        uiViewport?.update(width, height, true)
        cameraController.clampPosition()
        camera.update()
    }

    private fun drawMarkers() {
        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.color = Color.RED
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.circle(markerPosition.x, markerPosition.y, 10f)
        shapeRenderer.end()
    }

    override fun dispose() {
        disposed = true
        tileLoader.shutdownNow()
        shapeRenderer.dispose()
        tiledMapRenderer.dispose()
        tiledMap.dispose()
        mapTiles.forEach { it.dispose() }
        batch?.dispose()
        assetManager?.dispose()
        stageManager?.dispose()
    }


    // InputProcessor

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (!mapReady) return false
        if (button != Input.Buttons.LEFT || pointer > 0) return false
        cameraController.beginDrag(screenX, screenY)
        return true
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (!mapReady) return false
        cameraController.dragTo(screenX, screenY)
        return true
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (!mapReady) return false
        if (button != Input.Buttons.LEFT || pointer > 0) return false

        if (cameraController.endDrag()) {
            // Gesture was a click, not a pan.
            val world = camera.unproject(
                Vector3(screenX.toFloat(), screenY.toFloat(), 0f)
            )
            lockerLayer.onTap(world, beginTile)
        }
        return true
    }

    override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        // Discard the endDrag() result — a canceled gesture must never count as a tap.
        cameraController.endDrag()
        return true
    }

    override fun scrolled(amountX: Float, amountY: Float): Boolean {
        if (!mapReady) return false
        if (amountY == 0f) return false
        // One notch up (amountY > 0) should zoom in, i.e. decrease camera.zoom.
        val factor = if (amountY > 0f) 1.2f else 1f / 1.2f
        cameraController.zoomAt(Gdx.input.x, Gdx.input.y, factor)
        return true
    }

    override fun mouseMoved(screenX: Int, screenY: Int): Boolean = false
    override fun keyDown(keycode: Int): Boolean = false
    override fun keyUp(keycode: Int): Boolean = false
    override fun keyTyped(character: Char): Boolean = false
}
