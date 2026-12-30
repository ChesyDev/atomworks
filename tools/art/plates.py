"""Storage blocks. The pattern tells the group of the metal, the color tells the metal. Rules: .claude/skills/minecraft-textures."""
import numpy as np

from .brush import BLOTCHES, BROAD, CHUNKS, DIAGONAL, FLAKES, GRAINS, NEEDLES, SHARDS, SIZE, daylight, field, runs, spread_tones
from .core import Canvas, hex_rgb, mix_lab, oklch
from .palette import CRYSTALS as CRYSTAL_COLORS
from .palette import GLOW, METALS


def block_ramp(id, darkest=0.36):
    """Nine close tones. 0 is the frame in the shadow, 5 the average of the block, 8 a glint."""
    body, shadow = (METALS.get(id) or CRYSTAL_COLORS[id])[:2]
    light = oklch(body)[0]
    lift = min(0.8, 0.13 / max(0.001, 1 - light))
    if light < 0.62:
        darkest *= 0.6
    steps = [mix_lab(shadow, body, darkest + (0.94 - darkest) * i / 6) for i in range(7)]
    return steps + [mix_lab(body, '#ffffff', lift * 0.25), mix_lab(body, '#ffffff', lift * 0.8)]


def frame(ix, seed, lit=(3, 4), dark=(0, 1)):
    """Outer line, light above and left. It is broken into short runs."""
    top, left, bottom, right = (runs(seed + i) for i in range(4))
    ix[0, :], ix[:, 0] = np.take(lit, top), np.take(lit, left)
    ix[15, :], ix[:, 15] = np.take(dark, bottom), np.take(dark, right)
    ix[0, 15] = ix[15, 0] = dark[1] + 1
    return ix


def bevel(ix, seed, lit=(7, 8), dim=(5, 6), ring=1):
    """Second line inside the frame, bright on the side of the light."""
    top, left, bottom, right = (runs(seed + 10 + i) for i in range(4))
    end = 15 - ring
    for i in range(ring, end + 1):
        ix[end, i], ix[i, end] = dim[bottom[i]], dim[right[i]]
    for i in range(ring, end + 1):
        ix[ring, i], ix[i, ring] = lit[top[i]], lit[left[i]]
    return ix


def polished(seed=6):
    """Hard metals: frame and painted bands of light."""
    ix = spread_tones(field(seed, DIAGONAL) + daylight(0.55), {2: 10, 3: 17, 4: 25, 5: 21, 6: 15, 7: 8, 8: 4})
    return frame(bevel(ix, seed), seed)


def soft(seed=9):
    """Soft metals: no bevel, the light runs over the whole face."""
    return frame(spread_tones(field(seed, BROAD) + daylight(0.9), {2: 8, 3: 18, 4: 26, 5: 24, 6: 15, 7: 9}), seed, (6, 7), (1, 2))


def riveted(seed=2):
    """High melting metals: plate with a bolt in every corner."""
    ix = spread_tones(field(seed, DIAGONAL) + daylight(0.4), {2: 6, 3: 22, 4: 34, 5: 28, 6: 10})
    frame(bevel(ix, seed, (6, 7), (3, 4)), seed)
    for x in (3, 11):
        for y in (3, 11):
            ix[y:y + 2, x:x + 2] = ((8, 4), (4, 0))
    return ix


def minted(seed=8):
    """Precious metals: a sunken field like on a coin bar."""
    ix = spread_tones(field(seed, DIAGONAL) + daylight(0.5), {3: 16, 4: 26, 5: 26, 6: 18, 7: 10, 8: 4})
    frame(bevel(ix, seed), seed)
    first, second = runs(seed + 30), runs(seed + 31)
    for i in range(2, 14):
        ix[2, i] = ix[i, 2] = 5 - first[i]
        ix[13, i] = ix[i, 13] = 4 - second[i]
    for i in range(3, 13):
        ix[3, i] = ix[i, 3] = 2 - first[i]
    for i in range(4, 13):
        ix[12, i] = ix[i, 12] = 6 + second[i]
    return ix


def forged(seed=7):
    """Heavy dull metals: blotches of a hammered surface."""
    ix = spread_tones(field(seed, BLOTCHES) + daylight(0.3), {2: 8, 3: 20, 4: 28, 5: 26, 6: 13, 7: 5})
    return frame(bevel(ix, seed, (6, 7), (2, 3)), seed)


def bars(seed=3):
    """Rare earths: thin bars in a frame like a block of iron, the light gets weaker to the right."""
    rnd = np.random.default_rng(seed)
    ix = np.full((SIZE, SIZE), 4)
    for top in range(1, 15, 3):
        bright, half, near = (int(rnd.integers(*span)) for span in ((5, 9), (10, 14), (4, 12)))
        ix[top] = [7 if x < bright else 6 if x < half else 5 for x in range(SIZE)]
        ix[top + 1] = [5 if x < near else 4 for x in range(SIZE)]
        ix[top + 2] = [4 if x < 3 else 3 for x in range(SIZE)]
    return frame(ix, seed, (4, 5), (1, 2))


def glowing(seed=6):
    """Radioactive metals: the lit edges glow in the color of the radiation."""
    ix = frame(bevel(spread_tones(field(seed, DIAGONAL) + daylight(0.5), {2: 14, 3: 30, 4: 32, 5: 24}), seed, (4, 5), (2, 3)), seed)
    for i in range(1, 15):
        ix[1, i] = ix[i, 1] = 8 if i < 4 else 7 if i < 9 else 6
    return ix


GROUPS = {
    'soft': ('lithium', 'sodium', 'potassium', 'rubidium', 'cesium', 'magnesium', 'calcium', 'strontium', 'barium', 'gallium', 'indium', 'tin', 'bismuth', 'antimony'),
    'riveted': ('beryllium', 'zirconium', 'niobium', 'molybdenum', 'hafnium', 'tantalum', 'tungsten', 'rhenium', 'vanadium'),
    'minted': ('ruthenium', 'rhodium', 'palladium', 'silver', 'osmium', 'iridium', 'platinum'),
    'forged': ('manganese', 'cadmium', 'thallium', 'lead'),
    'bars': ('scandium', 'yttrium', 'lanthanum', 'cerium', 'praseodymium', 'neodymium', 'samarium', 'europium', 'gadolinium', 'terbium', 'dysprosium', 'holmium', 'erbium',
             'thulium', 'ytterbium', 'lutetium'),
}
PATTERNS = {'soft': soft, 'riveted': riveted, 'minted': minted, 'forged': forged, 'bars': bars, 'polished': polished}
GROUP_OF = {id: group for group, members in GROUPS.items() for id in members}


def colored(ix, ramp):
    c = Canvas(SIZE, SIZE)
    c.px[..., :3] = np.array([hex_rgb(color) for color in ramp], np.uint8)[ix]
    c.px[..., 3] = 255
    return c


# Where the ore still shines through the metal, as x, y and strength.
URANIUM_SPOTS = ((4, 5, 0.45), (5, 5, 0.3), (5, 6, 0.2), (11, 4, 0.25), (10, 10, 0.45), (11, 10, 0.3), (10, 9, 0.2), (4, 12, 0.25))


def uranium_block():
    """Dark metal with a normal edge. A lit edge like on the other radioactive blocks is too loud on grey."""
    ramp = block_ramp('uranium', 0.22)
    canvas = colored(glowing(), ramp)
    for x, y, strength in URANIUM_SPOTS:
        canvas.set(x, y, mix_lab(ramp[4], GLOW['uranium'], strength))
    return canvas


def metal_block(id):
    if id == 'uranium':
        return uranium_block()
    if METALS[id][2] == 'glow':
        ramp, glow = block_ramp(id, 0.22), GLOW[id]
        return colored(glowing(), ramp[:6] + [mix_lab(ramp[5], glow, 0.55), glow, mix_lab(glow, '#ffffff', 0.45)])
    return colored(PATTERNS[GROUP_OF.get(id, 'polished')](), block_ramp(id))


def crystal(id, seed, waves, shares):
    return colored(spread_tones(field(seed, waves, 0.25), shares), block_ramp(id, 0.16))


CRYSTALS = {
    'boron': lambda: crystal('boron', 10, SHARDS, {1: 16, 2: 26, 3: 26, 4: 18, 5: 10, 6: 4}),
    'graphite': lambda: crystal('graphite', 3, FLAKES, {1: 14, 2: 28, 3: 28, 4: 18, 5: 9, 6: 3}),
    'silicon': lambda: crystal('silicon', 14, CHUNKS, {1: 8, 2: 16, 3: 24, 4: 23, 5: 16, 6: 9, 7: 4}),
    'phosphorus': lambda: crystal('phosphorus', 9, GRAINS, {1: 8, 2: 22, 3: 32, 4: 24, 5: 10, 6: 4}),
    'sulfur': lambda: crystal('sulfur', 9, CHUNKS, {1: 10, 2: 15, 3: 20, 4: 22, 5: 18, 6: 9, 7: 4, 8: 2}),
    'germanium': lambda: crystal('germanium', 21, CHUNKS, {1: 8, 2: 16, 3: 24, 4: 23, 5: 16, 6: 9, 7: 4}),
    'arsenic': lambda: crystal('arsenic', 3, CHUNKS, {1: 10, 2: 18, 3: 26, 4: 24, 5: 15, 6: 7}),
    'selenium': lambda: crystal('selenium', 7, NEEDLES, {0: 10, 1: 18, 2: 26, 3: 22, 4: 14, 5: 7, 7: 3}),
    'tellurium': lambda: crystal('tellurium', 3, NEEDLES, {1: 10, 2: 18, 3: 24, 4: 22, 5: 16, 6: 7, 7: 3}),
    'iodine': lambda: crystal('iodine', 4, SHARDS, {0: 10, 1: 20, 2: 25, 3: 22, 4: 14, 5: 6, 7: 3}),
}


def steel(seed=4):
    """Two riveted plates."""
    ix = spread_tones(field(seed, DIAGONAL) + daylight(0.3), {3: 24, 4: 40, 5: 28, 6: 8})
    for top in (0, 8):
        a, b = runs(seed + top), runs(seed + top + 1)
        ix[top] = [7 - v for v in a]
        ix[top + 7] = [1 + v for v in b]
        for x in (2, 13):
            for y in (2, 5):
                ix[top + y, x], ix[top + y + 1, x] = 7, 1
    ix[:, 0], ix[:, 15] = np.minimum(ix[:, 0] + 1, 7), np.maximum(ix[:, 15] - 2, 0)
    return colored(ix, block_ramp('steel'))


def stainless(seed=5):
    """Four brushed panels."""
    ix = spread_tones(field(seed, DIAGONAL) + daylight(0.4), {4: 34, 5: 40, 6: 26})
    for a in (0, 8):
        light, dark = runs(seed + a), runs(seed + a + 1)
        ix[a, :], ix[:, a] = [8 - v for v in light], [8 - v for v in dark]
    for a in (7, 15):
        light, dark = runs(seed + a), runs(seed + a + 1)
        ix[a, :], ix[:, a] = [2 + v for v in light], [2 + v for v in dark]
    return colored(ix, block_ramp('stainless_steel'))


def superalloy(seed=5):
    """Heat plate with a raised cross."""
    ix = spread_tones(field(seed, DIAGONAL) + daylight(0.4), {2: 14, 3: 36, 4: 36, 5: 14})
    broken = runs(seed + 40)
    for y in range(2, 14):
        for x in range(2, 14):
            a, b = x - y, x + y - 15
            if abs(a) <= 1 or abs(b) <= 1:
                ix[y, x] = 7 + broken[x] if a == 1 or b == -1 else 6 - broken[y]
            elif a == -2 or b == 2:
                ix[y, x] = 1
    return colored(frame(bevel(ix, seed, (6, 7), (3, 4)), seed), block_ramp('superalloy'))


def carbide(seed=12):
    """Dark plate with small golden bolts."""
    ix = spread_tones(field(seed, SHARDS) + daylight(0.3), {1: 14, 2: 24, 3: 28, 4: 22, 5: 12})
    c = colored(frame(bevel(ix, seed, (5, 6), (2, 3)), seed), block_ramp('tungsten_carbide'))
    for x in (3, 11):
        for y in (3, 11):
            for dx, dy, color in ((0, 0, '#c79a4e'), (1, 0, '#a67a38'), (0, 1, '#a67a38'), (1, 1, '#7c5626')):
                c.set(x + dx, y + dy, color)
    return c


ALLOYS = {'steel': steel, 'stainless_steel': stainless, 'superalloy': superalloy, 'tungsten_carbide': carbide}
