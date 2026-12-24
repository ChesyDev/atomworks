"""Animated base textures for the six fluid kinds. They are light and grey, the game tints them with the fluid color.

Like the water of the game they are quiet: one main tone, short soft ripples and few bright spots.
A flow frame is 32 by 32 and repeats every 16 pixels, because the game shows a quarter of it on each side of a fluid block.
"""
import numpy as np

from art.core import Canvas, hex_rgb

FRAMES = 32


class Noise:
    """Smooth random values that repeat after 16 pixels and after one loop of the animation."""

    def __init__(self, seed, cx, cy, ct=4):
        self.size = ct, cy, cx
        self.values = np.random.default_rng(seed).random(self.size)

    def at(self, x, y, t):
        """Every value from 0 to 1 is about equally common, so the limits below are shares of the area."""
        total = 0
        parts = []
        for value, count, length in zip((t * np.ones_like(x), y, x), self.size, (1, 16, 16)):
            u = value / length * count
            low = np.floor(u).astype(int)
            part = u - low
            parts.append((low, part * part * (3 - 2 * part), count))
        for corner in np.ndindex(2, 2, 2):
            weight, index = 1, []
            for bit, (low, part, count) in zip(corner, parts):
                weight = weight * (part if bit else 1 - part)
                index.append((low + bit) % count)
            total = total + weight * self.values[tuple(index)]
        return total


def paint(palette, limits, layers, double=False, sparks=None):
    """Mixes the layers, sorts the pixels by value and gives each share of them one palette entry."""
    y, x = np.mgrid[0:16, 0:16] + 0.5
    table = np.array([(*hex_rgb(c), a) for c, a in palette], dtype=np.uint8)
    values = np.stack([sum(share * noise.at(x + move[0] * f / FRAMES, y + move[1] * f / FRAMES, f / FRAMES) for noise, share, move in layers) for f in range(FRAMES)])
    borders = np.quantile(values, limits)
    for f in range(FRAMES):
        index = np.searchsorted(borders, values[f])
        if sparks:
            sparks(index, f)
        px = table[index]
        if double:
            px = np.tile(px, (2, 2, 1))
        c = Canvas(px.shape[1], px.shape[0])
        c.px = px
        yield c


STILL, DOWN, FAST = (0, 0), (0, -16), (0, -32)


def liquid(flow):
    """Short horizontal ripples."""
    palette = [('#cdd4dc', 190), ('#d5dbe2', 192), ('#dde2e8', 196), ('#ecf0f3', 206), ('#ffffff', 220)]
    if flow:
        return paint(palette, (0.16, 0.66, 0.86, 0.96), ((Noise(1, 8, 3), 0.6, DOWN), (Noise(2, 16, 4), 0.4, FAST)), True)
    return paint(palette, (0.16, 0.66, 0.86, 0.96), ((Noise(1, 3, 8, 5), 0.5, STILL), (Noise(2, 4, 16, 6), 0.5, STILL)))


def gas(flow):
    """Soft drifting haze, more air than color."""
    palette = [('#e6eaee', 136), ('#ebeff2', 139), ('#f1f4f6', 143), ('#f8fafb', 149), ('#ffffff', 158)]
    if flow:
        return paint(palette, (0.22, 0.52, 0.78, 0.94), ((Noise(4, 4, 2), 0.6, DOWN), (Noise(5, 7, 3), 0.4, FAST)), True)
    return paint(palette, (0.22, 0.52, 0.78, 0.94), ((Noise(9, 3, 8, 4), 0.55, (16, 0)), (Noise(14, 4, 16, 5), 0.45, (-16, 0))))


def cryo(flow):
    """Pale and very calm, tiny ice stars light up on it."""
    palette = [('#d5dfe9', 206), ('#dfe7ef', 212), ('#e9eff4', 218), ('#f4f7fa', 226), ('#ffffff', 240)]
    rnd = np.random.default_rng(23)
    stars = [(int(rnd.integers(16)), int(rnd.integers(16)), n * FRAMES // 9) for n in range(9)]

    def sparks(index, f):
        for x, y, start in stars:
            if (f - start) % FRAMES < 4:
                index[(y + (f if flow else 0)) % 16, x] = 4

    if flow:
        return paint(palette, (0.2, 0.6, 0.9, 0.995), ((Noise(7, 5, 2), 0.6, DOWN), (Noise(8, 9, 3), 0.4, FAST)), True, sparks)
    return paint(palette, (0.2, 0.6, 0.9, 0.995), ((Noise(7, 3, 5, 4), 0.6, STILL), (Noise(8, 5, 9, 5), 0.4, STILL)), sparks=sparks)


def molten(flow):
    """Glowing blotches of different heat."""
    palette = [('#b9b1a7', 255), ('#cbc3b8', 255), ('#ddd5c9', 255), ('#eee7db', 255), ('#fffdf4', 255)]
    if flow:
        return paint(palette, (0.2, 0.52, 0.8, 0.95), ((Noise(11, 6, 5), 0.55, DOWN), (Noise(12, 11, 8), 0.45, DOWN)), True)
    return paint(palette, (0.2, 0.52, 0.8, 0.95), ((Noise(11, 5, 6, 4), 0.55, STILL), (Noise(12, 9, 10, 5), 0.45, STILL)))


def metal(flow):
    """Liquid mirror: broad soft reflections and a few hard glints."""
    palette = [('#a9b0bb', 255), ('#bdc4cd', 255), ('#d0d6dd', 255), ('#e6eaee', 255), ('#ffffff', 255)]
    if flow:
        return paint(palette, (0.18, 0.5, 0.84, 0.95), ((Noise(14, 4, 2), 0.7, DOWN), (Noise(15, 8, 3), 0.3, FAST)), True)
    return paint(palette, (0.18, 0.5, 0.84, 0.95), ((Noise(14, 2, 5, 4), 0.7, STILL), (Noise(15, 3, 10, 5), 0.3, STILL)))


def slurry(flow):
    """Mud with a few grains that drift along."""
    palette = [('#b8b4b0', 255), ('#c1bdb9', 255), ('#cac6c2', 255), ('#d5d1cd', 255), ('#e6e3e0', 255)]
    rnd = np.random.default_rng(52)
    grains = [(int(rnd.integers(16)), int(rnd.integers(16)), 0 if n % 3 else 4) for n in range(6)]

    def sparks(index, f):
        for x, y, tone in grains:
            index[(y + (f if flow else 0)) % 16, (x + (0 if flow else f // 2)) % 16] = tone

    if flow:
        return paint(palette, (0.12, 0.5, 0.85, 0.99), ((Noise(17, 5, 3), 0.6, DOWN), (Noise(18, 10, 5), 0.4, DOWN)), True, sparks)
    return paint(palette, (0.12, 0.5, 0.85, 0.99), ((Noise(17, 3, 6, 4), 0.55, (-16, 0)), (Noise(18, 5, 12, 5), 0.45, (-16, 0))), sparks=sparks)


KINDS = {'gas': (gas, 4), 'liquid': (liquid, 3), 'cryo': (cryo, 4), 'molten': (molten, 4), 'metal': (metal, 4), 'slurry': (slurry, 4)}


def build(g):
    for kind, (painter, speed) in KINDS.items():
        g.animated('fluid/%s_still' % kind, list(painter(False)), frametime=speed, interpolate=kind in ('gas', 'cryo', 'metal'))
        g.animated('fluid/%s_flow' % kind, list(painter(True)), frametime=2)
