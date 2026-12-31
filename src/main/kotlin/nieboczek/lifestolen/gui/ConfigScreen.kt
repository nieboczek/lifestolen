package nieboczek.lifestolen.gui

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.gui.widget.*

class ConfigScreen : Screen(Minecraft.getInstance(), Fonts.font, Component.literal(Lifestolen.CLIENT_NAME)) {
    companion object {
        private val rootWidget = RootWidget()
    }

    private var currentlyHovered = ArrayList<Hoverable>(4)
    private var currentlyCapturing: KeyCapturer? = null
    private var currentlyDragging: Draggable? = null

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, a: Float) {
        ScreenState.guiScale = minecraft.window.guiScale.toFloat()

        val dt = a / 5f  // dt is a portion of 250ms, so all actions will animate in 250ms
        walkWidgets {
            it.tick(dt)
            if (it is Hoverable) {
                it.hoverProgress = if (it.hovered) (it.hoverProgress + dt).coerceAtMost(1f)
                else (it.hoverProgress - dt).coerceAtLeast(0f)
            }
            if (it is Draggable) {
                it.dragProgress = if (it.dragging) (it.dragProgress + dt).coerceAtMost(1f)
                else (it.dragProgress - dt).coerceAtLeast(0f)
            }
            if (it is KeyCapturer) {
                it.captureProgress = if (it.capturing) (it.captureProgress + dt).coerceAtMost(1f)
                else (it.captureProgress - dt).coerceAtLeast(0f)
            }
            return@walkWidgets false
        }

        rootWidget.render(graphics)
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        currentlyCapturing?.let {
            val action = it.captureKey(event.key)
            if (action == KeyCapturer.Action.STOP_CAPTURING) {
                currentlyCapturing = null
                it.capturing = false
            }
            return true
        }

        if (rootWidget.searchFocused) {
            rootWidget.handleSearchKey(event)
            return true
        }

        val guiKey = KeyMappingHelper.getBoundKeyOf(minecraft.options.keySocialInteractions).value
        if (event.key == guiKey || event.isEscape) onClose()
        return true
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (rootWidget.searchFocused) {
            if (event.isAllowedChatCharacter) rootWidget.handleSearchChar(event.codepointAsString())
            return true
        }
        return super.charTyped(event)
    }

    override fun mouseMoved(x: Double, y: Double) {
        currentlyHovered.forEach { it.hovered = false }
        currentlyHovered.clear()

        walkWidgets {
            if (it is Hoverable && canInteract(it, x, y)) {
                it.hovered = true
                currentlyHovered.add(it)
            }
            return@walkWidgets false
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (currentlyCapturing != null) return true
        rootWidget.searchFocused = false

        var popupItemClicked = false
        walkWidgets {
            if (it is EnumSettingWidget<*> && it.clickPopupItem(event)) {
                popupItemClicked = true
                return@walkWidgets true
            }
            return@walkWidgets false
        }
        if (popupItemClicked) return true

        walkWidgets {
            if (it is Clickable && canInteract(it, event.x, event.y)) {
                val action = it.click(event.button())

                if (action == Clickable.Action.CAPTURE_KEY) {
                    if (it !is KeyCapturer) {
                        error("${it.javaClass.simpleName} responded with Clickable.Action.CAPTURE_KEY, but is not a KeyCapturer")
                    }
                    currentlyCapturing = it
                    it.capturing = true
                }

                return@walkWidgets true
            }
            if (it is Draggable && canInteract(it, event.x, event.y)) {
                currentlyDragging = it
                it.dragging = true
                it.drag(event.x, event.y)
                return@walkWidgets true
            }
            return@walkWidgets false
        }
        return true
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return true
        currentlyDragging?.drag(event.x, event.y)
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            currentlyDragging?.let {
                it.dragging = false
                currentlyDragging = null
            }
        }
        return true
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        rootWidget.scroll(x, y, scrollY)
        return true
    }

    override fun onClose() {
        rootWidget.searchFocused = false
        walkWidgets {
            if (it is Hoverable) {
                it.hoverProgress = 0f
                it.hovered = false
            }
            return@walkWidgets false
        }
        super.onClose()
    }

    private fun canInteract(widget: Widget, x: Double, y: Double): Boolean {
        if (!widget.bounds.isInBounds(x, y)) return false
        if (widget.clipToContent && !rootWidget.contentViewport.isInBounds(x, y)) return false
        return true
    }

    private fun walkWidgets(walker: (Widget) -> Boolean) {
        val stack = ArrayList<Widget>()
        stack.add(rootWidget)
        stack.addAll(rootWidget.getVisibleChildren())

        while (stack.isNotEmpty()) {
            val w = stack.removeLast()
            if (walker(w)) return
            stack.addAll(w.getVisibleChildren())
        }
    }

    override fun extractTransparentBackground(graphics: GuiGraphicsExtractor) = graphics.blurBeforeThisStratum()
    override fun isInGameUi() = true
    override fun isPauseScreen() = false
}
