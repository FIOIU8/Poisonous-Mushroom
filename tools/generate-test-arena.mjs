import { writeFileSync } from 'node:fs';
import { gzipSync } from 'node:zlib';

// An empty 11 × 5 × 11 test arena, with a flat stone floor at y=0.
const b = n => Buffer.from([n]);
const i = n => { const x = Buffer.alloc(4); x.writeInt32BE(n); return x; };
const s = value => { const x = Buffer.from(value); return Buffer.concat([Buffer.from([0,x.length]), x]); };
const named = (type, key, value) => [b(type), s(key), ...value];
const list = (key, type, elements) => named(9,key,[b(type),i(elements.length),...elements.flat()]);
const floor = [];
for (let x = 0; x < 11; x++) for (let z = 0; z < 11; z++) {
  floor.push([...list('pos',3,[[i(x)],[i(0)],[i(z)]]), ...named(3,'state',[i(0)]), b(0)]);
}
writeFileSync('src/gameTest/resources/data/poisonousmushroom/structure/arena.nbt', gzipSync(Buffer.concat([
  b(10), s(''), ...named(3,'DataVersion',[i(3955)]), ...list('size',3,[[i(11)],[i(5)],[i(11)]]),
  ...list('palette',10,[[...named(8,'Name',[s('minecraft:stone')]),b(0)]]), ...list('blocks',10,floor), ...list('entities',10,[]), b(0),
])));
