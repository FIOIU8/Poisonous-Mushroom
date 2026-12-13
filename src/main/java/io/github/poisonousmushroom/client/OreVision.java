package io.github.poisonousmushroom.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.poisonousmushroom.ModContent;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11C;

final class OreVision {
    private static final int RADIUS = 2;
    private record Ore(BlockPos pos, int rgb) {}
    private static List<Ore> ores = List.of();
    private static ClientLevel scanLevel;
    private static BlockPos scanCenter;
    private static long scanTime;

    private OreVision() {}

    private static void scan(ClientLevel level, BlockPos center) {
        if (scanLevel == level && center.equals(scanCenter) && scanTime == level.getGameTime()) return;
        scanLevel = level;
        scanCenter = center;
        scanTime = level.getGameTime();
        List<Ore> found = new ArrayList<>();
        int x0 = center.getX() - RADIUS, x1 = center.getX() + RADIUS;
        int z0 = center.getZ() - RADIUS, z1 = center.getZ() + RADIUS;
        int y0 = Math.max(center.getY() - RADIUS, level.getMinBuildHeight());
        int y1 = Math.min(center.getY() + RADIUS, level.getMaxBuildHeight() - 1);
        for (int cx = SectionPos.blockToSectionCoord(x0); cx <= SectionPos.blockToSectionCoord(x1); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(z0); cz <= SectionPos.blockToSectionCoord(z1); cz++) {
                // ClientLevel.hasChunk() always returns true; explicitly skip missing chunk packets.
                var chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                BlockPos min = new BlockPos(Math.max(x0, cx << 4), y0, Math.max(z0, cz << 4));
                BlockPos max = new BlockPos(Math.min(x1, (cx << 4) + 15), y1, Math.min(z1, (cz << 4) + 15));
                if (y0 > y1) continue;
                for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                    BlockState state = chunk.getBlockState(pos);
                    if (state.is(ModContent.ORES)) found.add(new Ore(pos.immutable(), color(state)));
                }
            }
        }
        ores = found;
    }

    static void reset() {
        scanLevel = null;
        scanCenter = null;
        ores = List.of();
    }

    static void draw(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null || !game.player.hasEffect(ModContent.PROSPECTING)) {
            reset();
            return;
        }
        scan(game.level, game.player.blockPosition());
        if (ores.isEmpty()) return;

        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        game.getMainRenderTarget().bindWrite(false);
        // In 1.21.1 NO_DEPTH_TEST is a no-op; the world often leaves depth testing enabled.
        // Disable it explicitly for both layers, restoring the state before vanilla renders the hand.
        boolean depthWasEnabled = GL11C.glIsEnabled(GL11C.GL_DEPTH_TEST);
        RenderSystem.disableDepthTest();
        try {
            VertexConsumer fill = buffers.getBuffer(ThroughWalls.FILL);
            for (Ore ore : ores) {
                AABB box = bounds(ore, camera);
                LevelRenderer.addChainedFilledBoxVertices(pose, fill, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ,
                    channel(ore, 16), channel(ore, 8), channel(ore, 0), 0.18F);
            }
            buffers.endBatch(ThroughWalls.FILL);
            VertexConsumer outline = buffers.getBuffer(ThroughWalls.LINES);
            for (Ore ore : ores) {
                LevelRenderer.renderLineBox(pose, outline, bounds(ore, camera), channel(ore, 16), channel(ore, 8), channel(ore, 0), 1.0F);
            }
            buffers.endBatch(ThroughWalls.LINES);
        } finally {
            if (depthWasEnabled) RenderSystem.enableDepthTest();
        }
    }

    private static AABB bounds(Ore ore, Vec3 camera) {
        return new AABB(ore.pos).deflate(0.04).move(-camera.x, -camera.y, -camera.z);
    }

    private static float channel(Ore ore, int shift) { return ((ore.rgb >> shift) & 255) / 255F; }

    private static int color(BlockState state) {
        return switch (BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().replace("deepslate_", "")) {
            case "coal_ore" -> 0xA1A2AA;
            case "copper_ore" -> 0xF3905E;
            case "iron_ore" -> 0xE9D1AD;
            case "gold_ore", "nether_gold_ore" -> 0xFFD447;
            case "redstone_ore" -> 0xFF414F;
            case "lapis_ore" -> 0x5273FF;
            case "diamond_ore" -> 0x41FFF5;
            case "emerald_ore" -> 0x54FF79;
            case "nether_quartz_ore" -> 0xFFF3E5;
            case "ancient_debris" -> 0xF892C4;
            default -> 0x99D8FF;
        };
    }

    private abstract static class ThroughWalls extends RenderType {
        static final RenderType LINES = create("poisonousmushroom_ore_outline", DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES, 1536, CompositeState.builder()
                .setShaderState(RENDERTYPE_LINES_SHADER).setLineState(new LineStateShard(OptionalDouble.of(3.5)))
                .setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));
        static final RenderType FILL = create("poisonousmushroom_ore_fill", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLE_STRIP, 1536, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));

        private ThroughWalls() {
            super("poisonousmushroom_ore", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES,
                1536, false, false, () -> {}, () -> {});
        }
    }
}
