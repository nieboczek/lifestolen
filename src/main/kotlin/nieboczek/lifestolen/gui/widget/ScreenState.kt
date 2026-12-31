package nieboczek.lifestolen.gui.widget

import kotlin.math.roundToInt

object ScreenState {
    const val FONT_BIG_HEIGHT = 12
    const val FONT_HEIGHT = 8
    const val FONT_SMALL_HEIGHT = 6
    const val FONT_EXTRA_SMALL_HEIGHT = 4

    const val WINDOW_FILL = 0xF213121B.toInt()
    const val WINDOW_BORDER = 0x33FFFFFF.toInt()
    const val CARD_FILL = 0xFF191823.toInt()
    const val CARD_FILL_HOVER = 0xFF1D1B2A.toInt()
    const val CARD_BORDER = 0xFF2B2939.toInt()
    const val CARD_BORDER_ACTIVE = 0xFF4A426B.toInt()
    const val CONTROL_FILL = 0xFF232130.toInt()
    const val CONTROL_FILL_HOVER = 0xFF2B283B.toInt()
    const val CONTROL_BORDER = 0xFF302D41.toInt()
    const val TRACK_COLOR = 0xFF2E2C3E.toInt()
    const val ACCENT = 0xFF9A7CFF.toInt()
    const val ACCENT_SOFT = 0xFFB6A4FF.toInt()
    const val ACCENT_DIM = 0xFF5E4F9E.toInt()
    const val TEXT_PRIMARY = 0xFFF1EEF9.toInt()
    const val TEXT_SECONDARY = 0xFFB7B3C8.toInt()
    const val TEXT_MUTED = 0xFF7A768E.toInt()
    const val TEXT_FAINT = 0xFF555168.toInt()
    const val STAR_ACTIVE = 0xFFF5C45A.toInt()
    const val DIVIDER = 0x14FFFFFF.toInt()

    var contentViewport = Bounds()
    var guiScale = 1f

    fun strokeWidth(): Int = guiScale.roundToInt().coerceAtLeast(1)

    fun lerpColor(start: Int, target: Int, progress: Float): Int {
        val startA = (start shr 24) and 0xFF
        val startR = (start shr 16) and 0xFF
        val startG = (start shr 8) and 0xFF
        val startB = start and 0xFF
        val a = (startA + ((((target shr 24) and 0xFF) - startA) * progress).toInt()) shl 24
        val r = (startR + ((((target shr 16) and 0xFF) - startR) * progress).toInt()) shl 16
        val g = (startG + ((((target shr 8) and 0xFF) - startG) * progress).toInt()) shl 8
        val b = startB + (((target and 0xFF) - startB) * progress).toInt()
        return a or r or g or b
    }

    fun withAlpha(color: Int, alpha: Float): Int {
        val a = (((color ushr 24) and 0xFF) * alpha.coerceIn(0f, 1f)).toInt()
        return (color and 0xFFFFFF) or (a shl 24)
    }
}
