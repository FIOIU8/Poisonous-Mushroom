package io.github.poisonousmushroom.testing;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.poisonousmushroom.PoisonousMushroom;
import java.io.IOException;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.PostChain;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11C;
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
            GLFW.glfwHideWindow(game.getWindow().getWindow());
            hidden = true;
        }
        if (!game.isGameLoadFinished()) return;
        done = true;
        // Force the transformation of all client mixin targets even without opening a world.
        PlayerModel.class.getDeclaredMethods();
        MouseHandler.class.getDeclaredMethods();
        GameRenderer.class.getDeclaredMethods();
        ItemInHandRenderer.class.getDeclaredMethods();
        verifyPostChain(game, 16, 8);
        verifyPostChain(game, 31, 12);
        PoisonousMushroom.LOGGER.info("POISONOUS MUSHROOM CLIENT SMOKE PASSED: client mixins loaded and the GPU mirrored/inverted both framebuffer sizes");
        ClientWorldSmoke.start(game);
    }

    private static void verifyPostChain(Minecraft game, int width, int height) {
        TextureTarget target = new TextureTarget(width, height, false, Minecraft.ON_OSX);
        try (PostChain chain = new PostChain(game.getTextureManager(), game.getResourceManager(), target,
            PoisonousMushroom.id("shaders/post/hallucination.json")); MemoryStack memory = MemoryStack.stackPush()) {
            chain.resize(width, height);
            target.bindWrite(true);
            GL11C.glClearColor(1, 0, 0, 1);
            GL11C.glClear(GL11C.GL_COLOR_BUFFER_BIT);
            RenderSystem.enableScissor(width / 2, 0, width - width / 2, height);
            GL11C.glClearColor(0, 0, 1, 1);
            GL11C.glClear(GL11C.GL_COLOR_BUFFER_BIT);
            RenderSystem.disableScissor();
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            chain.process(0);
            target.bindWrite(true);
            ByteBuffer pixel = memory.malloc(4);
            GL11C.glReadPixels(2, 2, 1, 1, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, pixel);
            checkRgb(pixel, 255, 255, 0, "blue right half must appear yellow on the left");
            GL11C.glReadPixels(width - 3, 2, 1, 1, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, pixel);
            checkRgb(pixel, 0, 255, 255, "red left half must appear cyan on the right");
        } catch (IOException exception) {
            throw new IllegalStateException("Failed loading hallucination shader", exception);
        } finally {
            target.destroyBuffers();
            game.getMainRenderTarget().bindWrite(true);
        }
    }

    private static void checkRgb(ByteBuffer pixel, int r, int g, int b, String message) {
        if (Math.abs(Byte.toUnsignedInt(pixel.get(0)) - r) > 3 || Math.abs(Byte.toUnsignedInt(pixel.get(1)) - g) > 3
            || Math.abs(Byte.toUnsignedInt(pixel.get(2)) - b) > 3) throw new IllegalStateException(message);
    }
}

