// Waits for the MCTest API of a dedicated server, runs all atomworks game tests there and stops the server.
const url = `ws://127.0.0.1:${process.env.MCTEST_SERVER_PORT ?? 25598}/`;
const deadline = Date.now() + 240000;

function call(ws, id, method, params = {}) {
    return new Promise((resolve, reject) => {
        const listener = event => {
            const message = JSON.parse(event.data);
            if (message.id !== id) return;
            ws.removeEventListener('message', listener);
            message.error ? reject(new Error(message.error.message)) : resolve(message.result);
        };
        ws.addEventListener('message', listener);
        ws.send(JSON.stringify({ id, method, params }));
    });
}

function alive(pid) {
    try {
        process.kill(pid, 0);
        return true;
    } catch {
        return false;
    }
}

async function connect() {
    while (Date.now() < deadline && alive(Number(process.argv[2] ?? process.pid))) {
        const ws = new WebSocket(url);
        const open = await new Promise(resolve => {
            ws.onopen = () => resolve(true);
            ws.onerror = () => resolve(false);
        });
        if (open) {
            const status = await call(ws, 1, 'status').catch(() => null);
            if (status?.state === 'running') return ws;
            ws.close();
        }
        await new Promise(resolve => setTimeout(resolve, 1500));
    }
    throw new Error('Server did not start');
}

const ws = await connect();
let code = 1;
try {
    const result = await call(ws, 2, 'gametest.run', { tests: 'atomworks.*', timeoutSeconds: 200 });
    for (const test of result.tests ?? result.results ?? []) {
        console.log(`${test.passed ?? test.success ? 'PASS' : 'FAIL'} ${test.name}${test.error || test.message ? ': ' + (test.error ?? test.message) : ''}`);
    }
    console.log(JSON.stringify({ ...result, tests: undefined, results: undefined }));
    code = result.success ? 0 : 1;
} catch (error) {
    console.log('FAILED ' + error.message);
}
await Promise.race([call(ws, 3, 'stop').catch(() => {}), new Promise(resolve => setTimeout(resolve, 3000))]);
process.exit(code);
