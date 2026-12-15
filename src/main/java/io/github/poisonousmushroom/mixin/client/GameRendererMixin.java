package io.github.poisonousmushroom.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.poisonousmushroom.client.HallucinationOverlay;
import io.github.poisonousmushroom.client.HallucinationPass;
import io.github.poisonousmushroom.client.HallucinationPresentation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin implements HallucinationOverlay {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private GuiRenderer guiRenderer;
    @Shadow @Final GuiRenderState guiRenderState;
    @Shadow @Final private FogRenderer fogRenderer;

    @Inject(method = "renderLevel", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"))
    private void poisonousmushroom$compositeScenery(DeltaTracker delta, CallbackInfo ci) {
        HallucinationPass.renderWorld(minecraft, delta);
    }

    @Override
    public void poisonousmushroom$drawWhispers() {
        var delta = minecraft.getDeltaTracker();
        if (!HallucinationPresentation.shouldDrawWhispers(minecraft, delta)) return;
        var graphics = new GuiGraphics(minecraft, guiRenderState, 0, 0);
        HallucinationPresentation.renderWhispers(minecraft, delta, graphics);
        RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(minecraft.getMainRenderTarget().getDepthTexture(), 1);
        guiRenderer.render(fogRenderer.getBuffer(FogRenderer.FogMode.NONE));
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void poisonousmushroom$releaseHallucinationTargets(CallbackInfo ci) {
        HallucinationPass.close();
    }
}
