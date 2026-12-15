package io.github.poisonousmushroom.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import io.github.poisonousmushroom.HallucinationStages;
import io.github.poisonousmushroom.ModContent;
import io.github.poisonousmushroom.PoisonousMushroom;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.lwjgl.system.MemoryStack;

/** Color and mirror the finished frame, and composite the frozen scenery before rendering hands. */
@EventBusSubscriber(modid = PoisonousMushroom.ID, value = Dist.CLIENT)
public final class HallucinationPass {
    private static final int FREEZE_TICKS = 5;
    private static final int MELT_TICKS = 48;
    private static final RenderPipeline DISTORT = pipeline("hallucination").build();
    private static final RenderPipeline MELT = pipeline("hallucination_melt")
        .withSampler("FrozenSampler").withSampler("DepthSampler").build();

    private static TextureTarget scratch;
    private static TextureTarget frozen;
    private static GpuBuffer uniform;
    private static boolean failed;
    private static boolean meltFailed;
    private static int nextMeltTick;
    private static int captureTick;
    private static boolean turned;
    private static float meltSeed;

    private HallucinationPass() {}

    private static RenderPipeline.Builder pipeline(String name) {
        return RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withLocation(PoisonousMushroom.id("pipeline/" + name))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(PoisonousMushroom.id("post/" + name))
            .withSampler("InSampler")
            .withUniform("HallucinationConfig", UniformType.UNIFORM_BUFFER);
    }

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(DISTORT);
        event.registerPipeline(MELT);
    }

    public static boolean isMirroring(Minecraft game) {
        return !failed && HallucinationPresentation.strength(game, game.getDeltaTracker()) >= 0.5F;
    }

    public static void render(Minecraft game) {
        float strength = HallucinationPresentation.strength(game, game.getDeltaTracker());
        if (failed || strength <= 0) return;
        float age = HallucinationPresentation.age(game.getDeltaTracker());
        if (frozen != null && !turned) age = captureTick;
        try {
            distort(game.getMainRenderTarget(), strength,
                smoothStage(age, HallucinationStages.SPRINT_LOCK_TICK),
                smoothStage(age, HallucinationStages.CREATURES_START_TICK),
                age * 0.075F);
        } catch (RuntimeException exception) {
            close();
            failed = true;
            PoisonousMushroom.LOGGER.error("Could not render the mushroom hallucination.", exception);
        }
    }

    private static float smoothStage(float age, int threshold) {
        return Mth.clamp((age - threshold) / 30.0F, 0, 1);
    }

    public static void distort(RenderTarget target, float strength, float warped, float chaotic, float time) {
        composite(DISTORT, target, null, strength, warped, chaotic, time);
    }

    public static void melt(RenderTarget target, RenderTarget snapshot, float progress, float scale, float seed, boolean holding) {
        composite(MELT, target, snapshot, progress, scale, seed, holding ? 1 : 0);
    }

    static void tick(Minecraft game) {
        int age = HallucinationPresentation.activeTicks();
        if (age == 0) nextMeltTick = 0;
        if (game.player == null || !game.player.hasEffect(ModContent.HALLUCINATION)
            || !canMelt(game) || game.player.getEffect(ModContent.HALLUCINATION).endsWithin(35)) {
            releaseFrozen();
            return;
        }
        if (frozen == null || turned) return;
        RenderTarget target = game.getMainRenderTarget();
        if (frozen.width != target.width || frozen.height != target.height) {
            releaseFrozen();
        } else if (age - captureTick >= FREEZE_TICKS) {
            var random = ThreadLocalRandom.current();
            double scale = game.options.screenEffectScale().get();
            double yaw = random.nextDouble(24, 58) * (random.nextBoolean() ? 1 : -1) * scale;
            double pitch = random.nextDouble(-12, 12) * scale;
            game.player.turn(yaw / 0.15, pitch / 0.15);
            turned = true;
        }
    }

    public static void renderWorld(Minecraft game, DeltaTracker delta) {
        if (!canMelt(game) || HallucinationPresentation.activeTicks() < HallucinationStages.CREATURES_START_TICK
            || !game.player.hasEffect(ModContent.HALLUCINATION)) return;
        RenderTarget target = game.getMainRenderTarget();
        if (target.width <= 0 || target.height <= 0 || target.getDepthTextureView() == null) return;

        int age = HallucinationPresentation.activeTicks();
        if (frozen != null && (frozen.width != target.width || frozen.height != target.height)) releaseFrozen();
        if (nextMeltTick == 0) nextMeltTick = age + ThreadLocalRandom.current().nextInt(12, 46);
        try {
            if (frozen == null && age >= nextMeltTick
                && !game.player.getEffect(ModContent.HALLUCINATION).endsWithin(FREEZE_TICKS + MELT_TICKS + 35)) {
                nextMeltTick = age + ThreadLocalRandom.current().nextInt(135, 201);
                frozen = new TextureTarget("Mushroom frozen scenery", target.width, target.height, false);
                copyColor(RenderSystem.getDevice().createCommandEncoder(), target, frozen);
                captureTick = age;
                meltSeed = ThreadLocalRandom.current().nextFloat() * 61;
                turned = false;
            }
            if (frozen == null) return;

            float progress = (HallucinationPresentation.age(delta) - captureTick - FREEZE_TICKS) / MELT_TICKS;
            if (progress >= 1) {
                releaseFrozen();
                return;
            }
            melt(target, frozen, Math.max(0, progress), HallucinationPresentation.strength(game, delta), meltSeed, !turned);
        } catch (RuntimeException exception) {
            releaseFrozen();
            meltFailed = true;
            PoisonousMushroom.LOGGER.error("Could not composite the mushroom hallucination's frozen scenery.", exception);
        }
    }

    private static boolean canMelt(Minecraft game) {
        return !failed && !meltFailed && game.level != null && game.player != null && game.player.isAlive()
            && game.getCameraEntity() == game.player && game.screen == null && game.getOverlay() == null
            && game.options.screenEffectScale().get() > 0;
    }

    private static void composite(RenderPipeline pipeline, RenderTarget target, RenderTarget snapshot,
                                  float x, float y, float z, float w) {
        if (target.width <= 0 || target.height <= 0) return;
        if (scratch == null || scratch.width != target.width || scratch.height != target.height) {
            if (scratch != null) scratch.destroyBuffers();
            scratch = null;
            scratch = new TextureTarget("Mushroom post effect", target.width, target.height, false);
        }
        var device = RenderSystem.getDevice();
        if (uniform == null) {
            uniform = device.createBuffer(() -> "Mushroom hallucination uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16);
        }
        CommandEncoder encoder = device.createCommandEncoder();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            encoder.writeToBuffer(uniform.slice(), Std140Builder.onStack(stack, 16).putVec4(x, y, z, w).get());
        }
        var sampler = RenderSystem.getSamplerCache();
        try (var pass = encoder.createRenderPass(() -> "Mushroom hallucination", scratch.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("HallucinationConfig", uniform);
            pass.bindTexture("InSampler", target.getColorTextureView(), sampler.getClampToEdge(FilterMode.LINEAR));
            if (snapshot != null) {
                pass.bindTexture("FrozenSampler", snapshot.getColorTextureView(), sampler.getClampToEdge(FilterMode.LINEAR));
                pass.bindTexture("DepthSampler", target.getDepthTextureView(), sampler.getClampToEdge(FilterMode.NEAREST));
            }
            pass.draw(0, 3);
        }
        copyColor(encoder, scratch, target);
    }

    private static void copyColor(CommandEncoder encoder, RenderTarget source, RenderTarget target) {
        encoder.copyTextureToTexture(source.getColorTexture(), target.getColorTexture(), 0, 0, 0, 0, 0, target.width, target.height);
    }

    private static void releaseFrozen() {
        if (frozen != null) {
            frozen.destroyBuffers();
            frozen = null;
        }
        turned = false;
    }

    public static void close() {
        releaseFrozen();
        if (scratch != null) {
            scratch.destroyBuffers();
            scratch = null;
        }
        if (uniform != null) {
            uniform.close();
            uniform = null;
        }
    }

    static void reset() {
        close();
        nextMeltTick = 0;
        failed = false;
        meltFailed = false;
    }
}
