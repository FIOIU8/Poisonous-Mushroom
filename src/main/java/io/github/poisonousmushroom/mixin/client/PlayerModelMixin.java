package io.github.poisonousmushroom.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.poisonousmushroom.client.ClientEffects;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin<T extends LivingEntity> extends HumanoidModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;
    @Unique private float poisonousmushroom$armScale = 1;

    protected PlayerModelMixin(ModelPart root) { super(root); }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void poisonousmushroom$undoPreviousScale(T entity, float swing, float speed, float age, float yaw, float pitch, CallbackInfo ci) {
        leftArm.yScale /= poisonousmushroom$armScale;
        rightArm.yScale /= poisonousmushroom$armScale;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void poisonousmushroom$stretchArms(T entity, float swing, float speed, float age, float yaw, float pitch, CallbackInfo ci) {
        poisonousmushroom$armScale = ClientEffects.armScale(entity);
        leftArm.yScale *= poisonousmushroom$armScale;
        rightArm.yScale *= poisonousmushroom$armScale;
        leftSleeve.yScale *= poisonousmushroom$armScale;
        rightSleeve.yScale *= poisonousmushroom$armScale;
    }

    @Inject(method = "translateToHand", at = @At("RETURN"))
    private void poisonousmushroom$keepItemAtExtendedWrist(HumanoidArm arm, PoseStack pose, CallbackInfo ci) {
        float scale = poisonousmushroom$armScale;
        if (scale != 1) {
            pose.scale(1, 1 / scale, 1);
            pose.translate(0, (scale - 1) * 0.5F, 0);
        }
    }
}
