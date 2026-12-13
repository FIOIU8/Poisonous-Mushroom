package io.github.poisonousmushroom.testing;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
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
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.gamerules.GameRules;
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
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.lwjgl.glfw.GLFW;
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
                new GameRules(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
            game.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(123, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), game.screen);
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
                    var level = player.level();
                    player.removeAllEffects();
                    for (BlockPos pos : BlockPos.betweenClosed(FEET.offset(-3, -1, -3), FEET.offset(3, 3, 4))) {
                        level.setBlockAndUpdate(pos, (pos.getY() == FLOOR.getY() ? Blocks.OBSIDIAN : Blocks.AIR).defaultBlockState());
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(FEET.offset(-2, 0, 1), FEET.offset(2, 3, 1))) {
                        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(NEAR, Blocks.DIAMOND_ORE.defaultBlockState());
                    level.setBlockAndUpdate(FAR, Blocks.DIAMOND_ORE.defaultBlockState());
                    player.teleportTo(level, FEET.getX() + 0.5, FEET.getY(), FEET.getZ() + 0.5, java.util.Set.of(), 0, 3.4F, false);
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
                onServer(game, player -> {
                    player.addEffect(new MobEffectInstance(ModContent.HALLUCINATION, 600, 0));
                    player.addEffect(new MobEffectInstance(ModContent.REACH, 600, 2));
                });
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
        if (game.screen != null || !game.player.blockPosition().equals(FEET)
            || !game.level.getBlockState(FEET.offset(0, 1, 1)).is(Blocks.STONE)) return;
        if (phase == Phase.BASELINE && game.level.getBlockState(NEAR).is(Blocks.DIAMOND_ORE)) {
            if (++stableFrames < 5) return; // Let the opaque occluding wall mesh become visible first.
            if (cyanPixels(game) > 0) throw new IllegalStateException("Baseline smoke frame unexpectedly contains bright cyan pixels");
            onServer(game, player -> player.addEffect(new MobEffectInstance(ModContent.PROSPECTING, 600, 0)));
            enter(Phase.NEAR_ORE);
        } else if (phase == Phase.NEAR_ORE && game.player.hasEffect(ModContent.PROSPECTING)) {
            if (cyanPixels(game) < 8) return;
            onServer(game, player -> player.level().setBlockAndUpdate(NEAR, Blocks.AIR.defaultBlockState()));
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

    public static void afterPostEffect(Minecraft game) {
        if (phase != Phase.MIRROR_SCREEN || game.player == null || !game.player.hasEffect(ModContent.HALLUCINATION)
            || !game.player.hasEffect(ModContent.REACH)
            || !(game.screen instanceof MirrorFixture fixture)) return;
        RenderTarget target = game.getMainRenderTarget();
        int w = target.width, h = target.height;
        try (MemoryStack memory = MemoryStack.stackPush()) {
            ByteBuffer pixel = memory.malloc(4);
            ClientSmokeTest.readPixels(target, w / 4, h * 3 / 4, 1, 1, pixel);
            rgb(pixel, 255, 255, 0, "blue UI marker should be yellow on the left");
            ClientSmokeTest.readPixels(target, w * 3 / 4, h * 3 / 4, 1, 1, pixel);
            rgb(pixel, 0, 255, 255, "red UI marker should be cyan on the right");
            assertMirroredText(game, w, h, memory);
        }
        if (++stableFrames >= 2) {
            assertMirroredClick(game, fixture);
            game.setScreen(null); // NeoForge keyboard bindings only activate their movement context in-game.
            assertReversedMovement(game);
            assertExtendedArms(game);
            enter(Phase.DONE);
            PoisonousMushroom.LOGGER.info("POISONOUS MUSHROOM WORLD SMOKE PASSED: ore radius, owner cracks, mirrored GUI and text, click coordinates, reversed input and Reach III arms");
            game.stop();
        }
    }

    private static void assertReversedMovement(Minecraft game) {
        var input = new KeyboardInput(game.options);
        var forward = game.options.keyUp;
        var right = game.options.keyRight;
        boolean wasForward = forward.isDown(), wasRight = right.isDown();
        try {
            forward.setDown(true);
            right.setDown(true);
            input.tick();
            var original = input.getMoveVector();
            if (!input.keyPresses.forward() || !input.keyPresses.right() || original.x >= 0 || original.y <= 0) {
                throw new IllegalStateException("Smoke fixture could not simulate forward and right movement");
            }
            ClientHooks.onMovementInputUpdate(game.player, input);
            if (!input.keyPresses.backward() || !input.keyPresses.left() || input.keyPresses.forward() || input.keyPresses.right()
                || input.getMoveVector().x != -original.x || input.getMoveVector().y != -original.y) {
                throw new IllegalStateException("Hallucination did not reverse both axes of keyboard movement");
            }
        } finally {
            forward.setDown(wasForward);
            right.setDown(wasRight);
        }
    }

    private static void assertExtendedArms(Minecraft game) {
        var player = game.player;
        var renderer = game.getEntityRenderDispatcher().getPlayerRenderer(player);
        var state = renderer.createRenderState();
        renderer.extractRenderState(player, state, 0);
        var model = renderer.getModel();
        model.setupAnim(state);
        if (model.leftArm.yScale != 1.75F || model.rightArm.yScale != 1.75F) {
            throw new IllegalStateException("Reach III did not stretch both arms in third person");
        }
        renderer.renderRightHand(new PoseStack(), new SubmitNodeStorage(), 0, player.getSkin().body().texturePath(), true, player);
        if (model.rightArm.yScale != 1.75F) {
            throw new IllegalStateException("Reach III did not stretch the first-person arm");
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
        ClientSmokeTest.readPixels(game.getMainRenderTarget(), width - originalX - stripWidth, height - topY - stripHeight,
            stripWidth, stripHeight, strip);
        long dark = 0;
        for (int i = 0; i < strip.capacity(); i += 4) {
            if (unsigned(strip.get(i)) < 16 && unsigned(strip.get(i + 1)) < 16 && unsigned(strip.get(i + 2)) < 16) dark++;
        }
        if (dark < 10) throw new IllegalStateException("White GUI text was not mirrored to black glyphs on the opposite side");
    }

    private static void assertMirroredClick(Minecraft game, MirrorFixture fixture) {
        try {
            var move = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            var press = MouseHandler.class.getDeclaredMethod("onButton", long.class, MouseButtonInfo.class, int.class);
            move.setAccessible(true);
            press.setAccessible(true);
            var window = game.getWindow();
            long handle = window.handle();
            move.invoke(game.mouseHandler, handle, window.getScreenWidth() * 0.25, window.getScreenHeight() * 0.25);
            var button = new MouseButtonInfo(GLFW.GLFW_MOUSE_BUTTON_LEFT, 0);
            press.invoke(game.mouseHandler, handle, button, GLFW.GLFW_PRESS);
            press.invoke(game.mouseHandler, handle, button, GLFW.GLFW_RELEASE);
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
        ByteBuffer pixels = org.lwjgl.system.MemoryUtil.memAlloc(width * height * 4);
        try {
            ClientSmokeTest.readPixels(target, target.width / 4, target.height / 4, width, height, pixels);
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
        @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            clickX = event.x();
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
