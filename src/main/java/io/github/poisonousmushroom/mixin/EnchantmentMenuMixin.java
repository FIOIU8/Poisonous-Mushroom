package io.github.poisonousmushroom.mixin;

import io.github.poisonousmushroom.ModContent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin implements io.github.poisonousmushroom.LuckAwareMenu {
    @Shadow @Final private Container enchantSlots;
    @Shadow public abstract void slotsChanged(Container container);
    @Unique private Player poisonousmushroom$owner;
    @Unique private boolean poisonousmushroom$wasUnlucky;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("RETURN"))
    private void poisonousmushroom$rememberOwner(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        poisonousmushroom$owner = inventory.player;
        poisonousmushroom$wasUnlucky = inventory.player.hasEffect(ModContent.MISFORTUNE);
    }

    @ModifyVariable(method = "getEnchantmentList", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int poisonousmushroom$lowerEnchantStrength(int original) {
        return poisonousmushroom$owner != null && poisonousmushroom$owner.hasEffect(ModContent.MISFORTUNE)
            ? Math.max(1, original / 2) : original;
    }

    @Override
    public void poisonousmushroom$refreshIfLuckChanged() {
        boolean unlucky = poisonousmushroom$owner != null && poisonousmushroom$owner.hasEffect(ModContent.MISFORTUNE);
        if (unlucky != poisonousmushroom$wasUnlucky) {
            poisonousmushroom$wasUnlucky = unlucky;
            slotsChanged(enchantSlots);
        }
    }
}
