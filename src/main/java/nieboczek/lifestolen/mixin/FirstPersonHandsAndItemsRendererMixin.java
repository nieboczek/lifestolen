package nieboczek.lifestolen.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;
import nieboczek.lifestolen.Lifestolen;
import nieboczek.lifestolen.module.VisualsModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandsAndItemsRendererMixin {
    @Inject(method = "applyItemArmTransform", at = @At("HEAD"), cancellable = true)
    private void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
        if (Lifestolen.INSTANCE.getKillSwitch()) return;

        VisualsModule visuals = VisualsModule.INSTANCE;
        if (visuals.isDisabled()) return;

        visuals.transformItem(poseStack, arm, inverseArmHeight);
        ci.cancel();
    }

    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void swingArm(float animation, PoseStack poseStack, int invert, HumanoidArm arm, CallbackInfo ci) {
        if (Lifestolen.INSTANCE.getKillSwitch()) return;
        if (VisualsModule.INSTANCE.animateSwing(animation, poseStack, invert)) ci.cancel();
    }
}
