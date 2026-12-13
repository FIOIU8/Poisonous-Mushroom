package io.github.poisonousmushroom.client;

import io.github.poisonousmushroom.ModContent;
import io.github.poisonousmushroom.PoisonousMushroom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

@EventBusSubscriber(modid = PoisonousMushroom.ID, value = Dist.CLIENT)
public final class ClientEffects {
    private ClientEffects() {}

    @SubscribeEvent
    public static void modifyMovement(MovementInputUpdateEvent event) {
        Input input = event.getInput();
        var player = event.getEntity();
        if (player.hasEffect(ModContent.PARALYSIS) && (player.getAbilities().flying || player.isPassenger())) {
            input.forwardImpulse *= 0.10F;
            input.leftImpulse *= 0.10F;
            // Boats consume digital steering, rather than the movement impulses.
            if (player.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat && player.tickCount % 4 != 0) {
                input.up = input.down = input.left = input.right = false;
            }
        }
        if (!player.hasEffect(ModContent.HALLUCINATION)) return;
        input.forwardImpulse = -input.forwardImpulse;
        input.leftImpulse = -input.leftImpulse;
        boolean up = input.up;
        boolean left = input.left;
        input.up = input.down;
        input.down = up;
        input.left = input.right;
        input.right = left;
    }

    @SubscribeEvent
    public static void update(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (!HallucinationPass.isActive(game)) HallucinationPass.close();
        if (game.player == null || !game.player.hasEffect(ModContent.PROSPECTING)) OreVision.reset();
    }

    @SubscribeEvent
    public static void renderOres(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) OreVision.draw(event);
    }

    public static double turnMultiplier(LivingEntity player) {
        if (player == null) return 1.0;
        if (player.hasEffect(ModContent.PARALYSIS)) return 0.012;
        return player.hasEffect(ModContent.HALLUCINATION) ? 0.20 : 1.0;
    }

    public static float armScale(LivingEntity player) {
        MobEffectInstance reach = player.getEffect(ModContent.REACH);
        return reach == null ? 1.0F : 1.0F + 0.25F * Math.min(reach.getAmplifier() + 1, 3);
    }

    @EventBusSubscriber(modid = PoisonousMushroom.ID, value = Dist.CLIENT)
    public static final class ReloadListeners {
        @SubscribeEvent
        public static void register(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) resources -> HallucinationPass.reset());
        }
    }
}
