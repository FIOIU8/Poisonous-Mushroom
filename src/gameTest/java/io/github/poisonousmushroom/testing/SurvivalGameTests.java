package io.github.poisonousmushroom.testing;

import io.github.poisonousmushroom.PoisonousMushroom;
import io.github.poisonousmushroom.SurvivalEvents;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import static io.github.poisonousmushroom.ModContent.*;

@Mod("poisonousmushroom_tests")
public final class SurvivalGameTests {
    private record Spec(String id, int ticks, java.util.function.Consumer<GameTestHelper> run) {}
    private static final List<Spec> TESTS = List.of(
        new Spec("brewing_tree", 100, SurvivalGameTests::brewingTree),
        new Spec("mushroom_food_and_worldgen", 100, SurvivalGameTests::mushroomFoodAndWorldgen),
        new Spec("reach_and_sizes", 100, SurvivalGameTests::reachAndSizes),
        new Spec("diamond_and_blazing_protection", 100, SurvivalGameTests::diamondAndBlazingProtection),
        new Spec("satiety_alertness_and_luck", 100, SurvivalGameTests::satietyAlertnessAndLuck),
        new Spec("crushes_support_while_moving_on_same_block", 100, SurvivalGameTests::crushesSupportWhileMovingOnSameBlock),
        new Spec("weight_resets_when_leaving_support", 100, SurvivalGameTests::weightResetsWhenLeavingSupport),
        new Spec("growth_and_fire_trails", 120, SurvivalGameTests::growthAndFireTrails),
        new Spec("piglin_remembers_the_actual_trader", 200, SurvivalGameTests::piglinRemembersTheActualTrader),
        new Spec("misfortune_lowers_loot_and_enchantment_quality", 100, SurvivalGameTests::misfortuneLowersLootAndEnchantmentQuality),
        new Spec("paralysis_slows_movement_and_use", 100, SurvivalGameTests::paralysisSlowsMovementAndUse),
        new Spec("blazing_ignites_wool_and_other_fuel", 100, SurvivalGameTests::blazingIgnitesWoolAndOtherFuel)
    );

    public SurvivalGameTests(net.neoforged.bus.api.IEventBus bus) {
        var functions = net.neoforged.neoforge.registries.DeferredRegister.create(Registries.TEST_FUNCTION, PoisonousMushroom.ID);
        for (Spec spec : TESTS) functions.register(spec.id(), spec::run);
        functions.register(bus);
        bus.addListener(this::registerTests);
    }

    private void registerTests(net.neoforged.neoforge.event.RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(PoisonousMushroom.id("survival_tests"),
            new net.minecraft.gametest.framework.TestEnvironmentDefinition.AllOf());
        for (Spec spec : TESTS) {
            var id = PoisonousMushroom.id(spec.id());
            var key = ResourceKey.create(Registries.TEST_FUNCTION, id);
            var data = new net.minecraft.gametest.framework.TestData<>(environment, PoisonousMushroom.id("arena"), spec.ticks(), 0, true);
            event.registerTest(id, new net.minecraft.gametest.framework.FunctionGameTestInstance(key, data));
        }
    }
    record Mix(Holder<Potion> base, Item ingredient, Holder<Potion> result) {}

    public static void brewingTree(GameTestHelper test) {
        PotionBrewing recipes = test.getLevel().potionBrewing();
        for (Mix mix : List.of(new Mix(Potions.AWKWARD, MUSHROOM_ITEM.get(), P_HALLUCINATION),
            new Mix(P_HALLUCINATION, Items.SPIDER_EYE, P_PARALYSIS), new Mix(P_HALLUCINATION, Items.IRON_INGOT, P_HEAVY),
            new Mix(P_HALLUCINATION, Items.BONE_MEAL, P_VITALITY), new Mix(P_HALLUCINATION, Items.GOLDEN_CARROT, P_SATIETY),
            new Mix(P_HALLUCINATION, Items.BLAZE_POWDER, P_BLAZING), new Mix(P_HALLUCINATION, Items.RABBIT_FOOT, P_SHRINK),
            new Mix(P_HALLUCINATION, Items.GHAST_TEAR, P_GROW), new Mix(P_HALLUCINATION, Items.DIAMOND, P_DIAMOND_SKIN),
            new Mix(P_HALLUCINATION, Items.SUGAR, P_ALERTNESS), new Mix(P_HALLUCINATION, Items.BAMBOO, P_REACH),
            new Mix(P_REACH, Items.GLOWSTONE_DUST, P_REACH_II), new Mix(P_REACH_II, Items.AMETHYST_SHARD, P_REACH_III),
            new Mix(P_HALLUCINATION, Items.RAW_IRON, P_PROSPECTING), new Mix(P_HALLUCINATION, Items.FERMENTED_SPIDER_EYE, P_MISFORTUNE))) {
            ItemStack input = PotionContents.createItemStack(Items.POTION, mix.base());
            ItemStack ingredient = new ItemStack(mix.ingredient());
            test.assertTrue(recipes.hasMix(input, ingredient), "Missing brewing recipe: " + mix.result());
            ItemStack result = recipes.mix(ingredient, input);
            test.assertTrue(result.get(DataComponents.POTION_CONTENTS).is(mix.result()), "Incorrect potion: " + mix.result());
        }
        test.assertValueEqual(P_SATIETY.value().getEffects().getFirst().getDuration(), 24_000, "Satiety duration in ticks");
        test.succeed();
    }

    public static void mushroomFoodAndWorldgen(GameTestHelper test) {
        Player player = mock(test);
        ItemStack mushroom = new ItemStack(MUSHROOM_ITEM.get());
        mushroom.finishUsingItem(test.getLevel(), player);
        test.assertTrue(player.hasEffect(HALLUCINATION), "Eating mushroom did not apply hallucination");
        test.assertTrue(mushroom.isEmpty(), "Mushroom was not consumed");
        BlockPos substrate = new BlockPos(2, 1, 2);
        test.setBlock(substrate, Blocks.PODZOL);
        test.setBlock(substrate.above(), MUSHROOM.value());
        test.assertBlockPresent(MUSHROOM.value(), substrate.above());
        var biome = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.FOREST);
        var patch = test.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
            .getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, PoisonousMushroom.id("poisonous_mushroom_patch")));
        test.assertTrue(biome.value().getGenerationSettings().hasFeature(patch.value()), "Forest is missing the mushroom patch");
        test.succeed();
    }

    public static void reachAndSizes(GameTestHelper test) {
        Player player = mock(test);
        double baseBlocks = player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
        double baseEntities = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        for (int i = 0; i < 3; i++) {
            apply(player, REACH, i);
            close(test, player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE), baseBlocks + 1.5 * (i + 1), "Block reach");
            close(test, player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), baseEntities + 1.5 * (i + 1), "Entity reach");
        }
        player.removeEffect(REACH);
        close(test, player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE), baseBlocks, "Block reach after expiry");
        double baseSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        apply(player, SHRINK, 0);
        player.refreshDimensions(); // Vanilla updates the bounding box on the following entity tick.
        close(test, player.getBbHeight(), 1, "Shrunk player height");
        close(test, player.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed * 2, "Shrunk player speed");
        Pig pig = test.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        pig.hurtServer(test.getLevel(), test.getLevel().damageSources().playerAttack(player), 4);
        close(test, pig.getHealth(), pig.getMaxHealth() - 2, "Shrunk attacker damage");
        apply(player, GROW, 0);
        test.assertTrue(!player.hasEffect(SHRINK), "Size effects must be mutually exclusive");
        player.refreshDimensions(); // Vanilla updates the bounding box on the following entity tick.
        close(test, player.getBbHeight(), 4, "Grown player height");
        close(test, player.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed / 2, "Grown player speed");
        Pig other = test.spawn(EntityType.PIG, new BlockPos(6, 1, 3));
        other.hurtServer(test.getLevel(), test.getLevel().damageSources().playerAttack(player), 4);
        close(test, other.getHealth(), other.getMaxHealth() - 8, "Grown attacker damage");
        player.removeEffect(GROW);
        player.refreshDimensions(); // Vanilla updates the bounding box on the following entity tick.
        close(test, player.getBbHeight(), 1.8, "Normal player height");
        test.succeed();
    }

    public static void diamondAndBlazingProtection(GameTestHelper test) {
        Player player = mock(test);
        float health = player.getHealth();
        apply(player, DIAMOND_SKIN, 0);
        test.assertTrue(!player.hurtServer(test.getLevel(), test.getLevel().damageSources().cactus(), 1), "Cactus damage must be canceled");
        test.assertTrue(!player.hurtServer(test.getLevel(), test.getLevel().damageSources().sweetBerryBush(), 2), "Exactly one heart must be canceled");
        test.assertValueEqual(player.getDeltaMovement(), Vec3.ZERO, "Ignored damage should not knock the player back");
        close(test, player.getHealth(), health, "Health after ignored damage");
        test.assertTrue(player.hurtServer(test.getLevel(), test.getLevel().damageSources().generic(), 3), "Diamond skin must not cancel a large hit");
        close(test, player.getHealth(), health - 3, "Health after larger hit");
        Player fireproof = mock(test);
        apply(fireproof, BLAZING, 0);
        test.assertTrue(!fireproof.hurtServer(test.getLevel(), test.getLevel().damageSources().lava(), 8), "Blazing must cancel lava damage");
        Sheep sheep = test.spawn(EntityType.SHEEP, new BlockPos(5, 1, 5));
        sheep.hurtServer(test.getLevel(), test.getLevel().damageSources().playerAttack(fireproof), 1);
        test.assertTrue(sheep.isOnFire(), "A living target should ignite on hit");
        Pig pig = test.spawn(EntityType.PIG, new BlockPos(8, 1, 8));
        pig.hurtServer(test.getLevel(), test.getLevel().damageSources().playerAttack(fireproof), 20);
        test.assertItemEntityPresent(Items.COOKED_PORKCHOP, new BlockPos(8, 1, 8), 3.0);
        test.succeed();
    }

    public static void satietyAlertnessAndLuck(GameTestHelper test) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            player.getAbilities().invulnerable = false;
            double mining = player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
            double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            apply(player, ALERTNESS, 0);
            close(test, player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), mining * 1.5, "Alertness mining speed");
            close(test, player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 1.25, "Alertness movement speed");
            PlayerSpawnPhantomsEvent spawn = NeoForge.EVENT_BUS.post(new PlayerSpawnPhantomsEvent(player, 3));
            test.assertValueEqual(spawn.getResult(), PlayerSpawnPhantomsEvent.Result.DENY, "Personal phantom spawn result");
            apply(player, SATIETY, 0);
            player.getFoodData().setSaturation(5);
            player.causeFoodExhaustion(26);
            player.getFoodData().tick(player);
            close(test, player.getFoodData().getSaturationLevel(), 5, "Satiety prevents the first exhaustion payment");
            player.setHealth(19);
            for (int i = 0; i < 10; i++) player.getFoodData().tick(player);
            player.getFoodData().tick(player);
            close(test, player.getFoodData().getSaturationLevel(), 4, "Regeneration exhaustion still accumulates");
            apply(player, MISFORTUNE, 0);
            close(test, player.getLuck(), -20, "Effective fishing and loot luck");
            test.succeed();
        } finally {
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    public static void crushesSupportWhileMovingOnSameBlock(GameTestHelper test) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            BlockPos support = new BlockPos(5, 1, 5);
            test.setBlock(support, Blocks.DIRT);
            standAt(test, player, support.above());
            apply(player, HEAVY, 0);
            int required = SurvivalEvents.weightBreakTicks(0.5F);
            int beforeMove = required / 2;
            for (int tick = 0; tick < beforeMove; tick++) step(player);

            // Move farther than the old 0.2-block limit without leaving the support.
            double startX = player.getX();
            player.move(MoverType.SELF, new Vec3(0.3, -0.0625, 0));
            close(test, player.getX() - startX, 0.3, "Horizontal movement");
            test.assertTrue(player.onGround(), "Player must still be on the ground");
            test.assertValueEqual(player.getOnPos(), test.absolutePos(support), "Supporting block after moving");

            for (int tick = beforeMove; tick < required - 1; tick++) step(player);
            test.assertBlockPresent(Blocks.DIRT, support);
            step(player);
            test.assertBlockPresent(Blocks.AIR, support);
            test.succeed();
        } finally {
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    public static void weightResetsWhenLeavingSupport(GameTestHelper test) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            BlockPos support = new BlockPos(5, 1, 5);
            BlockPos neighbor = support.east();
            test.setBlock(support, Blocks.DIRT);
            test.setBlock(neighbor, Blocks.DIRT);
            standAt(test, player, support.above());
            apply(player, HEAVY, 0);
            int required = SurvivalEvents.weightBreakTicks(0.5F);
            test.assertTrue(SurvivalEvents.weightBreakTicks(1.5F) > required && SurvivalEvents.weightBreakTicks(-1) < 0,
                "Block hardness must control how soon a block cracks");
            for (int tick = 0; tick < required - 1; tick++) step(player);
            test.assertBlockPresent(Blocks.DIRT, support);
            player.setOnGround(false);
            step(player);
            player.setOnGround(true);
            for (int tick = 0; tick < required - 1; tick++) step(player);
            test.assertBlockPresent(Blocks.DIRT, support);

            standAt(test, player, neighbor.above());
            step(player);
            test.assertBlockPresent(Blocks.DIRT, neighbor);

            standAt(test, player, support.above());
            for (int tick = 0; tick < required - 1; tick++) step(player);
            test.assertBlockPresent(Blocks.DIRT, support);
            step(player);
            test.assertBlockPresent(Blocks.AIR, support);
            test.succeed();
        } finally {
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    public static void growthAndFireTrails(GameTestHelper test) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            BlockPos center = new BlockPos(5, 2, 5);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (x == 0 && z == 0) continue;
                test.setBlock(center.offset(x, -1, z), Blocks.FARMLAND);
                test.setBlock(center.offset(x, 0, z), Blocks.WHEAT);
            }
            test.setBlock(center.below(), Blocks.STONE);
            standAt(test, player, center);
            apply(player, VITALITY, 0);
            step(player);
            boolean advanced = false;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 0, 2))) {
                var state = test.getBlockState(pos);
                if (state.is(Blocks.WHEAT) && state.getValue(CropBlock.AGE) > 0) advanced = true;
            }
            test.assertTrue(advanced, "Walking near wheat must advance growth");
            BlockPos arena = new BlockPos(2, 2, 2);
            test.setBlock(arena.below(), Blocks.STONE);
            standAt(test, player, arena);
            player.removeEffect(VITALITY);
            apply(player, BLAZING, 0);
            BlockPos ice = arena.east();
            BlockPos water = arena.west();
            BlockPos wood = arena.north().below();
            test.setBlock(ice, Blocks.ICE);
            test.setBlock(water, Blocks.WATER);
            test.setBlock(wood, Blocks.OAK_LOG);
            var rules = test.getLevel().getGameRules();
            int previous = rules.get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
            rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, -1, null);
            try {
                for (int tick = 0; tick < 10; tick++) step(player);
            } finally {
                rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, previous, null);
            }
            test.assertBlockPresent(Blocks.WATER, ice);
            test.assertBlockPresent(Blocks.AIR, water);
            test.assertBlockPresent(Blocks.FIRE, wood.above());
            test.succeed();
        } finally {
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    public static void piglinRemembersTheActualTrader(GameTestHelper test) {
        Piglin piglin = test.spawn(EntityType.PIGLIN, new BlockPos(5, 1, 5));
        Player trader = mock(test);
        apply(trader, MISFORTUNE, 0);
        trader.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLD_INGOT));
        test.assertTrue(PiglinAi.mobInteract(test.getLevel(), piglin, trader, InteractionHand.MAIN_HAND).consumesAction(), "Piglin accepts gold");
        test.assertTrue(piglin.getExistingData(UNLUCKY_BARTER).orElse(false), "Unluck belongs to the trader, not a nearby player");
        trader.removeEffect(MISFORTUNE);
        test.succeedWhen(() -> {
            test.assertTrue(!piglin.hasData(UNLUCKY_BARTER), "Barter luck marker is consumed on payout");
            test.assertTrue(test.getLevel().getEntitiesOfClass(ItemEntity.class, piglin.getBoundingBox().inflate(8)).stream()
                .anyMatch(item -> !item.getItem().is(Items.GOLD_INGOT)), "Bartering should still yield an item");
        });
    }

    public static void misfortuneLowersLootAndEnchantmentQuality(GameTestHelper test) {
        Player player = mock(test);
        var level = test.getLevel();
        var fishing = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);
        var hook = new FishingHook(player, level, 0, 0);
        LootParams normalFishing = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, hook)
            .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
            .withLuck(player.getLuck()).create(LootContextParamSets.FISHING);
        apply(player, MISFORTUNE, 0);
        LootParams unluckyFishing = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, hook)
            .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
            .withLuck(player.getLuck()).create(LootContextParamSets.FISHING);
        int normalTreasure = 0;
        int unluckyTreasure = 0;
        for (int seed = 1; seed <= 512; seed++) {
            if (hasFishingTreasure(fishing.getRandomItems(normalFishing, seed))) normalTreasure++;
            if (hasFishingTreasure(fishing.getRandomItems(unluckyFishing, seed))) unluckyTreasure++;
        }
        test.assertTrue(normalTreasure > 0 && unluckyTreasure == 0, "Misfortune should suppress vanilla fishing treasure");

        BlockPos leaf = test.absolutePos(new BlockPos(2, 1, 2));
        var leafDrops = new java.util.ArrayList<ItemEntity>();
        var mobDrops = new java.util.ArrayList<ItemEntity>();
        for (int i = 0; i < 200; i++) {
            leafDrops.add(new ItemEntity(level, 0, 0, 0, new ItemStack(Items.OAK_SAPLING)));
            mobDrops.add(new ItemEntity(level, 0, 0, 0, new ItemStack(Items.ROTTEN_FLESH, 6)));
        }
        NeoForge.EVENT_BUS.post(new BlockDropsEvent(level, leaf, Blocks.OAK_LEAVES.defaultBlockState(), null, leafDrops, player, ItemStack.EMPTY));
        test.assertTrue(leafDrops.size() > 10 && leafDrops.size() < 75, "Oak leaves should lose about 80% of natural drops");
        var zombie = EntityType.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(zombie, level.damageSources().playerAttack(player), mobDrops, true));
        test.assertTrue(mobDrops.size() > 60 && mobDrops.size() < 140, "Mob drop stacks should have a 50% survival chance");
        test.assertTrue(mobDrops.stream().allMatch(item -> item.getItem().getCount() == 3), "Remaining drops should be halved");

        BlockPos table = new BlockPos(5, 1, 5);
        test.setBlock(table, Blocks.ENCHANTING_TABLE);
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) test.setBlock(table.offset(offset), Blocks.BOOKSHELF);
        int normalLevel = 0, unluckyLevel = 0;
        for (int seed = 0; seed < 48; seed++) {
            player.removeEffect(MISFORTUNE);
            player.onEnchantmentPerformed(ItemStack.EMPTY, 0);
            int normal = enchantLevel(test, player, table);
            apply(player, MISFORTUNE, 0);
            int unlucky = enchantLevel(test, player, table);
            normalLevel += normal;
            unluckyLevel += unlucky;
        }
        test.assertTrue(unluckyLevel < normalLevel, "Misfortune should lower enchantment roll strength");
        test.succeed();
    }

    public static void paralysisSlowsMovementAndUse(GameTestHelper test) {
        Player player = mock(test);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double jump = player.getAttributeValue(Attributes.JUMP_STRENGTH);
        apply(player, PARALYSIS, 0);
        close(test, player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 0.10, "Paralyzed movement speed");
        close(test, player.getAttributeValue(Attributes.JUMP_STRENGTH), jump * 0.40, "Paralyzed jump strength");
        player.getFoodData().setFoodLevel(10);
        ItemStack apple = new ItemStack(Items.APPLE);
        player.setItemInHand(InteractionHand.MAIN_HAND, apple);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        int duration = player.getUseItemRemainingTicks();
        for (int i = 0; i < 12; i++) player.tick();
        test.assertValueEqual(player.getUseItemRemainingTicks(), duration - 4, "Eating should advance once per three ticks");
        player.removeEffect(PARALYSIS);
        for (int i = 0; i < 3; i++) player.tick();
        test.assertValueEqual(player.getUseItemRemainingTicks(), duration - 7, "The active item should recover normal speed without restart");
        player.stopUsingItem();
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        apply(player, PARALYSIS, 0);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        for (int i = 0; i < 15; i++) player.tick();
        test.assertValueEqual(player.getTicksUsingItem(), 5, "Bow charge should advance once per three ticks");
        test.succeed();
    }

    public static void blazingIgnitesWoolAndOtherFuel(GameTestHelper test) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        var rules = test.getLevel().getGameRules();
        int previous = rules.get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
        try {
            rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, -1, null);
            apply(player, BLAZING, 0);
            var fuels = List.of(Blocks.RED_WOOL, Blocks.BLUE_CARPET, Blocks.OAK_LEAVES, Blocks.BOOKSHELF);
            BlockPos feet = new BlockPos(5, 2, 5);
            for (int i = 0; i < fuels.size(); i++) {
                BlockPos currentFeet = feet.offset(i % 2, 0, 0);
                BlockPos fuel = currentFeet.south();
                test.setBlock(currentFeet.below(), Blocks.STONE);
                test.setBlock(fuel.below(), Blocks.STONE);
                test.setBlock(fuel, fuels.get(i));
                standAt(test, player, currentFeet);
                for (int tick = 0; tick < 10; tick++) step(player);
                BlockPos ignition = null;
                for (var direction : net.minecraft.core.Direction.values()) {
                    BlockPos candidate = fuel.relative(direction);
                    if (test.getBlockState(candidate).is(Blocks.FIRE)) ignition = candidate;
                }
                test.assertTrue(ignition != null, "No fire appeared beside " + fuels.get(i));
                test.setBlock(ignition, Blocks.AIR);
                test.setBlock(fuel, Blocks.AIR);
            }
            test.succeed();
        } finally {
            rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, previous, null);
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static boolean hasFishingTreasure(List<ItemStack> items) {
        return items.stream().anyMatch(stack -> stack.is(Items.SADDLE) || stack.is(Items.NAME_TAG) || stack.is(Items.ENCHANTED_BOOK));
    }

    private static int enchantLevel(GameTestHelper test, Player player, BlockPos pos) {
        EnchantmentMenu menu = new EnchantmentMenu(0, player.getInventory(), ContainerLevelAccess.create(test.getLevel(), test.absolutePos(pos)));
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        test.assertValueEqual(menu.costs[2], 30, "Full enchanting table offer");
        return menu.levelClue[2];
    }

    private static Player mock(GameTestHelper test) { return test.makeMockPlayer(GameType.SURVIVAL); }
    private static void apply(Player player, Holder<MobEffect> effect, int amplifier) { player.addEffect(new MobEffectInstance(effect, 600, amplifier)); }
    private static void close(GameTestHelper test, double actual, double expected, String label) {
        test.assertTrue(Math.abs(actual - expected) < 0.001, label + ": expected " + expected + ", got " + actual);
    }
    private static void standAt(GameTestHelper test, ServerPlayer player, BlockPos pos) {
        Vec3 at = Vec3.atBottomCenterOf(test.absolutePos(pos));
        player.setPos(at.x, at.y, at.z);
        player.setOnGround(true);
    }
    private static void step(ServerPlayer player) { SurvivalEvents.tickPlayer(new PlayerTickEvent.Post(player)); }
}
