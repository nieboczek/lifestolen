package nieboczek.lifestolen.gui.widget

import net.minecraft.client.gui.GuiGraphicsExtractor
import nieboczek.lifestolen.gui.Fonts.fontBig
import nieboczek.lifestolen.gui.render.blurredRoundedRect
import nieboczek.lifestolen.gui.render.rect
import kotlin.math.ceil

class CategoryWidget(val name: String, val modules: List<ModuleWidget>) : Widget() {
    fun render(graphics: GuiGraphicsExtractor, startY: Int, idx: Int, categoriesSize: Int, screenWidth: Int) {
        val categoryGap = 8
        val namePadding = 2
        val moduleVPadding = 2
        val moduleHPadding = 4
        val paddingHorizontal = categoryGap * 2
        val categoryWidth =
            (screenWidth - (paddingHorizontal * 2) - ((categoriesSize - 1) * categoryGap)) / categoriesSize
        val moduleWidth = categoryWidth - (moduleHPadding * 2)

        val lineY = startY + namePadding + ScreenState.FONT_BIG_HEIGHT + namePadding
        val lineHeight = ScreenState.OUTLINE_WIDTH / ScreenState.guiScale * 1.5f
        val lineHeightCeil = ceil(lineHeight).toInt()
        val moduleStartY = lineY + lineHeightCeil + moduleVPadding

        val categoryX = paddingHorizontal + (idx * categoryWidth) + (idx * categoryGap)
        val moduleHeight = ScreenState.FONT_HEIGHT + (ScreenState.MODULE_INSIDE_V_PADDING * 2)
        val lastModuleBottom = moduleStartY + ((moduleVPadding + moduleHeight) * modules.size)
        val expandedHeight = modules.fold(0) { acc, state -> acc + state.computeExpandedHeight() }
        val neededHeight = lastModuleBottom - startY + moduleVPadding + expandedHeight

        graphics.blurredRoundedRect(
            categoryX,
            startY,
            categoryWidth,
            neededHeight,
            0x92000000.toInt(),
            ScreenState.OUTLINE_COLOR,
            ScreenState.OUTLINE_WIDTH,
            8f,
            16f,
        )

        val nameX = categoryX + ((categoryWidth - fontBig.width(name)) / 2)
        graphics.text(fontBig, name, nameX, startY + namePadding, ScreenState.rainbowColor, false)
        graphics.rect(
            categoryX + (ScreenState.OUTLINE_WIDTH / ScreenState.guiScale),
            lineY.toFloat(),
            categoryWidth - (ScreenState.OUTLINE_WIDTH / ScreenState.guiScale * 2f),
            lineHeight,
            ScreenState.OUTLINE_COLOR
        )

        var moduleY = moduleStartY
        val popupWidgets = mutableListOf<EnumSettingWidget<*>>()

        for (module in modules) {
            val popups = module.render(graphics, categoryX + moduleHPadding, moduleY, moduleWidth, moduleHeight)
            popupWidgets.addAll(popups)
            moduleY += moduleVPadding + moduleHeight + module.computeExpandedHeight()
        }

        popupWidgets.forEach { it.renderPopup(graphics) }
    }

    override fun getVisibleChildren() = modules
}
