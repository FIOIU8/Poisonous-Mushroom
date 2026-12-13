package io.github.poisonousmushroom.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.poisonousmushroom.ModContent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FoodData.class)
abstract class FoodDataMixin {
    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
    private float poisonousmushroom$reduceRegenExhaustion(float amount, @Local(argsOnly = true) ServerPlayer owner) {
        return owner.hasEffect(ModContent.SATIETY) ? amount * 0.15F : amount;
    }
}
