package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import nieboczek.lifestolen.gui.Fonts.fontSmall
import nieboczek.lifestolen.gui.render.Icon
import nieboczek.lifestolen.gui.render.Icons
import nieboczek.lifestolen.gui.render.roundedRect
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT_SOFT
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_SMALL_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_MUTED
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_PRIMARY
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_SECONDARY
import nieboczek.lifestolen.gui.widget.ScreenState.lerpColor

enum class SidebarTab(val label: String, val icon: Icon) {
    COMBAT("Combat", Icon.COMBAT),
    MOVEMENT("Movement", Icon.MOVEMENT),
    VISUALS("Visuals", Icon.VISUALS),
    FAVOURITES("Favourites", Icon.STAR),
}

class SidebarItemWidget(val tab: SidebarTab, private val onClick: () -> Unit) : Widget(), Hoverable, Clickable {
    override var hovered = false
    override var hoverProgress = 0f

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) onClick()
        return Clickable.Action.NONE
    }

    fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int, selected: Boolean) {
        bounds = Bounds(x, y, width, height)
        val stroke = ScreenState.strokeWidth()

        val fill = when {
            selected -> ScreenState.withAlpha(ACCENT, 0.15f + 0.05f * hoverProgress)
            hoverProgress > 0f -> ScreenState.withAlpha(0xFFFFFFFF.toInt(), 0.045f * hoverProgress)
            else -> 0
        }
        val outline = if (selected) ScreenState.withAlpha(ACCENT, 0.30f) else 0
        if (fill != 0 || outline != 0) {
            graphics.roundedRect(x, y, width, height, fill, outline, if (outline != 0) stroke else 0, 7f)
        }

        val iconColor = when {
            selected -> ACCENT_SOFT
            else -> lerpColor(TEXT_MUTED, TEXT_SECONDARY, hoverProgress)
        }
        Icons.draw(graphics, tab.icon, x + 10, y + (height - 11) / 2, 11, iconColor)

        val textColor = when {
            selected -> TEXT_PRIMARY
            else -> lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, hoverProgress)
        }
        graphics.text(fontSmall, tab.label, x + 29, y + (height - FONT_SMALL_HEIGHT) / 2, textColor, false)
    }
}
