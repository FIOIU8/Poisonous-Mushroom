package io.github.poisonousmushroom.client;

import io.github.poisonousmushroom.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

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
        int y0 = Math.max(center.getY() - RADIUS, level.getMinY());
        int y1 = Math.min(center.getY() + RADIUS, level.getMaxY());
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

    static void draw() {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null || !game.player.hasEffect(ModContent.PROSPECTING)) {
            reset();
            return;
        }
        scan(game.level, game.player.blockPosition());
        for (Ore ore : ores) {
            Gizmos.cuboid(new AABB(ore.pos).deflate(0.04),
                GizmoStyle.strokeAndFill(0xFF000000 | ore.rgb, 3.5F, 0x2E000000 | ore.rgb)).setAlwaysOnTop();
        }
    }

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

}
