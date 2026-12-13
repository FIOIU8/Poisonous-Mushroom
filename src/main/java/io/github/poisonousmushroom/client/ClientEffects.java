package io.github.poisonousmushroom.client;

import io.github.poisonousmushroom.ModContent;
import io.github.poisonousmushroom.PoisonousMushroom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.context.ContextKey;
import io.github.poisonousmushroom.mixin.client.ClientInputAccessor;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

@EventBusSubscriber(modid = PoisonousMushroom.ID, value = Dist.CLIENT)
public final class ClientEffects {
    public static final ContextKey<Float> ARM_SCALE = new ContextKey<>(PoisonousMushroom.id("arm_scale"));
    private ClientEffects() {}

    @SubscribeEvent
    public static void modifyMovement(MovementInputUpdateEvent event) {
        var input = event.getInput();
        var player = event.getEntity();
        var keys = input.keyPresses;
        float scale = 1;
        if (player.hasEffect(ModContent.PARALYSIS) && (player.getAbilities().flying || player.isPassenger())) {
            scale = 0.10F;
            // Boats consume digital steering, rather than the movement impulses.
            if (player.getVehicle() instanceof AbstractBoat && player.tickCount % 4 != 0) {
                keys = new Input(false, false, false, false, keys.jump(), keys.shift(), keys.sprint());
            }
        }
        if (player.hasEffect(ModContent.HALLUCINATION)) {
            scale = -scale;
            keys = new Input(keys.backward(), keys.forward(), keys.right(), keys.left(), keys.jump(), keys.shift(), keys.sprint());
        }
        input.keyPresses = keys;
        if (scale != 1) ((ClientInputAccessor) input).poisonousmushroom$setMoveVector(input.getMoveVector().scale(scale));
    }

    @SubscribeEvent
    public static void update(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (!HallucinationPass.isActive(game)) HallucinationPass.close();
        if (game.player == null || !game.player.hasEffect(ModContent.PROSPECTING)) OreVision.reset();
    }

    @SubscribeEvent
    public static void renderOres(RenderLevelStageEvent.AfterEntities event) {
        OreVision.draw();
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

    public static float renderArmScale(AvatarRenderState state) {
        Float scale = state.getRenderData(ARM_SCALE);
        return scale == null ? 1 : scale;
    }

    @EventBusSubscriber(modid = PoisonousMushroom.ID, value = Dist.CLIENT)
    public static final class ReloadListeners {
        @SubscribeEvent
        public static void register(AddClientReloadListenersEvent event) {
            event.addListener(PoisonousMushroom.id("hallucination_reload"), (ResourceManagerReloadListener) resources -> HallucinationPass.reset());
        }
    }
}
