package io.github.poisonousmushroom.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.poisonousmushroom.ModContent;
import io.github.poisonousmushroom.PoisonousMushroom;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;

/** An independent scene pass: runs after the scenery, HUD and screens have been composited. */
public final class HallucinationPass {
    private static PostChain chain;
    private static int width;
    private static int height;
    private static boolean failed;

    private HallucinationPass() {}

    static boolean isActive(Minecraft game) {
        return game.level != null && game.player != null && game.player.hasEffect(ModContent.HALLUCINATION)
            && game.options.screenEffectScale().get() > 0;
    }

    public static boolean isMirroring(Minecraft game) {
        return !failed && isActive(game);
    }

    public static void render(Minecraft game, float time) {
        if (!isMirroring(game)) return;
        int nextWidth = game.getMainRenderTarget().width;
        int nextHeight = game.getMainRenderTarget().height;
        if (nextWidth <= 0 || nextHeight <= 0) return;
        try {
            if (chain == null) {
                chain = new PostChain(game.getTextureManager(), game.getResourceManager(), game.getMainRenderTarget(),
                    PoisonousMushroom.id("shaders/post/hallucination.json"));
            }
            if (width != nextWidth || height != nextHeight) {
                chain.resize(nextWidth, nextHeight);
                width = nextWidth;
                height = nextHeight;
            }
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            chain.process(time);
        } catch (IOException | RuntimeException exception) {
            close();
            failed = true;
            PoisonousMushroom.LOGGER.error("Could not render the mushroom hallucination shader; reload resource packs to retry.", exception);
        }
    }

    static void close() {
        if (chain != null) {
            chain.close();
            chain = null;
            width = height = 0;
        }
    }

    static void reset() {
        close();
        failed = false;
    }
}

