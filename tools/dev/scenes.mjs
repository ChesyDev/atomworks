// Builds test scenes in a running client through tools/dev/remote and takes screenshots.
// Usage: node tools/dev/scenes.mjs <port> <output folder> [scene ...]
import { mkdirSync } from 'node:fs';
import { connect } from 'node:net';
import { join, resolve as absolute } from 'node:path';
import { createInterface } from 'node:readline';
import scenes from './scene_list.mjs';

const [port, out, ...wanted] = process.argv.slice(2);
mkdirSync(out, { recursive: true });

const socket = connect(Number(port), '127.0.0.1');
await new Promise((resolve, reject) => {
    socket.once('connect', resolve);
    socket.once('error', () => reject(new Error('No client on port ' + port)));
});
let next = 1;
const pending = new Map();
createInterface({ input: socket }).on('line', line => {
    const message = JSON.parse(line);
    const entry = pending.get(message.id);
    pending.delete(message.id);
    message.error ? entry.reject(new Error(entry.method + ': ' + message.error)) : entry.resolve(message.result);
});
const call = (method, params = {}) => new Promise((resolve, reject) => {
    const id = next++;
    pending.set(id, { resolve, reject, method });
    socket.write(JSON.stringify({ id, method, params }) + '\n');
});

export const game = {
    call,
    async command(command) {
        const result = await call('command', { command });
        const text = JSON.stringify(result);
        if (/Unknown|Incorrect|Could not|Invalid|Expected|not loaded|No block was|No block with/i.test(text)) console.log('  ! ' + command + ' => ' + text.slice(0, 300));
        return result;
    },
    ticks: count => call('ticks', { count }),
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
        const target = join(out, name + '.png');
        await call('screenshot', { path: absolute(target) });
        if (!hud) await call('key', { key: 'f1' });
        console.log('  ' + target);
    },
};

await call('window.resize', { width: 1600, height: 900 });
let status = await call('status');
while (status.state === 'loading') {
    await new Promise(resolve => setTimeout(resolve, 1000));
    status = await call('status');
}
if (status.state === 'title') {
    await call('world.create', { name: 'scenes' });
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
socket.end();
