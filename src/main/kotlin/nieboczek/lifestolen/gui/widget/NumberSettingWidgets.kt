package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import nieboczek.lifestolen.config.setting.IntRangeSetting
import nieboczek.lifestolen.config.setting.NumberSetting
import nieboczek.lifestolen.gui.render.rect
import nieboczek.lifestolen.gui.render.roundedRect
import nieboczek.lifestolen.gui.widget.ScreenState.FONT_SMALL_HEIGHT
import nieboczek.lifestolen.gui.widget.ScreenState.OUTLINE_COLOR
import nieboczek.lifestolen.gui.widget.ScreenState.lerpColor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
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

            InputConstants.KEY_BACKSPACE -> typedText = typedText.substring(0, typedText.length - 1)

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

class SliderWidget<T : Comparable<T>>(private val setting: NumberSetting<T>) : Widget(), Draggable {
    override var dragging = false
    override var dragProgress = 0f

    private var displayValue: Double = (setting.value as Number).toDouble()
    private var railX = 0
    private var railWidth = 0
    private var headSize = FONT_SMALL_HEIGHT

    private val hoverable = HoverableWidget()

    fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val railColor = OUTLINE_COLOR
        val headColor = lerpColor(0xFF999999.toInt(), 0xFFBBBBBB.toInt(), max(hoverable.hoverProgress, dragProgress))

        val ax = x - width
        val ay = y + FONT_SMALL_HEIGHT + 4

        graphics.rect(ax.toFloat(), ay + 2.5f, width.toFloat(), 1f, railColor)

        val size = FONT_SMALL_HEIGHT
        val headX = headX(displayValue, ax, width, size)

        graphics.roundedRect(headX, ay.toFloat(), size.toFloat(), size.toFloat(), headColor, radius = 3.5f)
        hoverable.bounds = Bounds(headX.toInt(), ay, size, size)

        railX = ax
        railWidth = width
        headSize = size
        bounds = Bounds(ax, ay, width, size)
    }

    override fun drag(x: Double, y: Double) {
        val min = (setting.allowed.start as Number).toDouble()
        val max = (setting.allowed.endInclusive as Number).toDouble()
        val step = (setting.step as Number).toDouble()

        val effectiveWidth = (railWidth - headSize).toDouble()
        if (effectiveWidth <= 0) return

        val t = ((x - railX - (headSize / 2)) / effectiveWidth).coerceIn(0.0, 1.0)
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

    private fun headX(value: Double, x: Int, width: Int, headSize: Int): Float {
        val min = (setting.allowed.start as Number).toDouble()
        val max = (setting.allowed.endInclusive as Number).toDouble()
        val t = ((value - min) / (max - min)).toFloat().coerceIn(0f, 1f)
        return x + ((width - headSize) * t)
    }

    override fun getVisibleChildren() = listOf(hoverable)
}

class NumberSettingWidget<T : Comparable<T>>(val setting: NumberSetting<T>) : SettingWidget<T>(setting) {
    private val slider = SliderWidget(setting)
    private val typingHandler = NumberTypingHandler<T>()
    private val box = BoxValueDisplayWidget(20, {
        when {
            typingHandler.typedText.isNotEmpty() -> typingHandler.typedText
            live.value is Int -> live.value.toString()
            else -> {
                val decimalPlaces = setting.step.toString().substringAfter('.', "").length
                "%.${decimalPlaces}f".format(live.value)
            }
        }
    }, { key ->
        val action = typingHandler.handleKey(key, setting.value, { setting.value = it }, setting.allowed)
        return@BoxValueDisplayWidget action
    })

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        box.render(graphics, x, y)
        slider.render(graphics, x, y, width)
    }

    override fun getVisibleChildren() = listOf(box, slider)
    override fun calculateHeight() = FONT_SMALL_HEIGHT + 2 + FONT_SMALL_HEIGHT
}

class IntRangeSettingWidget(setting: IntRangeSetting) : SettingWidget<IntRange>(setting) {
    private val slider = IntRangeSliderWidget(setting)
    private val typingHandlerFirst = NumberTypingHandler<Int>()
    private val boxFirst = BoxValueDisplayWidget(20, {
        when {
            typingHandlerFirst.typedText.isNotEmpty() -> typingHandlerFirst.typedText
            else -> live.value.first.toString()
        }
    }, { key ->
        return@BoxValueDisplayWidget typingHandlerFirst.handleKey(
            key,
            setting.value.first,
            { setting.value = IntRange(min(it, setting.value.last), setting.value.last) },
            setting.allowed
        )
    })

    private val typingHandlerLast = NumberTypingHandler<Int>()
    private val boxLast = BoxValueDisplayWidget(20, {
        when {
            typingHandlerLast.typedText.isNotEmpty() -> typingHandlerLast.typedText
            else -> live.value.last.toString()
        }
    }, { key ->
        return@BoxValueDisplayWidget typingHandlerLast.handleKey(
            key,
            setting.value.last,
            { setting.value = IntRange(setting.value.first, max(it, setting.value.last)) },
            setting.allowed
        )
    })

    override fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        boxFirst.render(graphics, x - 28, y)
        boxLast.render(graphics, x, y)
        graphics.rect(x - 27f, y + 2.5f, 6f, 1f, ScreenState.HOVERED_OUTLINE_COLOR)

        slider.render(graphics, x, y, width)
    }

    override fun getVisibleChildren() = listOf(boxFirst, boxLast, slider)
    override fun calculateHeight() = FONT_SMALL_HEIGHT + 2 + FONT_SMALL_HEIGHT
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

    fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int) {
        val railX = x - width
        val railY = y + FONT_SMALL_HEIGHT + 4
        val size = FONT_SMALL_HEIGHT

        val start = headX(displayFirst, railX, width, size)
        val end = headX(displayLast, railX, width, size)

        hoverableFirst.bounds = Bounds(start.toInt(), railY, size, size)
        hoverableLast.bounds = Bounds(end.toInt(), railY, size, size)

        val firstProgress = max(if (draggingFirst) dragProgress else 0f, hoverableFirst.hoverProgress)
        val colorFirst = lerpColor(0xFF999999.toInt(), 0xFFBBBBBB.toInt(), firstProgress)
        val lastProgress = max(if (!draggingFirst) dragProgress else 0f, hoverableLast.hoverProgress)
        val colorLast = lerpColor(0xFF999999.toInt(), 0xFFBBBBBB.toInt(), lastProgress)

        graphics.rect(railX.toFloat(), railY + 2.5f, width.toFloat(), 1f, OUTLINE_COLOR)
        graphics.rect(start + size / 2f, railY + 2.5f, end - start, 1f, ScreenState.HOVERED_OUTLINE_COLOR)
        graphics.roundedRect(start, railY.toFloat(), size.toFloat(), size.toFloat(), colorFirst, radius = 3.5f)
        graphics.roundedRect(end, railY.toFloat(), size.toFloat(), size.toFloat(), colorLast, radius = 3.5f)

        this.railX = railX
        railWidth = width
        bounds = Bounds(railX, railY, width, size)
    }

    override fun drag(x: Double, y: Double) {
        val size = FONT_SMALL_HEIGHT

        if (!dragStarted) {
            val firstX = headX(setting.value.first.toDouble(), railX, railWidth, size) + size / 2f
            val lastX = headX(setting.value.last.toDouble(), railX, railWidth, size) + size / 2f
            draggingFirst = abs(x - firstX) <= abs(x - lastX)
            dragStarted = true
        }

        val minValue = setting.allowed.first
        val maxValue = setting.allowed.last
        val effectiveWidth = railWidth - size
        if (effectiveWidth <= 0 || maxValue <= minValue) return

        val t = ((x - railX - size / 2.0) / effectiveWidth).coerceIn(0.0, 1.0)
        val raw = minValue + (maxValue - minValue) * t
        val snapped =
            (minValue + round((raw - minValue) / setting.step) * setting.step).toInt().coerceIn(minValue, maxValue)
        val current = setting.value
        setting.value = if (draggingFirst) IntRange(snapped.coerceAtMost(current.last), current.last)
        else IntRange(current.first, snapped.coerceAtLeast(current.first))
    }

    override fun tick(dt: Float) {
        if (!dragging) dragStarted = false
        displayFirst += (setting.value.first - displayFirst) * dt
        displayLast += (setting.value.last - displayLast) * dt
    }

    private fun headX(value: Double, x: Int, width: Int, size: Int): Float {
        val minValue = setting.allowed.first.toDouble()
        val range = setting.allowed.last.toDouble() - minValue
        val t = if (range == 0.0) 0f else ((value - minValue) / range).toFloat().coerceIn(0f, 1f)
        return x + (width - size) * t
    }

    override fun getVisibleChildren() = listOf(hoverableFirst, hoverableLast)
}
