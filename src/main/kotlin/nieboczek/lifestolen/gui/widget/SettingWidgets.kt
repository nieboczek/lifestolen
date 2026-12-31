package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.level.block.Block
import nieboczek.lifestolen.config.*
import nieboczek.lifestolen.config.serializer.base.EnumSerializer
import nieboczek.lifestolen.gui.Fonts.fontExtraSmall
import nieboczek.lifestolen.gui.Fonts.fontSmall
import nieboczek.lifestolen.gui.render.*
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT_DIM
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT_SOFT
import nieboczek.lifestolen.gui.widget.ScreenState.CONTROL_BORDER
import nieboczek.lifestolen.gui.widget.ScreenState.CONTROL_FILL
import nieboczek.lifestolen.gui.widget.ScreenState.CONTROL_FILL_HOVER
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_SMALL_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_MUTED
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_PRIMARY
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_SECONDARY
import nieboczek.lifestolen.gui.widget.ScreenState.TRACK_COLOR
import nieboczek.lifestolen.gui.widget.ScreenState.lerpColor
import java.awt.Color

const val SETTING_LABEL_HEIGHT = 18

abstract class SettingWidget<T>(val live: Setting<T>) : Widget() {
    init {
        clipToContent = true
    }

    abstract fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int)
    open fun calculateHeight() = SETTING_LABEL_HEIGHT + 2

    protected fun icon() = when (live) {
        is KeybindSetting -> Icon.KEYBOARD
        is BooleanSetting -> Icon.TOGGLE
        is EnumSetting<*> -> Icon.SELECT
        is ColorSetting -> Icon.PALETTE
        is NumberSetting<*> -> Icon.SLIDERS
        is IntRangeSetting -> Icon.SLIDERS
        is BlockListSetting -> Icon.CUBE
        else -> Icon.CUBE
    }
}

internal fun GuiGraphicsExtractor.settingLabel(
    x: Int,
    y: Int,
    icon: Icon,
    label: String,
    iconColor: Int = TEXT_MUTED,
    textColor: Int = TEXT_SECONDARY,
) {
    Icons.draw(this, icon, x, y + 4, 10, iconColor)
    text(fontSmall, label, x + 16, y + 6, textColor, false)
}

class ColorSettingWidget(setting: ColorSetting) : SettingWidget<Int>(setting) {
    private var hue: Float
    private var saturation: Float
    private var brightness: Float
    private var alpha: Float

    private val size = 40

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

    override fun calculateHeight() = SETTING_LABEL_HEIGHT + size

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val stroke = ScreenState.strokeWidth()
        val hex = "#%08X".format(live.value)
        val hexWidth = fontExtraSmall.width(hex)
        val swatchX = x + width - 11
        graphics.settingLabel(x, y, icon(), live.name)
        graphics.text(fontExtraSmall, hex, swatchX - 6 - hexWidth, y + 7, TEXT_MUTED, false)
        graphics.roundedRect(swatchX, y + 4, 11, 11, live.value, CONTROL_BORDER, stroke, 3f)

        val ay = y + SETTING_LABEL_HEIGHT
        val sliderWidth = 8
        val gap = 4
        val barOverhang = 1f
        val barWidth = sliderWidth + (barOverhang * 2f)
        val barHeight = 2f
        val barYOffset = barHeight / -2f
        val barFill = 0xFFFFFFFF.toInt()
        val barOutline = 0xFF000000.toInt()

        graphics.colorPickerRect(x, ay, size, size, ColorPickerRenderState.TYPE_SV_SQUARE, hue)

        val circleSize = 4
        val cx = x + size * saturation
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
            rx = x
            ry = ay
            rw = size
            rh = size
            bounds = Bounds(x, ay, size, size)
        }

        val hsX = x + size + gap
        graphics.colorPickerRect(hsX, ay, sliderWidth, size, ColorPickerRenderState.TYPE_HUE_SLIDER)

        val hy = (ay + size * hue) + barYOffset
        graphics.roundedRect((hsX - barOverhang), hy, barWidth, barHeight, barFill, barOutline, 1, 1f)

        with(hueSlider) {
            ry = ay
            rh = size
            bounds = Bounds(hsX, ay, sliderWidth, size)
        }

        val asX = hsX + sliderWidth + gap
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

        bounds = Bounds(x, y, width, calculateHeight())
    }

    override fun getVisibleChildren() = listOf<Widget>(svSquare, hueSlider, alphaSlider)
}

class KeybindSettingWidget(setting: KeybindSetting) : SettingWidget<Int>(setting) {
    private val box = KeybindValueWidget( {
        if (capturing) {
            "..."
        } else if (live.value == 0) {
            "None"
        } else {
            InputConstants.Type.KEYBOARD.getOrCreate(live.value).displayName.string
        }
    }, { key ->
        live.value = if (key == InputConstants.KEY_ESCAPE) 0 else key
        return@KeybindValueWidget KeyCapturer.Action.STOP_CAPTURING
    })

    init {
        box.clipToContent = true
    }

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val stroke = ScreenState.strokeWidth()
        val boxWidth = 72
        val boxX = x + width - boxWidth
        val boxY = y + 1
        val boxHeight = 16

        graphics.settingLabel(x, y, icon(), live.name)

        val fill = lerpColor(CONTROL_FILL, CONTROL_FILL_HOVER, box.hoverProgress)
        val border = when {
            box.capturing -> ACCENT
            else -> lerpColor(CONTROL_BORDER, ACCENT_DIM, box.hoverProgress)
        }
        graphics.roundedRect(boxX, boxY, boxWidth, boxHeight, fill, border, stroke, 5f)

        val text = box.run { textFunc() }
        val textX = boxX + ((boxWidth - fontSmall.width(text)) / 2)
        val textY = boxY + (boxHeight - FONT_SMALL_HEIGHT) / 2
        val textColor = when {
            box.capturing -> ACCENT_SOFT
            else -> lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, box.hoverProgress)
        }
        graphics.text(fontSmall, text, textX, textY, textColor, false)

        box.bounds = Bounds(boxX, boxY, boxWidth, boxHeight)
        bounds = Bounds(x, y, width, 20)
    }

    override fun calculateHeight() = 20
    override fun getVisibleChildren() = listOf<Widget>(box)
}

class KeybindValueWidget(
    val textFunc: KeybindValueWidget.() -> String,
    private val onKeyPressed: (Int) -> KeyCapturer.Action,
) : Widget(), Hoverable, Clickable, KeyCapturer {
    override var hovered = false
    override var hoverProgress = 0f
    override var capturing = false
    override var captureProgress = 0f

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) return Clickable.Action.CAPTURE_KEY
        return Clickable.Action.NONE
    }

    override fun captureKey(key: Int) = onKeyPressed(key)
}

class EnumSettingWidget<T>(setting: EnumSetting<T>) : SettingWidget<T>(setting), Hoverable,
    Clickable where T : Enum<T>, T : EnumSerializer.Serializable<T> {
    override var hovered = false
    override var hoverProgress = 0f
    private var popup = false
    private var popupProgress = 0f

    private val members = live.value.getMembers()

    private inner class PopupItem(val member: T) : Widget(), Hoverable, Clickable {
        override var hovered = false
        override var hoverProgress = 0f

        override fun click(button: Int): Clickable.Action {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                live.value = member
                close()
            }
            return Clickable.Action.NONE
        }
    }

    private val popupItems = members.map { PopupItem(it) }

    init {
        popupItems.forEach { it.clipToContent = true }
    }

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val stroke = ScreenState.strokeWidth()
        graphics.settingLabel(x, y, icon(), live.name)

        val fieldY = y + SETTING_LABEL_HEIGHT
        val fieldHeight = 16
        bounds = Bounds(x, y, width, SETTING_LABEL_HEIGHT + fieldHeight)

        val fill = lerpColor(CONTROL_FILL, CONTROL_FILL_HOVER, hoverProgress)
        val border = if (popup) ACCENT_DIM else lerpColor(CONTROL_BORDER, ACCENT_DIM, hoverProgress)
        graphics.roundedRect(x, fieldY, width, fieldHeight, fill, border, stroke, 5f)

        val text = live.value.string
        val textY = fieldY + (fieldHeight - FONT_SMALL_HEIGHT) / 2
        graphics.text(fontSmall, text, x + 8, textY, TEXT_PRIMARY, false)
        Icons.draw(
            graphics,
            if (popup) Icon.CHEVRON_DOWN else Icon.CHEVRON_RIGHT,
            x + width - 16,
            fieldY + 4,
            9,
            if (popup) ACCENT_SOFT else TEXT_MUTED
        )
    }

    override fun calculateHeight() = SETTING_LABEL_HEIGHT + 16 + 2

    override fun tick(dt: Float) {
        popupProgress = if (popup) (popupProgress + dt).coerceAtMost(1f)
        else (popupProgress - dt).coerceAtLeast(0f)
    }

    fun close() {
        popup = false
        if (openPopup === this) openPopup = null
    }

    fun renderPopup(graphics: GuiGraphicsExtractor) {
        if (!popup) return

        val ax = bounds.x
        val itemHeight = 16
        val padding = 2
        val popupY = bounds.y2 + 3
        val popupWidth = bounds.x2 - bounds.x
        val popupHeight = (members.size * itemHeight) + (padding * 2)
        val stroke = ScreenState.strokeWidth()

        graphics.roundedRect(ax, popupY, popupWidth, popupHeight, 0xF51A1826.toInt(), ACCENT_DIM, stroke, 5f)

        for ([index, member] in members.withIndex()) {
            val item = popupItems[index]
            val itemX = ax + padding
            val itemY = popupY + padding + index * itemHeight
            val itemWidth = popupWidth - (padding * 2)
            item.bounds = Bounds(itemX, itemY, itemWidth, itemHeight)

            if (item.hoverProgress > 0f) {
                graphics.roundedRect(
                    itemX, itemY, itemWidth, itemHeight,
                    ScreenState.withAlpha(ACCENT, 0.18f * item.hoverProgress), radius = 4f
                )
            }

            val selected = member == live.value
            val textColor = when {
                selected -> ACCENT_SOFT
                else -> lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, item.hoverProgress)
            }
            graphics.text(fontSmall, member.string, itemX + 6, itemY + (itemHeight - FONT_SMALL_HEIGHT) / 2, textColor, false)
        }
    }

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            if (popup) {
                close()
            } else {
                if (openPopup != null && openPopup !== this) openPopup?.close()
                popup = true
                openPopup = this
            }
        }
        return Clickable.Action.NONE
    }

    override fun getVisibleChildren(): List<Widget> = if (popup) popupItems else emptyList()

    fun clickPopupItem(event: net.minecraft.client.input.MouseButtonEvent): Boolean {
        if (!popup) return false
        if (!ScreenState.contentViewport.isInBounds(event.x, event.y)) {
            close()
            return false
        }
        val item = popupItems.firstOrNull { it.bounds.isInBounds(event) }
        if (item != null) {
            item.click(event.button())
            return true
        }
        if (!bounds.isInBounds(event)) close()
        return false
    }

    companion object {
        private var openPopup: EnumSettingWidget<*>? = null
    }
}

class BooleanSettingWidget(setting: BooleanSetting) : SettingWidget<Boolean>(setting), Hoverable, Clickable {
    override var hovered = false
    override var hoverProgress = 0f
    private var enableProgress = if (live.value) 1f else 0f

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        bounds = Bounds(x, y, width, 20)
        if (hoverProgress > 0f) {
            graphics.roundedRect(
                x - 4, y + 1, width + 8, 18,
                ScreenState.withAlpha(0xFFFFFFFF.toInt(), 0.03f * hoverProgress), radius = 5f
            )
        }

        graphics.settingLabel(
            x, y, icon(), live.name,
            iconColor = lerpColor(TEXT_MUTED, ACCENT_SOFT, hoverProgress),
            textColor = lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, hoverProgress),
        )

        val switchWidth = 22
        val switchHeight = 12
        val switchX = x + width - switchWidth
        val switchY = y + 3
        val trackColor = lerpColor(TRACK_COLOR, ACCENT, enableProgress)
        graphics.roundedRect(switchX, switchY, switchWidth, switchHeight, trackColor, radius = 6f)

        val knobSize = 8
        val knobX = (switchX + 2 + (switchWidth - 4 - knobSize) * enableProgress).toInt()
        val knobColor = lerpColor(0xFF8A869C.toInt(), 0xFFFFFFFF.toInt(), enableProgress)
        graphics.roundedRect(knobX, switchY + 2, knobSize, knobSize, knobColor, radius = 4f)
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
    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        bounds = Bounds(x, y, width, 20)
        graphics.settingLabel(x, y, icon(), live.name)
        val text = "${live.value.size} selected"
        graphics.text(fontSmall, text, x + width - fontSmall.width(text), y + 6, TEXT_MUTED, false)
    }

    override fun calculateHeight() = 20
}
