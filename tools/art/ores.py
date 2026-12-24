"""Ore overlays. The pieces sit in a hollow of the rock: dark rock above them, light rock below. Rules: .claude/skills/minecraft-textures."""
import math

import numpy as np

from . import palette
from .brush import SIZE
from .core import Canvas, mix_lab, oklch

# Rock tones for the rim of the hollow, in the shadow and in the light.
RIMS = {'stone': ('#686868', '#979797'), 'deepslate': ('#39393e', '#6a6a6e'), 'netherrack': ('#4a1a1a', '#8c4040'), 'end_stone': ('#c4c58a', '#f0f3bd')}
SHADED, LIT, ACCENT = 1, 2, 8
# Large and small pieces of each form. Tones go from 3 (dark, always at the top) to 7.
FORMS = {
    'lump': (['..344./.35664/345675/.4455.', '.3344./345664/.4565.', '.334./35664/.455.', '.344/3566/.45.'], ['.34/356/.4.', '34./466', '34/56', '344/.5.']),
    'nodule': (['..33../.3456./344665/.45665/..44..', '.334./34465/45665/.454.', '.33./3464/4565/.44.'], ['.3./454/.5.', '34/56', '34/45']),
    'cube': (['3344/3566/4567/.556', '3344./35665/45675/.4556', '344/356/456'], ['34/46', '344/465', '34/45']),
    'needle': (['...3/..36/..46/.36./.45./35../4...', '..34/..46/.36./.45./35../4...', '..3/.36/.45/35./4..'], ['.3/36/45/4.', '.3/46/5.', '3/5/4']),
    'sheet': (['..3344/.35665/4455../.35664/..455.', '.3344./356654/.455..', '..344./.4665./3445../.5664.'], ['.334/3565', '344/.56', '3344/.55.']),
    'speck': (['.34/366/.5.', '34./465', '.34/365/.4.'], ['34/45', '34/.5', '34', '3/5', '.3/45']),
    'gem': (['..3../.346./34675/.4655/..55.', '.33./3465/3475/.55.', '.34./3465/4675/.465/..5.'], ['.3./346/.5.', '34/56/.5', '.3/46/5.']),
    'blade': (['....33/..3465/.3565./3465../.55...', '...34/.3465/3565./.45..', '..334/.3565/.45..'], ['.34/35.', '..3/346/.5.', '34/5.']),
}


def scatter(seed, form, large, small, grains):
    """Index picture: 0 is untouched rock. The outermost pixels stay free, a vein that is cut off at the border looks wrong."""
    rnd = np.random.default_rng(seed)
    ix, taken, centers = np.zeros((SIZE, SIZE), int), np.zeros((SIZE, SIZE), bool), []
    for n in range(large + small):
        pool, best = FORMS[form][0 if n < large else 1], None
        for _ in range(80):
            rows = pool[(n + int(rnd.integers(2))) % len(pool)].split('/')
            width, height = max(map(len, rows)), len(rows)
            if rnd.random() < 0.5:
                rows = [row.ljust(width, '.')[::-1] for row in rows]
            left, top = int(rnd.integers(1, SIZE - width)), int(rnd.integers(1, SIZE - height))
            pixels = [(left + dx, top + dy, ch) for dy, row in enumerate(rows) for dx, ch in enumerate(row) if ch != '.']
            if any(taken[y, x] for x, y, _ in pixels):
                continue
            cx, cy = left + width / 2, top + height / 2
            space = min((math.hypot(cx - a, cy - b) for a, b in centers), default=SIZE)
            if best is None or space > best[0]:
                best = space, pixels, (cx, cy)
        if best is None:
            continue
        centers.append(best[2])
        for x, y, ch in best[1]:
            ix[y, x] = int(ch)
            taken[max(0, y - 1):y + 2, max(0, x - 1):x + 2] = True
    return hollow(sprinkle(ix, rnd, grains), rnd)


def sprinkle(ix, rnd, grains):
    """Grains of the second mineral, single or as a pair, never in the bright middle of a piece."""
    places, used = [(int(x), int(y)) for y, x in np.argwhere((ix >= 4) & (ix <= 6))], []
    rnd.shuffle(places)
    for x, y in places:
        if len(used) == grains:
            break
        if all(abs(x - a) + abs(y - b) > 3 for a, b in used):
            used.append((x, y))
            ix[y, x] = ACCENT
            if rnd.random() < 0.4 and ix[y, x + 1] >= 4:
                ix[y, x + 1] = ACCENT
    return ix


def hollow(ix, rnd):
    """Shades the rock around the pieces, with gaps so that it does not become an outline."""
    piece, result = np.pad(ix > LIT, 1), ix.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            if piece[y + 1, x + 1]:
                continue
            below, above, corner = piece[y + 2, x + 1], piece[y, x + 1], piece[y + 2, x + 2]
            if below and rnd.random() < 0.75 or not above and corner and rnd.random() < 0.35:
                result[y, x] = SHADED
            elif above and rnd.random() < 0.7:
                result[y, x] = LIT
    return result


def colors(id, rock):
    body, shadow, second = palette.MINERALS.get(id) or (*palette.CRYSTALS[id], None)
    light = oklch(body)[0]
    lift = min(0.8, 0.14 / max(0.001, 1 - light))
    if rock == 'deepslate' and light < 0.62:
        body, shadow = mix_lab(body, '#ffffff', 0.16), mix_lab(shadow, body, 0.18)
    steps = [mix_lab(shadow, body, t) for t in (0.22, 0.48, 0.76, 1)] + [mix_lab(body, '#ffffff', lift)]
    return dict(zip((SHADED, LIT, 3, 4, 5, 6, 7, ACCENT), (*RIMS[rock], *steps, second or mix_lab(body, '#ffffff', 0.85))))


def draw(id, rock, seed, form, large=4, small=5, grains=0):
    c, tones = Canvas(SIZE, SIZE), colors(id, rock)
    ix = scatter(seed, form, large, small, grains)
    for y in range(SIZE):
        for x in range(SIZE):
            if ix[y, x]:
                c.set(x, y, tones[ix[y, x]])
    return c


# Mineral: seed, form, large pieces, small pieces, grains of the second mineral.
LAYOUTS = {
    'bauxite': (1, 'nodule', 4, 4, 5), 'cassiterite': (7, 'nodule', 3, 6, 5), 'galena': (7, 'cube', 4, 5, 3), 'ilmenite': (5, 'blade', 4, 5, 5), 'chromite': (5, 'speck', 6, 7, 5),
    'pentlandite': (2, 'lump', 4, 5, 3), 'wolframite': (2, 'blade', 4, 5, 4), 'molybdenite': (8, 'sheet', 4, 4, 2), 'monazite': (12, 'speck', 8, 5), 'pitchblende': (8, 'lump', 4, 5, 6),
    'coltan': (11, 'speck', 7, 6, 5), 'zircon': (5, 'gem', 4, 5), 'lepidolite': (2, 'sheet', 4, 4), 'barite': (6, 'blade', 4, 5), 'halite': (2, 'cube', 4, 4), 'sylvite': (7, 'cube', 4, 5),
    'fluorite': (2, 'gem', 4, 6, 6), 'borax': (2, 'needle', 4, 5), 'apatite': (1, 'gem', 4, 6), 'stibnite': (5, 'needle', 5, 6), 'cinnabar': (5, 'blade', 4, 5),
    'native_sulfur': (8, 'lump', 4, 5), 'iridosmine': (2, 'sheet', 4, 4, 5),
}


def overlay(mineral, rock):
    return draw('sulfur' if mineral == 'native_sulfur' else mineral, rock, *LAYOUTS[mineral])
