package nieboczek.lifestolen.mixin;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import nieboczek.lifestolen.Lifestolen;
import nieboczek.lifestolen.module.VisualsModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FirstPersonHandsAndItems.class)
public class FirstPersonHandsAndItemsMixin {
    @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
    private void instantlyReplaceVisibleItem(
            ItemStack currentlyVisibleItem,
            ItemStack expectedItem,
            LocalPlayer player,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (Lifestolen.INSTANCE.getKillSwitch()) return;
        VisualsModule visuals = VisualsModule.INSTANCE;
        if (visuals.isEnabled() && visuals.getNoItemSwitchAnimation()) {
            cir.setReturnValue(true);
        }
    }
}
