package io.github.poisonousmushroom;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import static io.github.poisonousmushroom.PoisonousMushroom.ID;
import static io.github.poisonousmushroom.PoisonousMushroom.id;

public final class ModContent {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> UNLUCKY_BARTER = ATTACHMENTS.register(
        "unlucky_barter", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("unlucky")).build());

    public static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, id("prospectable_ores"));
    public static final TagKey<Block> KINDLING = TagKey.create(Registries.BLOCK, id("kindling"));
    public static final TagKey<Block> FERTILIZABLE = TagKey.create(Registries.BLOCK, id("fertilizable"));
    public static final TagKey<Item> RAW_MEATS = TagKey.create(Registries.ITEM, id("raw_meats"));
    public static final TagKey<Item> RARE_BARTER = TagKey.create(Registries.ITEM, id("rare_barter"));

    public static final DeferredHolder<MobEffect, MobEffect> HALLUCINATION = effect("hallucination", MobEffectCategory.HARMFUL, 0xBD3597);
    public static final DeferredHolder<MobEffect, MobEffect> PARALYSIS = EFFECTS.register("paralysis", () ->
        new SimpleEffect(MobEffectCategory.HARMFUL, 0x6D6D99)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("paralysis_speed"), Operation.ADD_MULTIPLIED_TOTAL, level -> -0.90)
            .addAttributeModifier(NeoForgeMod.SWIM_SPEED, id("paralysis_swim"), Operation.ADD_MULTIPLIED_TOTAL, level -> -0.80)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, id("paralysis_jump"), Operation.ADD_MULTIPLIED_TOTAL, level -> -0.60));
    public static final DeferredHolder<MobEffect, MobEffect> HEAVY = effect("heavy", MobEffectCategory.HARMFUL, 0x69584F);
    public static final DeferredHolder<MobEffect, MobEffect> VITALITY = effect("vitality", MobEffectCategory.BENEFICIAL, 0x49C868);
    public static final DeferredHolder<MobEffect, MobEffect> SATIETY = effect("satiety", MobEffectCategory.BENEFICIAL, 0xE9AB37);
    public static final DeferredHolder<MobEffect, MobEffect> BLAZING = effect("blazing", MobEffectCategory.BENEFICIAL, 0xF05C24);
    public static final DeferredHolder<MobEffect, MobEffect> SHRINK = sizeEffect("shrink", 1.0 / 1.8, 2.0);
    public static final DeferredHolder<MobEffect, MobEffect> GROW = sizeEffect("grow", 4.0 / 1.8, 0.5);
    public static final DeferredHolder<MobEffect, MobEffect> DIAMOND_SKIN = effect("diamond_skin", MobEffectCategory.BENEFICIAL, 0x50DAD7);
    public static final DeferredHolder<MobEffect, MobEffect> ALERTNESS = EFFECTS.register("alertness", () ->
        new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xFFDD67)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("alertness_speed"), 0.25, Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, id("alertness_mining"), 0.50, Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> REACH = EFFECTS.register("reach", () ->
        new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x59AEE8)
            .addAttributeModifier(Attributes.BLOCK_INTERACTION_RANGE, id("reach_blocks"), 1.5, Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.ENTITY_INTERACTION_RANGE, id("reach_entities"), 1.5, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> PROSPECTING = effect("prospecting", MobEffectCategory.BENEFICIAL, 0x669DFF);
    public static final DeferredHolder<MobEffect, MobEffect> MISFORTUNE = EFFECTS.register("misfortune", () ->
        new SimpleEffect(MobEffectCategory.HARMFUL, 0x473855)
            .addAttributeModifier(Attributes.LUCK, id("misfortune_luck"), -20, Operation.ADD_VALUE));

    public static final DeferredHolder<Potion, Potion> P_HALLUCINATION = potion("hallucination", HALLUCINATION, 30, 0);
    public static final DeferredHolder<Potion, Potion> P_PARALYSIS = potion("paralysis", PARALYSIS, 45, 0);
    public static final DeferredHolder<Potion, Potion> P_HEAVY = potion("heavy", HEAVY, 90, 0);
    public static final DeferredHolder<Potion, Potion> P_VITALITY = potion("vitality", VITALITY, 180, 0);
    public static final DeferredHolder<Potion, Potion> P_SATIETY = potion("satiety", SATIETY, 1200, 0);
    public static final DeferredHolder<Potion, Potion> P_BLAZING = potion("blazing", BLAZING, 120, 0);
    public static final DeferredHolder<Potion, Potion> P_SHRINK = potion("shrink", SHRINK, 180, 0);
    public static final DeferredHolder<Potion, Potion> P_GROW = potion("grow", GROW, 180, 0);
    public static final DeferredHolder<Potion, Potion> P_DIAMOND_SKIN = potion("diamond_skin", DIAMOND_SKIN, 180, 0);
    public static final DeferredHolder<Potion, Potion> P_ALERTNESS = potion("alertness", ALERTNESS, 240, 0);
    public static final DeferredHolder<Potion, Potion> P_REACH = potion("reach", REACH, 180, 0);
    public static final DeferredHolder<Potion, Potion> P_REACH_II = potion("reach_ii", REACH, 120, 1);
    public static final DeferredHolder<Potion, Potion> P_REACH_III = potion("reach_iii", REACH, 60, 2);
    public static final DeferredHolder<Potion, Potion> P_PROSPECTING = potion("prospecting", PROSPECTING, 120, 0);
    public static final DeferredHolder<Potion, Potion> P_MISFORTUNE = potion("misfortune", MISFORTUNE, 180, 0);

    public static final DeferredHolder<Block, PoisonMushroomBlock> MUSHROOM = BLOCKS.registerBlock("poisonous_mushroom", PoisonMushroomBlock::new,
        BlockBehaviour.Properties.of().noCollision().instabreak().sound(SoundType.GRASS).randomTicks());
    public static final DeferredHolder<Item, BlockItem> MUSHROOM_ITEM = ITEMS.registerItem("poisonous_mushroom",
        properties -> new BlockItem(MUSHROOM.get(), properties.food(new FoodProperties.Builder()
            .nutrition(2).saturationModifier(0.2F).alwaysEdible().build(), Consumables.defaultFood()
            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(HALLUCINATION, 600))).build())));

    private ModContent() {}

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        POTIONS.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) event.accept(MUSHROOM_ITEM.get());
        });
    }

    static void registerBrewing(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder brewing = event.getBuilder();
        brewing.addMix(Potions.AWKWARD, MUSHROOM_ITEM.get(), P_HALLUCINATION);
        brewing.addMix(P_HALLUCINATION, Items.SPIDER_EYE, P_PARALYSIS);
        brewing.addMix(P_HALLUCINATION, Items.IRON_INGOT, P_HEAVY);
        brewing.addMix(P_HALLUCINATION, Items.BONE_MEAL, P_VITALITY);
        brewing.addMix(P_HALLUCINATION, Items.GOLDEN_CARROT, P_SATIETY);
        brewing.addMix(P_HALLUCINATION, Items.BLAZE_POWDER, P_BLAZING);
        brewing.addMix(P_HALLUCINATION, Items.RABBIT_FOOT, P_SHRINK);
        brewing.addMix(P_HALLUCINATION, Items.GHAST_TEAR, P_GROW);
        brewing.addMix(P_HALLUCINATION, Items.DIAMOND, P_DIAMOND_SKIN);
        brewing.addMix(P_HALLUCINATION, Items.SUGAR, P_ALERTNESS);
        brewing.addMix(P_HALLUCINATION, Items.BAMBOO, P_REACH);
        brewing.addMix(P_REACH, Items.GLOWSTONE_DUST, P_REACH_II);
        brewing.addMix(P_REACH_II, Items.AMETHYST_SHARD, P_REACH_III);
        brewing.addMix(P_HALLUCINATION, Items.RAW_IRON, P_PROSPECTING);
        brewing.addMix(P_HALLUCINATION, Items.FERMENTED_SPIDER_EYE, P_MISFORTUNE);
    }

    private static DeferredHolder<MobEffect, MobEffect> effect(String name, MobEffectCategory category, int color) {
        return EFFECTS.register(name, () -> new SimpleEffect(category, color));
    }

    private static DeferredHolder<MobEffect, MobEffect> sizeEffect(String name, double size, double speed) {
        return EFFECTS.register(name, () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, name.equals("shrink") ? 0x71BFA5 : 0xC0625C)
            .addAttributeModifier(Attributes.SCALE, id(name + "_scale"), Operation.ADD_MULTIPLIED_TOTAL, level -> size - 1)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id(name + "_speed"), Operation.ADD_MULTIPLIED_TOTAL, level -> speed - 1));
    }

    private static DeferredHolder<Potion, Potion> potion(String name, Holder<MobEffect> effect, int seconds, int amplifier) {
        return POTIONS.register(name, () -> new Potion(name, new MobEffectInstance(effect, seconds * 20, amplifier)));
    }

    private static final class SimpleEffect extends MobEffect {
        SimpleEffect(MobEffectCategory category, int color) { super(category, color); }
    }
}
