package io.github.poisonousmushroom.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.poisonousmushroom.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PiglinAi.class)
abstract class PiglinBarterMixin {
    @Inject(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/piglin/PiglinAi;holdInOffhand(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/piglin/Piglin;Lnet/minecraft/world/item/ItemStack;)V"))
    private static void poisonousmushroom$rememberDirectTrader(ServerLevel level, Piglin piglin, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci) {
        poisonousmushroom$rememberTrader(piglin, player);
    }

    @Inject(method = "pickUpItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/piglin/PiglinAi;holdInOffhand(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/piglin/Piglin;Lnet/minecraft/world/item/ItemStack;)V"))
    private static void poisonousmushroom$rememberThrower(ServerLevel level, Piglin piglin, ItemEntity item, CallbackInfo ci) {
        poisonousmushroom$rememberTrader(piglin, item.getOwner());
    }

    @Unique
    private static void poisonousmushroom$rememberTrader(Piglin piglin, Entity entity) {
        if (entity instanceof Player player && player.hasEffect(ModContent.MISFORTUNE)) {
            piglin.setData(ModContent.UNLUCKY_BARTER, true);
        } else {
            piglin.removeData(ModContent.UNLUCKY_BARTER);
        }
    }

    @ModifyReturnValue(method = "getBarterResponseItems", at = @At("RETURN"))
    private static List<ItemStack> poisonousmushroom$downgradeBarter(List<ItemStack> original, Piglin piglin) {
        if (!Boolean.TRUE.equals(piglin.removeData(ModContent.UNLUCKY_BARTER))) return original;
        List<ItemStack> result = new ArrayList<>(original.size());
        for (ItemStack item : original) {
            // Keep the vanilla payout unless it was a tagged valuable result and fails the luck check.
            result.add(item.is(ModContent.RARE_BARTER) && piglin.getRandom().nextFloat() < 0.8F
                ? new ItemStack(Items.GRAVEL, 8 + piglin.getRandom().nextInt(9)) : item);
        }
        return result;
    }
}
