package io.github.poisonousmushroom.mixin.client;

import io.github.poisonousmushroom.client.HallucinationOverlay;
import io.github.poisonousmushroom.client.HallucinationPass;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftFrameMixin {
    // All GUI draws, screens, toasts, and render-frame subscribers have finished by this point.
    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V"))
    private void poisonousmushroom$transformWholeFrame(boolean tick, CallbackInfo ci) {
        Minecraft game = (Minecraft)(Object)this;
        HallucinationPass.render(game);
        ((HallucinationOverlay) game.gameRenderer).poisonousmushroom$drawWhispers();
    }
}
