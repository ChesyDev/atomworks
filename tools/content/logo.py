"""Mod icon and README banner, drawn pixel by pixel at a low resolution and enlarged without smoothing."""
import io
import math

import numpy as np
from PIL import Image, ImageChops, ImageFilter

from art.core import Canvas, hex_rgb, mix
from art.materials import GLOW, brass, dark_steel, steel
from gen.generator import ELEMENT, ELEMENTS, ROOT, write_atomic

CYAN = GLOW['cyan']
ELECTRIC = [*CYAN[:2], '#1792b8', *CYAN[2:]]
PROTON = ['#6e1b12', '#b83716', '#ee6a1c', '#ffa63c', '#ffe08a']
DRAFT = ['#0b1a33', '#122a4d', '#163259', '#1a3a66', '#1f4a80', '#2a5f9e', '#ffffff']
SPARK = ['#c8761a', '#f2a62e', '#ffd34f', '#fff0a0', '#ffffff']
NEUTRON = ['#3a4454', '#66758a', '#9fb0c0', '#d3dfe6', '#ffffff']


def grid(c, cx, cy):
    yy, xx = np.mgrid[0:c.h, 0:c.w]
    return xx + 0.5 - cx, yy + 0.5 - cy


def fill(c, mask, color):
    c.px[mask] = (*hex_rgb(color), 255)


def lay(c, mask, color, alpha):
    old = c.px[mask][:, :3].astype(float)
    c.px[mask, :3] = np.clip(old * (1 - alpha) + np.array(hex_rgb(color)) * alpha + 0.5, 0, 255).astype(np.uint8)


def moved(mask, dx, dy):
    out = np.zeros_like(mask)
    h, w = mask.shape
    out[max(0, dy):h + min(0, dy), max(0, dx):w + min(0, dx)] = mask[max(0, -dy):h - max(0, dy), max(0, -dx):w - max(0, dx)]
    return out


def gear(c, cx, cy, tip, root, hole, teeth=8, shadow=2):
    dx, dy = grid(c, cx, cy)
    r = np.hypot(dx, dy)
    step = 2 * math.pi / teeth
    turn = (np.arctan2(dy, dx) + math.pi / 2 + step / 2) % step - step / 2
    side = np.abs(r * np.sin(turn))
    wide = root * math.sin(step / 2) * 0.62
    tooth = (r < tip) & (r > root - 1.5) & (side < wide - (r - root) * 0.28)
    solid = (r < root) | tooth
    ring = solid & (r >= hole)
    lay(c, moved(solid, shadow, shadow + 1) & ~solid, '#07080c', 0.55)
    ix = np.full(ring.shape, 4.0)
    ix += np.where(dx + dy < -root * 0.35, 1, 0) - np.where(dx + dy > root * 0.6, 1, 0)
    middle = (root + hole) / 2 + 0.3
    groove = np.abs(r - middle) < max(0.55, root * 0.035)
    ix = np.where(groove, np.where(dx + dy < 0, 2, 3), ix)
    up, down = ~(moved(solid, 0, 1) & moved(solid, 1, 0)), ~(moved(solid, 0, -1) & moved(solid, -1, 0))
    ix = np.where(down, 2, ix)
    ix = np.where(up, 6, ix)
    inner = (r < hole + 1.25)
    ix = np.where(inner, np.where(dx + dy < 0, 2, 6), ix)
    for i, color in enumerate(brass.ramp):
        fill(c, ring & (np.clip(ix, 0, 7).astype(int) == i), color)
    outline = (moved(solid, 1, 0) | moved(solid, -1, 0) | moved(solid, 0, 1) | moved(solid, 0, -1)) & ~solid
    fill(c, outline, brass.ramp[0])
    fill(c, r < hole, '#120d16')
    fill(c, (r < hole) & (r > hole - 1.2) & (dx + dy > 0), '#2b1f2b')


def ball(c, cx, cy, radius, shades, outline=None):
    dx, dy = grid(c, cx, cy)
    r = np.hypot(dx, dy)
    body = r < radius
    if outline:
        fill(c, (r < radius + 0.95) & ~body, outline)
    light = (-(dx + dy) / 1.414 / radius + 1) / 2
    for i, color in enumerate(shades):
        fill(c, body & (np.floor(np.clip(light * 1.12 - 0.02, 0, 0.999) * len(shades)).astype(int) == i), color)


def nucleus(c, cx, cy, size):
    """Two neutrons and two protons, the core of a helium atom."""
    for angle, shades, outline in ((-62, NEUTRON, '#1a1622'), (118, NEUTRON, '#1a1622'), (208, PROTON, '#43120e'), (28, PROTON, '#43120e')):
        a = math.radians(angle)
        ball(c, cx + size * 0.55 * math.cos(a), cy + size * 0.55 * math.sin(a), size * 0.49, shades, outline)


class Orbit:
    """Ellipse with an electron. For every pixel it knows the distance to the line and the place along it."""

    def __init__(self, c, cx, cy, a, b, tilt, spot, line, way=1, tones=ELECTRIC):
        self.tones = tones
        self.line, self.spot, self.way = line, math.radians(spot), way
        tilt = math.radians(tilt)
        t = np.linspace(0, 2 * math.pi, 3000, endpoint=False)
        x = cx + a * np.cos(t) * math.cos(tilt) - b * np.sin(t) * math.sin(tilt)
        y = cy + a * np.cos(t) * math.sin(tilt) + b * np.sin(t) * math.cos(tilt)
        self.near, self.where = np.full((c.h, c.w), 99.0), np.zeros((c.h, c.w))
        xs, ys = np.arange(c.w) + 0.5, np.arange(c.h) + 0.5
        reach = line + 3
        for xx, yy, tt in zip(x, y, t):
            x0, x1 = max(0, int(xx - reach)), min(c.w, int(xx + reach) + 1)
            y0, y1 = max(0, int(yy - reach)), min(c.h, int(yy + reach) + 1)
            d = np.hypot(xs[None, x0:x1] - xx, ys[y0:y1, None] - yy)
            box = self.near[y0:y1, x0:x1]
            closer = d < box
            box[closer] = d[closer]
            self.where[y0:y1, x0:x1][closer] = tt
        i = int(np.argmin(np.abs(t - self.spot % (2 * math.pi))))
        self.x, self.y = x[i], y[i]

    def draw(self, c, only=None, edge=None):
        """Only is a mask for a part of the line. Edge is a dark color that separates the line from what is behind it."""
        only = np.ones((c.h, c.w), dtype=bool) if only is None else only
        behind = (self.way * (self.spot - self.where) % (2 * math.pi)) / (2 * math.pi)
        if edge:
            fill(c, only & (self.near < self.line + 1.05), edge)
        else:
            lay(c, only & (self.near >= self.line) & (self.near < self.line + 1.7), self.tones[1], 0.30)
        for low, color in ((0.0, self.tones[1]), (0.22, self.tones[2]), (0.44, self.tones[3]), (0.68, self.tones[4]), (0.88, self.tones[5])):
            fill(c, only & (self.near < self.line) & (1 - behind * 1.35 >= low - 0.35 * (low == 0)), color)

    def electron(self, c, radius):
        dx, dy = grid(c, round(self.x), round(self.y))
        r = np.hypot(dx, dy)
        lay(c, r < radius * 2.2, self.tones[3], 0.32)
        lay(c, r < radius * 1.55, self.tones[4], 0.5)
        fill(c, r < radius, self.tones[5])
        fill(c, r < radius * 0.72, self.tones[6])


def atom(c, cx, cy, size, teeth=8, line=0.95, tones=ELECTRIC, sparks=None):
    """Size is half the length of an orbit. One orbit passes in front of the cog, the others go behind it."""
    orbits = [Orbit(c, cx, cy, size, size * 0.38, tilt, spot, line, way, tones) for tilt, spot, way in ((90, 200, 1), (30, 12, -1), (150, 330, 1))]
    for o in orbits:
        o.draw(c)
    gear(c, cx, cy, size * 0.66, size * 0.52, size * 0.31, teeth, max(1, round(size * 0.05)))
    nucleus(c, cx, cy, size * 0.265)
    front = orbits[1]
    part = (front.where > 0) & (front.where < math.pi)
    dx, dy = grid(c, cx, cy)
    front.draw(c, part & (np.hypot(dx, dy) < size * 0.70), '#1c1420')
    for o in orbits:
        if sparks:
            ball(c, round(o.x), round(o.y), line * 2.6, sparks, tones[0])
        else:
            o.electron(c, line * 2.5)


def blueprint(size):
    """Round blue drawing board with grid lines, brighter in the middle. Transparent outside, smooth at the rim."""
    yy, xx = (np.mgrid[0:size, 0:size] + 0.5) / size - 0.5
    r = np.hypot(xx, yy) / 0.492
    color = np.zeros((size, size, 3))
    for i, (inner, outer) in enumerate(zip((94, 166, 224), (36, 92, 148))):
        color[..., i] = inner + (outer - inner) * np.clip(r, 0, 1) ** 2.6
    for at, half, share in ((-0.25, 0.018, 0.5), (0.25, 0.007, 0.3), (0, 0.005, 0.3)):
        for axis in (xx, yy):
            color += (np.array((140, 212, 255)) - color) * (share * (np.abs(axis - at) < half))[..., None]
    color += (255 - color) * np.clip((r - 0.965) * size * 0.492 + 0.5, 0, 1)[..., None]
    alpha = np.clip((1 - r) * size * 0.492 + 0.5, 0, 1) * 255
    return Image.fromarray(np.dstack([color, alpha]).round().astype(np.uint8), 'RGBA')


def icon(size=64, scale=8):
    """The atom as a sticker with a white edge on a blueprint, the usual look of Create addons."""
    c = Canvas(size, size)
    atom(c, size / 2, size / 2, 24.4, line=1.0, tones=DRAFT, sparks=SPARK)
    solid = c.px[..., 3] > 0
    rim = solid.copy()
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        rim |= moved(solid, dx, dy)
    fill(c, rim & ~solid, '#f4f8fb')
    sticker = c.image().resize((size * scale,) * 2, Image.NEAREST)
    shadow = Image.new('RGBA', sticker.size, '#0c2c52')
    shadow.putalpha(sticker.getchannel('A').filter(ImageFilter.GaussianBlur(scale)).point(lambda a: a * 0.55))
    board = blueprint(size * scale)
    board.paste(shadow.convert('RGB'), (0, scale), ImageChops.multiply(shadow.getchannel('A'), ImageChops.offset(board.getchannel('A'), 0, -scale)))
    board.putalpha(blueprint(size * scale).getchannel('A'))
    board.alpha_composite(sticker)
    return board


CATEGORY = {
    'nonmetal': '#8fd66b', 'noble_gas': '#7fd9f2', 'alkali_metal': '#f2785c', 'alkaline_earth': '#f2b45c', 'metalloid': '#5cc9a7', 'halogen': '#e8e05c',
    'transition_metal': '#7c9ce8', 'post_transition': '#9bb3c4', 'lanthanide': '#e08cd0', 'actinide': '#b07cf0', 'unknown': '#8a8f9c',
}
SMALL = {
    'C': ['.#####.', '#######', '##...##', '##.....', '##.....', '##.....', '##...##', '#######', '.#####.'],
    'R': ['######.', '#######', '##...##', '##...##', '######.', '#####..', '##.##..', '##..##.', '##...##'],
    'E': ['#######', '#######', '##.....', '##.....', '#####..', '##.....', '##.....', '#######', '#######'],
    'A': ['.#####.', '#######', '##...##', '##...##', '#######', '#######', '##...##', '##...##', '##...##'],
    'T': ['######', '######', '..##..', '..##..', '..##..', '..##..', '..##..', '..##..', '..##..'],
    ':': ['..', '##', '##', '..', '..', '..', '##', '##', '..'],
}
TALL, THICK = 31, 6


def letter(name):
    """Letter with cut corners as a mask, 31 pixels tall."""
    w = {'A': 18, 'T': 16, 'O': 18, 'M': 21, 'W': 23, 'R': 18, 'K': 18, 'S': 17}[name]
    h, t = TALL, THICK
    y, x = np.mgrid[0:h, 0:w]
    r, b = w - 1 - x, h - 1 - y
    cut = lambda u, v, k: u + v >= k
    slab = lambda y0, y1: (y >= y0) & (y < y1)
    left, right = x < t, r < t
    if name == 'O':
        body = cut(x, y, 4) & cut(r, y, 4) & cut(x, b, 4) & cut(r, b, 4)
        hole = (x >= t) & (r >= t) & (y >= t) & (b >= t) & cut(x - t, y - t, 1) & cut(r - t, y - t, 1) & cut(x - t, b - t, 1) & cut(r - t, b - t, 1)
        return body & ~hole
    if name == 'A':
        body = cut(x, y, 5) & cut(r, y, 5)
        return body & (left | right | slab(0, t) | slab(15, 15 + t - 1))
    if name == 'T':
        middle = (x >= (w - t) // 2) & (x < (w + t) // 2)
        return slab(0, t) | middle
    if name == 'M':
        dip = 15 - np.abs(x - (w - 1) / 2) * 2
        return cut(x, y, 2) & cut(r, y, 2) & (left | right | ((y >= dip - 7.5) & (y < dip + 1.5) & (y >= 0)))
    if name == 'W':
        rise = 16 - np.abs(x - (w - 1) / 2) * 2
        return cut(x, b, 3) & cut(r, b, 3) & (left | right | ((b >= rise - 7.5) & (b < rise + 2.0) & (b >= 0)))
    if name == 'R':
        bowl = (y < 18) & cut(r, y, 4) & cut(r, 17 - y, 4) & (slab(0, t) | slab(12, 18) | right)
        leg = slab(18, h) & (np.abs(x - (9.5 + (y - 18) * 0.42)) < t / 2 + 0.6)
        return left | bowl | leg
    if name == 'K':
        arm = np.abs(y - 15.0)
        return left | ((np.abs(x - (6.8 + arm * 0.62)) < t / 2 + 0.7) & (x >= t))
    body = cut(x, y, 4) & cut(r, y, 4) & cut(x, b, 4) & cut(r, b, 4)
    upper, lower = left & slab(0, 16), right & slab(14, h)
    bars = slab(0, t) | slab(13, 13 + t - 1) | slab(h - t, h)
    ends = (right & slab(0, 9)) | (left & slab(h - 9, h))
    return body & (upper | lower | bars | ends) & ~((x < 2) & slab(16, h - 9)) & ~((r < 2) & slab(9, 14))


def title(c, x, y, text, gap=2, depth=3):
    masks, at = np.zeros((c.h, c.w), dtype=bool), x
    for ch in text:
        m = letter(ch)
        masks[y:y + m.shape[0], at:at + m.shape[1]] |= m
        at += m.shape[1] + gap
    solid = masks.copy()
    for i in range(1, depth + 1):
        solid |= moved(masks, 0, i) | moved(masks, 1, i)
    rim = solid.copy()
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            rim |= moved(solid, dx, dy)
    lay(c, moved(rim, 2, 4) & ~rim, '#05060a', 0.5)
    fill(c, rim, '#0d0a10')
    fill(c, solid, brass.ramp[1])
    fill(c, solid & ~moved(solid, 0, -1), brass.ramp[0])
    row = np.mgrid[0:c.h, 0:c.w][0] - y
    tone = np.select([row < 6, row < 13, row < 15, row < 21, row < 27], [6, 5, 6, 3, 4], 5)
    tone = np.where(masks & ~moved(masks, 0, -1), 2, tone)
    tone = np.where(masks & ~moved(masks, -1, 0), np.minimum(tone, 3), tone)
    tone = np.where(masks & ~moved(masks, 1, 0), 6, tone)
    tone = np.where(masks & ~moved(masks, 0, 1), 7, tone)
    for i, color in enumerate(brass.ramp):
        fill(c, masks & (tone == i), color)
    return at - gap


def small_title(c, x, y, text, gap=2):
    for ch in text:
        art = np.array([[p == '#' for p in row] for row in SMALL[ch]])
        mask = np.zeros((c.h, c.w), dtype=bool)
        mask[y:y + art.shape[0], x:x + art.shape[1]] = art
        rim = mask | moved(mask, 1, 0) | moved(mask, -1, 0) | moved(mask, 0, 1) | moved(mask, 0, -1) | moved(mask, 1, 1) | moved(mask, 0, 2) | moved(mask, 1, 2)
        fill(c, rim & ~mask, '#0d0a10')
        row = np.mgrid[0:c.h, 0:c.w][0] - y
        for low, high, color in ((0, 3, steel.ramp[7]), (3, 6, steel.ramp[6]), (6, 9, steel.ramp[5])):
            fill(c, mask & (row >= low) & (row < high), color)
        x += art.shape[1] + gap
    return x


def table_spot(number):
    """Column and row in the periodic table, the f block has the rows 7.5 and 8.5."""
    if 57 <= number <= 70:
        return number - 57 + 2, 7.4
    if 89 <= number <= 102:
        return number - 89 + 2, 8.4
    for row, start in enumerate((1, 3, 11, 19, 37, 55, 87)):
        end = (2, 10, 18, 36, 54, 86, 118)[row]
        if start <= number <= end:
            place = number - start
            length = end - start + 1
            column = place if place < 2 and (length > 2 or place == 0) else 17 - (end - number)
            return column, row
    raise ValueError(number)


def backdrop(w, h):
    c = plate_field(w, h)
    for e in ELEMENTS:
        column, row = table_spot(e['number'])
        x, y = 16 + column * 16, int(13 + row * 14)
        color = CATEGORY[e['category']]
        box = np.zeros((h, w), dtype=bool)
        box[y:y + 13, x:x + 15] = True
        lay(c, box, color, 0.10)
        edge = box & ~(moved(box, 1, 0) & moved(box, 0, 1))
        lay(c, edge, color, 0.13)
    return c


def plate_field(w, h, cut=5):
    c = Canvas(w, h)
    yy, xx = np.mgrid[0:h, 0:w]
    near = np.minimum(xx, w - 1 - xx) + np.minimum(yy, h - 1 - yy)
    shape = near >= cut
    ramp = dark_steel.ramp
    fill(c, shape, '#0d0e13')
    r = np.hypot((xx - 62) * 0.75, yy - h / 2) + ((xx + yy) % 2) * 1.5
    for reach, color in ((999, '#14161d'), (104, '#161b24'), (82, '#17212c'), (62, '#182a37'), (44, '#1a3443')):
        fill(c, shape & (r < reach), color)
    ring = np.minimum(np.minimum(np.minimum(xx, w - 1 - xx), np.minimum(yy, h - 1 - yy)), (near - cut + 1) / 1.414)
    upper = xx * h / w + yy < h - 1
    fill(c, shape & (ring < 1), '#0d0e13')
    fill(c, shape & (ring >= 1) & (ring < 4), ramp[3])
    fill(c, shape & (ring >= 1) & (ring < 2) & upper, ramp[6])
    fill(c, shape & (ring >= 1) & (ring < 2) & ~upper, ramp[1])
    fill(c, shape & (ring >= 4) & (ring < 5), ramp[0])
    return c


def tube(c, x, y, w, color):
    """Lit gas lamp seen from the side."""
    glow = np.zeros((c.h, c.w), dtype=bool)
    glow[y - 2:y + 9, x + 2:x + w - 2] = True
    lay(c, glow, color, 0.18)
    lay(c, moved(glow, 0, 1) & moved(glow, 0, -1), color, 0.18)
    c.rect(x + 3, y + 1, w - 6, 5, color)
    c.rect(x + 3, y + 2, w - 6, 2, mix(color, '#ffffff', 0.65))
    c.rect(x + 3, y + 5, w - 6, 1, mix(color, '#201020', 0.25))
    for px in (x, x + w - 4):
        c.rect(px, y, 4, 7, steel.ramp[4])
        c.rect(px, y, 4, 1, steel.ramp[7])
        c.rect(px, y + 6, 4, 1, steel.ramp[1])
        c.rect(px + 3, y + 1, 1, 5, steel.ramp[2])


def banner():
    c = backdrop(320, 160)
    atom(c, 62, 79, 53, line=1.5)
    left = 120
    small_title(c, left + 1, 41, 'CREATE:')
    right = title(c, left, 57, 'ATOMWORKS')
    gases = ('helium', 'neon', 'argon', 'krypton', 'xenon')
    step = (right - left + 6) / len(gases)
    for i, gas in enumerate(gases):
        tube(c, round(left + i * step), 105, round(step) - 6, ELEMENT[gas]['color'])
    return c


def png(image):
    buffer = io.BytesIO()
    image.save(buffer, 'PNG', optimize=True)
    return buffer.getvalue()


def build(g):
    write_atomic(ROOT / 'common/src/main/resources/atomworks.png', png(icon()))
    write_atomic(ROOT / 'docs/banner.png', png(banner().image().resize((1280, 640), Image.NEAREST)))
