package io.github.poisonousmushroom.client;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import io.github.poisonousmushroom.ModContent;
import io.github.poisonousmushroom.PoisonousMushroom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.LevelTargetBundle;

/** An independent scene pass: runs after the scenery, HUD and screens have been composited. */
public final class HallucinationPass {
    private static final CrossFrameResourcePool TARGETS = new CrossFrameResourcePool(3);
    private static boolean failed;

    private HallucinationPass() {}

    static boolean isActive(Minecraft game) {
        return game.level != null && game.player != null && game.player.hasEffect(ModContent.HALLUCINATION)
            && game.options.screenEffectScale().get() > 0;
    }

    public static boolean isMirroring(Minecraft game) {
        return !failed && isActive(game);
    }

    public static void render(Minecraft game) {
        if (!isMirroring(game)) return;
        int nextWidth = game.getMainRenderTarget().width;
        int nextHeight = game.getMainRenderTarget().height;
        if (nextWidth <= 0 || nextHeight <= 0) return;
        try {
            PostChain chain = game.getShaderManager().getPostChain(PoisonousMushroom.id("hallucination"), LevelTargetBundle.MAIN_TARGETS);
            if (chain == null) throw new IllegalStateException("Missing hallucination post effect");
            chain.process(game.getMainRenderTarget(), TARGETS);
            TARGETS.endFrame();
        } catch (RuntimeException exception) {
            close();
            failed = true;
            PoisonousMushroom.LOGGER.error("Could not render the mushroom hallucination shader; reload resource packs to retry.", exception);
        }
    }

    static void close() {
        TARGETS.clear();
    }

    static void reset() {
        close();
        failed = false;
    }
}

