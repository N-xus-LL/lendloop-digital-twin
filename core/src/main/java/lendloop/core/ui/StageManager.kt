package lendloop.core.ui

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Cell
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable
import lendloop.core.assets.AssetDescriptors
import lendloop.core.assets.RegionNames
import lendloop.core.locker.LockerLayer
import lendloop.core.locker.LockerStation

class StageManager(val stage: Stage, val assetManager: AssetManager, val lockerLayer: LockerLayer) {
    private lateinit var skin: Skin
    private lateinit var cardBackground: NinePatchDrawable
    private lateinit var infoPanel: Table
    private lateinit var title: Label
    private lateinit var address: Label
    private lateinit var availability: Label
    private lateinit var stationCount: Label
    private lateinit var filterButton: TextButton
    private lateinit var navigationHelp: Table
    private lateinit var navigationHelpCell: Cell<Table>
    private val muted = Color.valueOf("B5C0C9")
    private val green = Color.valueOf("8DDDAB")

    var isInfoVisible = false
        private set

    fun createStage() {
        skin = assetManager.get("skin/uiskin.json", Skin::class.java)
        // Keep the existing skin, but reduce its 20 px title strip to 7 px.
        val patch = NinePatch(skin.getPatch("default-window"))
        patch.scale(1f, 0.35f)
        cardBackground = NinePatchDrawable(patch)
        val root = Table().apply { setFillParent(true); pad(16f) }
        stage.addActor(root)
        root.add(createToolbar()).growX()
        root.row()
        infoPanel = createInfoPanel()
        root.add(infoPanel).width(300f).expand().right().top().padTop(12f)
        infoPanel.isVisible = false
        root.row()

        val footer = Table()
        footer.add(createLegend()).left()
        footer.add().expandX()
        navigationHelp = card().apply {
            add(label("Premik: WASD / puscice / vlecenje", muted)).left()
            row()
            add(label("Povecava: kolescek ali + / -", muted)).left().padTop(4f)
        }
        navigationHelpCell = footer.add(navigationHelp).right()
        root.add(footer).growX().padTop(12f)
        lockerLayer.onStationSelected = { showStation(it) }
        lockerLayer.onStationDeselected = { disableInfoPanel() }
    }

    private fun createToolbar(): Table {
        val toolbar = card()
        val branding = Table()
        branding.add(label("LendLoop", green).apply { setFontScale(1.3f) }).left()
        branding.row()
        branding.add(label("Zemljevid postaj", muted)).left().padTop(4f)
        toolbar.add(branding).left().padRight(24f)
        stationCount = label("Prikazane postaje: 0", muted)
        toolbar.add(stationCount).expandX().left().padRight(16f)

        // A separate style avoids changing other buttons with the filter state.
        val style = TextButton.TextButtonStyle(skin.get(TextButton.TextButtonStyle::class.java))
        filterButton = TextButton("Samo proste: IZKLOP", style)
        filterButton.addListener(object : ChangeListener() {
            override fun changed(event: ChangeEvent?, actor: Actor?) {
                lockerLayer.toggleAvailabilityFilter()
            }
        })
        toolbar.add(filterButton).width(210f).height(42f)
        return toolbar
    }

    private fun createInfoPanel(): Table {
        val panel = card()
        panel.add(label("PODROBNOSTI POSTAJE", muted)).left().expandX()
        val close = TextButton("X", skin)
        close.addListener(object : ChangeListener() {
            override fun changed(event: ChangeEvent?, actor: Actor?) { disableInfoPanel() }
        })
        panel.add(close).size(28f)
        panel.row()
        title = label("").apply { setWrap(true); setFontScale(1.15f) }
        panel.add(title).colspan(2).width(268f).left().padTop(16f)
        panel.row()
        address = label("", muted).apply { setWrap(true) }
        panel.add(address).colspan(2).width(268f).left().padTop(8f)
        panel.row()
        panel.add(label("RAZPOLOZLJIVOST", muted)).colspan(2).left().padTop(22f)
        panel.row()
        availability = label("", green).apply { setWrap(true) }
        panel.add(availability).colspan(2).width(268f).left().padTop(8f).padBottom(4f)
        return panel
    }

    private fun createLegend(): Table {
        val legend = card()
        val atlas: TextureAtlas = requireNotNull(assetManager.get(AssetDescriptors.MAP))
        val entries = listOf(
            RegionNames.ICON_GREEN to "Prosto",
            RegionNames.ICON_ORANGE to "Delno prosto",
            RegionNames.ICON_RED to "Zasedeno",
            RegionNames.ICON_BLACK to "Brez omaric"
        )
        for ((icon, text) in entries) {
            legend.add(Image(atlas.findRegion(icon))).size(13f, 22f).padRight(7f)
            legend.add(label(text, muted)).padRight(14f)
        }
        return legend
    }

    private fun card(): Table = Table(skin).apply {
        background = cardBackground
        pad(16f)
    }

    private fun label(text: String, color: Color = Color.WHITE): Label = Label(text, skin).apply {
        this.color = color
    }

    private fun showStation(station: LockerStation) {
        title.setText(station.stationName)
        address.setText(station.address)
        availability.setText("${station.availableCount} / ${station.lockerCount} prostih omaric")
        availability.color = if (station.availableCount > 0) green else Color.valueOf("F39C93")
        isInfoVisible = true
        infoPanel.isVisible = true
    }

    fun render(delta: Float) {
        stationCount.setText("Prikazane postaje: ${lockerLayer.stations.size}")
        val active = lockerLayer.isAvailabilityFilterActive
        filterButton.setText(if (active) "Samo proste: VKLOP" else "Samo proste: IZKLOP")
        filterButton.style.fontColor = if (active) green else Color.WHITE
        val help = if (stage.width >= 1100f) navigationHelp else null
        if (navigationHelpCell.actor !== help) navigationHelpCell.setActor(help)
        stage.act(delta)
        stage.draw()
    }

    fun disableInfoPanel() {
        isInfoVisible = false
        infoPanel.isVisible = false
    }

    fun dispose() {
        // AssetManager owns the skin; do not dispose it twice.
        stage.dispose()
    }
}
