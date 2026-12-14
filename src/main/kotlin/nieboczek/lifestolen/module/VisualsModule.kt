package nieboczek.lifestolen.module

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.util.Mth
import net.minecraft.world.entity.HumanoidArm
import nieboczek.lifestolen.config.serializer.base.EnumSerializer

object VisualsModule : Module("Visuals", Category.VISUALS) {
    val noVignette by boolean("No Vignette", true)
    val noItemSwitchAnimation by boolean("No Item Switch Animation", false)

    val itemOffsetX by float("Item Offset X", 0.56f, -4f..4f, step = 0.01f)
    val itemOffsetY by float("Item Offset Y", 0f, -2.5f..2.5f, step = 0.01f)
    val itemOffsetZ by float("Item Offset Z", 0f, -3f..0f, step = 0.01f)

    val swingDuration by int("Swing Duration", 6, 2..20, "ticks")
    val swingAnimation by enum("Swing Animation", SwingAnimation.DEFAULT)

    /** Returning false should animate the default animation from Minecraft */
    fun animateSwing(animation: Float, poseStack: PoseStack, invert: Int): Boolean {
        when (swingAnimation) {
            SwingAnimation.DEFAULT -> return false
            SwingAnimation.NONE -> {}
            SwingAnimation.FORWARD_SPIN, SwingAnimation.SIDEWAYS_SPIN -> {
                poseStack.rotate(Axis.XN, Mth.TWO_PI * animation * invert)
            }
            SwingAnimation.SIDEWAYS -> {
                poseStack.rotate(Axis.XN, 30f * Mth.DEG_TO_RAD * Mth.sin(animation * Math.PI) * invert)
            }
        }
        return true
    }

    fun transformItem(poseStack: PoseStack, arm: HumanoidArm, inverseArmHeight: Float) {
        val invert = if (arm == HumanoidArm.RIGHT) 1f else -1f
        val armHeight = if (noItemSwitchAnimation) 0f else inverseArmHeight

        poseStack.translate(
            invert * itemOffsetX,
            -0.52f + itemOffsetY + armHeight * -0.6f,
            -0.72f + itemOffsetZ
        )

        if (swingAnimation == SwingAnimation.SIDEWAYS) {
            poseStack.rotate(Axis.XP, 15f * Mth.DEG_TO_RAD)
            poseStack.rotate(Axis.YP, 15f * Mth.DEG_TO_RAD * invert)
            poseStack.rotate(Axis.ZP, Mth.HALF_PI)
        } else if (swingAnimation == SwingAnimation.SIDEWAYS_SPIN) {
            poseStack.rotate(Axis.XP, 15f * Mth.DEG_TO_RAD)
            poseStack.rotate(Axis.ZP, Mth.HALF_PI)
        }
    }

    enum class SwingAnimation(override val string: String) : EnumSerializer.Serializable<SwingAnimation> {
        DEFAULT("Default"),
        NONE("None"),
        FORWARD_SPIN("ForwardSpin"),
        SIDEWAYS_SPIN("SidewaysSpin"),
        SIDEWAYS("Sideways");

        override val values = entries
    }
}
