package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.resources.Identifier
import net.minecraft.world.level.block.Block
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.config.*
import nieboczek.lifestolen.config.serializer.base.EnumSerializer
import nieboczek.lifestolen.gui.Fonts.fontExtraSmall
import nieboczek.lifestolen.gui.friedsvg.FriedSvg
import nieboczek.lifestolen.gui.friedsvg.blitPixel
import nieboczek.lifestolen.gui.render.*
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_EXTRA_SMALL_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_SMALL_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.HOVERED_OUTLINE_COLOR
import nieboczek.lifestolen.gui.widget.ScreenState.OUTLINE_WIDTH
import nieboczek.lifestolen.gui.widget.ScreenState.lerpColor
import nieboczek.lifestolen.gui.widget.ScreenState.lerpOutlineColor
import java.awt.Color

abstract class SettingWidget<T>(val live: Setting<T>) : Widget() {
    abstract fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int)
    open fun calculateHeight() = FONT_SMALL_HEIGHT
}

class BoxValueDisplayWidget(
    val width: Int, val textFunc: BoxValueDisplayWidget.() -> String, val onKeyPressed: (Int) -> KeyCapturer.Action
) : Widget(), Hoverable, Clickable, KeyCapturer {
    override var hovered = false
    override var hoverProgress = 0f
    override var capturing = false
    override var captureProgress = 0f

    fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
        val height = 10
        val ax = x - width
        val ay = y - 2
        bounds = Bounds(ax, ay, width, height)

        val fillColor = lerpColor(0, 0x22FFFFFF, captureProgress)
        val outlineColor = if (capturing) HOVERED_OUTLINE_COLOR else lerpOutlineColor(hoverProgress)
        graphics.roundedRect(ax, ay, width, height, fillColor, outlineColor, OUTLINE_WIDTH, 3f)

        val text = textFunc()
        val textX = ax + ((width - fontExtraSmall.width(text)) / 2)
        val textY = y + (FONT_SMALL_HEIGHT / 2) - (FONT_EXTRA_SMALL_HEIGHT / 2)
        val color = lerpColor(0xDDCCCCCC.toInt(), 0xDDFFFFFF.toInt(), hoverProgress)
        graphics.text(fontExtraSmall, text, textX, textY, color, false)
    }

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) return Clickable.Action.CAPTURE_KEY
        return Clickable.Action.NONE
    }

    override fun captureKey(key: Int) = onKeyPressed(key)
}

class ColorSettingWidget(setting: ColorSetting) : SettingWidget<Int>(setting) {
    private var hue: Float
    private var saturation: Float
    private var brightness: Float
    private var alpha: Float

    private val size = 48

    private inner class SvSquareRect : Widget(), Draggable {
        override var dragging = false
        override var dragProgress = 0f

        var rx = 0
        var ry = 0
        var rw = 0
        var rh = 0

        override fun drag(x: Double, y: Double) {
            saturation = ((x - rx) / rw).coerceIn(0.0, 1.0).toFloat()
            brightness = (1.0 - (y - ry) / rh).coerceIn(0.0, 1.0).toFloat()
            updateColor()
        }
    }

    private inner class HueSliderRect : Widget(), Draggable {
        override var dragging = false
        override var dragProgress = 0f

        var ry = 0
        var rh = 0

        override fun drag(x: Double, y: Double) {
            hue = ((y - ry) / rh).coerceIn(0.0, 1.0).toFloat()
            updateColor()
        }
    }

    private inner class AlphaSliderRect : Widget(), Draggable {
        override var dragging = false
        override var dragProgress = 0f

        var ry = 0
        var rh = 0

        override fun drag(x: Double, y: Double) {
            alpha = (1.0 - (y - ry) / rh).coerceIn(0.0, 1.0).toFloat()
            updateColor()
        }
    }

    private val svSquare = SvSquareRect()
    private val hueSlider = HueSliderRect()
    private val alphaSlider = AlphaSliderRect()

    private fun updateColor() {
        val rgb = Color.HSBtoRGB(hue, saturation, brightness)
        live.value = ((alpha * 255f).toInt() shl 24) or (rgb and 0xFFFFFF)
    }

    init {
        val v = setting.value
        val arr = Color.RGBtoHSB((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF, null)
        hue = arr[0]
        saturation = arr[1]
        brightness = arr[2]
        alpha = ((v shr 24) and 0xFF) / 255f
    }

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val sliderWidth = 8
        val gap = 4
        val ay = y - 2
        val squareX = x - size
        val barOverhang = 1f
        val barWidth = sliderWidth + (barOverhang * 2f)
        val barHeight = 2f
        val barYOffset = barHeight / -2f
        val barFill = 0xFFFFFFFF.toInt()
        val barOutline = 0xFF000000.toInt()

        graphics.colorPickerRect(
            squareX, ay, size, size, ColorPickerRenderState.TYPE_SV_SQUARE, hue
        )

        val circleSize = 4
        val cx = squareX + size * saturation
        val cy = ay + size * (1 - brightness)

        graphics.roundedRect(
            cx - circleSize / 2,
            cy - circleSize / 2,
            circleSize.toFloat(),
            circleSize.toFloat(),
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt(),
            1,
            circleSize / 2f
        )

        with(svSquare) {
            rx = squareX
            ry = ay
            rw = size
            rh = size
            bounds = Bounds(squareX, ay, size, size)
        }

        val hsX = squareX - sliderWidth - gap
        graphics.colorPickerRect(hsX, ay, sliderWidth, size, ColorPickerRenderState.TYPE_HUE_SLIDER)

        val hy = (ay + size * hue) + barYOffset
        graphics.roundedRect((hsX - barOverhang), hy, barWidth, barHeight, barFill, barOutline, 1, 1f)

        with(hueSlider) {
            ry = ay
            rh = size
            bounds = Bounds(hsX, ay, sliderWidth, size)
        }

        val asX = hsX - sliderWidth - gap
        graphics.colorPickerRect(
            asX, ay, sliderWidth, size, ColorPickerRenderState.TYPE_ALPHA_SLIDER, hue, saturation, brightness
        )

        val ahy = ay + size * (1f - alpha) + barYOffset
        graphics.roundedRect((asX - barOverhang), ahy, barWidth, barHeight, barFill, barOutline, 1, 1f)

        with(alphaSlider) {
            ry = ay
            rh = size
            bounds = Bounds(asX, ay, sliderWidth, size)
        }
    }

    override fun getVisibleChildren() = listOf<Widget>(svSquare, hueSlider, alphaSlider)
    override fun calculateHeight() = size - 4
}

class KeybindSettingWidget(setting: KeybindSetting) : SettingWidget<Int>(setting) {
    private val box = BoxValueDisplayWidget(40, {
        if (capturing) {
            "..."
        } else if (live.value == 0) {
            "None"
        } else {
            InputConstants.Type.KEYBOARD.getOrCreate(live.value).displayName.string
        }
    }, { key ->
        live.value = if (key == InputConstants.KEY_ESCAPE) 0 else key
        return@BoxValueDisplayWidget KeyCapturer.Action.STOP_CAPTURING
    })

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) = box.render(graphics, x, y)
    override fun getVisibleChildren() = listOf(box)
}

class EnumSettingWidget<T>(setting: EnumSetting<T>) : SettingWidget<T>(setting), Hoverable,
    Clickable where T : Enum<T>, T : EnumSerializer.Serializable<T> {
    override var hovered = false
    override var hoverProgress = 0f
    private var popup = false
    private var popupProgress = 0f

    private val members = live.value.getMembers()
    private val maxWidth = members.maxOf { fontExtraSmall.width(it.string) } + 4
    private val popupItems = members.mapIndexed { index, member ->
        object : Widget(), Clickable {
            override fun click(button: Int): Clickable.Action {
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                    live.value = member
                    popup = false
                }
                return Clickable.Action.NONE
            }

            fun updateBounds(x: Int, y: Int) {
                bounds = Bounds(x, y + 2 + index * 10, maxWidth, 10)
            }
        }
    }

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val height = 10
        val ax = x - maxWidth
        val ay = y - 2
        bounds = Bounds(ax, ay, maxWidth, height)

        val fillColor = lerpColor(0, 0x22FFFFFF, popupProgress)
        val outlineColor = if (popup) HOVERED_OUTLINE_COLOR else lerpOutlineColor(hoverProgress)
        graphics.roundedRect(ax, ay, maxWidth, height, fillColor, outlineColor, OUTLINE_WIDTH, 3f)

        val text = live.value.string
        val textX = ax + ((maxWidth - fontExtraSmall.width(text)) / 2)
        val textY = y + (FONT_SMALL_HEIGHT / 2) - (FONT_EXTRA_SMALL_HEIGHT / 2)
        val color = lerpColor(0xDDCCCCCC.toInt(), 0xDDFFFFFF.toInt(), hoverProgress)
        graphics.text(fontExtraSmall, text, textX, textY, color, false)
    }

    override fun tick(dt: Float) {
        popupProgress = if (popup) (popupProgress + dt).coerceAtMost(1f)
        else (popupProgress - dt).coerceAtLeast(0f)
    }

    fun renderPopup(graphics: GuiGraphicsExtractor) {
        if (!popup) return
        // TODO: animate this shit, tho i don't think i have enough sanity to animate it before rewriting the UI to be better

        val ax = bounds.x
        val ay = bounds.y2 + 2
        val outlineColor = HOVERED_OUTLINE_COLOR

        graphics.roundedRect(ax, ay, maxWidth, members.size * 10, 0x60000000, outlineColor, OUTLINE_WIDTH, 3f)

        var py = ay + 2
        var firstIter = true

        for ([index, member] in members.withIndex()) {
            popupItems[index].updateBounds(ax, ay)
            val textX = ax + ((maxWidth - fontExtraSmall.width(member.string)) / 2)
            val textY = py + (FONT_SMALL_HEIGHT / 2) - (FONT_EXTRA_SMALL_HEIGHT / 2)
            graphics.text(fontExtraSmall, member.string, textX, textY, 0xDDFFFFFF.toInt(), false)

            if (firstIter) firstIter = false
            else graphics.rect(ax.toFloat(), py - 2f, maxWidth.toFloat(), 0.5f, HOVERED_OUTLINE_COLOR)

            py += 10
        }
    }

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) popup = !popup
        return Clickable.Action.NONE
    }

    override fun getVisibleChildren(): List<Widget> = if (popup) popupItems else emptyList()

    fun clickPopupItem(event: net.minecraft.client.input.MouseButtonEvent): Boolean {
        if (!popup) return false
        val item = popupItems.firstOrNull { it.bounds.isInBounds(event) } ?: return false
        item.click(event.button())
        return true
    }
}

class BooleanSettingWidget(setting: BooleanSetting) : SettingWidget<Boolean>(setting), Hoverable, Clickable {
    override var hovered = false
    override var hoverProgress = 0f
    private var enableProgress = if (live.value) 1f else 0f

    companion object {
        private val checkmarkHandle = FriedSvg.loadSvg(Lifestolen.identifier("svg/checkmark.svg"))
        private var checkmarkTexture: Identifier? = null

        init {
            FriedSvg.getTextureAsync(checkmarkHandle, 160, 160).thenAccept { checkmarkTexture = it }
        }
    }

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val size = 10
        val ax = x - size
        val ay = y - 2
        val color = lerpOutlineColor(hoverProgress)

        graphics.roundedRect(ax, ay, size, size, 0, color, OUTLINE_WIDTH, 3f)

        if (enableProgress > 0f) {
            val clipWidth = (size * enableProgress).toInt()
            checkmarkTexture?.let { tex ->
                graphics.scissor(ax - 1, ay, clipWidth + 1, size) {
                    graphics.blitPixel(tex, ax, ay, size, size)
                }
            }
        }

        bounds = Bounds(ax, ay, size, size)
    }

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) live.value = !live.value
        return Clickable.Action.NONE
    }

    override fun tick(dt: Float) {
        enableProgress =
            if (live.value) (enableProgress + dt).coerceAtMost(1f) else (enableProgress - dt).coerceAtLeast(0f)
    }
}

class BlockListSettingWidget(setting: BlockListSetting) : SettingWidget<MutableList<Block>>(setting) {
    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {}
}
