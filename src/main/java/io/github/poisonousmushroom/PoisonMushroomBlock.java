package io.github.poisonousmushroom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

public final class PoisonMushroomBlock extends BushBlock {
    public static final MapCodec<PoisonMushroomBlock> CODEC = simpleCodec(PoisonMushroomBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 9, 13);

    public PoisonMushroomBlock(Properties properties) { super(properties); }

    @Override
    public MapCodec<PoisonMushroomBlock> codec() { return CODEC; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(20) != 0 || !level.hasChunksAt(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) return;
        int population = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
            if (level.getBlockState(near).is(this) && ++population >= 5) return;
        }
        BlockPos next = pos.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
        if (level.isEmptyBlock(next) && state.canSurvive(level, next)
            && (level.getRawBrightness(next, 0) < 12 || level.getBlockState(next.below()).is(BlockTags.MUSHROOM_GROW_BLOCK))) {
            level.setBlockAndUpdate(next, state);
        }
    }
}
