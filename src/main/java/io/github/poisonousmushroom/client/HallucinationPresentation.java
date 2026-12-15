package io.github.poisonousmushroom.client;

import io.github.poisonousmushroom.HallucinationStages;
import io.github.poisonousmushroom.ModContent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** Client-only presentation for the staged hallucination. Illusion mobs are rendered directly and never join the world. */
public final class HallucinationPresentation {
    private static final int MAX_ILLUSIONS = 8;
    private static final int ILLUSION_SPAWN_INTERVAL = 20;
    private static final int ILLUSION_LIFETIME_MIN = 100;
    private static final int ILLUSION_LIFETIME_VARIANCE = 80;
    private static final int FADE_OUT_TICKS = 40;
    private static final float FADE_IN_STEP = 1.0F / 32;
    private static final int WHISPER_CYCLE_TICKS = 108;
    private static final int WHISPER_VISIBLE_TICKS = 70;
    private static final List<EntityType<? extends Mob>> ILLUSION_TYPES = List.of(
        EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER, EntityType.ENDERMAN
    );
    private static final String[] WHISPERS = {
        "hallucination.whisper.alone",
        "hallucination.whisper.behind",
        "hallucination.whisper.see",
        "hallucination.whisper.awake",
        "hallucination.whisper.dont_look"
    };
    private static final Random RANDOM = new Random();
    private static final List<IllusionMob> ILLUSIONS = new ArrayList<>();

    private static ClientLevel activeLevel;
    private static LocalPlayer activePlayer;
    private static int activeTicks;
    private static int visualTicks;
    private static float strength;
    private static float previousStrength;
    private static int lastIllusionSpawnTick;

    private HallucinationPresentation() {}

    public static void tick(Minecraft game) {
        if (game.level != activeLevel || game.player != activePlayer || game.player == null || !game.player.isAlive()) {
            reset();
            activeLevel = game.level;
            activePlayer = game.player;
        }
        if (game.level == null || game.player == null || !game.player.isAlive()) return;
        MobEffectInstance effect = game.player.getEffect(ModContent.HALLUCINATION);
        previousStrength = strength;
        if (effect != null) {
            activeTicks++;
            visualTicks = activeTicks;
            float limit = effect.isInfiniteDuration() ? 1 : Mth.clamp((effect.getDuration() - 1) / (float) FADE_OUT_TICKS, 0, 1);
            strength += Mth.clamp(limit - strength, -FADE_IN_STEP, FADE_IN_STEP);
        } else {
            activeTicks = 0;
            if (strength > 0) visualTicks++;
            else visualTicks = 0;
            float preview = 0;
            if (game.player.isUsingItem() && game.player.getUseItem().is(ModContent.MUSHROOM_ITEM.get())) {
                // Start at the last half of the chew and stop short of the mirror threshold.
                int elapsed = game.player.getTicksUsingItem();
                int total = elapsed + game.player.getUseItemRemainingTicks();
                if (total > 0) preview = 0.28F * Mth.clamp((2.0F * elapsed / total) - 1, 0, 1);
            }
            strength += Mth.clamp(preview - strength, -1.0F / FADE_OUT_TICKS, FADE_IN_STEP);
            clearIllusions();
            lastIllusionSpawnTick = 0;
            return;
        }

        for (Iterator<IllusionMob> iterator = ILLUSIONS.iterator(); iterator.hasNext();) {
            IllusionMob illusion = iterator.next();
            if (++illusion.age >= illusion.lifetime) {
                iterator.remove();
            } else {
                moveIllusion(game, illusion);
            }
        }
        if (game.options.screenEffectScale().get() <= 0) {
            clearIllusions();
        } else if (activeTicks >= HallucinationStages.CREATURES_START_TICK
            && activeTicks - lastIllusionSpawnTick >= ILLUSION_SPAWN_INTERVAL
            && ILLUSIONS.size() < MAX_ILLUSIONS) {
            spawnIllusion(game);
            lastIllusionSpawnTick = activeTicks;
        }
    }

    public static int activeTicks() {
        return activeTicks;
    }

    static float age(DeltaTracker delta) {
        return Math.max(0, visualTicks - 1 + delta.getGameTimeDeltaPartialTick(false));
    }

    static float strength(Minecraft game, DeltaTracker delta) {
        if (game.player == null || game.player != activePlayer || game.level != activeLevel || !game.player.isAlive()) return 0;
        return Mth.lerp(delta.getGameTimeDeltaPartialTick(false), previousStrength, strength)
            * game.options.screenEffectScale().get().floatValue();
    }

    public static void extractIllusions(ExtractLevelRenderStateEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (!visualsEnabled(game) || activeTicks < HallucinationStages.CREATURES_START_TICK || ILLUSIONS.isEmpty()) return;

        float partialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (IllusionMob illusion : ILLUSIONS) {
            illusion.mob.tickCount = illusion.age;
            var state = game.getEntityRenderDispatcher().extractEntity(illusion.mob, partialTick);
            event.getRenderState().entityRenderStates.add(state);
            if (state.appearsGlowing()) event.getRenderState().haveGlowingEntities = true;
        }
    }

    public static boolean shouldDrawWhispers(Minecraft game, DeltaTracker delta) {
        return !game.options.hideGui && game.screen == null && game.getOverlay() == null
            && age(delta) >= HallucinationStages.WHISPERS_START_TICK
            && whisperOpacity(delta) * strength(game, delta) > 0.015F;
    }

    private static float whisperOpacity(DeltaTracker delta) {
        float phase = (age(delta) - HallucinationStages.WHISPERS_START_TICK) % WHISPER_CYCLE_TICKS;
        return Mth.clamp(phase / 9.0F, 0, 1) * Mth.clamp((WHISPER_VISIBLE_TICKS - phase) / 18.0F, 0, 1);
    }

    public static void renderWhispers(Minecraft game, DeltaTracker delta, GuiGraphics graphics) {
        float age = age(delta);
        int cycle = (int) (age - HallucinationStages.WHISPERS_START_TICK) / WHISPER_CYCLE_TICKS;
        float phase = (age - HallucinationStages.WHISPERS_START_TICK) % WHISPER_CYCLE_TICKS;
        int width = game.getWindow().getGuiScaledWidth();
        int height = game.getWindow().getGuiScaledHeight();
        float x = width * (0.5F + 0.11F * Mth.sin(cycle * 2.9F + phase * 0.026F));
        float y = height * (0.27F + 0.08F * Mth.cos(cycle * 2.1F + phase * 0.031F));
        float opacity = whisperOpacity(delta) * strength(game, delta);
        Component line = Component.translatable(WHISPERS[cycle % WHISPERS.length]);
        float scale = Math.min(1.65F, width * 0.72F / Math.max(1, game.font.width(line)));
        drawWhisper(game, graphics, line, x, y, scale, opacity, 0xFFE5DE);
        if (age >= HallucinationStages.CREATURES_START_TICK && phase > 18) {
            float echo = opacity * 0.72F * Mth.clamp((phase - 18) / 12, 0, 1);
            Component response = Component.translatable("hallucination.whisper.echo");
            drawWhisper(game, graphics, response, width - x, y + 25, Math.min(1.0F, width * 0.67F
                / Math.max(1, game.font.width(response))), echo, 0xF8A49D);
        }
    }

    private static void drawWhisper(Minecraft game, GuiGraphics graphics, Component line, float x, float y,
                                    float scale, float opacity, int color) {
        int alpha = Math.round(opacity * 255);
        if (alpha < 4) return;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        int half = (game.font.width(line) + 1) / 2;
        graphics.fill(-half - 6, -3, half + 6, game.font.lineHeight + 2, ((alpha * 3 / 4) << 24) | 0x160409);
        graphics.nextStratum();
        graphics.drawCenteredString(game.font, line, 1, 1, (alpha << 24) | 0x76151D);
        graphics.nextStratum();
        graphics.drawCenteredString(game.font, line, 0, 0, (alpha << 24) | color);
        pose.popMatrix();
    }

    private static boolean visualsEnabled(Minecraft game) {
        return game.level != null && game.player != null && game.player.hasEffect(ModContent.HALLUCINATION)
            && game.options.screenEffectScale().get() > 0;
    }

    private static void spawnIllusion(Minecraft game) {
        ClientLevel level = game.level;
        EntityType<? extends Mob> type = ILLUSION_TYPES.get(RANDOM.nextInt(ILLUSION_TYPES.size()));
        Entity created = type.create(level, EntitySpawnReason.TRIGGERED);
        if (!(created instanceof Mob mob)) return;

        mob.setNoAi(true);
        mob.setSilent(true);
        mob.setNoGravity(true);
        mob.setInvulnerable(true);
        mob.setGlowingTag(true);
        mob.noPhysics = true;
        double angle = RANDOM.nextDouble() * Math.PI * 2.0;
        double radius = 4.5 + RANDOM.nextDouble() * 6.0;
        IllusionMob illusion = new IllusionMob(mob, angle, radius,
            ILLUSION_LIFETIME_MIN + RANDOM.nextInt(ILLUSION_LIFETIME_VARIANCE));
        moveIllusion(game, illusion);
        mob.setOldPosAndRot();
        ILLUSIONS.add(illusion);
    }

    private static void moveIllusion(Minecraft game, IllusionMob illusion) {
        double age = illusion.age;
        double angle = illusion.angle + age * 0.014;
        double radius = illusion.radius + Math.sin(age * 0.045 + illusion.angle) * 0.55;
        double x = game.player.getX() + Math.cos(angle) * radius;
        double z = game.player.getZ() + Math.sin(angle) * radius;
        double y = game.player.getY() + Math.sin(age * 0.075 + illusion.angle) * 0.18;
        float yaw = (float) (Math.atan2(game.player.getZ() - z, game.player.getX() - x) * (180.0 / Math.PI)) - 90.0F;

        illusion.mob.setPos(x, y, z);
        illusion.mob.setYRot(yaw);
        illusion.mob.setYHeadRot(yaw);
        illusion.mob.setYBodyRot(yaw);
    }

    private static void clearIllusions() {
        ILLUSIONS.clear();
    }

    private static void reset() {
        activeLevel = null;
        activePlayer = null;
        activeTicks = 0;
        visualTicks = 0;
        strength = previousStrength = 0;
        lastIllusionSpawnTick = 0;
        clearIllusions();
    }

    private static final class IllusionMob {
        final Mob mob;
        final double angle;
        final double radius;
        final int lifetime;
        int age;

        IllusionMob(Mob mob, double angle, double radius, int lifetime) {
            this.mob = mob;
            this.angle = angle;
            this.radius = radius;
            this.lifetime = lifetime;
        }
    }
}
