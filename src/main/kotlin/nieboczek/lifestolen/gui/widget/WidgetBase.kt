package nieboczek.lifestolen.gui.widget

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.input.MouseButtonEvent

abstract class Widget {
    var bounds: Bounds = Bounds()

    /** Widgets inside the scrolling content area only accept input while the pointer is over the viewport. */
    var clipToContent = false

    open fun getVisibleChildren() = listOf<Widget>()
    open fun tick(dt: Float) {}

    fun markClipRecursive() {
        clipToContent = true
        getVisibleChildren().forEach { it.markClipRecursive() }
    }

    fun hideRecursive() {
        bounds = Bounds()
        getVisibleChildren().forEach { it.hideRecursive() }
    }
}

interface Hoverable {
    var hovered: Boolean
    var hoverProgress: Float
}

interface Draggable {
    var dragging: Boolean
    var dragProgress: Float

    fun drag(x: Double, y: Double)
}

interface Clickable {
    fun click(button: Int): Action

    enum class Action {
        NONE, CAPTURE_KEY;
    }
}

interface KeyCapturer {
    var capturing: Boolean
    var captureProgress: Float

    fun captureKey(key: Int): Action

    enum class Action {
        NONE, STOP_CAPTURING;
    }
}

class ClickableWidget(private val onClick: (Int) -> Clickable.Action) : Widget(), Clickable {
    override fun click(button: Int) = onClick(button)
}

class HoverButtonWidget(val onClick: () -> Unit) : Widget(), Hoverable, Clickable {
    override var hovered = false
    override var hoverProgress = 0f

    override fun click(button: Int): Clickable.Action {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) onClick()
        return Clickable.Action.NONE
    }
}

class HoverableWidget : Widget(), Hoverable {
    override var hovered = false
    override var hoverProgress = 0f
}

class Bounds(val x: Int = 0, val y: Int = 0, val width: Int = 0, val height: Int = 0) {
    val x2: Int = x + width
    val y2: Int = y + height

    fun isInBounds(event: MouseButtonEvent) = isInBounds(event.x, event.y)
    fun isInBounds(cx: Double, cy: Double) = cx >= x && cy >= y && cx <= x2 && cy <= y2
}
