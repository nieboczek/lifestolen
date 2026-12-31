package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import nieboczek.lifestolen.config.KeybindSetting
import nieboczek.lifestolen.gui.Fonts.font
import nieboczek.lifestolen.gui.Fonts.fontSmall
import nieboczek.lifestolen.gui.render.Icon
import nieboczek.lifestolen.gui.render.Icons
import nieboczek.lifestolen.gui.render.roundedRect
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT_SOFT
import nieboczek.lifestolen.gui.widget.ScreenState.CARD_BORDER
import nieboczek.lifestolen.gui.widget.ScreenState.CARD_BORDER_ACTIVE
import nieboczek.lifestolen.gui.widget.ScreenState.CARD_FILL
import nieboczek.lifestolen.gui.widget.ScreenState.CARD_FILL_HOVER
import nieboczek.lifestolen.gui.widget.ScreenState.STAR_ACTIVE
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_MUTED
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_PRIMARY
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_SECONDARY
import nieboczek.lifestolen.gui.widget.ScreenState.TRACK_COLOR
import nieboczek.lifestolen.gui.widget.ScreenState.lerpColor
import nieboczek.lifestolen.module.Module

class ModuleWidget(val live: Module, val settings: List<SettingWidget<*>>) : Widget(), Hoverable {
    companion object {
        const val COLLAPSED_HEIGHT = 48
        private const val CONTENT_TOP_PADDING = 2
        private const val CONTENT_BOTTOM_PADDING = 8
        private const val SETTING_GAP = 6
        private const val EMPTY_CONTENT_HEIGHT = 18
        private val TABS = listOf("General", "Keybind")
    }

    override var hovered = false
    override var hoverProgress = 0f

    var expanded = true
    var expandProgress = 1f
    var enabledProgress = if (live.isEnabled()) 1f else 0f
    var selectedTab = 0
    var favourite = false
    var onFavouriteChanged: ((Boolean) -> Unit)? = null

    private val generalSettings = settings.filterNot { it.live is KeybindSetting }
    private val keybindSettings = settings.filter { it.live is KeybindSetting }

    private val headerClick = ClickableWidget { button ->
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            expanded = !expanded
            if (!expanded) closePopups()
        }
        Clickable.Action.NONE
    }

    private val generalTabClick = HoverButtonWidget {
        selectedTab = 0
        expanded = true
        closePopups()
    }

    private val keybindTabClick = HoverButtonWidget {
        selectedTab = 1
        expanded = true
        closePopups()
    }

    private val starClick = HoverButtonWidget {
        favourite = !favourite
        onFavouriteChanged?.invoke(favourite)
    }

    private val toggleClick = HoverButtonWidget { live.toggle() }

    private val tabButtons = listOf(generalTabClick, keybindTabClick)

    init {
        clipToContent = true
    }

    fun closePopups() {
        settings.filterIsInstance<EnumSettingWidget<*>>().forEach { it.close() }
    }

    private fun activeSettings(): List<SettingWidget<*>> =
        if (selectedTab == 0) generalSettings else keybindSettings

    private fun contentHeight(states: List<SettingWidget<*>>): Int {
        if (states.isEmpty()) return EMPTY_CONTENT_HEIGHT
        val itemsHeight = states.sumOf { it.calculateHeight() }
        return CONTENT_TOP_PADDING + itemsHeight + (SETTING_GAP * (states.size - 1)) + CONTENT_BOTTOM_PADDING
    }

    fun currentHeight(): Int {
        val states = activeSettings()
        return COLLAPSED_HEIGHT + (contentHeight(states) * expandProgress).toInt()
    }

    fun render(
        graphics: GuiGraphicsExtractor,
        x: Int,
        y: Int,
        width: Int,
    ): List<EnumSettingWidget<*>> {
        val states = activeSettings()
        val expandedHeight = (contentHeight(states) * expandProgress).toInt()
        val totalHeight = COLLAPSED_HEIGHT + expandedHeight
        val stroke = ScreenState.strokeWidth()
        bounds = Bounds(x, y, width, totalHeight)

        val fill = lerpColor(CARD_FILL, CARD_FILL_HOVER, hoverProgress)
        val borderBase = lerpColor(CARD_BORDER, CARD_BORDER_ACTIVE, enabledProgress * 0.55f)
        val border = lerpColor(borderBase, CARD_BORDER_ACTIVE, hoverProgress)
        graphics.roundedRect(x, y, width, totalHeight, fill, border, stroke, 10f)

        // Title row
        Icons.draw(graphics, Icon.MODULE, x + 12, y + 12, 12, ACCENT_SOFT)
        graphics.text(font, live.name, x + 29, y + 14, TEXT_PRIMARY, false)
        headerClick.bounds = Bounds(x, y, width - 62, 28)

        // Favourite star
        val starX = x + width - 51
        val starY = y + 14
        Icons.draw(
            graphics, Icon.STAR, starX, starY, 11,
            lerpColor(
                if (favourite) STAR_ACTIVE else TEXT_MUTED,
                0xFFFFFFFF.toInt(),
                starClick.hoverProgress * 0.55f
            )
        )
        starClick.bounds = Bounds(starX - 5, y + 7, 20, 20)

        // Enable toggle
        val switchWidth = 22
        val switchHeight = 12
        val switchX = x + width - switchWidth - 10
        val switchY = y + 13
        val trackColor = lerpColor(
            lerpColor(TRACK_COLOR, ACCENT, enabledProgress),
            ACCENT_SOFT,
            toggleClick.hoverProgress * 0.35f
        )
        graphics.roundedRect(switchX, switchY, switchWidth, switchHeight, trackColor, radius = 6f)
        val knobSize = 8
        val knobX = (switchX + 2 + (switchWidth - 4 - knobSize) * enabledProgress).toInt()
        val knobColor = lerpColor(0xFF8A869C.toInt(), 0xFFFFFFFF.toInt(), enabledProgress)
        graphics.roundedRect(knobX, switchY + 2, knobSize, knobSize, knobColor, radius = 4f)
        toggleClick.bounds = Bounds(switchX - 4, y + 7, switchWidth + 8, 20)

        // Tab strip
        var tabX = x + 12
        val tabY = y + 31
        val tabHeight = 14
        for ([index, label] in TABS.withIndex()) {
            val button = tabButtons[index]
            val tabWidth = fontSmall.width(label) + 14
            button.bounds = Bounds(tabX, tabY, tabWidth, tabHeight)
            val selected = selectedTab == index
            if (selected) {
                graphics.roundedRect(tabX, tabY, tabWidth, tabHeight, 0xFF272334.toInt(), radius = 4f)
            } else if (button.hoverProgress > 0f) {
                graphics.roundedRect(
                    tabX, tabY, tabWidth, tabHeight,
                    ScreenState.withAlpha(0xFFFFFFFF.toInt(), 0.04f * button.hoverProgress), radius = 4f
                )
            }
            val textColor = when {
                selected -> 0xFFE7E1FF.toInt()
                else -> lerpColor(TEXT_MUTED, TEXT_SECONDARY, button.hoverProgress)
            }
            graphics.text(
                fontSmall, label, tabX + 7, tabY + (tabHeight - ScreenState.FONT_SMALL_HEIGHT) / 2,
                textColor, false
            )
            tabX += tabWidth + 4
        }

        val popups = mutableListOf<EnumSettingWidget<*>>()
        val inactiveSettings = if (selectedTab == 0) keybindSettings else generalSettings
        inactiveSettings.forEach { it.hideRecursive() }

        if (expandedHeight <= 0) {
            states.forEach { it.hideRecursive() }
            return emptyList()
        }

        val contentTop = y + COLLAPSED_HEIGHT
        val contentBottom = y + totalHeight

        if (states.isEmpty()) {
            if (expandedHeight >= 14) {
                graphics.text(fontSmall, "No settings", x + 14, contentTop + 4, TEXT_MUTED, false)
            }
            return emptyList()
        }

        val settingX = x + 12
        val settingWidth = width - 24
        var settingY = contentTop + CONTENT_TOP_PADDING
        for (state in states) {
            val height = state.calculateHeight()
            if (settingY + height <= contentBottom - CONTENT_BOTTOM_PADDING + 1) {
                state.render(graphics, settingX, settingY, settingWidth)
                if (state is EnumSettingWidget<*>) popups.add(state)
            } else {
                state.hideRecursive()
            }
            settingY += height + SETTING_GAP
        }

        return popups
    }

    override fun tick(dt: Float) {
        enabledProgress = if (live.isEnabled()) (enabledProgress + dt).coerceAtMost(1f)
        else (enabledProgress - dt).coerceAtLeast(0f)

        expandProgress = if (expanded) (expandProgress + dt).coerceAtMost(1f)
        else (expandProgress - dt).coerceAtLeast(0f)
    }

    override fun getVisibleChildren(): List<Widget> {
        val children = mutableListOf<Widget>(
            headerClick, generalTabClick, keybindTabClick, starClick, toggleClick
        )
        if (expandProgress > 0f) children.addAll(activeSettings())
        return children
    }
}
