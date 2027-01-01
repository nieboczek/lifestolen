package nieboczek.lifestolen.module.visuals.handchams

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import nieboczek.lifestolen.module.Module

object HandChamsModule : Module("Hand Chams", Category.VISUALS) {
    val itemOpacity by float("Item Opacity", 0.5f, 0f..1f, step = 0.05f)
    val blurStrength by float("Blur Strength", 3f, 0f..100f, step = 0.5f)
    val glowRadius by int("Glow Radius", 3, 0..5)
    val outerGlowExposure by float("Outer Glow Exposure", 2f, 0f..5f, step = 0.1f)
    val innerGlowExposure by float("Inner Glow Exposure", 2f, 0f..5f, step = 0.1f)
    val useHandColorAsGlow by boolean("Use Hand Color As Glow", false)
    val color by color("Color")

    override fun enable() = HandChamsRenderer.clearBuffers()

    override fun disable() = HandChamsRenderer.clearBuffers()

    fun shouldRender(): Boolean {
        if (isDisabled()) return false
        val player = mc.player ?: return false
        return !isMap(player.mainHandItem) && !isMap(player.offhandItem)
    }

    private fun isMap(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        val path = BuiltInRegistries.ITEM.getKey(stack.item).path
        return path == "map" || path == "filled_map"
    }
}
