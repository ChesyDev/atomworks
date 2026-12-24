"""Painters for screens: frames, tiles, buttons, slots and small icons. Everything is drawn at one texture pixel per GUI pixel."""
import math

from .core import Canvas, hex_rgb, mix
from .materials import GLOW, brass, dark_steel, steel

INK = '#0e0f14'
LAB = '#161922'
LAB_SHADOW = '#0b0c11'
LAB_LINE = '#1e222d'
LAB_LIGHT = '#2a2f3c'
SLOT = '#363c4a'
WHITE = '#f6f8f4'

CATEGORIES = {
    'nonmetal': '#8fd66b', 'noble_gas': '#7fd9f2', 'alkali_metal': '#f2785c', 'alkaline_earth': '#f2b45c', 'metalloid': '#5cc9a7',
    'halogen': '#e8e05c', 'transition_metal': '#7c9ce8', 'post_transition': '#9bb3c4', 'lanthanide': '#e08cd0', 'actinide': '#b07cf0',
    'unknown': '#8a8f9c',
}


def cut_corners(c, size=1):
    """Clears the outer corners so a plate looks rounded."""
    for y in range(size):
        for x in range(size - y):
            for px, py in ((x, y), (c.w - 1 - x, y), (x, c.h - 1 - y), (c.w - 1 - x, c.h - 1 - y)):
                c.px[py, px] = 0
    return c


def border(c, ring, top, left, bottom, right):
    """One pixel ring at a distance from the edge. Top and left win at the shared corners."""
    x0, y0, x1, y1 = ring, ring, c.w - 1 - ring, c.h - 1 - ring
    for x in range(x0, x1 + 1):
        c.set(x, y1, bottom)
    for y in range(y0, y1 + 1):
        c.set(x1, y, right)
    for x in range(x0, x1 + 1):
        c.set(x, y0, top)
    for y in range(y0, y1):
        c.set(x0, y, left)
    return c


def frame(left=12, top=29, right=11, bottom=23, w=64, h=80):
    """Window frame: brushed steel with a brass rim around a sunken lab panel. The upper and lower bands hold the controls."""
    c = Canvas(w, h, INK)
    s, b = steel.shade, brass.shade
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            c.set(x, y, s(0))
    for x in range(1, w - 1):
        c.set(x, 1, s(3))
        c.set(x, 2, s(1))
        c.set(x, top - 7, s(-1))
        c.set(x, h - 2, s(-3))
        c.set(x, h - 3, s(-1))
        c.set(x, h - bottom + 3, s(1))
    for y in range(1, h - 1):
        c.set(1, y, s(2) if y < h - 2 else s(-2))
        c.set(w - 2, y, s(-2) if y > 1 else s(1))
        c.set(w - 3, y, s(-1) if 2 < y < h - 3 else c_hex(c, w - 3, y))
    x0, y0, x1, y1 = left - 5, top - 5, w - right + 3, h - bottom + 2
    for ring, (upper, side, lower, far) in enumerate(((s(-2), s(-2), s(1), s(1)), (b(2), b(1), b(-1), b(-2)), (INK, INK, INK, INK))):
        for x in range(x0 + ring, x1 - ring + 1):
            c.set(x, y0 + ring, upper)
            c.set(x, y1 - ring, lower)
        for y in range(y0 + ring + (0 if ring != 1 else 0), y1 - ring + 1):
            c.set(x0 + ring, y, side if y < y1 - ring else lower)
            c.set(x1 - ring, y, far if y > y0 + ring else upper)
    for y in range(y0 + 3, y1 - 2):
        for x in range(x0 + 3, x1 - 2):
            edge = min(x - x0 - 3, y - y0 - 3)
            c.set(x, y, LAB_SHADOW if edge < 1 else (mix(LAB_SHADOW, LAB, 0.5) if edge < 2 else LAB))
    return cut_corners(c, 2)


def c_hex(c, x, y):
    r, g, b, _ = c.get(x, y)
    return '#%02x%02x%02x' % (r, g, b)


def corner_plate(size=15):
    """Brass bracket with a bolt that sits on the corners of the frame, drawn for the upper left one."""
    c = Canvas(size, size)
    b = brass.shade
    for y in range(size):
        for x in range(size):
            if x + y < 2 or x + y > size - 1:
                continue
            edge = x + y == size - 1
            tone = 0
            if x + y == 2 or (x == 0 or y == 0):
                c.set(x, y, INK)
                continue
            if x == 1 or y == 1:
                tone = 2
            if edge:
                tone = -2
            c.set(x, y, b(tone))
    bolt(c, 3, 3, steel)
    return c


def bolt(c, x, y, material=steel):
    s = material.shade
    for dy, row in enumerate(('.ab.', 'acbd', 'bcbd', '.dd.')):
        for dx, ch in enumerate(row):
            if ch != '.':
                c.set(x + dx, y + dy, {'a': s(3), 'b': s(1), 'c': s(-3), 'd': s(-3)}[ch])


def nameplate(w=32, h=15):
    """Brass sign with a thin engraved line."""
    c = Canvas(w, h, INK)
    b = brass.shade
    c.rect(1, 1, w - 2, h - 2, b(0))
    border(c, 1, b(3), b(2), b(-2), b(-1))
    c.rect(2, 2, w - 4, 2, b(1))
    c.hline(2, h - 3, w - 4, b(-1))
    return cut_corners(c)


def field(w=32, h=15, focus=False):
    """Sunken text field in steel."""
    c = Canvas(w, h)
    s = steel.shade
    c.rect(0, 0, w, h, INK)
    c.rect(1, 1, w - 2, h - 2, '#12141b')
    c.hline(1, 1, w - 2, LAB_SHADOW)
    c.vline(1, 1, h - 2, LAB_SHADOW)
    c.hline(1, h - 1, w - 2, s(2))
    c.vline(w - 1, 1, h - 2, s(1))
    if focus:
        glow = GLOW['cyan']
        border(c, 1, glow[1], glow[1], glow[2], glow[1])
    return cut_corners(c)


def button(kind='normal', w=15, h=15):
    c = Canvas(w, h, INK)
    m = brass if kind == 'hover' else (dark_steel if kind == 'off' else steel)
    if kind == 'off':
        c.rect(1, 1, w - 2, h - 2, m.shade(-1))
        border(c, 1, m.shade(0), m.shade(0), m.shade(-2), m.shade(-2))
    elif kind == 'down':
        c.rect(1, 1, w - 2, h - 2, steel.shade(-1))
        border(c, 1, steel.shade(-3), steel.shade(-3), steel.shade(0), steel.shade(0))
    else:
        c.rect(1, 1, w - 2, h - 2, m.shade(0))
        border(c, 1, m.shade(3), m.shade(2), m.shade(-2), m.shade(-2))
        c.hline(2, h - 3, w - 4, m.shade(-1))
    return cut_corners(c)


def inset(w=24, h=24, fill='#11131a'):
    """Sunken panel for lists and drawings."""
    c = Canvas(w, h, fill)
    border(c, 0, LAB_SHADOW, LAB_SHADOW, LAB_LIGHT, LAB_LIGHT)
    border(c, 1, mix(fill, '#000000', 0.35), mix(fill, '#000000', 0.25), fill, fill)
    c.set(w - 1, 0, LAB)
    c.set(0, h - 1, LAB)
    return c


def row_plate(w=24, h=20, hover=False):
    """Flat raised plate behind one list row."""
    base = '#2b3040' if hover else '#1f232e'
    c = Canvas(w, h, base)
    border(c, 0, mix(base, '#ffffff', 0.14), mix(base, '#ffffff', 0.08), mix(base, '#000000', 0.35), mix(base, '#000000', 0.25))
    return cut_corners(c)


def slot(kind='normal', size=18):
    c = Canvas(size, size, SLOT)
    border(c, 0, '#14161d', '#14161d', '#59627a', '#59627a')
    c.set(size - 1, 0, SLOT)
    c.set(0, size - 1, SLOT)
    if kind == 'brass':
        b = brass.shade
        border(c, 0, b(-2), b(-2), b(1), b(1))
        c.rect(1, 1, size - 2, size - 2, '#3d372f')
    elif kind == 'chance':
        b = GLOW['cyan']
        border(c, 0, b[0], b[0], b[1], b[1])
        c.rect(1, 1, size - 2, size - 2, '#2c3f4c')
    return c


def tile(color, lit, w=24, h=24):
    """Element tile. Lit tiles look like back lit glass, dim ones like dark glass with a trace of the colour."""
    c = Canvas(w, h, INK)
    night = '#0f121b'
    if lit:
        rim = (mix(color, '#ffffff', 0.55), mix(color, '#ffffff', 0.18), mix(color, night, 0.30), mix(color, night, 0.15))
        body = lambda t: mix(color, night, 0.66 - 0.34 * t)
    else:
        rim = (mix('#3b4150', color, 0.16), mix('#333846', color, 0.14), mix('#1b1e27', color, 0.08), mix('#242833', color, 0.10))
        body = lambda t: mix(mix('#1b1e28', '#232733', t), color, 0.07)
    steps = 7
    for y in range(1, h - 1):
        if y < 6:
            t = (y - 1) / 5 * 0.42
        elif y >= h - 6:
            t = 0.58 + (y - (h - 6)) / 5 * 0.42
        else:
            t = 0.5
        t = math.floor(t * steps + 0.5) / steps
        c.hline(1, y, w - 2, body(t))
    border(c, 1, *rim)
    if lit:
        c.set(1, 1, '#ffffff')
        c.set(2, 1, mix(color, '#ffffff', 0.85))
        c.set(1, 2, mix(color, '#ffffff', 0.6))
        c.set(w - 2, h - 2, mix(color, night, 0.45))
    return cut_corners(c)


def ring(color, w=28, h=28, glow=None):
    """Selection ring that sits one pixel outside of a tile."""
    c = Canvas(w, h)
    border(c, 1, color, color, color, color)
    for i, alpha in ((0, 110), (2, 70)):
        for x in range(i, w - i):
            for y in (i, h - 1 - i):
                c.set(x, y, glow or color, alpha)
        for y in range(i, h - i):
            for x in (i, w - 1 - i):
                c.set(x, y, glow or color, alpha)
    return cut_corners(c)


GEM = [
    '....ooooo....',
    '..oorrrrroo..',
    '.orr22222rro.',
    '.or2344432so.',
    'or234544321so',
    'or245543321so',
    'or234433321so',
    'or233333211so',
    'or123332211so',
    '.os12222110o.',
    '.oss11111sso.',
    '..oosssssoo..',
    '....ooooo....',
]


def gem(color, active):
    """Round lens for one category. The active one sits in a brass ring."""
    night = '#11131b'
    ring_light, ring_dark = (brass.shade(2), brass.shade(-1)) if active else (steel.shade(1), steel.shade(-2))
    dim = 0.0 if active else 0.22
    shade = lambda k: mix(k, night, dim)
    return Canvas(13, 13).stamp(GEM, 0, 0, {
        'o': INK, 'r': ring_light, 's': ring_dark, '0': shade(mix(color, night, 0.62)), '1': shade(mix(color, night, 0.42)),
        '2': shade(mix(color, night, 0.2)), '3': shade(color), '4': shade(mix(color, '#ffffff', 0.45)), '5': '#ffffff'})


def tube_cap(right=False):
    """Brass end piece of the progress tube."""
    c = Canvas(7, 15, INK)
    tones = (3, 2, 2, 1, 1, 0, 0, 0, -1, -1, -1, -2, -2)
    for y, tone in enumerate(tones):
        for x in range(1, 7):
            c.set(x, y + 1, brass.shade(tone + (1 if x == 1 else (-1 if x == 5 else 0))))
    c.vline(6, 0, 15, INK)
    c.px[0, 6] = c.px[14, 6] = 0
    cut_corners(c)
    if right:
        c.flip_x()
    return c


def tube_glass(w=8):
    """Empty glass between the caps, see tube_fluid for the contents."""
    c = Canvas(w, 15)
    c.rect(0, 2, w, 11, '#10131a')
    c.hline(0, 1, w, INK)
    c.hline(0, 13, w, INK)
    c.hline(0, 2, w, '#3f5563')
    c.hline(0, 12, w, '#24303a')
    return c


def tube_fluid(shades, w=8):
    c = Canvas(w, 9)
    for y, k in enumerate((4, 3, 3, 2, 2, 2, 2, 1, 1)):
        c.hline(0, y, w, shades[k])
    return c


def tube_shine(w=8):
    c = Canvas(w, 9)
    for x in range(w):
        c.set(x, 1, '#ffffff', 90)
        c.set(x, 2, '#ffffff', 40)
    return c


def shine(w=64, h=64):
    """Soft light from below for large tiles, white with alpha in eight steps."""
    c = Canvas(w, h)
    for y in range(h):
        for x in range(w):
            dx, dy = (x + 0.5 - w / 2) / (w / 2), (h - y - 0.5) / h
            value = max(0.0, 1 - math.hypot(dx * 0.9, dy * 1.15))
            step = math.floor(value * 8) / 8
            if step > 0:
                c.set(x, y, '#ffffff', int(150 * step ** 1.3))
    return c


def disc_glow(size=48):
    """Round glow in steps, used behind the atom."""
    c = Canvas(size, size)
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - size / 2, y + 0.5 - size / 2) / (size / 2)
            step = math.floor(max(0.0, 1 - d) * 7) / 7
            if step > 0:
                c.set(x, y, '#ffffff', int(120 * step ** 1.4))
    return c


def thumb(w=5, h=12):
    c = Canvas(w, h, INK)
    b = brass.shade
    c.rect(1, 1, w - 2, h - 2, b(0))
    c.vline(1, 1, h - 2, b(2))
    c.vline(w - 2, 1, h - 2, b(-2))
    c.hline(1, 1, w - 2, b(3))
    c.hline(1, h - 2, w - 2, b(-2))
    return c


def track(w=5, h=12):
    c = Canvas(w, h, '#0d0e13')
    c.vline(w - 1, 0, h, LAB_LIGHT)
    return c


def hexes(value):
    return hex_rgb(value)
