package io.github.poisonousmushroom.mixin;

import io.github.poisonousmushroom.ModContent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class ParalysisUseMixin {
    @Unique private int poisonousmushroom$usePhase;

    @Inject(method = "updateUsingItem", at = @At("HEAD"), cancellable = true)
    private void poisonousmushroom$paceHeldItemUse(ItemStack stack, CallbackInfo ci) {
        if ((Object)this instanceof Player player && player.hasEffect(ModContent.PARALYSIS)) {
            // Pace the entire use tick on both sides: duration, item callbacks, animation, and release charge.
            if (++poisonousmushroom$usePhase < 3) {
                ci.cancel();
                return;
            }
        }
        poisonousmushroom$usePhase = 0;
    }

    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void poisonousmushroom$resetUsePhase(CallbackInfo ci) {
        poisonousmushroom$usePhase = 0;
    }
}
