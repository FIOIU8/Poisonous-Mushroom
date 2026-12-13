package io.github.poisonousmushroom.testing.mixin;

import io.github.poisonousmushroom.testing.ClientWorldSmoke;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ClientSmokeFrameMixin {
    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V", shift = At.Shift.AFTER))
    private void poisonousmushroom$inspectFrame(boolean tick, CallbackInfo ci) {
        ClientWorldSmoke.afterPostEffect((Minecraft) (Object) this);
    }
}
