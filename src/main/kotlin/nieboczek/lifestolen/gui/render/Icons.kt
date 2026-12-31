package nieboczek.lifestolen.gui.render

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.resources.Identifier
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.gui.friedsvg.FriedSvg
import nieboczek.lifestolen.gui.friedsvg.blitPixel

enum class Icon(val file: String) {
    LOGO("logo"),
    COMBAT("combat"),
    MOVEMENT("movement"),
    VISUALS("visuals"),
    STAR("star"),
    SEARCH("search"),
    CHEVRON_RIGHT("chevron-right"),
    CHEVRON_DOWN("chevron-down"),
    MODULE("module"),
    CUBE("cube"),
    SLIDERS("sliders"),
    TOGGLE("toggle"),
    SELECT("select"),
    PALETTE("palette"),
    KEYBOARD("keyboard"),
}

object Icons {
    private val textures = arrayOfNulls<Identifier>(Icon.entries.size)

    init {
        for (icon in Icon.entries) {
            val handle = FriedSvg.loadSvg(Lifestolen.identifier("svg/${icon.file}.svg"))
            FriedSvg.getTextureAsync(handle, 64, 64).thenAccept { textures[icon.ordinal] = it }
        }
    }

    fun warmUp() = Unit

    fun draw(graphics: GuiGraphicsExtractor, icon: Icon, x: Int, y: Int, size: Int, color: Int) {
        val texture = textures[icon.ordinal] ?: return
        graphics.blitPixel(texture, x, y, size, size, color)
    }
}
