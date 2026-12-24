import math
import numpy as np
from PIL import Image


def hex_rgb(value):
    value = value.lstrip('#')
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def rgb_hex(rgb):
    return '#%02x%02x%02x' % tuple(int(round(max(0, min(255, c)))) for c in rgb)


def _to_linear(c):
    c = c / 255.0
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def _to_srgb(c):
    c = max(0.0, min(1.0, c))
    return 255.0 * (12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055)


def oklch(value):
    r, g, b = (_to_linear(c) for c in hex_rgb(value))
    l = (0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b) ** (1 / 3)
    m = (0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b) ** (1 / 3)
    s = (0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b) ** (1 / 3)
    lightness = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
    a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
    bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
    return lightness, math.hypot(a, bb), math.degrees(math.atan2(bb, a)) % 360


def from_oklch(lightness, chroma, hue):
    lightness = max(0.0, min(1.0, lightness))
    for _ in range(24):
        a = chroma * math.cos(math.radians(hue))
        bb = chroma * math.sin(math.radians(hue))
        l = (lightness + 0.3963377774 * a + 0.2158037573 * bb) ** 3
        m = (lightness - 0.1055613458 * a - 0.0638541728 * bb) ** 3
        s = (lightness - 0.0894841775 * a - 1.2914855480 * bb) ** 3
        r = 4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s
        g = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s
        b = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
        if min(r, g, b) >= -0.002 and max(r, g, b) <= 1.002:
            break
        chroma *= 0.92
    return rgb_hex((_to_srgb(r), _to_srgb(g), _to_srgb(b)))


def _toward(hue, target, amount):
    delta = (target - hue + 540) % 360 - 180
    return hue + max(-amount, min(amount, delta))


def ramp(base, steps=7, contrast=1.0, cool=22, warm=16, chroma=1.0, mid=3):
    """Hue shifted ramp from dark to light. Shadows lean to indigo, highlights lean to warm yellow."""
    lightness, c, hue = oklch(base)
    c *= chroma
    result = []
    for i in range(steps):
        t = (i - mid) / max(mid, steps - 1 - mid)
        if t < 0:
            target = max(0.14, lightness * 0.42)
            l = lightness + (lightness - target) * t * contrast
            h = _toward(hue, 285, cool * -t)
            ch = c * (1 + 0.10 * t) + 0.012 * -t
        else:
            target = min(0.985, lightness + (1 - lightness) * 0.80)
            l = lightness + (target - lightness) * t * contrast
            h = _toward(hue, 95, warm * t)
            ch = c * (1 - 0.55 * t)
        result.append(from_oklch(l, ch, h))
    return result


def mix(a, b, t):
    ra, rb = hex_rgb(a), hex_rgb(b)
    return rgb_hex(tuple(x + (y - x) * t for x, y in zip(ra, rb)))


def mix_lab(a, b, t):
    """Mix that keeps the lightness steps even for the eye."""
    points = []
    for value in (a, b):
        light, chroma, hue = oklch(value)
        points.append((light, chroma * math.cos(math.radians(hue)), chroma * math.sin(math.radians(hue))))
    light, x, y = (p + (q - p) * t for p, q in zip(*points))
    return from_oklch(light, math.hypot(x, y), math.degrees(math.atan2(y, x)) % 360)


def relight(value, light):
    """Same color with another lightness."""
    _, chroma, hue = oklch(value)
    return from_oklch(light, chroma, hue)


class Canvas:
    def __init__(self, w, h, fill=None):
        self.w, self.h = w, h
        self.px = np.zeros((h, w, 4), dtype=np.uint8)
        if fill:
            self.rect(0, 0, w, h, fill)

    def set(self, x, y, color, alpha=255):
        if color is None or not (0 <= x < self.w and 0 <= y < self.h):
            return
        self.px[int(y), int(x)] = (*hex_rgb(color), alpha)

    def get(self, x, y):
        return self.px[y, x]

    def blend(self, x, y, color, alpha):
        if not (0 <= x < self.w and 0 <= y < self.h):
            return
        old = self.px[y, x]
        if old[3] == 0:
            self.px[y, x] = (*hex_rgb(color), int(alpha * 255))
            return
        new = np.array(hex_rgb(color), dtype=float)
        self.px[y, x, :3] = np.clip(old[:3] * (1 - alpha) + new * alpha, 0, 255)

    def rect(self, x, y, w, h, color, alpha=255):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.set(xx, yy, color, alpha)

    def frame(self, x, y, w, h, color):
        for xx in range(x, x + w):
            self.set(xx, y, color)
            self.set(xx, y + h - 1, color)
        for yy in range(y, y + h):
            self.set(x, yy, color)
            self.set(x + w - 1, yy, color)

    def hline(self, x, y, w, color):
        self.rect(x, y, w, 1, color)

    def vline(self, x, y, h, color):
        self.rect(x, y, 1, h, color)

    def paste(self, other, x, y):
        for yy in range(other.h):
            for xx in range(other.w):
                if 0 <= x + xx < self.w and 0 <= y + yy < self.h and other.px[yy, xx, 3] > 0:
                    self.px[y + yy, x + xx] = other.px[yy, xx]
        return self

    def stamp(self, art, x, y, colors):
        """Draws ascii art. Characters are looked up in colors, dots and spaces are skipped."""
        for yy, row in enumerate(art):
            for xx, ch in enumerate(row):
                if ch in '. ':
                    continue
                color = colors[ch] if ch in colors else None
                if color is None:
                    raise KeyError('no color for %r' % ch)
                if isinstance(color, tuple):
                    self.set(x + xx, y + yy, color[0], color[1])
                else:
                    self.set(x + xx, y + yy, color)
        return self

    def tint(self, factor):
        rgb = self.px[..., :3].astype(float) * factor
        self.px[..., :3] = np.clip(rgb, 0, 255)
        return self

    def copy(self):
        other = Canvas(self.w, self.h)
        other.px = self.px.copy()
        return other

    def flip_x(self):
        self.px = self.px[:, ::-1].copy()
        return self

    def image(self):
        return Image.fromarray(self.px, 'RGBA')

    def save(self, path):
        path.parent.mkdir(parents=True, exist_ok=True)
        self.image().save(path, optimize=True)


def sprite(art, colors, w=16, h=16, ox=0, oy=0):
    return Canvas(w, h).stamp(art, ox, oy, colors)


def ramp_colors(shades, extra=None):
    colors = {str(i): c for i, c in enumerate(shades)}
    if extra:
        colors.update(extra)
    return colors


def contact_sheet(items, path, columns=16, scale=6, pad=4, bg=(58, 61, 70), labels=False):
    if not items:
        return
    cell = max(max(c.w, c.h) for _, c in items) * scale + pad * 2
    label = 11 if labels else 0
    rows = (len(items) + columns - 1) // columns
    sheet = Image.new('RGBA', (columns * cell, rows * (cell + label)), bg + (255,))
    from PIL import ImageDraw
    draw = ImageDraw.Draw(sheet)
    for i, (name, canvas) in enumerate(items):
        x, y = (i % columns) * cell, (i // columns) * (cell + label)
        img = canvas.image().resize((canvas.w * scale, canvas.h * scale), Image.NEAREST)
        sheet.alpha_composite(img, (x + pad, y + pad))
        if labels:
            draw.text((x + 2, y + cell - 2), name[:cell // 6], fill=(230, 230, 230, 255))
    sheet.convert('RGB').save(path)
