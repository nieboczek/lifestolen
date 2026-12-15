package nieboczek.lifestolen.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import nieboczek.lifestolen.Lifestolen;
import nieboczek.lifestolen.module.VisualsModule;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.SwingState.class)
public abstract class LivingEntity$SwingStateMixin {
    @Shadow
    private int ticks;
    @Shadow
    protected abstract void start(InteractionHand hand, SwingAnimation animation, int durationTicks);

    @Inject(method = "startIfAble", at = @At("HEAD"), cancellable = true)
    private void startIfAbleA(InteractionHand hand, SwingAnimation animation, int durationTicks, CallbackInfoReturnable<Boolean> cir) {
        if (Lifestolen.INSTANCE.getKillSwitch()) return;

        VisualsModule visuals = VisualsModule.INSTANCE;
        if (visuals.isDisabled() || !visuals.getSwingAnimation().isSpin()) return;

        if (ticks >= visuals.getSwingDuration()) {
            start(hand, animation, durationTicks);
            cir.setReturnValue(true);
        }
    }

    @ModifyExpressionValue(
            method = "startIfAble",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity$SwingDescription;durationTicks:I", opcode = Opcodes.GETFIELD)
    )
    private int startIfAbleB(int original) {
        if (Lifestolen.INSTANCE.getKillSwitch()) return original;

        VisualsModule visuals = VisualsModule.INSTANCE;
        if (visuals.isDisabled() || !visuals.getSwingAnimation().isSpin()) return original;

        return visuals.getSwingDuration() * 2; // times 2 since the code then divides by 2
    }
}
