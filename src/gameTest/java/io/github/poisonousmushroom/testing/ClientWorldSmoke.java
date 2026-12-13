package io.github.poisonousmushroom.testing;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.poisonousmushroom.ModContent;
import io.github.poisonousmushroom.PoisonousMushroom;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.system.MemoryStack;

/** Small integrated-world fixture; deliberately goes through chunk/effect/crack packets and Minecraft rendering. */
@EventBusSubscriber(modid = "poisonousmushroom_tests", value = Dist.CLIENT)
public final class ClientWorldSmoke {
    private enum Phase { LOADING, BASELINE, NEAR_ORE, FAR_ORE, CRACK, CLEAR_CRACK, MIRROR_SCREEN, DONE }
    private static final String WORLD = "Potion_Render_Test";
    private static final BlockPos FEET = new BlockPos(8, -55, 8);
    private static final BlockPos FLOOR = FEET.below();
    private static final BlockPos NEAR = FEET.offset(0, 1, 2);
    private static final BlockPos FAR = FEET.offset(0, 1, 3);
    private static Phase phase;
    private static long deadline;
    private static int stableFrames;
    private static Field cracks;

    static void start(Minecraft game) {
        enter(Phase.LOADING);
        game.options.pauseOnLostFocus = false;
        game.options.renderDistance().set(4);
        game.options.simulationDistance().set(5);
        if (game.getLevelSource().levelExists(WORLD)) {
            game.createWorldOpenFlows().openWorld(WORLD, () -> { throw new IllegalStateException("Could not reopen client test world"); });
        } else {
            var settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
            game.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(123, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), game.screen);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (phase == null || phase == Phase.DONE) return;
        Minecraft game = Minecraft.getInstance();
        if (System.nanoTime() > deadline) {
            throw new IllegalStateException("World rendering smoke test timed out in " + phase + "; stable frames=" + stableFrames);
        }
        if (game.player == null || game.level == null || game.getSingleplayerServer() == null) return;
        switch (phase) {
            case LOADING -> {
                game.options.hideGui = true;
                onServer(game, player -> {
                    var level = player.serverLevel();
                    player.removeAllEffects();
                    for (BlockPos pos : BlockPos.betweenClosed(FEET.offset(-3, -1, -3), FEET.offset(3, 3, 4))) {
                        level.setBlockAndUpdate(pos, (pos.getY() == FLOOR.getY() ? Blocks.OBSIDIAN : Blocks.AIR).defaultBlockState());
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(FEET.offset(-2, 0, 1), FEET.offset(2, 3, 1))) {
                        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(NEAR, Blocks.DIAMOND_ORE.defaultBlockState());
                    level.setBlockAndUpdate(FAR, Blocks.DIAMOND_ORE.defaultBlockState());
                    player.teleportTo(level, FEET.getX() + 0.5, FEET.getY(), FEET.getZ() + 0.5, 0, 3.4F);
                });
                enter(Phase.BASELINE);
            }
            case CRACK -> {
                BlockDestructionProgress crack = ownerCrack(game);
                if (crack != null && crack.getPos().equals(FLOOR) && crack.getProgress() >= 1) {
                    onServer(game, player -> player.removeEffect(ModContent.HEAVY));
                    enter(Phase.CLEAR_CRACK);
                }
            }
            case CLEAR_CRACK -> {
                if (game.player.hasEffect(ModContent.HEAVY) || ownerCrack(game) != null) return;
                game.options.hideGui = false;
                game.options.screenEffectScale().set(1.0);
                onServer(game, player -> player.addEffect(new MobEffectInstance(ModContent.HALLUCINATION, 600, 0)));
                game.setScreen(new MirrorFixture());
                enter(Phase.MIRROR_SCREEN);
            }
            default -> { }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void frame(RenderFrameEvent.Post event) {
        if (phase == null || phase == Phase.DONE) return;
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.level == null) return;
        if (phase == Phase.MIRROR_SCREEN && game.player.hasEffect(ModContent.HALLUCINATION) && game.screen instanceof MirrorFixture fixture) {
            int w = game.getWindow().getWidth(), h = game.getWindow().getHeight();
            // Minecraft drains this queue immediately before swapping, after its final framebuffer blit.
            RenderSystem.recordRenderCall(() -> {
                if (phase != Phase.MIRROR_SCREEN) return;
                try (MemoryStack memory = MemoryStack.stackPush()) {
                    ByteBuffer pixel = memory.malloc(4);
                    GL11C.glReadPixels(w / 4, h * 3 / 4, 1, 1, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, pixel);
                    rgb(pixel, 255, 255, 0, "blue UI marker should be yellow on the left");
                    GL11C.glReadPixels(w * 3 / 4, h * 3 / 4, 1, 1, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, pixel);
                    rgb(pixel, 0, 255, 255, "red UI marker should be cyan on the right");
                    assertMirroredText(game, w, h, memory);
                }
                if (++stableFrames >= 2) {
                    assertMirroredClick(game, fixture);
                    enter(Phase.DONE);
                    PoisonousMushroom.LOGGER.info("POISONOUS MUSHROOM WORLD SMOKE PASSED: wall-hidden ore rendered within 5×5×5 only; owner received and cleared cracks; whole GUI and text mirrored/inverted with matching click coordinates");
                    game.stop();
                }
            });
            return;
        }

        if (game.screen != null || !game.player.blockPosition().equals(FEET)
            || !game.level.getBlockState(FEET.offset(0, 1, 1)).is(Blocks.STONE)) return;
        if (phase == Phase.BASELINE && game.level.getBlockState(NEAR).is(Blocks.DIAMOND_ORE)) {
            if (++stableFrames < 5) return; // Let the opaque occluding wall mesh become visible first.
            if (cyanPixels(game) > 0) throw new IllegalStateException("Baseline smoke frame unexpectedly contains bright cyan pixels");
            onServer(game, player -> player.addEffect(new MobEffectInstance(ModContent.PROSPECTING, 600, 0)));
            enter(Phase.NEAR_ORE);
        } else if (phase == Phase.NEAR_ORE && game.player.hasEffect(ModContent.PROSPECTING)) {
            if (cyanPixels(game) < 8) return;
            onServer(game, player -> player.serverLevel().setBlockAndUpdate(NEAR, Blocks.AIR.defaultBlockState()));
            enter(Phase.FAR_ORE);
        } else if (phase == Phase.FAR_ORE && game.level.getBlockState(NEAR).isAir() && game.level.getBlockState(FAR).is(Blocks.DIAMOND_ORE)) {
            if (++stableFrames < 5) return;
            if (cyanPixels(game) > 0) throw new IllegalStateException("Prospecting revealed ore three blocks away");
            onServer(game, player -> {
                player.removeEffect(ModContent.PROSPECTING);
                player.addEffect(new MobEffectInstance(ModContent.HEAVY, 600, 0));
            });
            enter(Phase.CRACK);
        }
    }

    private static void assertMirroredText(Minecraft game, int width, int height, MemoryStack memory) {
        var window = game.getWindow();
        double scaleX = (double)width / window.getGuiScaledWidth();
        double scaleY = (double)height / window.getGuiScaledHeight();
        int originalX = (int)(window.getGuiScaledWidth() / 10 * scaleX);
        int topY = (int)(window.getGuiScaledHeight() / 10 * scaleY);
        int stripWidth = (int)(game.font.width("UI TEST") * scaleX);
        int stripHeight = (int)(game.font.lineHeight * scaleY);
        ByteBuffer strip = memory.malloc(stripWidth * stripHeight * 4);
        GL11C.glReadPixels(width - originalX - stripWidth, height - topY - stripHeight, stripWidth, stripHeight,
            GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, strip);
        long dark = 0;
        for (int i = 0; i < strip.capacity(); i += 4) {
            if (unsigned(strip.get(i)) < 16 && unsigned(strip.get(i + 1)) < 16 && unsigned(strip.get(i + 2)) < 16) dark++;
        }
        if (dark < 10) throw new IllegalStateException("White GUI text was not mirrored to black glyphs on the opposite side");
    }

    private static void assertMirroredClick(Minecraft game, MirrorFixture fixture) {
        try {
            var move = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            var press = MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
            move.setAccessible(true);
            press.setAccessible(true);
            var window = game.getWindow();
            long handle = window.getWindow();
            move.invoke(game.mouseHandler, handle, window.getScreenWidth() * 0.25, window.getScreenHeight() * 0.25);
            press.invoke(game.mouseHandler, handle, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
            press.invoke(game.mouseHandler, handle, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
            if (Math.abs(fixture.clickX - window.getGuiScaledWidth() * 0.75) > 1) {
                throw new IllegalStateException("A click in the mirrored left side must be received by the GUI's right side: " + fixture.clickX);
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not exercise the real mirrored mouse handler", exception);
        }
    }

    private static int cyanPixels(Minecraft game) {
        var target = game.getMainRenderTarget();
        int width = target.width / 2, height = target.height / 2;
        target.bindWrite(false);
        ByteBuffer pixels = org.lwjgl.system.MemoryUtil.memAlloc(width * height * 4);
        try {
            GL11C.glReadPixels(target.width / 4, target.height / 4, width, height, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, pixels);
            int count = 0;
            for (int i = 0; i < pixels.capacity(); i += 4) {
                if (unsigned(pixels.get(i)) < 100 && unsigned(pixels.get(i + 1)) > 212 && unsigned(pixels.get(i + 2)) > 205) count++;
            }
            return count;
        } finally {
            org.lwjgl.system.MemoryUtil.memFree(pixels);
        }
    }

    private static BlockDestructionProgress ownerCrack(Minecraft game) {
        try {
            if (cracks == null) {
                cracks = LevelRenderer.class.getDeclaredField("destroyingBlocks");
                cracks.setAccessible(true);
            }
            return (BlockDestructionProgress)((Map<?, ?>)cracks.get(game.levelRenderer)).get(-game.player.getId());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not inspect client cracking overlay", exception);
        }
    }

    private static void onServer(Minecraft game, Consumer<ServerPlayer> action) {
        UUID id = game.player.getUUID();
        var server = game.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayer(id)));
    }

    private static void enter(Phase next) {
        phase = next;
        deadline = System.nanoTime() + (next == Phase.LOADING ? 120L : 30L) * 1_000_000_000L;
        stableFrames = 0;
    }

    private static int unsigned(byte value) { return Byte.toUnsignedInt(value); }

    private static void rgb(ByteBuffer pixel, int r, int g, int b, String message) {
        if (Math.abs(unsigned(pixel.get(0)) - r) > 3 || Math.abs(unsigned(pixel.get(1)) - g) > 3 || Math.abs(unsigned(pixel.get(2)) - b) > 3) {
            throw new IllegalStateException(message + "; got " + unsigned(pixel.get(0)) + "," + unsigned(pixel.get(1)) + "," + unsigned(pixel.get(2)));
        }
    }

    private static final class MirrorFixture extends Screen {
        private double clickX = -1;
        MirrorFixture() { super(Component.literal("Mirror test")); }
        @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
            clickX = mouseX;
            return true;
        }
        @Override public boolean isPauseScreen() { return false; }
        @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            gui.fill(0, 0, width / 2, height / 2, 0xffff0000);
            gui.fill(width / 2, 0, width, height / 2, 0xff0000ff);
            gui.drawString(font, "UI TEST", width / 10, height / 10, 0xffffffff);
        }
    }
}
