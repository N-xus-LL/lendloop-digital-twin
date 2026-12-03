package lendloop.core.assets

import com.badlogic.gdx.assets.AssetDescriptor
import com.badlogic.gdx.assets.loaders.ParticleEffectLoader.ParticleEffectParameter
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.ParticleEffect
import com.badlogic.gdx.graphics.g2d.TextureAtlas

class AssetDescriptors private constructor() {
    companion object {
        val MAP: AssetDescriptor<TextureAtlas?> =
            AssetDescriptor<TextureAtlas?>(AssetPaths.MAP, TextureAtlas::class.java)

        val UI_SKIN: AssetDescriptor<TextureAtlas?> =
            AssetDescriptor<TextureAtlas?>(AssetPaths.UI_SKIN, TextureAtlas::class.java)
    }
}
