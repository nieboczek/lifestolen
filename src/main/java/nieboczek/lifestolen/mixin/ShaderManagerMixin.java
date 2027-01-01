package nieboczek.lifestolen.mixin;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import nieboczek.lifestolen.gui.render.GuiRenderPipelines;
import nieboczek.lifestolen.module.visuals.handchams.HandChamsPipelines;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(ShaderManager.class)
public class ShaderManagerMixin {
    @Inject(method = "reload", at = @At("HEAD"))
    private void reload(
            PreparableReloadListener.SharedState currentReload,
            Executor taskExecutor,
            PreparableReloadListener.PreparationBarrier preparationBarrier,
            Executor reloadExecutor,
            CallbackInfoReturnable<CompletableFuture<Void>> cir
    ) {
        GuiRenderPipelines ignored = GuiRenderPipelines.INSTANCE;
        HandChamsPipelines ignored2 = HandChamsPipelines.INSTANCE;
    }
}
