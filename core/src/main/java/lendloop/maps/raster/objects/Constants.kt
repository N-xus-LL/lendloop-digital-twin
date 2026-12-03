package lendloop.maps.raster.objects

import com.badlogic.gdx.Gdx

object Constants {
    // Load concentric squares: 5 x 5, 7 x 7, 9 x 9, then 11 x 11 (121 tiles).
    const val INITIAL_TILE_SIZE: Int = 5
    const val TILE_COLUMNS: Int = 11
    const val TILE_ROWS: Int = 11
    const val ZOOM: Int = 15
    const val MAP_WIDTH: Int  = MapRasterTiles.TILE_SIZE * TILE_COLUMNS
    const val MAP_HEIGHT: Int = MapRasterTiles.TILE_SIZE * TILE_ROWS
    val HUD_WIDTH: Int  = Gdx.graphics.width
    val HUD_HEIGHT: Int = Gdx.graphics.height
}
