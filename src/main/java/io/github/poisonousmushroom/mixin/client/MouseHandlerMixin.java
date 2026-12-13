package io.github.poisonousmushroom.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.poisonousmushroom.client.ClientEffects;
import io.github.poisonousmushroom.client.HallucinationPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Shadow @Final private Minecraft minecraft;

    // The OS cursor is not part of the framebuffer. Reflect UI hit-testing to keep it clickable.
    @ModifyExpressionValue(method = {"getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D", "xpos"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/MouseHandler;xpos:D", opcode = Opcodes.GETFIELD))
    private double poisonousmushroom$mirrorUiX(double x) {
        return HallucinationPass.isMirroring(minecraft) ? minecraft.getWindow().getScreenWidth() - x : x;
    }

    @ModifyExpressionValue(method = "handleAccumulatedMovement",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D"))
    private double poisonousmushroom$mirrorUiDrag(double dx) {
        return HallucinationPass.isMirroring(minecraft) ? -dx : dx;
    }

    @ModifyArgs(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void poisonousmushroom$slowLook(Args args) {
        double multiplier = ClientEffects.turnMultiplier(minecraft.player);
        args.set(0, args.<Double>get(0) * multiplier * (HallucinationPass.isMirroring(minecraft) ? -1 : 1));
        args.set(1, args.<Double>get(1) * multiplier);
    }
}
