"""Animated base textures for the six fluid kinds. They are light and grey, the game tints them with the fluid color.

A flow frame is 32 by 32 and repeats every 16 pixels, because the game shows a quarter of it on each side of a fluid block.
All motion is a shift by whole tiles per loop, so the loop has no jump and the contrast stays the same in every frame.
"""
import math

import numpy as np

from art.core import Canvas, hex_rgb

FRAMES = 32
TAU = 2 * math.pi


class Field:
    """Smooth random values from 0 to 1 that repeat after 16 pixels."""

    def __init__(self, seed, cx, cy):
        self.cx, self.cy = cx, cy
        v = np.random.default_rng(seed).random((cy, cx))
        self.values = (v - v.min()) / (v.max() - v.min())

    def at(self, x, y):
        u, v = x / 16 * self.cx, y / 16 * self.cy
        x0, y0 = np.floor(u).astype(int), np.floor(v).astype(int)
        fx, fy = u - x0, v - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        get = lambda j, i: self.values[(y0 + j) % self.cy, (x0 + i) % self.cx]
        return (get(0, 0) * (1 - fx) + get(0, 1) * fx) * (1 - fy) + (get(1, 0) * (1 - fx) + get(1, 1) * fx) * fy


def cells(seed, spots, x, y, t, drift=0, stretch=1.0, orbit=1.5):
    """Distances to the two nearest of some slowly circling points."""
    rnd = np.random.default_rng(seed)
    near = []
    for px, py in spots:
        jx, jy, phase = rnd.uniform(-1.1, 1.1), rnd.uniform(-1.1, 1.1), rnd.uniform(0, TAU)
        ox, oy = px + jx + orbit * math.cos(TAU * t + phase), py + jy + orbit * math.sin(TAU * t + phase) + drift
        near.append(np.hypot((x - ox + 8) % 16 - 8, ((y - oy + 8) % 16 - 8) * stretch))
    near = np.sort(np.stack(near), axis=0)
    return near[0], near[1]


def pixels():
    y, x = np.mgrid[0:16, 0:16] + 0.5
    return x, y


def levels(value, steps):
    """Index of the first step that is larger than the value."""
    return np.searchsorted(np.array(steps), value)


def frame(index, palette, double):
    """Palette entries are a color and an alpha."""
    table = np.array([(*hex_rgb(c), a) for c, a in palette], dtype=np.uint8)
    px = table[np.clip(index, 0, len(palette) - 1)]
    if double:
        px = np.tile(px, (2, 2, 1))
    c = Canvas(px.shape[1], px.shape[0])
    c.px = px
    return c


def gas(flow):
    """Soft wisps that curl around each other."""
    palette = [('#bcc3ce', 140), ('#cfd5dd', 147), ('#e1e6ec', 159), ('#f1f4f7', 174), ('#ffffff', 190)]
    curl, sway, near, far = Field(4, 2, 2), Field(15, 2, 3), Field(2, 3 if flow else 2, 1 if flow else 4), Field(9, 5 if flow else 4, 2 if flow else 6)
    x, y = pixels()
    for f in range(FRAMES):
        t = f / FRAMES
        if flow:
            a, b = (curl.at(x, y - 16 * t) - 0.5) * 7, (sway.at(x, y - 32 * t) - 0.5) * 5
            v = near.at(x + a, y - 16 * t) * 0.52 + far.at(x - a * 0.7 + b, y - 32 * t) * 0.48
        else:
            a, b = (curl.at(x + 16 * t, y) - 0.5) * 7, (sway.at(x, y + 16 * t) - 0.5) * 7
            v = near.at(x + 16 * t + b, y + a) * 0.5 + far.at(x - 16 * t + b * 1.4, y - a) * 0.5
        yield frame(levels(v, (0.32, 0.44, 0.56, 0.69)), palette, flow)


def liquid(flow):
    """Clear water with a moving net of light on it."""
    palette = [('#b4bcc8', 184), ('#c4ccd6', 188), ('#d6dce4', 194), ('#ebeff3', 208), ('#ffffff', 228)]
    spots = ((2.5, 3), (10, 1.5), (6, 8), (13.5, 7.5), (3, 13), (10.5, 13.5))
    swell = Field(13, 3, 3)
    x, y = pixels()
    for f in range(FRAMES):
        t = f / FRAMES
        drift = 32 * t if flow else 0
        d1, d2 = cells(12, spots, x, y, t, drift, 0.55 if flow else 1.0, 2.2)
        light = swell.at(x + (0 if flow else 16 * t), y - (16 * t if flow else 0))
        seam = d2 - d1
        v = np.where(seam < 0.75, 0.75 + light * 0.45, np.where(seam < 1.6, 0.42 + light * 0.36, 0.08 + light * 0.44))
        yield frame(levels(v, (0.22, 0.46, 0.72, 0.98)), palette, flow)


def cryo(flow):
    """Pale liquid under rolling mist with small ice sparkles."""
    palette = [('#b8c8da', 206), ('#cad8e6', 210), ('#dce7f0', 216), ('#eef4f9', 226), ('#ffffff', 240)]
    mist, fine = Field(21, 2, 3), Field(29, 5, 5 if not flow else 3)
    rnd = np.random.default_rng(23)
    stars = [(int(rnd.integers(16)), int(rnd.integers(16)), n * FRAMES // 12) for n in range(12)]
    x, y = pixels()
    for f in range(FRAMES):
        t = f / FRAMES
        if flow:
            v = mist.at(x, y - 16 * t) * 0.62 + fine.at(x, y - 32 * t) * 0.38
        else:
            v = mist.at(x + 16 * t, y) * 0.62 + fine.at(x - 16 * t, y + 16 * t) * 0.38
        index = levels(v, (0.30, 0.44, 0.60, 0.76))
        for sx, sy, start in stars:
            age = (f - start) % FRAMES
            if age > 5:
                continue
            py = (sy + (f if flow else 0)) % 16
            index[py, sx] = 4
            for ax, ay in ((1, 0), (-1, 0), (0, 1), (0, -1)) if age in (2, 3) else ():
                index[(py + ay) % 16, (sx + ax) % 16] = max(3, index[(py + ay) % 16, (sx + ax) % 16])
        yield frame(index, palette, flow)


def molten(flow):
    """Slow convection cells, bright inside with darker sinking seams."""
    palette = [('#9c9690', 255), ('#bdb6ac', 255), ('#dcd5c8', 255), ('#f2ece0', 255), ('#fffcf2', 255)]
    spots = ((3, 3), (10.5, 2), (6.5, 8.5), (14, 9), (2, 13.5), (10.5, 14))
    glow = Field(32, 3, 3)
    x, y = pixels()
    for f in range(FRAMES):
        t = f / FRAMES
        drift = 16 * t if flow else 0
        d1, d2 = cells(31, spots, x, y, t, drift, 0.62 if flow else 1.0)
        v = np.clip((d2 - d1) / 3.4, 0, 1) * 0.72 + glow.at(x + (0 if flow else 16 * t), y - drift) * 0.40 - d1 * 0.03
        yield frame(levels(v, (0.24, 0.42, 0.62, 0.84)), palette, flow)


def metal(flow):
    """Liquid mirror. Every swell has a hard bright rim next to a dark one, like a reflected horizon."""
    palette = [('#6e7480', 255), ('#9299a4', 255), ('#b4bbc4', 255), ('#d6dbe1', 255), ('#ffffff', 255)]
    a, b = Field(41, 2, 2 if not flow else 1), Field(49, 3, 3 if not flow else 2)
    x, y = pixels()
    for f in range(FRAMES):
        t = f / FRAMES
        if flow:
            h = a.at(x + 1.5 * np.sin(TAU * (y / 16 - t)), y - 16 * t) * 0.55 + b.at(x, y - 32 * t) * 0.45
        else:
            h = a.at(x + 16 * t, y) * 0.55 + b.at(x - 16 * t, y + 16 * t) * 0.45
        v = np.select([h < 0.20, h < 0.33, h < 0.40, h < 0.46, h < 0.54, h < 0.60, h < 0.66, h < 0.80], [3, 2, 1, 0, 4, 3, 2, 3], 4)
        yield frame(v, palette, flow)


def slurry(flow):
    """Muddy stream with two layers of grains that drift at their own speed."""
    palette = [('#8a8784', 255), ('#a9a6a2', 255), ('#c1beba', 255), ('#d4d2ce', 255), ('#e9e7e3', 255), ('#ffffff', 255)]
    mud, silt = Field(54, 3, 3 if not flow else 2), Field(55, 5, 4 if not flow else 2)
    rnd = np.random.default_rng(52)
    grains = [(int(rnd.integers(16)), int(rnd.integers(16)), int(rnd.integers(6)), n < 15) for n in range(30)]
    x, y = pixels()
    for f in range(FRAMES):
        t = f / FRAMES
        if flow:
            v = mud.at(x, y - 16 * t) * 0.6 + silt.at(x, y - 32 * t) * 0.4
        else:
            v = mud.at(x - 16 * t, y) * 0.6 + silt.at(x - 16 * t, y + 16 * t) * 0.4
        index = levels(v, (0.34, 0.52, 0.70)) + 1
        for gx, gy, kind, slow in grains:
            step = f // 2 if slow else f
            px, py = (gx, gy + step) if flow else (gx + step, gy + round(math.sin(TAU * t + kind) * 1.2))
            px, py = px % 16, py % 16
            index[py, px] = 0 if kind < 3 else 5 if kind == 5 else 4
            if kind in (0, 5):
                index[(py + 1) % 16, px] = 0 if kind == 0 else 1
            if kind == 0:
                index[py, (px + 1) % 16] = 1
        yield frame(index, palette, flow)


KINDS = {'gas': (gas, 3), 'liquid': (liquid, 3), 'cryo': (cryo, 3), 'molten': (molten, 4), 'metal': (metal, 3), 'slurry': (slurry, 4)}


def build(g):
    for kind, (paint, speed) in KINDS.items():
        g.animated('fluid/%s_still' % kind, list(paint(False)), frametime=speed)
        g.animated('fluid/%s_flow' % kind, list(paint(True)), frametime=2)
