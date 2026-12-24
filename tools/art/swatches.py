#!/usr/bin/env python3
"""Shows every paint and decoration with its code.

python3 tools/art/swatches.py -o out.png
python3 tools/art/swatches.py -f gauge -o out.png
"""
import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from PIL import Image, ImageDraw

from art import materials
from art.materials import GLOW, METALS, SIGNS

KINDS = [('', 14, 14), ('.panel()', 14, 14), ('.facet()', 6, 14), ('.facet(2)', 6, 14), ('.round()', 8, 14), ('.round(rims=2)', 8, 14), (".round('h')", 12, 6), ('.cap()', 10, 10), ('.lathe()', 10, 10), ('.lid()', 6, 14), ('.lip()', 8, 3),
         ('.mouth()', 8, 8), ('.dark()', 8, 10)]
EXTRA = [
    ('steel + rivets(1, 5)', 16, 12), ('steel + rivets(1, 6, 2, brass)', 16, 12), ('steel + seam(None)', 16, 10), ('steel + weld(None)', 14, 10), ('dark_steel + vent(None, None, 10, 7)', 16, 13),
    ('steel + louvre(None, None, 10, 9)', 16, 13), ('steel + grille(None, None, 10, 8)', 16, 14), ('steel + gauge(None, None, 5)', 9, 9), ('steel + gauge(None, None, 6)', 10, 10), ('steel + gauge(None, None, 7)', 11, 11),
    ('steel + gauge(None, None, 8, 45)', 12, 12), ("steel + led(2, 2, 'red')", 6, 6), ("dark_steel + led_strip(2, 2, 10, 'cyan', lit=7)", 14, 6), ('steel + hazard(0, 11, 16, 4)', 16, 15), ('steel + hazard(1, 1, None, None)', 14, 14),
    ("steel + cable([(3, 0), (3, 7), (10, 7), (10, 13)], '#b3432b')", 14, 14), ('steel + pipe_end(None, None, 8)', 14, 14), ('dark_steel.panel() + shaft_hole()', 16, 16), ("steel + port(1, 2, '+') + port(8, 2, '-')", 14, 10),
    ("steel + label('HE 4', plate=ceramic)", 20, 11), ("brass + label('H2O')", 16, 9), ("steel + sight_glass(None, 2, 3, 12, '#3b8ee0')", 9, 16), ("steel + inset(3, 3, 10, 8, screen('green', 'wave'), dark_steel)", 16, 14),
    ("steel + inset(3, 3, 10, 8, screen('cyan', 'bars'), dark_steel)", 16, 14), ("steel + inset(3, 3, 10, 9, screen('orange', 'text'), dark_steel)", 16, 15), ("steel + inset(3, 3, 10, 9, screen('magenta', 'grid'), dark_steel)", 16, 15),
    ("steel + inset(2, 3, 12, 6, screen('white', 'spectrum'), brass)", 16, 12), ('copper.round() + band(3, 2) + band(-3, 2)', 12, 14), ('steel.round() + band(None, 4, brass, bolts=4)', 14, 14), ('ceramic + stain(4, 2, 4, 8)', 12, 14),
    ('bricks()', 16, 15), ("bricks('#c9b79a', '#8a7565')", 16, 15), ('windings()', 12, 14), ("windings(axis='h')", 14, 10), ('fins()', 12, 12), ("fins(titanium, 'v', 3)", 12, 12), ('glass()', 14, 14), ('glass(flat=True)', 12, 12),
    ('glass(cutout=True)', 14, 14), ("glass('#e07a30', 90)", 12, 12), ('glass_edge()', 10, 2), ('rounded(steel.lathe())', 12, 12), ("liquid('#3b8ee0')", 8, 10), ("lamps('green', dim=(4,))", 6, 1), ('lamp_off()', 3, 3), ('void()', 6, 6),
]


def cells():
    for m in METALS:
        for kind, w, h in KINDS:
            yield m.name + kind, w, h, not kind
    for i, (code, w, h) in enumerate(EXTRA):
        yield code, w, h, not i
    for i, kind in enumerate(SIGNS):
        yield "steel + sign(None, None, '%s')" % kind, 11, 11, not i
    for color in GLOW:
        for style, w, h in (('solid', 6, 4), ('core', 9, 9), ('plasma', 14, 8), ('heat', 10, 8)):
            yield "glow('%s', '%s')" % (color, style), w, h, style == 'solid'


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('-o', '--out', required=True)
    parser.add_argument('-f', '--find', default='', help='only paints with this text in their code')
    parser.add_argument('-s', '--scale', type=int, default=7)
    args = parser.parse_args()
    width, x, y, tall, spots = 1700, 6, 6, 0, []
    for code, w, h, fresh in cells():
        if args.find not in code:
            continue
        image = eval(code, vars(materials))(w, h, 1).image().resize((w * args.scale, h * args.scale), Image.NEAREST)
        room = max(image.width, len(code) * 6) + 10
        if (fresh and x > 6) or x + room > width:
            x, y, tall = 6, y + tall + 18, 0
        spots.append((code, image, x, y))
        x, tall = x + room, max(tall, image.height)
    sheet = Image.new('RGBA', (width, y + tall + 20), (76, 81, 94, 255))
    pen = ImageDraw.Draw(sheet)
    for code, image, x, y in spots:
        sheet.alpha_composite(image, (x, y))
        pen.text((x, y + image.height + 1), code, fill=(232, 234, 240, 255))
    sheet.convert('RGB').save(args.out)
    print('%s %dx%d' % ((args.out,) + sheet.size))


if __name__ == '__main__':
    main()
