#!/usr/bin/env python3
"""Compares 16x16 textures with limits measured from Minecraft and popular tech mods. See SKILL.md."""
import argparse
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

LIMITS = {
    'item': {'colors': (4, 18), 'range': 0.62, 'step': 0.17, 'coverage': (0.12, 0.68), 'dark': 0.16},
    'gear': {'colors': (4, 20), 'range': 0.78, 'step': 0.22, 'coverage': (0.18, 0.68), 'dark': 0.18},
    'metal': {'colors': (4, 14), 'range': 0.48, 'step': 0.11},
    'crystal': {'colors': (4, 9), 'range': 0.40, 'step': 0.10},
    'ore': {'colors': (4, 24), 'range': 0.46, 'step': 0.105, 'coverage': (0.18, 0.38)},
    'tile': {'colors': (3, 14), 'range': 0.30, 'step': 0.065},
    'casing': {'colors': (3, 18), 'range': 0.50, 'step': 0.085},
}
# Neutral stand-in for stone, close to it in lightness.
STONE = np.array([(116, 116, 116), (127, 127, 127), (137, 137, 137), (104, 104, 104)], np.uint8)


def oklab(rgb):
    c = np.asarray(rgb, float) / 255
    c = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
    m1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
    m2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])
    return np.cbrt(c @ m1.T) @ m2.T


def stone():
    pick = np.random.default_rng(7).choice(4, (8, 6), p=(0.25, 0.4, 0.25, 0.1))
    return STONE[np.repeat(np.repeat(pick, 2, 0), 3, 1)[:16, :16]]


def load(path, kind):
    a = np.asarray(Image.open(path).convert('RGBA'))[:16, :16].astype(int)
    coverage = float((a[..., 3] > 0).mean())
    if kind in ('ore', 'item', 'gear'):
        alpha = a[..., 3:] / 255
        rgb = (a[..., :3] * alpha + (stone() if kind == 'ore' else 139) * (1 - alpha)).round().astype(np.uint8)
    else:
        rgb = a[..., :3].astype(np.uint8)
    return rgb, coverage, a[..., 3] > 127


def measure(rgb, kind, alpha):
    lab = oklab(rgb)
    light = lab[..., 0]
    if kind in ('item', 'gear'):
        pad = np.pad(alpha, 1)
        inner = alpha & pad[:-2, 1:-1] & pad[2:, 1:-1] & pad[1:-1, :-2] & pad[1:-1, 2:]
        steps = []
        for axis in (0, 1):
            both = inner & np.roll(inner, -1, axis)
            steps.append(np.linalg.norm(lab - np.roll(lab, -1, axis), axis=-1)[both].mean() if both.any() else 0)
        inside = light[inner] if inner.any() else light[alpha]
        return {'colors': len(np.unique(rgb[alpha], axis=0)), 'range': float(np.percentile(inside, 95) - np.percentile(inside, 5)), 'step': float(np.mean(steps)),
                'dark': float(light[alpha & ~inner].min() / max(0.01, np.median(inside)))}
    steps = [np.linalg.norm(lab - np.roll(lab, -1, axis), axis=-1).mean() for axis in (0, 1)]
    return {'colors': len(np.unique(rgb.reshape(-1, 3), axis=0)), 'range': float(np.percentile(light, 95) - np.percentile(light, 5)), 'step': float(np.mean(steps))}


def problems(values, coverage, limits):
    result = []
    low, high = limits['colors']
    if not low <= values['colors'] <= high:
        result.append('%d colours, wanted %d to %d' % (values['colors'], low, high))
    for key in ('range', 'step'):
        if values[key] > limits[key]:
            result.append('%s %.3f, limit %.3f' % (key, values[key], limits[key]))
    if 'dark' in limits and values['dark'] < limits['dark']:
        result.append('outline almost black')
    if 'coverage' in limits and not limits['coverage'][0] <= coverage <= limits['coverage'][1]:
        result.append('covers %d %%, wanted %d to %d' % (coverage * 100, limits['coverage'][0] * 100, limits['coverage'][1] * 100))
    return result


def sheet(items, path, tiles=3, columns=10, scale=3):
    size = 48 * scale
    rows = -(-len(items) // columns)
    image = Image.new('RGB', (columns * (size + 10) + 10, rows * (size + 24) + 10), (46, 50, 58))
    draw = ImageDraw.Draw(image)
    for i, (name, rgb) in enumerate(items):
        x, y = 10 + (i % columns) * (size + 10), 10 + (i // columns) * (size + 24)
        image.paste(Image.fromarray(np.tile(rgb, (tiles, tiles, 1))).resize((size, size), Image.NEAREST), (x, y))
        draw.text((x, y + size + 2), name, fill=(220, 224, 230))
    image.save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('kind', choices=LIMITS)
    parser.add_argument('files', nargs='+')
    parser.add_argument('--sheet', help='draw every item, or a 3 by 3 wall of every block, into this file')
    parser.add_argument('--all', action='store_true', help='print the values of good ones too')
    args = parser.parse_args()
    items, bad = [], 0
    for file in args.files:
        rgb, coverage, alpha = load(file, args.kind)
        values = measure(rgb, args.kind, alpha)
        found = problems(values, coverage, LIMITS[args.kind])
        bad += bool(found)
        items.append((Path(file).stem, rgb))
        if found or args.all:
            print('%-28s %2d colours  range %.3f  step %.3f  %s' % (Path(file).stem, values['colors'], values['range'], values['step'], '; '.join(found) or 'ok'))
    print('%d of %d textures are inside the limits' % (len(items) - bad, len(items)))
    if args.sheet:
        sheet(items, args.sheet, 1 if args.kind in ('item', 'gear') else 3)
    return 1 if bad else 0


if __name__ == '__main__':
    sys.exit(main())
