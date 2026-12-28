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

// Tools in item frames below the iron ones of the game, both armour sets on stands beside them.
scenes.gear = async game => {
    const x = 0, z = 120, y = FLOOR + 1;
    await pad(game, x, z - 5, 10, 8);
    await game.command(`kill @e[type=!minecraft:player,x=${x},y=${y},z=${z},distance=..16]`);
    await game.fill(x, FLOOR, z + 1, x + 9, FLOOR + 3, z + 1, 'minecraft:dark_oak_planks');
    const kinds = ['sword', 'pickaxe', 'axe', 'shovel', 'hoe'];
    const rows = [['minecraft:iron_', kinds], ['atomworks:titanium_', kinds], ['atomworks:tungsten_carbide_', kinds.slice(0, 4)]];
    for (const [row, [prefix, list]] of rows.entries())
        for (const [i, kind] of list.entries())
            await game.command(`summon minecraft:item_frame ${x + 4 - i} ${FLOOR + 3 - row} ${z} {Facing:2b,Invisible:1b,Item:{id:"${prefix}${kind}",Count:1b}}`);
    const stand = (at, turn, set, hand) => game.command(`summon minecraft:armor_stand ${x + at} ${FLOOR} ${z + 0.1} {ShowArms:1b,NoBasePlate:1b,Rotation:[${turn}f,0f],`
        + 'Pose:{RightArm:[-20f,0f,8f],LeftArm:[-5f,0f,-6f]},HandItems:[{id:"' + hand + '",Count:1b},{}],'
        + 'ArmorItems:[' + ['boots', 'leggings', 'chestplate', 'helmet'].map(piece => `{id:"${set}_${piece}",Count:1b}`).join(',') + ']}');
    await stand(8.9, 160, 'atomworks:titanium', 'atomworks:titanium_sword');
    await stand(7.4, 160, 'atomworks:hazmat', 'atomworks:tungsten_carbide_pickaxe');
    await stand(5.9, 20, 'atomworks:titanium', 'atomworks:titanium_axe');
    await game.ticks(10);
    await game.view([x + 5.3, FLOOR + 0.1, z - 3.6], [x + 5.3, FLOOR + 1.5, z + 1]);
    await game.shot('gear');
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
    // The command resets the speed of the machine, so the motor comes last.
    if (nbt) await game.command(`data merge block ${x + 3} ${y} ${z + 3} ${nbt}`);
    if (above) await game.set(x + 3, y + height, z + 3, above);
    await game.motor(x + 3, y, z + 4, 'north', speed);
    await game.view([x + 3.5 + distance * 0.62, y - 0.6 + height * 0.35, z + 3.5 - distance], [x + 3.5, y + height * 0.42, z + 3.5]);
    await game.ticks(wait);
    await game.shot(name);
}

const tank = (fluid, amount = 3000) => `{Fluid:"${fluid}",Amount:${amount}}`;
const item = (slot, id, count = 16) => `{Slot:${slot}b,id:"${id}",Count:${count}b}`;
const contents = (items, tanks) => `{Inventory:{Items:[${items.join(',')}]},Tanks:[${tanks.join(',')}]}`;
const burner = 'create:blaze_burner[blaze=seething,facing=north]{isCreative:1b,fuelLevel:2,burnTimeRemaining:10000}';

scenes.gas_intake = game => front(game, 100, 0, 'atmospheric_intake', {});
scenes.gas_cryocooler = game => front(game, 110, 0, 'cryocooler', { nbt: contents([], [tank('atomworks:air')]) });
scenes.gas_column = async game => {
    await pad(game, 120, 0, 7, 7);
    await game.set(123, FLOOR, 3, burner);
    await game.set(123, FLOOR + 1, 3, 'atomworks:distillation_base[facing=north]');
    for (let i = 0; i < 5; i++) await game.set(123, FLOOR + 2 + i, 3, 'atomworks:distillation_tray');
    await game.command(`data merge block 123 ${FLOOR + 1} 3 ${contents([], [tank('atomworks:liquid_air', 4000)])}`);
    await game.motor(123, FLOOR + 1, 4, 'north', 256);
    await game.view([127.4, FLOOR + 1.6, -2.4], [123.5, FLOOR + 3.4, 3.5]);
    await game.ticks(200);
    await game.shot('gas_column');
};
scenes.chem_electrolyzer = game => front(game, 100, 12, 'electrolyzer', { nbt: contents([item(0, 'atomworks:halite')], [tank('minecraft:water', 4000)]) });
scenes.chem_reactor = game => front(game, 110, 12, 'chemical_reactor', { height: 2, below: burner, nbt: contents([item(3, 'atomworks:iron_dust', 1)], [tank('atomworks:nitrogen', 4000), tank('atomworks:hydrogen', 4000)]) });
scenes.heat_arc = game => front(game, 100, 24, 'arc_furnace', { height: 2, speed: 256, wait: 160, nbt: contents([item(0, 'atomworks:titanium_dust'), item(1, 'atomworks:magnesium_ingot')], [tank('atomworks:argon', 4000)]) });
scenes.heat_puller = game => front(game, 110, 24, 'crystal_puller', { height: 2, speed: 256, wait: 400, nbt: contents([item(0, 'atomworks:silicon', 16), item(1, 'atomworks:boron_dust')], [tank('atomworks:argon', 4000)]) });
scenes.power_turbine = game => front(game, 100, 36, 'gas_turbine', { nbt: contents([], [tank('atomworks:hydrogen', 4000)]) });

const LAMPS = ['hydrogen', 'helium', 'neon', 'argon', 'krypton', 'xenon', 'radon', 'nitrogen', 'mercury', 'sodium'];
const DECOR = ['stainless_steel_casing', 'titanium_casing', 'lead_lined_casing', 'reinforced_glass', 'lead_glass', 'lab_tiles', 'dark_lab_tiles', 'hazard_block'];

scenes.decor = async game => {
    await pad(game, 0, 80, 26, 6);
    for (let i = 0; i < DECOR.length; i++) await game.fill(23 - i * 3, FLOOR, 83, 24 - i * 3, FLOOR + 1, 83, 'atomworks:' + DECOR[i]);
    for (const [i, color] of ['red', 'green', 'blue', 'white'].entries()) await game.fill(23 - i * 3, FLOOR + 3, 83, 24 - i * 3, FLOOR + 4, 83, `atomworks:${color}_led_panel`);
    await game.fill(11, FLOOR + 3, 83, 12, FLOOR + 4, 83, 'atomworks:server_rack[facing=north]');
    await game.fill(8, FLOOR + 3, 83, 9, FLOOR + 4, 83, 'atomworks:vent_grate');
    await game.view([13, FLOOR + 1.2, 71], [13, FLOOR + 2.2, 83]);
    await game.ticks(20);
    await game.shot('decor');
};

scenes.lamps = async game => {
    await pad(game, 40, 80, 13, 7, 'atomworks:dark_lab_tiles');
    for (let i = 0; i < LAMPS.length; i++) {
        await game.set(51 - i, FLOOR, 83, 'atomworks:lab_tiles');
        await game.set(51 - i, FLOOR + 1, 83, `atomworks:${LAMPS[i]}_lamp[lit=true]`);
        await game.set(51 - i, FLOOR + 1, 84, 'create:cut_andesite');
    }
    await game.command('time set 18000');
    await game.view([46.5, FLOOR + 0.6, 76.5], [46.5, FLOOR + 1.2, 83]);
    await game.ticks(30);
    await game.shot('lamps');
    await game.command('time set 6000');
};

scenes.power_accumulator = async game => {
    await pad(game, 120, 36, 9, 7);
    await game.motor(122, FLOOR, 39, 'east', 128);
    await game.set(123, FLOOR, 39, 'atomworks:accumulator[axis=x]');
    await game.set(125, FLOOR, 39, 'atomworks:radioisotope_generator');
    await game.set(125, FLOOR + 1, 39, 'create:large_cogwheel[axis=y]');
    await game.command(`data merge block 125 ${FLOOR} 39 ${contents([item(0, 'atomworks:plutonium_ingot', 1)], [])}`);
    await game.set(127, FLOOR, 39, 'atomworks:solar_array');
    await game.view([126.5, FLOOR + 1.2, 35.4], [125.5, FLOOR + 0.6, 39.5]);
    await game.ticks(100);
    await game.shot('power');
};

scenes.heat_etcher = async game => {
    await pad(game, 120, 24, 7, 7);
    await game.set(123, FLOOR, 27, 'create:depot');
    await game.set(123, FLOOR + 1, 28, 'create:andesite_casing');
    await game.set(123, FLOOR + 2, 27, 'atomworks:laser_etcher[facing=north]');
    await game.command(`data merge block 123 ${FLOOR + 2} 27 ${contents([item(0, 'atomworks:ruby_lens', 1)], [])}`);
    await game.motor(123, FLOOR + 2, 28, 'north', 256);
    await game.command(`data merge block 123 ${FLOOR} 27 {HeldItem:{Item:{id:"atomworks:silicon_wafer",Count:16b}}}`);
    await game.view([124.6, FLOOR + 0.1, 24.6], [123.5, FLOOR + 1, 27.5]);
    await game.ticks(40);
    await game.shot('laser_etcher');
};

scenes.nuclear = async game => {
    await pad(game, 100, 48, 9, 9);
    for (const [x, z] of [[103, 51], [105, 51], [103, 53], [105, 53]]) await game.set(x, FLOOR, z, 'atomworks:fission_core');
    for (const [x, z] of [[104, 51], [103, 52], [105, 52], [104, 53]]) await game.set(x, FLOOR, z, 'atomworks:graphite_moderator');
    await game.set(104, FLOOR, 52, 'atomworks:control_rod_drive');
    for (const [x, z] of [[103, 51], [105, 51], [103, 53], [105, 53]]) {
        await game.command(`data merge block ${x} ${FLOOR} ${z} ${contents([item(0, 'atomworks:uranium_fuel_rod', 4)], [])}`);
    }
    await game.view([107.6, FLOOR + 1.6, 47.6], [104.5, FLOOR + 0.2, 52]);
    await game.ticks(300);
    await game.shot('nuclear');
    await game.command('time set 18000');
    await game.ticks(20);
    await game.shot('nuclear_night');
    await game.command('time set 6000');
};

scenes.vents = async game => {
    await pad(game, 120, 48, 9, 7);
    await game.set(123, FLOOR, 51, 'atomworks:natural_gas_vent');
    await game.set(126, FLOOR, 51, 'atomworks:brimstone_vent');
    await game.view([127, FLOOR + 1.4, 46.6], [124.8, FLOOR + 0.6, 51.5]);
    await game.ticks(60);
    await game.shot('vents');
};

scenes.accelerator = async game => {
    const [x0, z0, size] = [100, 64, 8];
    await pad(game, x0 - 1, z0 - 1, size + 3, size + 3, 'atomworks:lab_tiles');
    const ring = [];
    for (let i = 0; i <= size; i++) ring.push([x0 + i, z0], [x0 + i, z0 + size]);
    for (let i = 1; i < size; i++) ring.push([x0, z0 + i], [x0 + size, z0 + i]);
    const special = {
        [`${x0 + 4},${z0}`]: 'collision_chamber[axis=x]', [`${x0 + 2},${z0}`]: 'superconducting_magnet[axis=x]', [`${x0 + 6},${z0}`]: 'superconducting_magnet[axis=x]',
        [`${x0 + 4},${z0 + size}`]: 'ion_injector[facing=south]', [`${x0 + 2},${z0 + size}`]: 'superconducting_magnet[axis=x]', [`${x0 + 6},${z0 + size}`]: 'superconducting_magnet[axis=x]',
        [`${x0},${z0 + 4}`]: 'superconducting_magnet[axis=z]', [`${x0 + size},${z0 + 4}`]: 'superconducting_magnet[axis=z]',
    };
    const corner = { [`${x0},${z0}`]: 'south_east', [`${x0 + size},${z0}`]: 'south_west', [`${x0},${z0 + size}`]: 'north_east', [`${x0 + size},${z0 + size}`]: 'north_west' };
    for (const [x, z] of ring) {
        const key = `${x},${z}`;
        const block = special[key] ?? `beam_pipe[shape=${corner[key] ?? (z === z0 || z === z0 + size ? 'east_west' : 'north_south')}]`;
        await game.set(x, FLOOR, z, 'atomworks:' + block);
    }
    await game.motor(x0 + 4, FLOOR, z0 + size + 1, 'north', 256);
    await game.view([x0 + 11, FLOOR + 3.4, z0 - 4.5], [x0 + 4.4, FLOOR, z0 + 3.6]);
    await game.ticks(40);
    await game.shot('accelerator');
    await game.view([x0 + 6.2, FLOOR + 1, z0 - 2.2], [x0 + 4.3, FLOOR + 0.4, z0 + 0.5]);
    await game.ticks(20);
    await game.shot('collision_chamber');
};

scenes.fusion = async game => {
    const [x, z] = [150, 0];
    await pad(game, x - 6, z - 6, 14, 14, 'atomworks:dark_lab_tiles');
    await game.command(`place template atomworks:fusion_reactor ${x - 3} ${FLOOR} ${z - 3}`);
    await game.view([x + 5, FLOOR + 4, z - 6.5], [x + 0.6, FLOOR + 0.8, z + 0.5]);
    await game.ticks(20);
    await game.shot('fusion_loose');
};

export default scenes;
