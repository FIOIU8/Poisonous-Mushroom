# Poisonous Mushroom

[简体中文](README.zh-CN.md)

![Poisonous Mushroom icon](src/main/resources/poisonousmushroom.png)

A Minecraft Java Edition survival mod built around a wild mushroom with an unusual side effect. Eating it causes hallucinations. Brewing it turns that same effect into the base for potions that let you see ores through walls, change size, or set nearby blocks on fire.

> [!WARNING]
> **Preview version (`0.0.4-preview`).** Back up your world before installing the mod or upgrading an existing save to Minecraft 1.21.11. The `v0.0.1-preview` build is for Minecraft 1.21.1 only.

## Installation

1. Use **Minecraft Java Edition 1.21.11**, **NeoForge 21.11.48 or newer in the 21.11 series**, and **Java 21**.
2. Use `poisonousmushroom-0.0.4-preview.jar`. Download it from **Assets** on the [GitHub release page](https://github.com/FIOIU8/Poisonous-Mushroom/releases/tag/v0.0.4-preview), or build it from source using the developer guide below. Source archives are not installable mods.
3. Put the JAR in your instance's `mods/` folder. For multiplayer, install the same JAR on the server and every client. No additional content mods are required.

## Find your first mushroom

Look for purple-red mushrooms in newly generated forests, taigas, and swamps. Break one to collect it. Planted mushrooms can spread slowly on suitable soil in low light or on surfaces like mycelium and podzol. To eat one, aim away from blocks and hold the use button, even with a full hunger bar.

**Motion sensitivity.** The colors begin to shift during the last bites, then ease into a mirrored negative. The effect fades over its final two seconds and also fades when milk clears it. Each directional key press chooses a random direction and keeps it until release. Readable whispers appear after 3 seconds, sprinting stops and warping grows after 5, and movement slows after 8. Around 13–14 seconds in, the scenery may freeze and your view may lurch sideways. Hands and nearby objects keep drawing while the distant image dissolves from top to bottom. Set **Distortion Effects** to **0%** in Accessibility Settings to disable visual effects, false creatures, and forced camera turns. Randomized movement, reduced camera sensitivity, and movement penalties still apply.

## Brewing

Make an **Awkward Potion** with a **Nether Wart** and a **Water Bottle**, then add a **Poisonous Mushroom** to brew **Hallucination**. Most other potions use Hallucination as their base. Reach II and III are upgrades to the preceding tier. Brewing fuel, splash potions, and lingering potions use the usual blaze powder, gunpowder, and dragon's breath.

| Potion | Base | Ingredient | Duration | Effect |
| --- | --- | --- | ---: | --- |
| Hallucination | Awkward | Poisonous Mushroom | 0:30 | Randomizes directional input, reduces camera sensitivity to 20%, and adds fading distortions, apparitions, and frozen scenery. |
| Paralysis | Hallucination | Spider Eye | 0:45 | Camera sensitivity drops to 1.2%, walking speed to 10%, swim speed to 20%, and jump strength to 40%. Eating, drinking, and drawing a bow take about three times as long. |
| Overweight | Hallucination | Iron Ingot | 1:30 | Cracks and eventually crushes the block supporting you. Walking on the same block does not reset progress; going airborne or switching blocks does. Dirt takes about 3.5 seconds, stone about 6 seconds, and obsidian about 30 seconds. |
| Vitality | Hallucination | Bone Meal | 3:00 | Walking can fertilize up to three nearby grass or crop positions per step into a new block. |
| Satiety | Hallucination | Golden Carrot | 20:00 | Reduces hunger expenditure by 85% for one in-game day without refilling the hunger bar. |
| Blazing | Hallucination | Blaze Powder | 2:00 | Grants fire immunity and ignites nearby wood, hay, wool, carpet, leaves, and other flammable blocks. Melts ice and evaporates exposed water. Sizzles and bubbles on contact with water. Sets targets on fire and cooks raw meat dropped by your kills. |
| Shrinking | Hallucination | Rabbit's Foot | 3:00 | Makes you about one block tall, halves damage dealt, and doubles movement speed. |
| Growth | Hallucination | Ghast Tear | 3:00 | Makes you about four blocks tall, doubles damage dealt, and halves movement speed. |
| Diamond Skin | Hallucination | Diamond | 3:00 | Cancels hits of one heart or less. Ordinary hits canceled this way do not play a hurt sound or knock you back. |
| Alertness | Hallucination | Sugar | 4:00 | Increases mining speed by 50% and movement speed by 25%, and stops insomnia from spawning phantoms for you. |
| Reach I | Hallucination | Bamboo | 3:00 | Extends your arms and adds 1.5 blocks to block interaction and attack reach. |
| Reach II | Reach I | Glowstone Dust | 2:00 | Adds 3 blocks to block interaction and attack reach. |
| Reach III | Reach II | Amethyst Shard | 1:00 | Adds 4.5 blocks to block interaction and attack reach. |
| Prospecting | Hallucination | Raw Iron | 2:00 | Highlights ores through walls in a 5×5×5 cube centered on the block at your feet, including deepslate ores and ancient debris. |
| Misfortune | Hallucination | Fermented Spider Eye | 3:00 | Applies −20 luck, worsens fishing and enchanting, cuts natural oak leaf drops, and reduces mob loot and valuable piglin barters. |

## Survival notes

- **Overweight:** Visible cracks, break sounds, and particles work like mining. Bedrock and block entities such as chests are protected. The held tool still determines whether the block drops loot.
- **Blazing:** Ignition respects the world's `minecraft:fire_spread_radius_around_player` rule. Ice melting and evaporation of water with air above it are independent of this rule. Waterlogged blocks are not drained.
- **Size changes:** Shrinking and Growth cancel each other. Leave room before growing or letting Shrinking expire.
- **Prospecting:** The effect only scans loaded chunks and does not change ore blocks.
- **Misfortune:** Enchanting offers are weaker, but enchanting costs stay the same. Oak leaves harvested with shears are not subject to the drop penalty. Piglin barter luck is determined when the gold is handed over or picked up.

## Developers

See the [developer guide](docs/DEVELOPMENT.md) for building, testing, editing resources, and publishing through GitHub Actions.
