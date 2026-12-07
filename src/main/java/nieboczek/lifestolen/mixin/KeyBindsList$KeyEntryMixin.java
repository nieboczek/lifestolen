package nieboczek.lifestolen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import nieboczek.lifestolen.Lifestolen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyBindsList.KeyEntry.class)
public class KeyBindsList$KeyEntryMixin {
    @WrapOperation(method = "refreshEntry", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;getName()Ljava/lang/String;"))
    public String getTranslatedKeyMessage(KeyMapping instance, Operation<String> original) {
        boolean isSocialInteractions = instance.getDefaultKey() == InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_P);
        return isSocialInteractions && Lifestolen.INSTANCE.getKillSwitch() ? instance.getDefaultKey().getName() : original.call(instance);
    }

    @WrapOperation(method = "refreshEntry", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDefault()Z", ordinal = 0))
    public boolean isDefault(KeyMapping instance, Operation<Boolean> original) {
        boolean isSocialInteractions = instance.getDefaultKey() == InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_P);
        return (isSocialInteractions && Lifestolen.INSTANCE.getKillSwitch()) || original.call(instance);
    }
}

