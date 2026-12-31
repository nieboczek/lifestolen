package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.KeyEvent
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.config.*
import nieboczek.lifestolen.gui.Fonts
import nieboczek.lifestolen.gui.render.*
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT_DIM
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT_SOFT
import nieboczek.lifestolen.gui.widget.ScreenState.CONTROL_BORDER
import nieboczek.lifestolen.gui.widget.ScreenState.DIVIDER
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_EXTRA_SMALL_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_SMALL_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_FAINT
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_MUTED
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_PRIMARY
import nieboczek.lifestolen.gui.widget.ScreenState.WINDOW_BORDER
import nieboczek.lifestolen.gui.widget.ScreenState.WINDOW_FILL
import nieboczek.lifestolen.gui.widget.ScreenState.lerpColor
import nieboczek.lifestolen.module.Module
import kotlin.math.*

class RootWidget : Widget() {
    companion object {
        private const val MAX_WINDOW_WIDTH = 900
        private const val MAX_WINDOW_HEIGHT = 560
        private const val WINDOW_MARGIN = 8
        private const val TOP_BAR_HEIGHT = 52
        private const val CONTENT_PADDING = 12
        private const val CARD_GAP = 12
        private const val SCROLL_SPEED = 28f
    }

    private val moduleWidgets: List<ModuleWidget> = Lifestolen.modules.map { mod ->
        val settings = mod.settings.filter { it.id != "Enabled" }.map {
            when (it) {
                is KeybindSetting -> KeybindSettingWidget(it)
                is NumberSetting<*> -> NumberSettingWidget(it)
                is IntRangeSetting -> IntRangeSettingWidget(it)
                is BooleanSetting -> BooleanSettingWidget(it)
                is EnumSetting<*> -> EnumSettingWidget(it)
                is ColorSetting -> ColorSettingWidget(it)
                is BlockListSetting -> BlockListSettingWidget(it)
                else -> error("Unsupported setting type: ${it.javaClass.name}")
            } as SettingWidget<*>
        }
        ModuleWidget(mod, settings).also { widget ->
            widget.favourite = mod.id in Lifestolen.cfg.favoriteModules
            widget.onFavouriteChanged = { favourite ->
                if (favourite) {
                    Lifestolen.cfg.favoriteModules.add(mod.id)
                } else {
                    Lifestolen.cfg.favoriteModules.remove(mod.id)
                }
            }
            widget.markClipRecursive()
        }
    }

    var selectedTab = SidebarTab.COMBAT
        private set

    var searchQuery = ""
        private set

    private val isSearching: Boolean get() = searchQuery.isNotBlank()

    var searchFocused = false
        set(value) {
            if (field == value) return
            field = value
            val textInput = Minecraft.getInstance().textInputManager()
            if (value) textInput.startTextInput(this) else textInput.stopTextInput(this)
        }

    var contentViewport = Bounds()
        private set

    private var maxScroll = 0
    private var scrollOffset = 0f
    private var targetScroll = 0f
    private var caretTimer = 0f
    private var caretVisible = true

    private val sidebarItems = SidebarTab.entries.map { tab -> SidebarItemWidget(tab) { selectTab(tab) } }

    private val searchClick = HoverButtonWidget {
        searchFocused = true
        moduleWidgets.forEach { it.closePopups() }
    }

    init {
        Icons.warmUp()
    }

    private fun selectTab(tab: SidebarTab) {
        if (selectedTab == tab && !isSearching) return
        selectedTab = tab
        searchQuery = ""
        searchFocused = false
        scrollOffset = 0f
        targetScroll = 0f
        moduleWidgets.forEach { it.closePopups() }
    }

    fun handleSearchKey(event: KeyEvent): Boolean {
        if (!searchFocused) return false
        when (event.key()) {
            InputConstants.KEY_BACKSPACE -> if (searchQuery.isNotEmpty()) searchQuery = searchQuery.dropLast(1)
            InputConstants.KEY_ESCAPE -> searchFocused = false
        }
        return true
    }

    fun handleSearchChar(text: String): Boolean {
        if (!searchFocused) return false
        if (text.length == 1 && searchQuery.length < 32) searchQuery += text
        return true
    }

    private fun activeModules(): List<ModuleWidget> {
        val query = searchQuery.filterNot { it.isWhitespace() }
        if (query.isNotEmpty()) {
            return moduleWidgets.filter {
                it.live.name.filterNot { c -> c.isWhitespace() }.contains(query, ignoreCase = true)
            }
        }
        return when (selectedTab) {
            SidebarTab.COMBAT -> moduleWidgets.filter { it.live.category == Module.Category.COMBAT }
            SidebarTab.MOVEMENT -> moduleWidgets.filter { it.live.category == Module.Category.MOVEMENT }
            SidebarTab.VISUALS -> moduleWidgets.filter { it.live.category == Module.Category.VISUALS }
            SidebarTab.FAVOURITES -> moduleWidgets.filter { it.favourite }
        }
    }

    fun scroll(mouseX: Double, mouseY: Double, delta: Double) {
        if (!contentViewport.isInBounds(mouseX, mouseY)) return
        if (delta != 0.0) moduleWidgets.forEach { it.closePopups() }
        if (maxScroll <= 0) return
        targetScroll = (targetScroll + delta.toFloat() * SCROLL_SPEED * -1f).coerceIn(0f, maxScroll.toFloat())
    }

    override fun tick(dt: Float) {
        scrollOffset += (targetScroll - scrollOffset) * (1f - exp(-12f * dt))
        if (abs(targetScroll - scrollOffset) < 0.25f) scrollOffset = targetScroll

        caretTimer += dt
        if (caretTimer >= 2f) {
            caretTimer = 0f
            caretVisible = !caretVisible
        }
    }

    fun render(graphics: GuiGraphicsExtractor) {
        val guiW = graphics.guiWidth()
        val guiH = graphics.guiHeight()
        val windowW = min(MAX_WINDOW_WIDTH, guiW - WINDOW_MARGIN * 2).coerceAtLeast(280)
        val windowH = min(MAX_WINDOW_HEIGHT, guiH - WINDOW_MARGIN * 2).coerceAtLeast(200)
        val windowX = (guiW - windowW) / 2
        val windowY = (guiH - windowH) / 2
        val sidebarW = if (windowW < 700) 132 else 176
        val contentX = windowX + sidebarW
        val contentY = windowY + TOP_BAR_HEIGHT
        val contentW = windowW - sidebarW
        val contentH = windowH - TOP_BAR_HEIGHT
        val viewport = Bounds(contentX, contentY, contentW, contentH - 2)
        contentViewport = viewport
        ScreenState.contentViewport = viewport

        val stroke = ScreenState.strokeWidth()

        // Soft drop shadow, then the blurred rounded app window
        graphics.roundedRect(windowX - 3, windowY - 1, windowW + 6, windowH + 8, 0x33000000, radius = 18f)
        graphics.blurredRoundedRect(
            windowX, windowY, windowW, windowH,
            WINDOW_FILL, WINDOW_BORDER, stroke, 14f, 18f
        )

        // Dividers
        graphics.rect(windowX + 1f, (windowY + TOP_BAR_HEIGHT).toFloat(), windowW - 2f, 1f, DIVIDER)
        graphics.rect(contentX.toFloat(), (contentY + 2).toFloat(), 1f, (contentH - 3).toFloat(), DIVIDER)

        renderTopBar(graphics, windowX, windowY, windowW, contentX, contentW, stroke)
        renderSidebar(graphics, windowX, windowY, windowH, sidebarW, stroke)
        renderContent(graphics, viewport)
    }

    private fun renderTopBar(
        graphics: GuiGraphicsExtractor,
        windowX: Int,
        windowY: Int,
        windowW: Int,
        contentX: Int,
        contentW: Int,
        stroke: Int,
    ) {
        // Logo + client name
        val logoSize = 26
        val logoX = windowX + 16
        val logoY = windowY + (TOP_BAR_HEIGHT - logoSize) / 2
        // Background, looks ugly for now, might show it after we possibly rebrand the client in the future.
        // graphics.roundedRect(logoX, logoY, logoSize, logoSize, ACCENT, radius = 8f)
        Icons.draw(graphics, Icon.LOGO, logoX + 5, logoY + 5, 16, 0xFFFFFFFF.toInt())
        graphics.text(
            Fonts.font, "Lifestolen", logoX + logoSize + 10,
            windowY + (TOP_BAR_HEIGHT - FONT_HEIGHT) / 2, TEXT_PRIMARY, false
        )

        // Active category breadcrumb
        val crumbX = contentX + 16
        val crumbIconSize = 12
        val crumbIcon = if (isSearching) Icon.SEARCH else selectedTab.icon
        val crumbLabel = if (isSearching) "Search" else selectedTab.label
        Icons.draw(
            graphics, crumbIcon, crumbX,
            windowY + (TOP_BAR_HEIGHT - crumbIconSize) / 2, crumbIconSize, ACCENT_SOFT
        )
        graphics.text(
            Fonts.font, crumbLabel, crumbX + crumbIconSize + 7,
            windowY + (TOP_BAR_HEIGHT - FONT_HEIGHT) / 2, TEXT_PRIMARY, false
        )

        // Search field
        if (contentW >= 380) {
            val searchH = 24
            val searchW = min(190, max(130, contentW / 3))
            val searchX = windowX + windowW - 10 - searchW
            val searchY = windowY + (TOP_BAR_HEIGHT - searchH) / 2
            searchClick.bounds = Bounds(searchX, searchY, searchW, searchH)

            val searchFill = if (searchFocused) 0xFF1C1A29.toInt() else 0xFF1A1824.toInt()
            val searchBorder = if (searchFocused) ACCENT_DIM
            else lerpColor(CONTROL_BORDER, ACCENT_DIM, searchClick.hoverProgress * 0.6f)
            graphics.roundedRect(searchX, searchY, searchW, searchH, searchFill, searchBorder, stroke, 7f)
            Icons.draw(
                graphics, Icon.SEARCH, searchX + 8, searchY + 6, 12,
                if (searchFocused) ACCENT_SOFT else TEXT_MUTED
            )

            val textX = searchX + 25
            val textY = searchY + (searchH - FONT_SMALL_HEIGHT) / 2
            val available = searchW - 34
            if (searchQuery.isEmpty()) {
                graphics.text(Fonts.fontSmall, "Search modules...", textX, textY, TEXT_MUTED, false)
                if (searchFocused && caretVisible) {
                    graphics.rect(textX.toFloat(), (searchY + 7).toFloat(), 1f, 10f, ACCENT_SOFT)
                }
            } else {
                val shown = fitText(Fonts.fontSmall, searchQuery, available)
                graphics.text(Fonts.fontSmall, shown, textX, textY, TEXT_PRIMARY, false)
                if (searchFocused && caretVisible) {
                    val caretX = textX + Fonts.fontSmall.width(shown)
                    graphics.rect(caretX.toFloat(), (searchY + 7).toFloat(), 1f, 10f, ACCENT_SOFT)
                }
            }
        } else {
            searchClick.bounds = Bounds()
        }
    }

    private fun renderSidebar(
        graphics: GuiGraphicsExtractor,
        windowX: Int,
        windowY: Int,
        windowH: Int,
        sidebarW: Int,
        stroke: Int,
    ) {
        var y = windowY + TOP_BAR_HEIGHT + 16
        graphics.text(
            Fonts.fontExtraSmall, "MODULES", windowX + 20, y, TEXT_FAINT, false
        )
        y += 9 + FONT_EXTRA_SMALL_HEIGHT

        val itemX = windowX + 10
        val itemW = sidebarW - 20
        val itemH = 30
        val itemGap = 4
        for (item in sidebarItems) {
            item.render(graphics, itemX, y, itemW, itemH, item.tab == selectedTab)
            y += itemH + itemGap
        }

        // Profile footer
        val profileH = 52
        val profileTop = windowY + windowH - profileH
        graphics.rect(
            (windowX + 14).toFloat(), profileTop.toFloat(),
            (sidebarW - 24).toFloat(), 1f, DIVIDER
        )

        val avatarSize = 30
        val avatarX = windowX + 14
        val avatarY = profileTop + (profileH - avatarSize) / 2
        graphics.roundedRect(avatarX, avatarY, avatarSize, avatarSize, 0xFF30284F.toInt(), 0x669A7CFF.toInt(), stroke, 8f)

        val playerName = Minecraft.getInstance().player?.name?.string ?: "Player"
        val initial = playerName.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
        val initialX = avatarX + (avatarSize - Fonts.font.width(initial)) / 2
        val initialY = avatarY + (avatarSize - FONT_HEIGHT) / 2
        graphics.text(Fonts.font, initial, initialX, initialY, ACCENT_SOFT, false)

        val textX = avatarX + avatarSize + 9
        val maxTextW = (windowX + sidebarW - 22) - textX
        graphics.text(
            Fonts.fontSmall, fitText(Fonts.fontSmall, playerName, maxTextW),
            textX, avatarY + 5, TEXT_PRIMARY, false
        )
        graphics.text(
            Fonts.fontExtraSmall, "Owner", textX, avatarY + 18, TEXT_MUTED, false
        )
        Icons.draw(
            graphics, Icon.CHEVRON_RIGHT, windowX + sidebarW - 22,
            avatarY + (avatarSize - 10) / 2, 10, TEXT_FAINT
        )
    }

    private fun renderContent(graphics: GuiGraphicsExtractor, viewport: Bounds) {
        val modules = activeModules()
        val columns = if (viewport.width >= 440) 2 else 1
        val cardWidth = (viewport.width - CONTENT_PADDING * 2 - CARD_GAP * (columns - 1)) / columns
        val gridX = viewport.x + CONTENT_PADDING
        val gridTop = viewport.y + CONTENT_PADDING

        // Measure column heights first so scrolling can be clamped before drawing.
        val measureHeights = IntArray(columns)
        for (module in modules) {
            val col = shortestColumn(measureHeights)
            measureHeights[col] += module.currentHeight() + CARD_GAP
        }
        val contentHeight = if (modules.isEmpty()) 0
        else (measureHeights.maxOrNull() ?: 0) - CARD_GAP + CONTENT_PADDING * 2
        maxScroll = max(0, contentHeight - viewport.height)
        scrollOffset = scrollOffset.coerceIn(0f, maxScroll.toFloat())
        targetScroll = targetScroll.coerceIn(0f, maxScroll.toFloat())

        val popups = mutableListOf<EnumSettingWidget<*>>()

        graphics.scissor(viewport.x, viewport.y, viewport.width, viewport.height) {
            if (modules.isEmpty()) {
                val message = when {
                    searchQuery.isNotBlank() -> "No modules match \"${searchQuery.trim()}\""
                    selectedTab == SidebarTab.FAVOURITES -> "No favourites yet"
                    else -> "No modules here"
                }
                val textX = viewport.x + (viewport.width - Fonts.fontSmall.width(message)) / 2
                graphics.text(
                    Fonts.fontSmall, message, textX,
                    viewport.y + 56, TEXT_MUTED, false
                )
            } else {
                val columnHeights = IntArray(columns)
                val scroll = scrollOffset.roundToInt()
                for (module in modules) {
                    val col = shortestColumn(columnHeights)
                    val x = gridX + col * (cardWidth + CARD_GAP)
                    val y = gridTop - scroll + columnHeights[col]
                    popups.addAll(module.render(graphics, x, y, cardWidth))
                    columnHeights[col] += module.currentHeight() + CARD_GAP
                }
                for (popup in popups) popup.renderPopup(graphics)
            }
        }

        // Slim scrollbar on the right edge of the window
        if (maxScroll > 0) {
            val trackX = viewport.x + viewport.width - 9
            val trackY = viewport.y + CONTENT_PADDING
            val trackH = viewport.height - CONTENT_PADDING * 2
            graphics.roundedRect(trackX, trackY, 3, trackH, 0x22FFFFFF, radius = 1.5f)
            val thumbH = max(28, (trackH.toFloat() * viewport.height / contentHeight).toInt())
            val thumbTravel = (trackH - thumbH).coerceAtLeast(0)
            val thumbY = trackY + (thumbTravel * (scrollOffset / maxScroll)).toInt()
            graphics.roundedRect(trackX, thumbY, 3, thumbH, 0xFF5D5778.toInt(), radius = 1.5f)
        }
    }

    private fun shortestColumn(heights: IntArray): Int {
        var best = 0
        for (i in heights.indices) {
            if (heights[i] < heights[best]) best = i
        }
        return best
    }

    override fun getVisibleChildren(): List<Widget> {
        val children = mutableListOf<Widget>()
        children.addAll(sidebarItems)
        children.add(searchClick)
        children.addAll(activeModules())
        return children
    }

    private fun fitText(font: Font, text: String, maxWidth: Int): String {
        if (maxWidth <= 0) return ""
        if (font.width(text) <= maxWidth) return text
        var result = text
        while (result.isNotEmpty() && font.width("$result..") > maxWidth) {
            result = result.dropLast(1)
        }
        return if (result.isEmpty()) "" else "$result.."
    }
}
