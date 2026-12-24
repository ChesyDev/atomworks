"""Ore overlays. Every form is one drawn map of pieces, the light on a piece comes from the upper left. Rules: .claude/skills/minecraft-textures."""
import numpy as np

from . import palette
from .brush import GRAINS, SIZE, field
from .core import Canvas, mix_lab, oklch

# Shadow that a piece throws on the rock below it.
SHADOWS = {'stone': '#626264', 'deepslate': '#3a3a40', 'netherrack': '#451818', 'end_stone': '#b9b87c'}
# Index of the shadow, of the second mineral and its shadow side and of the darkest tone of a piece.
SHADED, ACCENT, DIM, FIRST = 1, 2, 3, 4
# The shape of the pieces tells the minerals apart, like the shape of the raw item does.
FORMS = {
    'lump': [
        '................',
        '...##......##...',
        '..####....####..',
        '..#####...###...',
        '...###..........',
        '.......##.......',
        '......####......',
        '.##...####......',
        '.###...##...#...',
        '..#........###..',
        '....##....#####.',
        '...####...####..',
        '...###.....##...',
        '................',
        '................',
        '................',
    ],
    'cube': [
        '................',
        '..###...........',
        '..###...........',
        '..###..##.......',
        '.......##...###.',
        '............###.',
        '.....####...###.',
        '.....####.......',
        '.....####.......',
        '..##.####..##...',
        '..##.......##...',
        '................',
        '....###...###...',
        '....###...###...',
        '....###...###...',
        '................',
    ],
    'gem': [
        '................',
        '....#.......#...',
        '...###.....###..',
        '..####......##..',
        '...##..#........',
        '......###.......',
        '.....####....#..',
        '......##....###.',
        '............##..',
        '.......#........',
        '...#..###..#....',
        '..###..#..###...',
        '.####....####...',
        '..##......##....',
        '................',
        '................',
    ],
    'needle': [
        '................',
        '....#.......##..',
        '...##...#..##...',
        '..##...##.......',
        '..#...##.....#..',
        '.....##.....##..',
        '........#..##...',
        '.......##.##....',
        '......##.....#..',
        '.....##.....##..',
        '....##..#..##...',
        '.......##..#....',
        '..##..##.....##.',
        '.##...#.....##..',
        '.#..........#...',
        '................',
    ],
    'sheet': [
        '................',
        '...####.........',
        '..#####....###..',
        '..........####..',
        '....#####.......',
        '...#####........',
        '................',
        '.###............',
        '.####...####....',
        '.......#####....',
        '......####......',
        '................',
        '........###.....',
        '...###.#####....',
        '..###...........',
        '................',
    ],
    'speck': [
        '................',
        '..##....#....##.',
        '.###...##....#..',
        '..#........##...',
        '.....##....###..',
        '.....##.........',
        '.........#...##.',
        '.....#..###..#..',
        '..##....##......',
        '..###.......##..',
        '......##....###.',
        '.#....###.......',
        '.##.......##....',
        '....##....##.##.',
        '...##........#..',
        '................',
    ],
    'blade': [
        '................',
        '..###.......##..',
        '...####...###...',
        '.....##..###....',
        '.........#......',
        '.##.............',
        '..###...##......',
        '....##...###....',
        '...........##...',
        '..#...#.........',
        '..##..###.......',
        '...##..####..##.',
        '....#....##.###.',
        '.##.........#...',
        '..###...........',
        '................',
    ],
}


def pieces(mask):
    """Lists of pixels that touch each other, corners count."""
    left, result = {(int(x), int(y)) for y, x in np.argwhere(mask)}, []
    while left:
        todo, piece = [left.pop()], []
        while todo:
            x, y = todo.pop()
            piece.append((x, y))
            near = {(x + dx, y + dy) for dx in (-1, 0, 1) for dy in (-1, 0, 1)} & left
            left -= near
            todo += near
        result.append(sorted(piece, key=lambda p: (p[1], p[0])))
    return sorted(result, key=lambda piece: piece[0])


def lay(form, turn, grains, seed=3):
    """Index picture: 0 is untouched rock. Turn 1 mirrors the map, 2 swaps the axes, 3 turns it half around."""
    mask = np.array([[ch == '#' for ch in row] for row in FORMS[form]])
    mask = (mask, mask[:, ::-1], mask.T, mask[::-1, ::-1])[turn]
    ix, grain = np.zeros((SIZE, SIZE), int), field(seed, GRAINS)
    for piece in pieces(mask):
        depth = {(x, y): x * 0.7 + y for x, y in piece}
        low, high = min(depth.values()), max(depth.values())
        for (x, y), d in depth.items():
            share = (d - low) / max(1.0, high - low)
            ix[y, x] = FIRST + int(np.clip(round(8.2 - 6.4 * share + 0.9 * grain[y, x]), 0, 8 if len(piece) > 3 else 7))
    rnd = np.random.default_rng(seed)
    big = [piece for piece in pieces(mask) if len(piece) > 3]
    for n in range(grains):
        piece = big[n % len(big)]
        x, y = piece[int(rnd.integers(1, len(piece)))]
        ix[y, x] = ACCENT
        if mask[y, min(SIZE - 1, x + 1)] and len(piece) > 6:
            ix[y, x + 1] = DIM
    for y in range(SIZE):
        for x in range(SIZE):
            if not mask[y, x] and y and mask[y - 1, x] and (x * 5 + y * 3) % 4:
                ix[y, x] = SHADED
    return ix


def colors(id, rock):
    body, shadow, second = palette.MINERALS.get(id) or (*palette.CRYSTALS[id], None)
    if oklch(body)[0] < 0.62:
        # Dark minerals would drown in the rock.
        body = mix_lab(body, '#ffffff', 0.16 if rock == 'deepslate' else 0.06)
    ramp = palette.fine_ramp(palette.solid_ramp(body, shadow))
    second = second or ramp[13]
    return {SHADED: SHADOWS[rock], ACCENT: second, DIM: mix_lab(second, shadow, 0.35), **{FIRST + i: ramp[tone] for i, tone in enumerate((3, 5, 6, 7, 8, 8, 9, 10, 12))}}


# Mineral: form, turn, grains of the second mineral.
LAYOUTS = {
    'bauxite': ('lump', 0, 5), 'cassiterite': ('lump', 1, 4), 'pentlandite': ('lump', 2, 3), 'pitchblende': ('lump', 3, 6), 'native_sulfur': ('lump', 1, 0),
    'galena': ('cube', 0, 0), 'halite': ('cube', 1, 0), 'sylvite': ('cube', 2, 0),
    'fluorite': ('gem', 0, 6), 'apatite': ('gem', 1, 0), 'zircon': ('gem', 3, 0),
    'borax': ('needle', 1, 0), 'stibnite': ('needle', 0, 0),
    'molybdenite': ('sheet', 0, 0), 'lepidolite': ('sheet', 1, 0), 'iridosmine': ('sheet', 3, 4),
    'chromite': ('speck', 0, 5), 'monazite': ('speck', 1, 0), 'coltan': ('speck', 2, 5),
    'ilmenite': ('blade', 0, 5), 'wolframite': ('blade', 1, 4), 'barite': ('blade', 2, 0), 'cinnabar': ('blade', 3, 0),
}


def overlay(mineral, rock):
    form, turn, grains = LAYOUTS[mineral]
    c, tones, ix = Canvas(SIZE, SIZE), colors('sulfur' if mineral == 'native_sulfur' else mineral, rock), lay(form, turn, grains)
    for y in range(SIZE):
        for x in range(SIZE):
            if ix[y, x]:
                c.set(x, y, tones[ix[y, x]])
    return c
