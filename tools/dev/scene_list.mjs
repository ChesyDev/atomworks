// Every scene gets its own area so they can stay loaded side by side. The flat world floor is at y -61.
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const FLOOR = -60;
const root = join(dirname(fileURLToPath(import.meta.url)), '../..');
const data = name => JSON.parse(readFileSync(join(root, 'common/src/main/resources/atomworks', name + '.json')));

async function pad(game, x, z, w, d, block = 'create:cut_andesite_bricks') {
    await game.call('teleport', { x: x + w / 2, y: FLOOR + 6, z: z - 4 });
    await game.fill(x - 1, FLOOR - 1, z - 1, x + w, FLOOR - 1, z + d, block);
    await game.fill(x - 1, FLOOR, z - 1, x + w, FLOOR + 8, z + d, 'air');
}

async function wall(game, x0, z, ids, columns, name) {
    const rows = Math.ceil(ids.length / columns);
    await pad(game, x0, z, columns, 3);
    for (let i = 0; i < ids.length; i++) {
        await game.set(x0 + columns - 1 - (i % columns), FLOOR + rows - 1 - Math.floor(i / columns), z + 1, ids[i]);
    }
    const width = Math.max(columns * 0.62, rows * 1.1);
    await game.view([x0 + columns / 2, FLOOR + rows / 2 - 1.2, z + 1 - width], [x0 + columns / 2, FLOOR + rows / 2, z + 1]);
    await game.ticks(20);
    await game.shot(name);
}

const scenes = {};

scenes.centrifuge = async game => {
    await pad(game, 0, 0, 5, 5);
    await game.motor(2, FLOOR, 2, 'up', 128);
    await game.set(2, FLOOR + 1, 2, 'atomworks:centrifuge');
    await game.view([3.9, FLOOR + 0.6, 0.9], [2.5, FLOOR + 1.5, 2.5]);
    await game.ticks(20);
    await game.shot('centrifuge');
};

scenes.storage = async game => {
    const elements = data('elements').filter(e => e.block).map(e => 'atomworks:' + (e.id === 'carbon' ? 'graphite' : e.id) + '_block');
    const alloys = data('alloys').filter(a => a.block).map(a => 'atomworks:' + a.id + '_block');
    await wall(game, 0, 40, [...elements, ...alloys], 13, 'storage');
};

scenes.ores = async game => {
    const minerals = data('minerals').filter(m => m.ore);
    const ids = minerals.filter(m => m.host === 'overworld').flatMap(m => [m.id + '_ore', 'deepslate_' + m.id + '_ore']);
    await wall(game, 0, 60, [...ids, 'nether_cinnabar_ore', 'nether_sulfur_ore', 'end_iridosmine_ore'].map(id => 'atomworks:' + id), 11, 'ores');
};

// Machine with its shaft at the back (south), seen from the front left.
async function front(game, x, z, id, options = {}) {
    const { speed = 128, height = 1, nbt = '', below, above, state = '', distance = 2.6, name = id, wait = 60, up = 0 } = options;
    await pad(game, x, z, 7, 7);
    const y = FLOOR + 1 + up;
    if (below) await game.set(x + 3, y - 1, z + 3, below);
    else await game.set(x + 3, y - 1, z + 3, 'create:andesite_casing');
    await game.set(x + 3, y - 1, z + 4, 'create:andesite_casing');
    await game.set(x + 3, y, z + 3, `atomworks:${id}[facing=north${state}]`);
    if (height === 2) await game.set(x + 3, y + 1, z + 3, `atomworks:${id}[facing=north,half=upper]`);
    await game.motor(x + 3, y, z + 4, 'north', speed);
    if (above) await game.set(x + 3, y + height, z + 3, above);
    if (nbt) await game.command(`data merge block ${x + 3} ${y} ${z + 3} ${nbt}`);
    await game.view([x + 3.5 + distance * 0.62, y - 0.6 + height * 0.35, z + 3.5 - distance], [x + 3.5, y + height * 0.42, z + 3.5]);
    await game.ticks(wait);
    await game.shot(name);
}

const tank = (fluid, amount = 3000) => `{Fluid:"${fluid}",Amount:${amount}}`;
const item = (slot, id, count = 16) => `{Slot:${slot}b,id:"${id}",count:${count}}`;
const contents = (items, tanks) => `{Inventory:{Items:[${items.join(',')}]},Tanks:[${tanks.join(',')}]}`;
const burner = 'create:blaze_burner[blaze=seething,facing=north]';

scenes.gas_intake = game => front(game, 100, 0, 'atmospheric_intake', {});
scenes.gas_cryocooler = game => front(game, 110, 0, 'cryocooler', { nbt: contents([], [tank('atomworks:air')]) });
scenes.gas_column = async game => {
    await pad(game, 120, 0, 7, 7);
    await game.set(123, FLOOR, 3, burner);
    await game.set(123, FLOOR + 1, 3, 'atomworks:distillation_base[facing=north]');
    for (let i = 0; i < 5; i++) await game.set(123, FLOOR + 2 + i, 3, 'atomworks:distillation_tray');
    await game.motor(123, FLOOR + 1, 4, 'north', 256);
    await game.command(`data merge block 123 ${FLOOR + 1} 3 ${contents([], [tank('atomworks:liquid_air', 4000)])}`);
    await game.view([127.4, FLOOR + 1.6, -2.4], [123.5, FLOOR + 3.4, 3.5]);
    await game.ticks(200);
    await game.shot('gas_column');
};
scenes.chem_electrolyzer = game => front(game, 100, 12, 'electrolyzer', { nbt: contents([item(0, 'atomworks:halite')], [tank('minecraft:water', 4000)]) });
scenes.chem_reactor = game => front(game, 110, 12, 'chemical_reactor', { height: 2, below: burner, nbt: contents([item(3, 'atomworks:iron_dust', 1)], [tank('atomworks:nitrogen', 4000), tank('atomworks:hydrogen', 4000)]) });
scenes.heat_arc = game => front(game, 100, 24, 'arc_furnace', { height: 2, speed: 256, nbt: contents([item(0, 'atomworks:titanium_dust')], [tank('atomworks:argon', 4000)]) });
scenes.heat_puller = game => front(game, 110, 24, 'crystal_puller', { height: 2, speed: 256, wait: 200, nbt: contents([item(0, 'atomworks:silicon')], [tank('atomworks:argon', 4000)]) });
scenes.power_turbine = game => front(game, 100, 36, 'gas_turbine', { nbt: contents([], [tank('atomworks:hydrogen', 4000)]) });

export default scenes;
