package io.github.poisonousmushroom.testing;

import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import io.github.poisonousmushroom.PoisonousMushroom;
import io.github.poisonousmushroom.client.HallucinationPass;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.blaze3d.validation.ValidationGpuDevice;
import net.neoforged.neoforge.client.blaze3d.validation.ValidationGpuTexture;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryStack;

/** Dev-only test: render the real post-chain, inspect pixels, then quit automatically. */
@EventBusSubscriber(modid = "poisonousmushroom_tests", value = Dist.CLIENT)
public final class ClientSmokeTest {
    private static boolean hidden;
    private static boolean done;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (done || !Boolean.getBoolean("poisonousmushroom.clientSmoke")) return;
        Minecraft game = Minecraft.getInstance();
        if (!hidden) {
            GLFW.glfwHideWindow(game.getWindow().handle());
            hidden = true;
        }
        if (!game.isGameLoadFinished()) return;
        done = true;
        // Force the transformation of all client mixin targets even without opening a world.
        PlayerModel.class.getDeclaredMethods();
        MouseHandler.class.getDeclaredMethods();
        GameRenderer.class.getDeclaredMethods();
        ItemInHandRenderer.class.getDeclaredMethods();
        verifyDistortion(16, 8);
        verifyDistortion(31, 12);
        verifyMelt();
        PoisonousMushroom.LOGGER.info("POISONOUS MUSHROOM CLIENT SMOKE PASSED: client mixins loaded, GPU gradients and depth-aware melt verified");
        ClientWorldSmoke.start(game);
    }

    private static void verifyDistortion(int width, int height) {
        TextureTarget target = new TextureTarget("Hallucination test", width, height, false);
        try (NativeImage image = new NativeImage(width, height, false); MemoryStack memory = MemoryStack.stackPush()) {
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                image.setPixel(x, y, x < width / 2 ? 0xffff0000 : 0xff0000ff);
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(target.getColorTexture(), image);
            ByteBuffer pixel = memory.malloc(4);
            readPixels(target, 2, 2, 1, 1, pixel);
            checkRgb(pixel, 255, 0, 0, "source left half must be red");
            readPixels(target, width - 3, 2, 1, 1, pixel);
            checkRgb(pixel, 0, 0, 255, "source right half must be blue");
            HallucinationPass.distort(target, 0, 0, 0, 0);
            readPixels(target, 2, 2, 1, 1, pixel);
            checkRgb(pixel, 255, 0, 0, "zero strength preserves the source");
            HallucinationPass.distort(target, 0.42F, 0, 0, 0);
            readPixels(target, 2, 2, 1, 1, pixel);
            int green = Byte.toUnsignedInt(pixel.get(1));
            if (green <= 10 || green >= 230) throw new IllegalStateException("Partial strength did not produce a gradient: " + green);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(target.getColorTexture(), image);
            HallucinationPass.distort(target, 1, 0, 0, 0);
            readPixels(target, 2, 2, 1, 1, pixel);
            checkRgb(pixel, 255, 255, 0, "blue right half must appear yellow on the left");
            readPixels(target, width - 3, 2, 1, 1, pixel);
            checkRgb(pixel, 0, 255, 255, "red left half must appear cyan on the right");
        } finally {
            target.destroyBuffers();
        }
    }

    private static void verifyMelt() {
        TextureTarget live = new TextureTarget("Live test scenery", 64, 48, true);
        TextureTarget frozen = new TextureTarget("Frozen test scenery", 64, 48, false);
        var commands = RenderSystem.getDevice().createCommandEncoder();
        try (MemoryStack memory = MemoryStack.stackPush()) {
            ByteBuffer pixel = memory.malloc(4);
            commands.clearColorTexture(frozen.getColorTexture(), 0xff0000ff);
            commands.clearColorAndDepthTextures(live.getColorTexture(), 0xffff0000, live.getDepthTexture(), 0.975);
            HallucinationPass.melt(live, frozen, 0, 1, 3, true);
            readPixels(live, 22, 24, 1, 1, pixel);
            checkRgb(pixel, 0, 0, 255, "the initial hold freezes even near scenery");

            commands.clearColorAndDepthTextures(live.getColorTexture(), 0xffff0000, live.getDepthTexture(), 0.975);
            HallucinationPass.melt(live, frozen, 0.02F, 1, 3, false);
            readPixels(live, 22, 24, 1, 1, pixel);
            checkRgb(pixel, 255, 0, 0, "near scenery should refresh immediately after the turn");

            commands.clearColorAndDepthTextures(live.getColorTexture(), 0xffff0000, live.getDepthTexture(), 1);
            HallucinationPass.melt(live, frozen, 0.02F, 1, 3, false);
            readPixels(live, 22, 24, 1, 1, pixel);
            checkRgb(pixel, 0, 0, 255, "far scenery should still show the frozen frame");

            commands.clearColorAndDepthTextures(live.getColorTexture(), 0xffff0000, live.getDepthTexture(), 1);
            HallucinationPass.melt(live, frozen, 0.48F, 1, 3, false);
            readPixels(live, 22, 45, 1, 1, pixel);
            checkRgb(pixel, 255, 0, 0, "the melt should uncover the top of the far scenery first");
            readPixels(live, 22, 2, 1, 1, pixel);
            checkRgb(pixel, 0, 0, 255, "the bottom of the far scenery should melt later");

            commands.clearColorAndDepthTextures(live.getColorTexture(), 0xffff0000, live.getDepthTexture(), 1);
            HallucinationPass.melt(live, frozen, 1, 1, 3, false);
            readPixels(live, 22, 2, 1, 1, pixel);
            checkRgb(pixel, 255, 0, 0, "the completed melt restores even the far scenery");
        } finally {
            live.destroyBuffers();
            frozen.destroyBuffers();
            HallucinationPass.close();
        }
    }

    static void readPixels(RenderTarget target, int x, int y, int width, int height, ByteBuffer pixels) {
        var gpu = RenderSystem.getDevice();
        var gl = (GlDevice) (gpu instanceof ValidationGpuDevice validator ? validator.getRealDevice() : gpu);
        int fbo = ((GlTexture) unwrap(target.getColorTexture())).getFbo(gl.directStateAccess(), unwrap(target.getDepthTexture()));
        int previous = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
        int previousRowLength = GL11C.glGetInteger(GL11C.GL_PACK_ROW_LENGTH);
        GL30C.glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, fbo);
        GL11C.glPixelStorei(GL11C.GL_PACK_ROW_LENGTH, width);
        try {
            GL11C.glReadPixels(x, y, width, height, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, pixels);
        } finally {
            GL11C.glPixelStorei(GL11C.GL_PACK_ROW_LENGTH, previousRowLength);
            GL30C.glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, previous);
        }
    }

    private static GpuTexture unwrap(GpuTexture texture) {
        return texture instanceof ValidationGpuTexture validation ? validation.getRealTexture() : texture;
    }

    private static void checkRgb(ByteBuffer pixel, int r, int g, int b, String message) {
        int actualR = Byte.toUnsignedInt(pixel.get(0));
        int actualG = Byte.toUnsignedInt(pixel.get(1));
        int actualB = Byte.toUnsignedInt(pixel.get(2));
        if (Math.abs(actualR - r) > 3 || Math.abs(actualG - g) > 3 || Math.abs(actualB - b) > 3) {
            throw new IllegalStateException(message + "; got RGB " + actualR + ", " + actualG + ", " + actualB);
        }
    }
}
