package nieboczek.lifestolen.mixin;

import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import nieboczek.lifestolen.Lifestolen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientCommonPacketListenerImpl.class)
public class ClientCommonPacketListenerImplMixin {
    @ModifyExpressionValue(
            method = "handleResourcePackPush",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/common/ClientboundResourcePackPushPacket;required()Z")
    )
    private boolean makeRequiredPackDeclinable(boolean required) {
        return required && Lifestolen.INSTANCE.getKillSwitch();
    }
}
