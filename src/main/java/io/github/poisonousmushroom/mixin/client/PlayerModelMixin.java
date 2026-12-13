package io.github.poisonousmushroom.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.poisonousmushroom.client.ClientEffects;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin extends HumanoidModel<AvatarRenderState> {
    protected PlayerModelMixin(ModelPart root) { super(root); }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
    private void poisonousmushroom$stretchArms(AvatarRenderState state, CallbackInfo ci) {
        float scale = ClientEffects.renderArmScale(state);
        leftArm.yScale *= scale;
        rightArm.yScale *= scale;
    }

    @Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("RETURN"))
    private void poisonousmushroom$keepItemAtExtendedWrist(AvatarRenderState state, HumanoidArm arm, PoseStack pose, CallbackInfo ci) {
        float scale = ClientEffects.renderArmScale(state);
        if (scale != 1) {
            pose.scale(1, 1 / scale, 1);
            pose.translate(0, (scale - 1) * 0.5F, 0);
        }
    }
}
