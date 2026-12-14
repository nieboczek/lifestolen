package nieboczek.lifestolen.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import nieboczek.lifestolen.Lifestolen;
import nieboczek.lifestolen.module.VisualsModule;
import nieboczek.lifestolen.module.util.RotationUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @ModifyReturnValue(method = "getModifiedSwingDuration", at = @At("RETURN"))
    private int getModifiedSwingDuration(int original) {
        if (Lifestolen.INSTANCE.getKillSwitch()) return original;

        VisualsModule visuals = VisualsModule.INSTANCE;
        if (visuals.isDisabled()) return original;

        return (Object) this instanceof Player ? visuals.getSwingDuration() : original;
    }

    @ModifyExpressionValue(
            method = "jumpFromGround",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getYRot()F")
    )
    private float jumpFromGround(float original) {
        if (Minecraft.getInstance().player != (Object) this) return original;
        RotationUtil.Rotation rot = RotationUtil.INSTANCE.spoofedRotation();
        return rot == null ? original : rot.getY();
    }
}
