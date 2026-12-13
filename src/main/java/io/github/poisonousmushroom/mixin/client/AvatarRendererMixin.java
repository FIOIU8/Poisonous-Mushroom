package io.github.poisonousmushroom.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.poisonousmushroom.client.ClientEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("RETURN"))
    private void poisonousmushroom$saveArmScale(Avatar entity, AvatarRenderState state, float delta, CallbackInfo ci) {
        state.setRenderData(ClientEffects.ARM_SCALE, ClientEffects.armScale(entity));
    }

    @Inject(method = "renderHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;resetPose()V", shift = At.Shift.AFTER))
    private void poisonousmushroom$stretchFirstPersonArm(PoseStack pose, SubmitNodeCollector collector, int light,
                                                       Identifier skin, ModelPart arm, boolean sleeve, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player != null) arm.yScale *= ClientEffects.armScale(player);
    }
}
