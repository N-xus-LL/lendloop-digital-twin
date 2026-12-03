package lendloop.core.locker

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import lendloop.core.assets.RegionNames

enum class LockerStatus(var regionName: String) {
    AVAILABLE           (RegionNames.ICON_GREEN),
    PARTIALLY_AVAILABLE (RegionNames.ICON_ORANGE),
    FULL                (RegionNames.ICON_RED),
    EMPTY               (RegionNames.ICON_BLACK);
}
