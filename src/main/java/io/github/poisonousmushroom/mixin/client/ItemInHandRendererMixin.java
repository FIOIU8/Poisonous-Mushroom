package io.github.poisonousmushroom.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.poisonousmushroom.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void poisonousmushroom$showExtendedArm(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                                                    float swing, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light,
                                                    CallbackInfo ci) {
        if (!player.hasEffect(ModContent.REACH) || player.isInvisible()) return;
        HumanoidArm side = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        pose.pushPose();
        float sign = side == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(sign * 0.21F, -0.08F, 0.12F);
        pose.mulPose(Axis.XP.rotationDegrees(-24));
        pose.mulPose(Axis.ZP.rotationDegrees(sign * 12));
        pose.scale(0.66F, -0.66F, -0.66F);
        if (side == HumanoidArm.RIGHT) renderer.renderRightHand(pose, buffers, light, player);
        else renderer.renderLeftHand(pose, buffers, light, player);
        pose.popPose();
    }
}
