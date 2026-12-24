"""Natural gas sources, cracked rock with a crater on top. One is full of bubbling mud, the other of glowing sulfur."""
import math
import random

import numpy as np

from art.materials import *
from art.model import Machine, Ref

SHALE = Material('shale', ['#1d191d', '#312b2f', '#474043', '#5d5555', '#736b68', '#89817b', '#a29a90', '#bdb6a9'], 4, 'd', 1.35, 0.25, 0.0, 0)
BASALT = Material('basalt', ['#110d12', '#1e171d', '#2d2429', '#3e3236', '#514245', '#665553', '#7e6b64', '#9a877b'], 4, 'd', 1.35, 0.25, 0.0, 0)
SULFUR = Material('sulfur', ['#5c3d0d', '#8a6410', '#b88c14', '#dcb226', '#f2d143', '#fce876', '#fff6b4', '#fffde4'], 4, 'd', 1.1, 0.5, 0.0, 1)
MUD = ['#14170f', '#222719', '#353d23', '#4c5830', '#6a7a40', '#96a75f', '#d2dc9c']
MOLTEN = ['#6e1c08', '#a8380a', '#dd640e', '#f8951c', '#ffc437', '#ffe878', '#fffbd2']
HOLE = (4, 12)
EXITS = {'north': 6, 'south': 10, 'west': 9, 'east': 5}
FRAMES = 12
STONES = (
    (3.6, 2.6, 3.4, 2.4, 1.9, 22.5), (8.6, 2.6, 3.8, 2.2, 1.2, 0), (12.8, 3.8, 2.6, 3.2, 2.3, -22.5), (13.6, 8.8, 2.2, 3.4, 1.3, 0),
    (12.4, 13, 3.2, 2.6, 1.8, 45), (7.2, 13.5, 3.8, 2.2, 2.2, 0), (3, 12.4, 2.6, 2.8, 1.4, -45), (2.5, 7.8, 2.2, 3.6, 2, 0),
)


def walk(rnd, x, y, dx, dy, steps, wobble=0.55):
    """Pixels of a crack that wanders sideways while it moves on."""
    spots = [(x, y)]
    for _ in range(steps):
        x, y = x + dx, y + dy
        spots.append((x, y))
        if rnd.random() < wobble:
            side = rnd.choice((-1, 1))
            x, y = (x + side, y) if dy else (x, y + side)
            spots.append((x, y))
    return spots


def top_cracks(seed):
    """Four cracks from the crater to the borders. They end where the cracks on the sides start."""
    rnd = random.Random(seed)
    spots = []
    for side, exit in EXITS.items():
        dx, dy = {'north': (0, 1), 'south': (0, -1), 'west': (1, 0), 'east': (-1, 0)}[side]
        x, y = {'north': (exit, 0), 'south': (exit, 15), 'west': (0, exit), 'east': (15, exit)}[side]
        spots += walk(rnd, x, y, dx, dy, 5, 0.4)
    return spots


def side_cracks(side, seed):
    rnd = random.Random('%s%s' % (side, seed))
    start = EXITS[side] if side in ('south', 'west') else 15 - EXITS[side]
    main = walk(rnd, start, 0, 0, 1, 11)
    x, y = main[len(main) // 3]
    branch = walk(rnd, x, y, rnd.choice((-1, 1)), 0, 4, 0.7)
    x, y = main[-len(main) // 3]
    return main + branch + walk(rnd, x, y, rnd.choice((-1, 1)), 0, 3, 0.7)


def cracked(spots, deep=4):
    def fn(c, rnd, px, py):
        inside = set(spots)
        for x, y in inside:
            if (x + 1, y) not in inside:
                shift(c, x + 1, y, 1)
        for x, y in inside:
            shift(c, x, y, -deep if (x, y - 1) in inside else -deep + 1)
    return Deco(fn)


def ember(spots):
    """Only the pixels of a crack, hot in the middle and cooler at the end."""
    def fn(w, h, rnd, edges):
        canvas = Canvas(w, h)
        for i, (x, y) in enumerate(spots):
            canvas.set(x, y, GLOW['orange'][4 if i < len(spots) * 0.25 else 3 if i < len(spots) * 0.6 else 2])
        return canvas
    return Paint('ember%s' % hash(tuple(spots)), fn, glow=True, ao=False)


def deposit(seed, reach):
    """How thick the deposit lies on every pixel of the top, zero is bare rock."""
    noise = _loop_noise(seed, 0.0)
    yy, xx = np.mgrid[0:16, 0:16] - 7.5
    distance = np.maximum(np.maximum(abs(xx), abs(yy)), (abs(xx) + abs(yy)) * 0.72)
    return np.clip(reach - distance + noise * 2.4, 0, None)


def crust(shades, layer, lift=0):
    def fn(c, rnd, px, py):
        for y, x in np.argwhere(layer > 0):
            c.set(x, y, shades[int(np.clip(round(2.4 + lift + layer[y, x] * 0.75), 1, 6))])
    return Deco(fn)


def border(layer, side):
    """Thickness along the upper edge of a side, in the order the side is painted."""
    return {'north': layer[0, ::-1], 'south': layer[15], 'west': layer[:, 0], 'east': layer[::-1, 15]}[side]


def drips(shades, row, seed):
    """Runs over the edge of a side wherever the deposit reaches it."""
    def fn(c, rnd, px, py):
        rnd = random.Random(str(seed))
        for x in range(c.w):
            if row[x * len(row) // c.w] <= 0:
                continue
            length = 1 + rnd.randrange(0, 3) + int(row[x * len(row) // c.w] * 0.8)
            for y in range(min(length, c.h)):
                c.set(x, y, shades[5 if y == 0 else 3 if y < length - 1 else 2])
    return Deco(fn)


def mud_frames():
    """Slow mud with bubbles that grow, shine and burst."""
    bubbles = ((6, 6, 0), (10, 9, 4), (5, 10, 8), (9, 5, 7), (7, 8, 2), (10, 6, 10))
    stages = ['4', '35/53', '.4./464/.3.', '.5./5.5/.4.', '3.3/.../3.3']
    base = _loop_noise(3, 0.0)
    frames = []
    for t in range(FRAMES):
        canvas = Canvas(16, 16)
        body = 2.4 + 1.1 * base
        for y in range(16):
            for x in range(16):
                canvas.set(x, y, MUD[int(np.clip(round(body[y, x]), 1, 3))])
        for x, y, start in bubbles:
            age = (t - start) % FRAMES
            if age < len(stages):
                rows = stages[age].split('/')
                left, top = x - len(rows[0]) // 2, y - len(rows) // 2
                for j, row in enumerate(rows):
                    for i, ch in enumerate(row):
                        if ch != '.':
                            canvas.set(left + i, top + j, MUD[int(ch)])
        frames.append(canvas)
    return frames


def molten_frames():
    frames = []
    for t in range(FRAMES):
        value = 3.1 + 2.6 * _loop_noise(7, t / FRAMES)
        canvas = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                canvas.set(x, y, MOLTEN[int(np.clip(round(value[y, x]), 0, 6))])
        frames.append(canvas)
    return frames


def _loop_noise(seed, phase):
    """Smooth pattern that comes back to its start after one turn of the phase."""
    rnd = random.Random(seed)
    yy, xx = np.mgrid[0:16, 0:16]
    total = np.zeros((16, 16))
    for _ in range(9):
        fx, fy = rnd.choice((1, 2, 3)), rnd.choice((1, 2, 3))
        total += np.sin((xx * fx * rnd.choice((-1, 1)) + yy * fy) * math.tau / 16 + rnd.uniform(0, math.tau) + rnd.choice((-1, 1)) * phase * math.tau)
    return total / 4.5


def rim(b, rock, coat=None):
    """Loose stones around the crater, some of them are covered by the deposit."""
    for i, (x, z, w, d, h, turn) in enumerate(STONES):
        stone = rock.plate((0, 1, -1)[i % 3], bevel=1)
        faces = {'up': coat.plate(bevel=1), 'sides': stone + drips(coat.ramp, [0.1] * 4, i)} if coat and i % 4 != 2 else {}
        b.box((x - w / 2, 15.5, z - d / 2), (x + w / 2, 16 + h, z + d / 2), stone, rot=('y', turn) if turn else None, seed=i, **faces)


def vent(g, id, name, rock, seed, hot):
    m = Machine(g, id, particle=rock.plate(bevel=0))
    b = m.part('block')
    pool = 'atomworks:block/%s_pool' % id
    layer = deposit(5, 5.6 if hot else 4.9)
    shades = SULFUR.ramp if hot else MUD
    top = [cracked(top_cracks(seed)), crust(shades, layer, 0.6 if hot else -0.6)]
    faces = {side: rock.plate() + cracked(side_cracks(side, seed)) + drips(shades, border(layer, side), side) for side in EXITS}
    cube = b.box((0, 0, 0), (16, 16, 16), rock.plate(), up=rock.plate(1) + top, **faces)
    b.bore(cube, 'up', size=HOLE[1] - HOLE[0], depth=1, wall=rock.dark(-2), floor=Ref(pool, [4, 4, 12, 12]))
    rim(b, rock, SULFUR if hot else None)
    if hot:
        glowing = m.part('embers', moving=False)
        for side in EXITS:
            glowing.decal(cube, side, 0, 0, 16, 16, ember(side_cracks(side, seed)), lift=0.06)
    m.item('block', *(['embers'] if hot else []))
    m.state(parts=['block', 'embers'] if hot else ['block'])
    m.save()
    g.animated('block/%s_pool' % id, molten_frames() if hot else mud_frames(), frametime=3 if hot else 4, interpolate=hot)
    g.name('block', id, name)
    g.data('loot_table/blocks/' + id, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'atomworks:' + id}],
        'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]}],
        'random_sequence': 'atomworks:blocks/' + id})


def build(g):
    for id, gas in (('natural_gas_vent', 'natural gas'), ('brimstone_vent', 'sulfur dioxide')):
        g.lang('block.atomworks.%s.tooltip.summary' % id, 'Endless source of _%s_. Put an _Atmospheric Intake_ in front of it. Only _Silk Touch_ picks it up.' % gas)
    vent(g, 'natural_gas_vent', 'Natural Gas Vent', SHALE, 4, False)
    vent(g, 'brimstone_vent', 'Brimstone Vent', BASALT, 11, True)
