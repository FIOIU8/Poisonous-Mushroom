import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
import { deflateSync } from 'node:zlib';

const id = 'poisonousmushroom';
const root = 'src/main/resources';
const assets = `${root}/assets/${id}`;
const data = `${root}/data/${id}`;
function file(path, content) {
  mkdirSync(dirname(path), { recursive: true });
  writeFileSync(path, content);
}
function json(path, object) { file(`${path}.json`, `${JSON.stringify(object, null, 2)}\n`); }
const block = `${id}:poisonous_mushroom`;
json(`${assets}/blockstates/poisonous_mushroom`, { variants: { '': { model: `${id}:block/poisonous_mushroom` } } });
json(`${assets}/models/block/poisonous_mushroom`, {
  parent: 'minecraft:block/cross', render_type: 'minecraft:cutout', textures: { cross: `${id}:block/poisonous_mushroom` },
});
json(`${assets}/models/item/poisonous_mushroom`, {
  parent: 'minecraft:item/generated', textures: { layer0: `${id}:block/poisonous_mushroom` },
});
json(`${root}/pack.mcmeta`, { pack: { pack_format: 34, description: 'Poisonous Mushroom • Survival Alchemy' } });
json(`${data}/loot_table/blocks/poisonous_mushroom`, {
  type: 'minecraft:block', pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: block }], conditions: [{ condition: 'minecraft:survives_explosion' }] }],
});
json(`${data}/worldgen/configured_feature/poisonous_mushroom_patch`, {
  type: 'minecraft:random_patch', config: {
    tries: 34, xz_spread: 6, y_spread: 2, feature: {
      feature: { type: 'minecraft:simple_block', config: { to_place: { type: 'minecraft:simple_state_provider', state: { Name: block } } } },
      placement: [{ type: 'minecraft:block_predicate_filter', predicate: { type: 'minecraft:matching_blocks', blocks: 'minecraft:air' } }],
    },
  },
});
json(`${data}/worldgen/placed_feature/poisonous_mushroom_patch`, {
  feature: `${id}:poisonous_mushroom_patch`, placement: [
    { type: 'minecraft:rarity_filter', chance: 9 }, { type: 'minecraft:in_square' },
    { type: 'minecraft:heightmap', heightmap: 'MOTION_BLOCKING_NO_LEAVES' }, { type: 'minecraft:biome' },
  ],
});
json(`${data}/neoforge/biome_modifier/add_poisonous_mushrooms`, {
  type: 'neoforge:add_features', biomes: `#${id}:grows_poisonous_mushrooms`,
  features: `${id}:poisonous_mushroom_patch`, step: 'vegetal_decoration',
});
const tag = (key, values) => json(`${data}/tags/${key}`, { replace: false, values });
tag('worldgen/biome/grows_poisonous_mushrooms', ['#minecraft:is_forest', '#minecraft:is_taiga', 'minecraft:swamp', 'minecraft:mangrove_swamp']);
tag('block/prospectable_ores', ['#c:ores', ...['coal', 'copper', 'iron', 'gold', 'redstone', 'lapis', 'diamond', 'emerald'].map(x => `#minecraft:${x}_ores`), 'minecraft:nether_quartz_ore', 'minecraft:ancient_debris']);
tag('block/kindling', ['#minecraft:logs', '#minecraft:planks', '#minecraft:wool', '#minecraft:wool_carpets', '#minecraft:leaves', 'minecraft:hay_block']);
tag('block/fertilizable', ['#minecraft:crops', 'minecraft:short_grass', 'minecraft:fern', 'minecraft:sweet_berry_bush', 'minecraft:melon_stem', 'minecraft:pumpkin_stem', 'minecraft:beetroots', 'minecraft:carrots', 'minecraft:potatoes', 'minecraft:wheat']);
tag('item/raw_meats', ['beef', 'porkchop', 'chicken', 'mutton', 'rabbit', 'cod', 'salmon'].map(x => `minecraft:${x}`));
tag('item/rare_barter', ['enchanted_book', 'iron_boots', 'potion', 'splash_potion', 'ender_pearl'].map(x => `minecraft:${x}`));

const effects = {
  hallucination: ['Hallucination', '幻觉', 'Hallucination', '幻觉', 'bd3597', ['..####..','.##..##.','##....##','###..###','###..###','##....##','.##..##.','..####..']],
  paralysis: ['Paralysis', '麻痹', 'Paralysis', '麻痹', '8383b7', ['..####..','.##..##.','.##..##.','########','###..###','###..###','########','.######.']],
  heavy: ['Overweight', '超重', 'Overweight', '超重', 'a18b7b', ['..####..','..#..#..','..####..','.######.','.######.','########','########','########']],
  vitality: ['Vitality', '生机', 'Vitality', '生机', '49c868', ['.....###','...####.','...###..','##.##...','####....','.###....','..##....','..##....']],
  satiety: ['Satiety', '饱腹', 'Satiety', '饱腹', 'e9ab37', ['...####.','..######','.###.###','########','########','###.###.','######..','.####...']],
  blazing: ['Blazing', '炽火', 'Blazing', '炽火', 'f05c24', ['....#...','.#..##..','.##.###.','##..####','##..####','###..###','.######.','..####..']],
  shrink: ['Shrinking', '缩小', 'Shrinking', '缩小', '71bfa5', ['##....##','###..###','.##..##.','...##...','...##...','.##..##.','###..###','##....##']],
  grow: ['Growth', '放大', 'Growth', '放大', 'e3776e', ['###..###','##....##','#.#..#.#','...##...','...##...','#.#..#.#','##....##','###..###']],
  diamond_skin: ['Diamond Skin', '金刚', 'Diamond Skin', '金刚', '50dad7', ['########','##.##.##','########','.######.','.##..##.','..####..','...##...','...##...']],
  alertness: ['Alertness', '提神', 'Alertness', '提神', 'ffdd67', ['....###.','...###..','..###...','.#####..','...#####','...###..','..##....','.##.....']],
  reach: ['Reach', '触达', 'Reach', '触达', '59aee8', ['....##..','.....##.','.....###','..######','.#####..','####....','####....','.##.....']],
  prospecting: ['Prospecting', '探矿', 'Prospecting', '探矿', '669dff', ['...##...','..####..','.##..##.','##....##','##....##','.##..##.','..####..','...##...']],
  misfortune: ['Misfortune', '霉运', 'Misfortune', '霉运', 'b47cc6', ['##....##','###..###','.######.','..####..','..####..','.######.','###..###','##....##']],
};
const en = { [`block.${id}.poisonous_mushroom`]: 'Poisonous Mushroom', [`advancement.${id}.found`]: 'An Unusual Find', [`advancement.${id}.found.desc`]: 'Pick a poisonous mushroom. Eat it in the open, or brew it into an Awkward Potion.' };
const zh = { [`block.${id}.poisonous_mushroom`]: '毒蘑菇', [`advancement.${id}.found`]: '怪异的林间来客', [`advancement.${id}.found.desc`]: '采到一朵毒蘑菇。可以对着空处吃，也能加入粗制的药水。' };
for (const [name, [enEffect, zhEffect, enPotion, zhPotion]] of Object.entries(effects)) {
  en[`effect.${id}.${name}`] = enEffect;
  zh[`effect.${id}.${name}`] = zhEffect;
  for (const suffix of (name === 'reach' ? ['', '_ii', '_iii'] : [''])) {
    const rank = ({ _ii: ' II', _iii: ' III' })[suffix] ?? '';
    for (const [kind, english, chinese] of [
      ['potion', 'Potion', '药水'], ['splash_potion', 'Splash Potion', '喷溅型'],
      ['lingering_potion', 'Lingering Potion', '滞留型'], ['tipped_arrow', 'Arrow', '之箭'],
    ]) {
      const languageKey = `item.minecraft.${kind}.effect.${name}${suffix}`;
      en[languageKey] = `${english} of ${enPotion}${rank}`;
      zh[languageKey] = kind === 'potion' || kind === 'tipped_arrow' ? `${zhPotion}${chinese}${rank}` : `${chinese}${zhPotion}药水${rank}`;
    }
  }
}
json(`${assets}/lang/en_us`, en);
json(`${assets}/lang/zh_cn`, zh);
json(`${data}/advancement/foraging`, {
  parent: 'minecraft:husbandry/root', display: {
    icon: { id: block }, title: { translate: `advancement.${id}.found` }, description: { translate: `advancement.${id}.found.desc` },
    show_toast: true, announce_to_chat: false,
  }, criteria: { mushroom: { trigger: 'minecraft:inventory_changed', conditions: { items: [{ items: block }] } } },
});

json(`${assets}/shaders/post/hallucination`, {
  targets: ['mushroom_swap'], passes: [
    { name: `${id}:hallucination`, intarget: 'minecraft:main', outtarget: 'mushroom_swap' },
    { name: 'blit', intarget: 'mushroom_swap', outtarget: 'minecraft:main' },
  ],
});
json(`${assets}/shaders/program/hallucination`, {
  blend: { func: 'add', srcrgb: 'one', dstrgb: 'zero' }, vertex: 'blit', fragment: `${id}:hallucination`,
  attributes: ['Position'], samplers: [{ name: 'DiffuseSampler' }], uniforms: [
    { name: 'ProjMat', type: 'matrix4x4', count: 16, values: [1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1] },
    { name: 'OutSize', type: 'float', count: 2, values: [1,1] },
  ],
});
file(`${assets}/shaders/program/hallucination.fsh`, `#version 150

uniform sampler2D DiffuseSampler;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 scene = texture(DiffuseSampler, vec2(1.0 - texCoord.x, texCoord.y));
    fragColor = vec4(vec3(1.0) - scene.rgb, scene.a);
}
`);

// Deterministic indexed pixel art, encoded without third-party packages.
function png(path, w, h, pixel) {
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const rgba = pixel(x, y);
    if (rgba) raw.set(rgba, y * (w * 4 + 1) + 1 + x * 4);
  }
  const crc = (buffer) => {
    let value = -1;
    for (const byte of buffer) {
      value ^= byte;
      for (let bit = 0; bit < 8; bit++) value = (value >>> 1) ^ ((value & 1) ? 0xedb88320 : 0);
    }
    return (value ^ -1) >>> 0;
  };
  function chunk(label, payload) {
    const bytes = Buffer.concat([Buffer.from(label), payload]);
    const length = Buffer.alloc(4), checksum = Buffer.alloc(4);
    length.writeUInt32BE(payload.length); checksum.writeUInt32BE(crc(bytes));
    return Buffer.concat([length, bytes, checksum]);
  }
  const header = Buffer.alloc(13);
  header.writeUInt32BE(w, 0); header.writeUInt32BE(h, 4); header[8] = 8; header[9] = 6;
  file(path, Buffer.concat([Buffer.from('89504e470d0a1a0a', 'hex'), chunk('IHDR', header), chunk('IDAT', deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]));
}
const rgba = (hex) => [...Buffer.from(hex, 'hex'), 255];
const mushroom = [
  '................', '................', '................', '................', '................',
  '.....OOOOOO.....', '....OMLLMHMO....', '...OMHMLMMMMO...', '..OHLMDMLHMLDO..', '..OMMMDHMMMDDO..',
  '..ODDDDDDDDDDO..', '...OOUUUSUUOO...', '......OTTO......', '......OTSO......', '.....OTSSO......', '.....OOOOO......',
];
const palette = Object.fromEntries(Object.entries({ O:'35182e', M:'b74487', L:'d65ca5', H:'ffe2a5', D:'78305e', U:'975874', T:'e4bf9e', S:'b38982' }).map(([key, hex]) => [key, rgba(hex)]));
png(`${assets}/textures/block/poisonous_mushroom.png`, 16, 16, (x, y) => palette[mushroom[y][x]]);
for (const [name, [,,,, hex, glyph]] of Object.entries(effects)) {
  const color = rgba(hex);
  function inset(x, y) { return glyph[Math.floor((y-1)/2)]?.[Math.floor((x-1)/2)] === '#'; }
  png(`${assets}/textures/mob_effect/${name}.png`, 18, 18, (x, y) => {
    if (inset(x, y)) return color.map((c, i) => i === 3 ? 255 : y < 8 ? Math.min(c + 35, 255) : c);
    if ([[1,0],[-1,0],[0,1],[0,-1]].some(([dx, dy]) => inset(x+dx, y+dy))) return [31,23,41,255];
  });
}
png(`${root}/poisonousmushroom.png`, 128, 128, (x, y) => {
  const bx = Math.floor(x / 8), by = Math.floor(y / 8);
  const spr = palette[mushroom[by+2]?.[bx]];
  if (spr) return spr;
  if (bx === 0 || bx === 15 || by === 0 || by === 15) return rgba('3d273e');
  if ((bx * 71 + by * 53 + bx * by * 9) % 21 === 0) return rgba('b86191');
  return rgba(by > 12 ? '342744' : '221c32');
});

