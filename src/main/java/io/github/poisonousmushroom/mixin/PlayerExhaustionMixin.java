package io.github.poisonousmushroom.mixin;

import io.github.poisonousmushroom.ModContent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Player.class)
abstract class PlayerExhaustionMixin {
    @ModifyArg(method = "causeFoodExhaustion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
    private float poisonousmushroom$reduceExhaustion(float amount) {
        return ((Player)(Object)this).hasEffect(ModContent.SATIETY) ? amount * 0.15F : amount;
    }
}
