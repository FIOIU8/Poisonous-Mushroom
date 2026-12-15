package io.github.poisonousmushroom;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import static io.github.poisonousmushroom.ModContent.*;

public final class SurvivalEvents {
    private static final Map<ServerPlayer, TrailState> TRAILS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> HALLUCINATION_TICKS = new WeakHashMap<>();
    private static final AttributeModifier HALLUCINATION_SLOWDOWN = new AttributeModifier(
        PoisonousMushroom.id("hallucination_slowdown"), -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final int TRAIL_INTERVAL = 10;
    private static final Direction[] IGNITION_FACES = { Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN };

    private SurvivalEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void scaleAttacks(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Player attacker && !attacker.level().isClientSide()) {
            if (attacker.hasEffect(SHRINK)) event.setAmount(event.getAmount() * 0.5F);
            else if (attacker.hasEffect(GROW)) event.setAmount(event.getAmount() * 2.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void protectPlayer(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
        if ((player.hasEffect(DIAMOND_SKIN) && event.getAmount() <= 2.0F)
            || (player.hasEffect(BLAZING) && event.getSource().is(DamageTypeTags.IS_FIRE))) {
            // Cancel before vanilla plays the hurt sound, sets invulnerability frames or applies knockback.
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void lightTargets(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getEntity() instanceof Player attacker
            && !attacker.level().isClientSide() && attacker.hasEffect(BLAZING)) {
            event.getEntity().igniteForSeconds(5);
        }
    }

    @SubscribeEvent
    public static void replaceOppositeSize(MobEffectEvent.Added event) {
        if (event.getEntity().level().isClientSide()) return;
        MobEffectInstance effect = event.getEffectInstance();
        if (effect.is(SHRINK)) event.getEntity().removeEffect(GROW);
        else if (effect.is(GROW)) event.getEntity().removeEffect(SHRINK);
    }

    @SubscribeEvent
    public static void blockPersonalPhantoms(PlayerSpawnPhantomsEvent event) {
        if (event.getEntity().hasEffect(ALERTNESS)) event.setResult(PlayerSpawnPhantomsEvent.Result.DENY);
    }

    @SubscribeEvent
    public static void affectMobLoot(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player || !(event.getEntity().level() instanceof ServerLevel level)) return;
        Entity source = event.getSource().getEntity();
        Player player = source instanceof Player attacker ? attacker
            : event.getEntity().getKillCredit() instanceof Player credited ? credited : null;
        if (player == null) return;
        if (source == player && player.hasEffect(BLAZING)) {
            for (ItemEntity drop : event.getDrops()) {
                ItemStack raw = drop.getItem();
                if (!raw.is(RAW_MEATS)) continue;
                SingleRecipeInput input = new SingleRecipeInput(raw);
                level.getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).ifPresent(recipe -> {
                    ItemStack cooked = recipe.value().assemble(input, level.registryAccess());
                    if (!cooked.isEmpty()) drop.setItem(cooked.copyWithCount(raw.getCount()));
                });
            }
        }
        if (player.hasEffect(MISFORTUNE)) {
            event.getDrops().removeIf(drop -> level.random.nextBoolean());
            for (ItemEntity drop : event.getDrops()) {
                ItemStack stack = drop.getItem();
                stack.setCount((stack.getCount() + 1) / 2);
            }
        }
    }

    @SubscribeEvent
    public static void affectLeaves(BlockDropsEvent event) {
        if (event.getState().is(Blocks.OAK_LEAVES) && event.getBreaker() instanceof Player player && player.hasEffect(MISFORTUNE)) {
            event.getDrops().removeIf(drop -> !drop.getItem().is(Blocks.OAK_LEAVES.asItem()) && event.getLevel().random.nextFloat() < 0.8F);
        }
    }

    @SubscribeEvent
    public static void tickPlayer(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        tickHallucination(player);
        if (player.containerMenu instanceof LuckAwareMenu menu) menu.poisonousmushroom$refreshIfLuckChanged();
        boolean heavy = player.hasEffect(HEAVY);
        boolean vital = player.hasEffect(VITALITY);
        boolean fire = player.hasEffect(BLAZING);
        if (!player.isAlive() || player.isSpectator() || (!heavy && !vital && !fire)) {
            clearTrail(player);
            return;
        }
        ServerLevel level = player.level();
        TrailState trail = TRAILS.computeIfAbsent(player, ignored -> new TrailState(level));
        if (trail.level != level) {
            clearTrail(player);
            trail = new TrailState(level);
            TRAILS.put(player, trail);
        }
        tickWeight(player, trail, heavy);
        if (!vital) trail.lastGrowth = null;
        if (!fire) trail.lastFire = null;
        if ((!vital && !fire) || trail.trailTicks++ % TRAIL_INTERVAL != 0) return;
        BlockPos feet = player.blockPosition();
        if (vital && player.onGround() && !player.isPassenger() && !feet.equals(trail.lastGrowth)) {
            growTrail(player, feet);
            trail.lastGrowth = feet;
        }
        if (fire) scorchTrail(player, trail, feet);
    }

    private static void tickHallucination(ServerPlayer player) {
        MobEffectInstance effect = player.getEffect(HALLUCINATION);
        AttributeInstance movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (effect == null) {
            HALLUCINATION_TICKS.remove(player);
            if (movement != null) movement.removeModifier(HALLUCINATION_SLOWDOWN.id());
            return;
        }

        int elapsed = HALLUCINATION_TICKS.merge(player, 1, Integer::sum);
        HALLUCINATION_TICKS.put(player, elapsed);
        if (elapsed >= HallucinationStages.SPRINT_LOCK_TICK) player.setSprinting(false);
        if (movement != null && elapsed >= HallucinationStages.SLOWDOWN_START_TICK) {
            if (!movement.hasModifier(HALLUCINATION_SLOWDOWN.id())) movement.addTransientModifier(HALLUCINATION_SLOWDOWN);
        } else if (movement != null) {
            movement.removeModifier(HALLUCINATION_SLOWDOWN.id());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearTrail(player);
            HALLUCINATION_TICKS.remove(player);
            AttributeInstance movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movement != null) movement.removeModifier(HALLUCINATION_SLOWDOWN.id());
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clearTrail(player);
    }

    private static void clearTrail(ServerPlayer player) {
        TrailState old = TRAILS.remove(player);
        if (old != null) clearWeight(player, old);
    }

    private static void clearWeight(ServerPlayer player, TrailState trail) {
        if (trail.support != null) {
            trail.level.destroyBlockProgress(-player.getId(), trail.support, -1);
            trail.support = null;
            trail.weightTicks = 0;
            trail.crack = -1;
        }
    }

    private static void tickWeight(ServerPlayer player, TrailState trail, boolean active) {
        if (!active || !player.onGround() || player.isPassenger() || !player.mayBuild()) {
            clearWeight(player, trail);
            return;
        }
        ServerLevel level = trail.level;
        BlockPos support = player.getOnPos();
        if (!canModify(player, support)) {
            clearWeight(player, trail);
            return;
        }
        BlockState block = level.getBlockState(support);
        int required = weightBreakTicks(block.getDestroySpeed(level, support));
        if (block.isAir() || required < 0 || block.hasBlockEntity()) {
            clearWeight(player, trail);
            return;
        }
        // Weight builds on the supporting block, not at the player's starting position.
        if (!support.equals(trail.support) || block.getBlock() != trail.supportBlock) {
            clearWeight(player, trail);
            trail.support = support;
            trail.supportBlock = block.getBlock();
        }
        if (++trail.weightTicks >= required) {
            clearWeight(player, trail);
            // Keep harvest and protection hooks, but also play the break particles/sound for the
            // owner: normal mining predicts them locally, so vanilla only sends them to onlookers.
            if (player.gameMode.destroyBlock(support) && level.getBlockState(support) != block) {
                player.connection.send(new ClientboundLevelEventPacket(2001, support, Block.getId(block), false));
            }
            return;
        }
        int stage = Math.min(9, (trail.weightTicks * 10) / required);
        if (stage != trail.crack) {
            // Vanilla skips the player whose entity id matches the breaker. A separate id sends
            // this overlay to its owner too and leaves their normal mining overlay untouched.
            level.destroyBlockProgress(-player.getId(), support, stage);
            trail.crack = stage;
        }
    }

    public static int weightBreakTicks(float hardness) {
        return hardness < 0 ? -1 : (int)Math.clamp(45 + hardness * 50.0, 45, 600);
    }

    private static void growTrail(ServerPlayer player, BlockPos feet) {
        ServerLevel level = player.level();
        int remaining = 3;
        // Pick a few nearby positions per footprint instead of fertilizing an entire farm every tick.
        for (int trial = 0; trial < 12 && remaining > 0; trial++) {
            BlockPos near = feet.offset(level.random.nextInt(5) - 2, 0, level.random.nextInt(5) - 2);
            for (int dy : new int[]{0, -1, 1}) {
                BlockPos pos = near.offset(0, dy, 0);
                if (!canModify(player, pos)) continue;
                BlockState block = level.getBlockState(pos);
                if (block.is(FERTILIZABLE) && block.getBlock() instanceof BonemealableBlock crop
                    && crop.isValidBonemealTarget(level, pos, block)
                    && BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, player)) {
                    level.levelEvent(1505, pos, 0);
                    remaining--;
                    break;
                }
                if (block.isAir() && level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)
                    && level.random.nextInt(4) == 0 && changeEnvironment(player, pos, Blocks.SHORT_GRASS.defaultBlockState(), Direction.UP)) {
                    level.levelEvent(1505, pos, 0);
                    remaining--;
                    break;
                }
            }
        }
    }

    private static void scorchTrail(ServerPlayer player, TrailState trail, BlockPos feet) {
        ServerLevel level = trail.level;
        if (player.isInWater()) {
            player.clearFire();
            steam(level, feet, player.position().add(0, 0.25, 0), 8);
        }
        boolean moved = !feet.equals(trail.lastFire);
        trail.lastFire = feet;
        if (!player.mayBuild() || player.isPassenger()) return;

        int meltBudget = 2;
        int evaporationBudget = 1;
        boolean mayIgnite = player.onGround() && !player.isInWaterOrRain() && moved
            && level.canSpreadFireAround(feet);
        for (BlockPos candidate : BlockPos.withinManhattan(feet, 2, 1, 2)) {
            if (!canModify(player, candidate)) continue;
            BlockPos pos = candidate.immutable();
            BlockState block = level.getBlockState(pos);
            if (meltBudget > 0 && isIce(block)) {
                BlockState melt = (block.is(Blocks.BLUE_ICE) ? Blocks.PACKED_ICE : block.is(Blocks.PACKED_ICE) ? Blocks.ICE
                    : level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos) ? Blocks.AIR : Blocks.WATER).defaultBlockState();
                if (changeEnvironment(player, pos, melt, Direction.UP)) meltBudget--;
            } else if (evaporationBudget > 0 && block.is(Blocks.WATER) && block.getFluidState().is(FluidTags.WATER)
                && level.isEmptyBlock(pos.above()) && changeEnvironment(player, pos, Blocks.AIR.defaultBlockState(), Direction.UP)) {
                steam(level, pos, Vec3.atCenterOf(pos).add(0, 0.4, 0), 6);
                evaporationBudget--;
            } else if (mayIgnite && block.getFluidState().isEmpty() && igniteAdjacent(player, feet, pos, block)) {
                mayIgnite = false;
            }
        }
    }

    private static boolean igniteAdjacent(ServerPlayer player, BlockPos feet, BlockPos fuel, BlockState state) {
        ServerLevel level = player.level();
        boolean tagged = state.is(KINDLING);
        for (Direction face : IGNITION_FACES) {
            if (!tagged && !state.isFlammable(level, fuel, face)) continue;
            BlockPos fire = fuel.relative(face);
            if (!fire.equals(feet) && canModify(player, fire) && level.isEmptyBlock(fire)
                && changeEnvironment(player, fire, BaseFireBlock.getState(level, fire), face)) return true;
        }
        return false;
    }

    private static boolean isIce(BlockState state) {
        return state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
    }

    private static void steam(ServerLevel level, BlockPos pos, Vec3 center, int count) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.32F, 1.45F + level.random.nextFloat() * 0.35F);
        level.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, count, 0.28, 0.14, 0.28, 0.02);
        if (level.getFluidState(pos).is(FluidTags.WATER)) {
            level.sendParticles(ParticleTypes.BUBBLE, center.x, center.y, center.z, count, 0.24, 0.18, 0.24, 0.05);
        }
    }

    private static boolean canModify(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        return !level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos) && level.mayInteract(player, pos);
    }

    private static boolean changeEnvironment(ServerPlayer player, BlockPos pos, BlockState result, Direction side) {
        ServerLevel level = player.level();
        if (!canModify(player, pos) || !result.canSurvive(level, pos)) return false;
        BlockSnapshot original = BlockSnapshot.create(level.dimension(), level, pos);
        if (!level.setBlock(pos, result, Block.UPDATE_KNOWN_SHAPE)) return false;
        if (EventHooks.onBlockPlace(player, original, side)) {
            original.restore(Block.UPDATE_KNOWN_SHAPE);
            return false;
        }
        level.markAndNotifyBlock(pos, level.getChunkAt(pos), original.getState(), result, Block.UPDATE_ALL, 512);
        return true;
    }

    private static final class TrailState {
        final ServerLevel level;
        BlockPos support;
        Block supportBlock;
        int weightTicks;
        int crack = -1;
        int trailTicks;
        BlockPos lastGrowth;
        BlockPos lastFire;

        TrailState(ServerLevel level) { this.level = level; }
    }
}
