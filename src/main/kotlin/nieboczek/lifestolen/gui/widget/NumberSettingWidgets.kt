package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import nieboczek.lifestolen.config.IntRangeSetting
import nieboczek.lifestolen.config.NumberSetting
import nieboczek.lifestolen.gui.Fonts.fontSmall
import nieboczek.lifestolen.gui.render.roundedRect
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT
import nieboczek.lifestolen.gui.widget.ScreenState.ACCENT_SOFT
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_PRIMARY
import nieboczek.lifestolen.gui.widget.ScreenState.TEXT_SECONDARY
import nieboczek.lifestolen.gui.widget.ScreenState.TRACK_COLOR
import nieboczek.lifestolen.gui.widget.ScreenState.lerpColor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

class NumberTypingHandler<T : Comparable<T>> {
    var typedText = ""

    fun handleKey(key: Int, value: T, valueSetter: (T) -> Unit, allowedRange: ClosedRange<T>): KeyCapturer.Action {
        when (key) {
            InputConstants.KEY_RETURN -> {
                try {
                    val value = @Suppress("unchecked_cast") run {
                        when (value) {
                            is Int -> typedText.toInt()
                            is Float -> typedText.toFloat()
                            is Double -> typedText.toDouble()
                            else -> error("NumberSetting is not Int, Float, or Double")
                        } as T
                    }
                    valueSetter(value.coerceIn(allowedRange))
                } catch (_: NumberFormatException) {
                }
                typedText = ""
                return KeyCapturer.Action.STOP_CAPTURING
            }

            InputConstants.KEY_ESCAPE -> {
                typedText = ""
                return KeyCapturer.Action.STOP_CAPTURING
            }

            InputConstants.KEY_BACKSPACE -> if (typedText.isNotEmpty()) typedText = typedText.dropLast(1)

            in Int.MIN_VALUE..Int.MAX_VALUE if typedText.length >= 32 -> {}

            InputConstants.KEY_PERIOD if value !is Int && '.' !in typedText -> typedText += '.'
            InputConstants.KEY_MINUS if typedText.isEmpty() -> typedText += '-'
            InputConstants.KEY_0 -> typedText += '0'
            InputConstants.KEY_1 -> typedText += '1'
            InputConstants.KEY_2 -> typedText += '2'
            InputConstants.KEY_3 -> typedText += '3'
            InputConstants.KEY_4 -> typedText += '4'
            InputConstants.KEY_5 -> typedText += '5'
            InputConstants.KEY_6 -> typedText += '6'
            InputConstants.KEY_7 -> typedText += '7'
            InputConstants.KEY_8 -> typedText += '8'
            InputConstants.KEY_9 -> typedText += '9'
        }
        return KeyCapturer.Action.NONE
    }
}

class NumberValueWidget(
    private val textFunc: () -> String,
    private val onKeyPressed: (Int) -> KeyCapturer.Action,
) : Widget(), Hoverable, Clickable, KeyCapturer {
    override var hovered = false
    override var hoverProgress = 0f
    override var capturing = false
    override var captureProgress = 0f

    fun render(graphics: GuiGraphicsExtractor, rightX: Int, y: Int) {
        val text = textFunc()
        val hitWidth = max(56, fontSmall.width(text) + 12)
        bounds = Bounds(rightX - hitWidth, y + 1, hitWidth, 16)

        val textX = rightX - fontSmall.width(text)
        val color = if (capturing) ACCENT_SOFT else lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, hoverProgress)
        graphics.text(fontSmall, text, textX, y + 6, color, false)

        if (capturing) {
            graphics.roundedRect(textX, y + 15, fontSmall.width(text), 1, ACCENT, radius = 0.5f)
        } else if (hoverProgress > 0f) {
            graphics.roundedRect(
                textX, y + 15, fontSmall.width(text), 1,
                ScreenState.withAlpha(ACCENT_SOFT, hoverProgress), radius = 0.5f
            )
        }
    }

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) return Clickable.Action.CAPTURE_KEY
        return Clickable.Action.NONE
    }

    override fun captureKey(key: Int) = onKeyPressed(key)
}

class SliderWidget<T : Comparable<T>>(private val setting: NumberSetting<T>) : Widget(), Draggable {
    override var dragging = false
    override var dragProgress = 0f

    private var displayValue: Double = (setting.value as Number).toDouble()
    private var railX = 0
    private var railWidth = 0
    private val handleSize = 8

    private val hoverable = HoverableWidget()

    fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val trackY = y + 7
        val trackHeight = 3
        railX = x
        railWidth = width

        graphics.roundedRect(x, trackY, width, trackHeight, TRACK_COLOR, radius = 1.5f)

        val t = valueToT(displayValue).toFloat()
        val fillWidth = (width * t).toInt()
        if (fillWidth > 0) {
            graphics.roundedRect(x, trackY, fillWidth.coerceAtLeast(3), trackHeight, ACCENT, radius = 1.5f)
        }

        val headX = x + ((width - handleSize) * t).toInt()
        val active = max(hoverable.hoverProgress, dragProgress)
        val headColor = lerpColor(0xFFC9C1E2.toInt(), 0xFFFFFFFF.toInt(), active)
        graphics.roundedRect(headX, y + 4, handleSize, handleSize, headColor, radius = 4f)

        hoverable.bounds = Bounds(headX - 3, y + 1, handleSize + 6, handleSize + 6)
        bounds = Bounds(x, y, width, 16)
    }

    override fun drag(x: Double, y: Double) {
        val min = (setting.allowed.start as Number).toDouble()
        val max = (setting.allowed.endInclusive as Number).toDouble()
        val step = (setting.step as Number).toDouble()

        val effectiveWidth = (railWidth - handleSize).toDouble()
        if (effectiveWidth <= 0) return

        val t = ((x - railX - (handleSize / 2.0)) / effectiveWidth).coerceIn(0.0, 1.0)
        val raw = min + (max - min) * t
        val snapped = round(raw / step) * step
        val clamped = snapped.coerceIn(min, max)

        @Suppress("UNCHECKED_CAST") run {
            setting.value = when (setting.value) {
                is Double -> clamped as T
                is Float -> clamped.toFloat() as T
                is Int -> clamped.toInt() as T
                else -> clamped as T
            }
        }
    }

    override fun tick(dt: Float) {
        val target = (setting.value as Number).toDouble()
        displayValue += (target - displayValue) * dt
    }

    private fun valueToT(value: Double): Double {
        val min = (setting.allowed.start as Number).toDouble()
        val max = (setting.allowed.endInclusive as Number).toDouble()
        if (max == min) return 0.0
        return ((value - min) / (max - min)).coerceIn(0.0, 1.0)
    }

    override fun getVisibleChildren() = listOf(hoverable)
}

class NumberSettingWidget<T : Comparable<T>>(val setting: NumberSetting<T>) : SettingWidget<T>(setting) {
    private val slider = SliderWidget(setting)
    private val typingHandler = NumberTypingHandler<T>()
    private val box = NumberValueWidget({
        when {
            typingHandler.typedText.isNotEmpty() -> typingHandler.typedText
            else -> formattedValue(live.value)
        }
    }, { key ->
        typingHandler.handleKey(key, setting.value, { setting.value = it }, setting.allowed)
    })

    private fun formattedValue(value: T): String {
        val base = when (value) {
            is Int -> value.toString()
            else -> {
                val decimalPlaces = setting.step.toString().substringAfter('.', "").length
                "%.${decimalPlaces}f".format(value)
            }
        }
        return if (setting.suffix.isNotEmpty()) "$base ${setting.suffix}" else base
    }

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        bounds = Bounds(x, y, width, calculateHeight())
        graphics.settingLabel(x, y, icon(), live.name)
        box.render(graphics, x + width, y)
        slider.render(graphics, x, y + SETTING_LABEL_HEIGHT, width)
    }

    override fun calculateHeight() = SETTING_LABEL_HEIGHT + 16
    override fun getVisibleChildren() = listOf(box, slider)
}

class IntRangeSettingWidget(val setting: IntRangeSetting) : SettingWidget<IntRange>(setting) {
    private val slider = IntRangeSliderWidget(setting)

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        bounds = Bounds(x, y, width, calculateHeight())
        graphics.settingLabel(x, y, icon(), live.name)

        val suffix = if (setting.suffix.isNotEmpty()) " ${setting.suffix}" else ""
        val text = "${live.value.first} - ${live.value.last}$suffix"
        graphics.text(fontSmall, text, x + width - fontSmall.width(text), y + 6, TEXT_SECONDARY, false)

        slider.render(graphics, x, y + SETTING_LABEL_HEIGHT, width)
    }

    override fun calculateHeight() = SETTING_LABEL_HEIGHT + 16
    override fun getVisibleChildren(): List<Widget> = listOf(slider)
}

private class IntRangeSliderWidget(private val setting: IntRangeSetting) : Widget(), Draggable {
    override var dragging = false
    override var dragProgress = 0f

    private val hoverableFirst = HoverableWidget()
    private val hoverableLast = HoverableWidget()

    private var railX = 0
    private var railWidth = 0
    private var draggingFirst = true
    private var dragStarted = false
    private var displayFirst = setting.value.first.toDouble()
    private var displayLast = setting.value.last.toDouble()
    private val handleSize = 8

    fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        railX = x
        railWidth = width
        val trackY = y + 7
        val trackHeight = 3

        val start = headX(displayFirst, x, width).toInt()
        val end = headX(displayLast, x, width).toInt()

        hoverableFirst.bounds = Bounds(start - 3, y + 1, handleSize + 6, handleSize + 6)
        hoverableLast.bounds = Bounds(end - 3, y + 1, handleSize + 6, handleSize + 6)

        val firstProgress = max(if (draggingFirst) dragProgress else 0f, hoverableFirst.hoverProgress)
        val lastProgress = max(if (!draggingFirst) dragProgress else 0f, hoverableLast.hoverProgress)
        val colorFirst = lerpColor(0xFFC9C1E2.toInt(), 0xFFFFFFFF.toInt(), firstProgress)
        val colorLast = lerpColor(0xFFC9C1E2.toInt(), 0xFFFFFFFF.toInt(), lastProgress)

        graphics.roundedRect(x, trackY, width, trackHeight, TRACK_COLOR, radius = 1.5f)
        graphics.roundedRect(start + handleSize / 2, trackY, (end - start).coerceAtLeast(1), trackHeight, ACCENT, radius = 1.5f)
        graphics.roundedRect(start, y + 4, handleSize, handleSize, colorFirst, radius = 4f)
        graphics.roundedRect(end, y + 4, handleSize, handleSize, colorLast, radius = 4f)

        bounds = Bounds(x, y, width, 16)
    }

    override fun drag(x: Double, y: Double) {
        if (!dragStarted) {
            val firstX = headX(setting.value.first.toDouble(), railX, railWidth) + handleSize / 2f
            val lastX = headX(setting.value.last.toDouble(), railX, railWidth) + handleSize / 2f
            draggingFirst = abs(x - firstX) <= abs(x - lastX)
            dragStarted = true
        }

        val minValue = setting.allowed.first
        val maxValue = setting.allowed.last
        val effectiveWidth = railWidth - handleSize
        if (effectiveWidth <= 0 || maxValue <= minValue) return

        val t = ((x - railX - handleSize / 2.0) / effectiveWidth).coerceIn(0.0, 1.0)
        val raw = minValue + (maxValue - minValue) * t
        val snapped =
            (minValue + round((raw - minValue) / setting.step) * setting.step).toInt().coerceIn(minValue, maxValue)
        val current = setting.value
        setting.value = if (draggingFirst) IntRange(snapped.coerceAtMost(current.last), current.last)
        else IntRange(current.first, snapped.coerceAtLeast(current.first))
    }

    override fun tick(dt: Float) {
        if (!dragging) dragStarted = false
        val speed = dt.coerceIn(0f, 1f)
        displayFirst += (setting.value.first - displayFirst) * speed
        displayLast += (setting.value.last - displayLast) * speed
        if (abs(setting.value.first - displayFirst) < 0.001) displayFirst = setting.value.first.toDouble()
        if (abs(setting.value.last - displayLast) < 0.001) displayLast = setting.value.last.toDouble()
    }

    private fun headX(value: Double, x: Int, width: Int): Float {
        val minValue = setting.allowed.first.toDouble()
        val range = setting.allowed.last.toDouble() - minValue
        val t = if (range == 0.0) 0f else ((value - minValue) / range).toFloat().coerceIn(0f, 1f)
        return x + (width - handleSize) * t
    }

    override fun getVisibleChildren() = listOf(hoverableFirst, hoverableLast)
}
