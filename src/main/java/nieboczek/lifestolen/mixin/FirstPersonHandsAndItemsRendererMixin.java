package nieboczek.lifestolen.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;
import nieboczek.lifestolen.module.VisualsModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandsAndItemsRendererMixin {
    @Inject(method = "applyItemArmTransform", at = @At("HEAD"), cancellable = true)
    private void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
        VisualsModule visuals = VisualsModule.INSTANCE;
        if (visuals.isDisabled()) return;

        float invert = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float armHeight = visuals.getNoItemSwitchAnimation() ? 0.0F : inverseArmHeight;
        poseStack.translate(
                invert * visuals.getItemOffsetX(),
                -0.52f + visuals.getItemOffsetY() + armHeight * -0.6F,
                -0.72f + visuals.getItemOffsetZ()
        );
        ci.cancel();
    }
}
