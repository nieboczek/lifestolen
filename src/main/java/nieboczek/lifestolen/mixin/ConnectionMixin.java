package nieboczek.lifestolen.mixin;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import nieboczek.lifestolen.Lifestolen;
import nieboczek.lifestolen.module.CriticalsModule;
import nieboczek.lifestolen.module.NoFallModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Shadow
    public abstract void send(Packet<?> packet);

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void send(Packet<?> packet, CallbackInfo ci) {
        if (CriticalsModule.INSTANCE.shouldCancelPacket(packet)) {
            ci.cancel();
            return;
        }

        CriticalsModule.INSTANCE.handleOutgoingPacket(packet);
        NoFallModule.INSTANCE.handlePacket(packet);

        // Make a server resource pack not required
        if (
                !Lifestolen.INSTANCE.getKillSwitch()
                && packet instanceof ServerboundResourcePackPacket(UUID id, ServerboundResourcePackPacket.Action action)
                && action == ServerboundResourcePackPacket.Action.DECLINED
        ) {
            send(new ServerboundResourcePackPacket(id, ServerboundResourcePackPacket.Action.ACCEPTED));
            send(new ServerboundResourcePackPacket(id, ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
            ci.cancel();
        }
    }
}
