package nieboczek.lifestolen.module

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import nieboczek.lifestolen.BuildInfo
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.gui.ConfigScreen
import nieboczek.lifestolen.gui.Fonts
import nieboczek.lifestolen.gui.notification.Notifications
import java.awt.Color

object HUDModule : Module("HUD", Category.VISUALS, enabledByDefault = true) {
    val displayClientName by boolean("Display Client Name", false)
    val displayNotifications by boolean("Display Notifications")

    private const val CLIENT_BRAND_TEXT = "${Lifestolen.CLIENT_NAME} v${BuildInfo.MOD_VERSION}"

    private var safeMode = SafeMode.WAITING_FOR_TITLE_SCREEN
    private var rainbowColorOffset = 0f

    var debugScreen = false

    fun render(graphics: GuiGraphicsExtractor, a: Float) {
        val screen = mc.gui.screen()
        if (checkSafeMode(screen) || Lifestolen.killSwitch) return

        if (debugScreen) {
            val name = screen?.javaClass?.name ?: "no.screen"
            graphics.text(Fonts.fontSmall, name, 4, 24, 0xFFFFFFFFu.toInt(), true)
        }

        if (displayClientName && screen !is ConfigScreen) {
            rainbowColorOffset += a
            val hue = (rainbowColorOffset % 60f) / 60f
            val color = Color.HSBtoRGB(hue, 0.8f, 1f)
            graphics.text(Fonts.font, CLIENT_BRAND_TEXT, 4, 4, color, true)
        }

        if (displayNotifications && screen == null) Notifications.render(graphics, a / 20f)
    }

    private fun checkSafeMode(screen: Screen?): Boolean {
        // Stages:
        //  0: Mojang boot screen, don't show so the player can press the kill switch key without getting caught
        //  1: TitleScreen just seen, same as above
        //  2: just left TitleScreen, show the HUD as per the user preferences

        safeMode = when (safeMode) {
            SafeMode.OFF -> return false
            SafeMode.TITLE_SCREEN if (screen !is TitleScreen) -> SafeMode.OFF
            SafeMode.WAITING_FOR_TITLE_SCREEN if (screen is TitleScreen) -> SafeMode.TITLE_SCREEN
            else -> return true
        }
        return true
    }

    enum class SafeMode {
        WAITING_FOR_TITLE_SCREEN, TITLE_SCREEN, OFF;
    }
}