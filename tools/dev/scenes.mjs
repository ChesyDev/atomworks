// Builds test scenes in a running client through MCTest and takes screenshots.
// Usage: node tools/dev/scenes.mjs <port> <output folder> [scene ...]
import { copyFileSync, mkdirSync } from 'node:fs';
import { join } from 'node:path';
import scenes from './scene_list.mjs';

const [port, out, ...wanted] = process.argv.slice(2);
mkdirSync(out, { recursive: true });

const ws = new WebSocket(`ws://127.0.0.1:${port}/`);
await new Promise((resolve, reject) => {
    ws.onopen = resolve;
    ws.onerror = () => reject(new Error('No client on port ' + port));
});
let next = 1;
const pending = new Map();
ws.onmessage = event => {
    const message = JSON.parse(event.data);
    const entry = pending.get(message.id);
    pending.delete(message.id);
    if (!entry) return;
    message.error ? entry.reject(new Error(entry.method + ': ' + message.error.message)) : entry.resolve(message.result);
};
const call = (method, params = {}) => new Promise((resolve, reject) => {
    const id = next++;
    pending.set(id, { resolve, reject, method });
    ws.send(JSON.stringify({ id, method, params }));
});

export const game = {
    call,
    async command(command) {
        const result = await call('command', { command, ticks: 1 });
        const text = JSON.stringify(result);
        if (/Unknown|Incorrect|Could not|Invalid|Expected|not loaded|No block/i.test(text)) console.log('  ! ' + command + ' => ' + text.slice(0, 300));
        return result;
    },
    ticks: count => call('waitFor', { condition: 'ticks:' + count, timeoutTicks: count + 200 }),
    async set(x, y, z, block) {
        return game.command(`setblock ${x} ${y} ${z} ${block}`);
    },
    async fill(x0, y0, z0, x1, y1, z1, block) {
        return game.command(`fill ${x0} ${y0} ${z0} ${x1} ${y1} ${z1} ${block}`);
    },
    motor: (x, y, z, facing, speed = 64) => game.set(x, y, z, `create:creative_motor[facing=${facing}]{ScrollValue:${speed}}`),
    async view(from, to) {
        await call('teleport', { x: from[0], y: from[1], z: from[2] });
        await call('lookAt', { x: to[0], y: to[1], z: to[2] });
    },
    async shot(name, hud = false) {
        if (!hud) await call('key', { key: 'f1' });
        await game.ticks(4);
        const result = await call('screenshot', { name });
        if (!hud) await call('key', { key: 'f1' });
        const target = join(out, name + '.png');
        copyFileSync(result.path, target);
        console.log('  ' + target);
    },
};

await call('window.resize', { width: 1600, height: 900 });
const status = await call('status');
if (status.state === 'title') {
    await call('world.create', { name: 'scenes', flat: true, gamemode: 'creative', cheats: true });
}
await game.command('gamerule doDaylightCycle false');
await game.command('gamerule doWeatherCycle false');
await game.command('gamerule doMobSpawning false');
await game.command('gamerule commandBlockOutput false');
await game.command('kill @e[type=!player]');
await game.command('gamemode spectator');
await game.command('time set 6000');
await game.command('weather clear');

for (const [name, scene] of Object.entries(scenes)) {
    if (wanted.length && !wanted.some(w => name.startsWith(w))) continue;
    console.log(name);
    try {
        await scene(game);
    } catch (error) {
        console.log('  FAILED ' + error.message);
    }
}
ws.close();
