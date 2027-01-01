package nieboczek.lifestolen

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.Entity
import nieboczek.lifestolen.command.Commands
import nieboczek.lifestolen.config.ClientConfig
import nieboczek.lifestolen.config.ConfigManager
import nieboczek.lifestolen.gui.ConfigScreen
import nieboczek.lifestolen.gui.Fonts
import nieboczek.lifestolen.gui.friedsvg.FriedSvg
import nieboczek.lifestolen.gui.notification.AntiCheatDetector
import nieboczek.lifestolen.gui.notification.Notifications
import nieboczek.lifestolen.module.*
import nieboczek.lifestolen.module.util.RotationUtil
import nieboczek.lifestolen.module.visuals.handchams.HandChamsModule
import nieboczek.lifestolen.module.visuals.handchams.HandChamsRenderer
import org.slf4j.Logger
import org.slf4j.LoggerFactory

object Lifestolen : ClientModInitializer {
    const val MOD_ID = "lifestolen"
    const val CLIENT_NAME = "Lifestolen"

    val log: Logger = LoggerFactory.getLogger(CLIENT_NAME)
    val modules = mutableListOf<Module>()

    lateinit var cfg: ClientConfig
        private set
    var killSwitch = false
        private set

    /** Modules that have been enabled before the kill switch was activated. */
    private val killSwitchedModules = mutableListOf<Module>()
    private var firstTickWithPlayer = false

    fun identifier(path: String) = Identifier.fromNamespaceAndPath(MOD_ID, path)
    fun isFriend(player: Entity) = cfg.friends.contains(player.name.string)

    fun reset() {
        if (FreeCamModule.isEnabled()) FreeCamModule.toggle()
        RotationUtil.reset()
        CriticalsModule.reset()
    }

    fun render3d() {
        // killSwitch checked for in caller (GameRendererMixin#renderLevel)
        modules.forEach { if (it.isEnabled()) it.render3d() }
    }

    /** Omits function calls that might require a player, unlike [toggleKillSwitch] */
    fun toggleKillSwitchInMenu() {
        killSwitch = !killSwitch
    }

    fun toggleKillSwitch() {
        killSwitch = !killSwitch
        toggleKillSwitchedModules()
    }

    private fun toggleKillSwitchedModules() {
        if (killSwitch) {
            reset()
            Notifications.clear()
            modules.forEach {
                if (it.isEnabled()) {
                    it.toggle()
                    killSwitchedModules.add(it)
                }
            }
        } else {
            killSwitchedModules.forEach { it.toggle() }
            killSwitchedModules.clear()
        }
    }

    override fun onInitializeClient() {
        FakeLagChannelHandler.init()
        AntiCheatDetector.init()
        FriedSvg.init()
        Commands.init()

        ClientLifecycleEvents.CLIENT_STARTED.register { this.clientStarted() }
        ClientLifecycleEvents.CLIENT_STOPPING.register { this.clientStopping() }
        ClientTickEvents.END_CLIENT_TICK.register { mc -> this.clientTick(mc) }
    }

    private fun clientStarted() {
        modules.add(KillAuraModule)
        modules.add(CriticalsModule)
        modules.add(AutoTotemModule)
        modules.add(AutoWebModule)
        modules.add(AutoTrapModule)

        modules.add(FakeLagModule)
        modules.add(NoPushModule)
        modules.add(FlyModule)
        modules.add(NoFallModule)
        modules.add(InvMoveModule)
        modules.add(BoatFlyModule)
        modules.add(ScaffoldModule)

        modules.add(HUDModule)
        modules.add(VisualsModule)
        modules.add(FreeCamModule)
        modules.add(TracersModule)
        modules.add(ESPModule)
        modules.add(StorageESPModule)
        modules.add(ChinaHatModule)
        modules.add(FullBrightModule)
        modules.add(XRayModule)
        modules.add(HandChamsModule)

        log.info("Loaded {} modules", modules.size)
        cfg = ConfigManager.loadConfig()
        Fonts.load()
    }

    private fun clientStopping() {
        ConfigManager.saveConfig()
        HandChamsRenderer.clearBuffers()
    }

    private fun clientTick(mc: Minecraft) {
        val noScreen = mc.gui.screen() == null
        while (mc.options.keySocialInteractions.consumeClick()) {
            if (noScreen && !killSwitch) mc.gui.setScreen(ConfigScreen())
            else mc.gui.setScreen(null)
        }

        if (killSwitch || mc.player == null) return
        if (!firstTickWithPlayer) {
            firstTickWithPlayer = true
            toggleKillSwitchedModules()
        }

        for (module in modules) {
            if (module.isEnabled()) module.tick()
            if (noScreen) module.handleBindPress()
        }
    }
}
