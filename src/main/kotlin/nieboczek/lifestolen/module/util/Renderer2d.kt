package nieboczek.lifestolen.module.util

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.TitleScreen
import nieboczek.lifestolen.BuildInfo
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.gui.ConfigScreen
import nieboczek.lifestolen.gui.Fonts
import nieboczek.lifestolen.gui.notification.Notifications
import java.awt.Color

object Renderer2d {
    private const val CLIENT_BRAND_TEXT = "${Lifestolen.CLIENT_NAME} v${BuildInfo.MOD_VERSION}"

    private var seenTitleScreen: Byte = 0
    private var rainbowColorOffset = 0f
    var debugScreen = false

    fun render(graphics: GuiGraphicsExtractor, a: Float) {
        if (Lifestolen.killSwitch) return
        val screen = Minecraft.getInstance().gui.screen()

        // Stages:
        //  0: Mojang boot screen, don't show so the player can press the kill switch key without getting caught
        //  1: TitleScreen just seen, don't show so the player can press the kill switch key without getting caught
        //  2: just left TitleScreen, show the GUI as per the user preferences
        if (seenTitleScreen == 0.toByte()) {
            if (screen is TitleScreen) seenTitleScreen = 1
            return
        } else if (seenTitleScreen == 1.toByte()) {
            if (screen !is TitleScreen) seenTitleScreen = 2
            else return
        }

        if (debugScreen) {
            val name = screen?.javaClass?.name ?: "no.screen"
            graphics.text(Fonts.fontSmall, name, 4, 24, 0xFFFFFFFFu.toInt(), true)
        }

        if (screen is ConfigScreen) return

        if (Lifestolen.cfg.renderClientBrandText) {
            rainbowColorOffset += a
            val hue = (rainbowColorOffset % 60f) / 60f
            val color = Color.HSBtoRGB(hue, 0.8f, 1f)
            graphics.text(Fonts.font, CLIENT_BRAND_TEXT, 4, 4, color, true)
        }

        if (screen == null) Notifications.render(graphics, a / 20f)
    }
}