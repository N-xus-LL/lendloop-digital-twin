package lendloop.core.ui

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.ui.TextField
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import lendloop.core.locker.LockerLayer

class StageManager(val stage: Stage, val assetManager: AssetManager, val lockerLayer: LockerLayer) {
    private lateinit var uiSkin: Skin

    private lateinit var toolbar: Table
    private lateinit var infoPanel: Table
    private lateinit var title: Label
    private lateinit var description: Label

    var isInfoVisible = false

    fun createStage() {
        uiSkin = assetManager.get("skin/uiskin.json", Skin::class.java)

        val root = Table()
        root.setFillParent(true);
        root.top()
        stage.addActor(root);

        //root.setDebug(true);

        toolbar = Table()
        toolbar.background = uiSkin.getDrawable("default-window")

        val searchField = TextField("", uiSkin)
        val filterButton = TextButton("Filter", uiSkin)

        filterButton.addListener(object : ChangeListener() {
            override fun changed(
                event: ChangeEvent?,
                actor: Actor?
            ) {
                lockerLayer.toggleAvailabilityFilter()
            }
        })

        toolbar.add(searchField)
            .width(250f)
            .pad(8f)

        toolbar.add(filterButton)
            .pad(8f)

        root.add(toolbar)
            .growX()
            .height(60f)
            .top()

        root.row()

        infoPanel = Table(uiSkin)
        infoPanel.background = uiSkin.getDrawable("default-window")

        title = Label("Podrobnosti postaje", uiSkin)
        description = Label("Izberite postajo na zemljevidu.", uiSkin)

        infoPanel.add(title).left().pad(10f)
        infoPanel.row()
        infoPanel.add(description).left().pad(10f)

        root.add(infoPanel)
            .width(300f)
            .expand()
            .right()
            .growY()

        infoPanel.isVisible = isInfoVisible

        lockerLayer.onStationSelected = { locker ->
            enableInfoPanel(locker.stationName)
        }
        lockerLayer.onStationDeselected = {
            disableInfoPanel()
        }
    }

    fun render(delta: Float) {
        stage.act(delta)
        stage.draw()
    }

    fun enableInfoPanel(desc: String) {
        description.setText(desc)
        isInfoVisible = true
        infoPanel.isVisible = isInfoVisible
    }

    fun disableInfoPanel() {
        if (isInfoVisible) {
            isInfoVisible = false
            infoPanel.isVisible = isInfoVisible
        }
    }

    fun dispose() {
        uiSkin.dispose()
        stage.dispose()
    }
}
