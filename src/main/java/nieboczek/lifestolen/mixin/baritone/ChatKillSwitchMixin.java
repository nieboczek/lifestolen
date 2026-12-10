package nieboczek.lifestolen.mixin.baritone;

import baritone.api.event.events.ChatEvent;
import baritone.api.event.events.TabCompleteEvent;
import nieboczek.lifestolen.Lifestolen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// No clue why is this obfuscated.
@Mixin(targets = "baritone.w")
public class ChatKillSwitchMixin {
    @Inject(method = "onSendChatMessage", at = @At("HEAD"), cancellable = true)
    private void onSendChatMessage(ChatEvent event, CallbackInfo ci) {
        if (Lifestolen.INSTANCE.getKillSwitch()) ci.cancel();
    }

    @Inject(method = "onPreTabComplete", at = @At("HEAD"), cancellable = true)
    private void onPreTabComplete(TabCompleteEvent event, CallbackInfo ci) {
        if (Lifestolen.INSTANCE.getKillSwitch()) ci.cancel();
    }
}
