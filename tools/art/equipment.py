"""Sprites and worn sheets of tools and armour.

A map has nine tones per ramp: 0 to 8 the first, a to i the second, j to r the third, A to I the fourth.
0 to 2 are the outline from the dark to the lit side, 3 to 6 lead from the shade to the plain color, 7 and 8 are light.
"""
from itertools import groupby

from .core import Canvas, mix_lab, oklch, ramp, relight
from .palette import metal_ramp
from .sprites import Sprite

FIRST = '0ajA'
DOTS = '.' * 16


def shades(base, spark, mid=4, **options):
    """Seven shades of core.ramp and one bright spark for the highlights."""
    return ramp(base, 7, mid=mid, **options) + [spark]


def coated(body, shadow):
    """A metal ramp whose highlights keep their color, for large plates that would look grey in the shade."""
    light = oklch(body)[0]
    return metal_ramp(body, shadow)[:7] + [relight(body, light + 0.05), mix_lab(relight(body, light + 0.09), '#ffffff', 0.35)]


TITANIUM = coated('#cdb2f0', '#43337f')
COMPOSITE = metal_ramp('#5a6690', '#17182f')
UNDERSUIT = metal_ramp('#5a5e74', '#12121b')
ANODIZED = metal_ramp('#5cb4ff', '#123a86')
CARBIDE = metal_ramp('#72828a', '#131d25')
NITRIDE = metal_ramp('#f2bd42', '#6a390d')
GRIP = metal_ramp('#5d5f6c', '#111116')
STEEL = metal_ramp('#c9d0d6', '#454d5a')
HAZMAT = coated('#f4bd34', '#6f380e')
VISOR = metal_ramp('#5fd0dc', '#0c3a56')

BRASS = shades('#dba850', '#fff4c4', contrast=1.0, cool=30)
RUBBER = shades('#4a4d60', '#a6a9b8', contrast=0.9)
FILTER = shades('#76808c', '#e6ebee', contrast=1.0)


def tone(key):
    """Ramp and tone of a map key, or None for an empty pixel."""
    for index, first in enumerate(FIRST):
        if 0 <= ord(key) - ord(first) < 9:
            return index, ord(key) - ord(first)
    return None


def key(index, step):
    return chr(ord(FIRST[index]) + step)


def in_shade(char):
    """The same pixel on the side that turns away from the light."""
    found = tone(char)
    if not found:
        return char
    index, step = found
    return key(index, max(3, step - 1) if step > 2 else 0)


def grid(text, width=16):
    rows = text.split()
    wrong = [(i, len(row)) for i, row in enumerate(rows) if len(row) != width]
    if wrong or len(rows) > 16:
        raise ValueError('rows of a wrong length: %s' % wrong)
    return rows + ['.' * width] * (16 - len(rows))


def lit_from_left(row):
    """Sorts neighbours of one ramp from light to dark, outlines stay where they are."""
    result = []
    for (index, solid), run in groupby(row, lambda c: (tone(c)[0], tone(c)[1] > 2) if tone(c) else (None, False)):
        result += sorted(run, key=lambda c: -tone(c)[1]) if solid else run
    return ''.join(result)


def mirrored(text):
    """Armour is drawn as its left half. The right half has the same shape in shade, with the light from the left as well."""
    rows = grid(text, 8)
    return [row + lit_from_left([key(tone(c)[0], 1) if tone(c) and tone(c)[1] == 2 else in_shade(c) for c in reversed(row)]) for row in rows]


def folded(text):
    """Tools are drawn as the half above their handle, the half below is the same in shade."""
    rows = grid(text)
    cells = [list(row) for row in rows]
    for y in range(16):
        for x in range(15 - y):
            if rows[y][x] != '.':
                cells[15 - x][15 - y] = in_shade(rows[y][x])
    return [''.join(row) for row in cells]


def handle(top):
    """Grip along the diagonal from the row top down to a cap of the metal of the head."""
    cells = [list(DOTS) for _ in range(16)]
    for y in range(top, 13):
        x = 15 - y
        cells[y][x - 1], cells[y][x], cells[y][x + 1] = 'b', 'fg'[y % 2], 'a'
    for y, cap in ((12, '..250'), (13, '.274.'), (14, '.100.')):
        for x, char in enumerate(cap):
            if char != '.':
                cells[y][x] = char
    return [''.join(row) for row in cells]


def over(under, top):
    return [''.join(b if b != '.' else a for a, b in zip(*rows)) for rows in zip(under, top)]


def draw(rows, *ramps):
    canvas = Canvas(16, 16)
    colors = {key(index, step): color for index, shade in enumerate(ramps) for step, color in enumerate(shade)}
    return canvas.stamp(rows, 0, 0, colors)


def titanium(rows):
    return draw(rows, TITANIUM, COMPOSITE, ANODIZED)


def carbide(rows):
    return draw(rows, CARBIDE, GRIP, NITRIDE)


SPRITES = {
    'titanium_sword': titanium(over(handle(10), folded('''
        .............222
        ............288.
        ...........287..
        ..........286...
        .........276....
        ........276.....
        ...bb..276......
        ...bfb266.......
        ....bfg5........
        .....bgf........
    '''))),
    'titanium_pickaxe': titanium(over(handle(5), folded('''
        ................
        ....22222.......
        ...28776622.....
        ....000055622...
        .......00055....
    '''))),
    'titanium_axe': titanium(over(handle(6), grid('''
        .........222....
        .......22882....
        ......2877662...
        .....287665540..
        ....28765544540.
        ....27650004550.
        ....250....0440.
        .....0......00..
    '''))),
    'titanium_shovel': titanium(over(handle(7), folded('''
        ................
        ..........2222..
        .........287766.
        ........287665..
        .......287654...
        .......27654....
        ........255.....
    '''))),
    'titanium_hoe': titanium(over(handle(5), grid('''
        ................
        ......2222......
        ....22877662....
        ...2876555662...
        ...11000005540..
        .........00440..
        ...........00...
    '''))),
    'tungsten_carbide_sword': carbide(over(handle(10), folded('''
        ............2222
        ...........2888.
        ..........2876..
        .........2765...
        ........2765....
        .......2765.....
        ...lk.2665......
        ..lqpk665.......
        ...kpoo5........
        ....kkpn........
    '''))),
    'tungsten_carbide_pickaxe': carbide(over(handle(5), folded('''
        ................
        ....lll222......
        ...lqrp77622....
        ....kkk5555622..
        .......0004562..
        ..........45....
    '''))),
    'tungsten_carbide_axe': carbide(over(handle(6), grid('''
        .......llll.....
        ......lqrk2.....
        .....lqr7662....
        ....lqp766552...
        ....kqo6655550..
        ....kpo50004540.
        ....kpk0...0440.
        .....k......00..
    '''))),
    'tungsten_carbide_shovel': carbide(over(handle(7), folded('''
        ................
        ..........llll..
        .........lrrqq..
        ........287667..
        .......287665...
        .......27655....
        ........255.....
    '''))),
    'titanium_helmet': draw(mirrored('''
        ........
        ........
        .....222
        ...22667
        ...26678
        ..226677
        ..256667
        ..245555
        ..1cqqpp
        ..1cponn
        ..245ccc
        ..25540b
        ..1440..
        ...100..
    '''), TITANIUM, UNDERSUIT, ANODIZED),
    'titanium_chestplate': draw(mirrored('''
        ........
        ..2222..
        .276662.
        .2766652
        .2665567
        .1554c78
        .144c677
        ..100676
        ....2566
        ....1ddq
        ....2665
        ....2655
        ....1554
        ....1444
        .....000
    '''), TITANIUM, UNDERSUIT, ANODIZED),
    'titanium_leggings': draw(mirrored('''
        ........
        ...22222
        ...26667
        ...1dddq
        ...26666
        ...26655
        ...2660.
        ...2650.
        ...1dd0.
        ...2870.
        ...2660.
        ...2650.
        ...1540.
        ...000..
    '''), TITANIUM, UNDERSUIT, ANODIZED),
    'titanium_boots': draw(mirrored('''
        ........
        ........
        ........
        ...2222.
        ...2760.
        ...1dd0.
        ...2760.
        ...2660.
        ...2650.
        ..27650.
        .278650.
        .266540.
        .1cccb0.
        ..0000..
    '''), TITANIUM, UNDERSUIT, ANODIZED),
    'hazmat_helmet': draw(mirrored('''
        ........
        .....222
        ...22667
        ..266778
        ..266666
        .265bbbb
        .26bqqpp
        .26bpooo
        .25bonnn
        .255bbbb
        .12555bG
        ..1244bF
        ...100bE
        ......00
    '''), HAZMAT, UNDERSUIT, VISOR, STEEL),
    'hazmat_chestplate': draw(mirrored('''
        ........
        ..2222..
        .276662b
        .27666bd
        .26655bd
        .155456b
        .1440666
        ..100666
        ....2666
        ....1GGG
        ....1EEE
        ....2665
        ....2655
        ....1444
        .....000
    '''), HAZMAT, UNDERSUIT, VISOR, STEEL),
    'hazmat_leggings': draw(mirrored('''
        ........
        ...22222
        ...1dddG
        ...26666
        ...26666
        ...26655
        ...2660.
        ...2650.
        ...1GF0.
        ...1ED0.
        ...2650.
        ...2550.
        ...1440.
        ...000..
    '''), HAZMAT, UNDERSUIT, VISOR, STEEL),
    'hazmat_boots': draw(mirrored('''
        ........
        ........
        ........
        ...2222.
        ...2660.
        ...cfe0.
        ...bed0.
        ...bed0.
        ...bed0.
        ..bfed0.
        .bfeed0.
        .beeda0.
        .176650.
        ..0000..
    '''), HAZMAT, UNDERSUIT, VISOR, STEEL),
}


def periodic_handbook():
    """Closed book that lies tilted: blue cover with a golden atom, cream pages at the edge."""
    (lx, ly), (tx, ty), (bx, by) = (1.4, 7.0), (9.0, 1.6), (6.8, 11.6)
    ax, ay, cx, cy = tx - lx, ty - ly, bx - lx, by - ly
    size = ax * cy - ay * cx
    s = Sprite()
    for y in range(16):
        for x in range(16):
            for drop in range(3, -1, -1):
                px, py = x + 0.5 - lx, y + 0.5 - drop - ly
                u, v = (px * cy - py * cx) / size, (ax * py - ay * px) / size
                if not (0 <= u <= 1 and 0 <= v <= 1):
                    continue
                if drop == 0:
                    edge = u < 0.1 or v < 0.1
                    s.set(x, y, 7 if edge else 6 if u + v < 1.1 else 5, 0)
                elif drop == 3 or u < 0.14:
                    s.set(x, y, 4 if u < 0.14 else 3, 0)
                else:
                    s.set(x, y, 7 if drop == 1 else 5, 1)
    s.outline()
    for x, y, tone in ((7, 5, 7), (8, 5, 7), (9, 5, 6), (6, 6, 7), (10, 6, 6), (6, 7, 6), (8, 7, 8), (10, 7, 5), (7, 8, 6), (8, 8, 5), (9, 8, 5), (8, 6, 8)):
        s.set(x, y, tone, 2)
    return s.canvas(metal_ramp('#4b7fd0', '#141f4c'), metal_ramp('#f6ead0', '#8c7458'), metal_ramp('#ffd95e', '#94521a'))


class Layer:
    """Sheet of worn armour, 64 by 32. Faces are named by body part and side as the wearer sees them.

    The left edge of a right side is at the back, the left edge of a left side is at the front, the last row of a top is at the front.
    """

    PARTS = {'head': (0, 0, 8, 8, 8), 'hat': (32, 0, 8, 8, 8), 'leg': (0, 16, 4, 12, 4), 'body': (16, 16, 8, 12, 4), 'arm': (40, 16, 4, 12, 4)}

    def __init__(self, *ramps):
        self.canvas = Canvas(64, 32)
        self.colors = {key(index, step): color for index, shade in enumerate(ramps) for step, color in enumerate(shade)}

    def face(self, part, side):
        u, v, w, h, d = self.PARTS[part]
        return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                'left': (u + d + w, v + d, d, h), 'back': (u + d * 2 + w, v + d, w, h)}[side]

    def draw(self, part, side, rows, y=0):
        """Rows are separated by spaces and start at y from the top of the face. Dots stay transparent."""
        u, v, w, h = self.face(part, side)
        rows = rows.split()
        if len(rows) + y > h or any(len(row) != w for row in rows):
            raise ValueError('%s %s needs rows of %d: %s' % (part, side, w, [(i, len(r)) for i, r in enumerate(rows) if len(r) != w]))
        self.canvas.stamp(rows, u, v + y, self.colors)
        return self

    def sides(self, part, rows, y=0):
        """The same drawing on the right and mirrored on the left side."""
        self.draw(part, 'right', rows, y)
        return self.draw(part, 'left', ' '.join(row[::-1] for row in rows.split()), y)


def titanium_layer_1():
    a = Layer(TITANIUM, COMPOSITE, ANODIZED)
    a.draw('head', 'front', '66777666 67877665 67766665 56666655 bqqpppob bponnnmb 66cbbc65 55cbbc54')
    a.sides('head', '66666666 66787666 66777665 56666665 566665on 555665nm 45555566 44455555')
    a.draw('head', 'back', '66666665 67876665 67776665 66766665 66666655 56666555 45555554 4cbbbbc4')
    a.draw('head', 'top', '66666666 66777666 67787666 67777666 66777766 66777666 66666666 66777666')
    a.draw('head', 'bottom', 'bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb')
    a.sides('hat', '..676... ..6c5... ..454...', 3)
    a.draw('body', 'front', '66cbbc65 67766665 78766765 77666665 667qp655 56666555 45555544 c676655c c566654c c455544c b455544b bbbbbbbb')
    a.draw('body', 'back', '66666665 67776665 67766665 66666655 56666555 55665554 45555544 c566655c c556554c c455544c b444444b bbbbbbbb')
    a.sides('body', '5666 5676 5676 5666 4555 4554 2442 cddc cddc bccb bccb abba')
    a.draw('body', 'top', '66666666 67cccc76 67cbbc76 66cbbc66')
    a.draw('body', 'bottom', 'bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb')
    a.draw('arm', 'front', '6776 6876 7766 6665 5655 2442 cddc bccb 6776 6665 5554 bccb')
    a.draw('arm', 'back', '6665 6776 6765 5665 5554 2442 cddc bccb 5665 5655 5554 bccb')
    a.draw('arm', 'right', '6666 6876 7776 6765 5665 2442 cddc bccb 6766 5665 5554 bccb')
    a.draw('arm', 'left', '5555 5555 5555 4554 4444 2222 bccb bccb 4554 4554 4444 abba')
    a.draw('arm', 'top', '6666 6776 6876 6776')
    a.draw('arm', 'bottom', 'bccb bccb bccb bccb')
    a.draw('leg', 'front', 'cddc 6766 6876 6665 5555 bccb', 6)
    a.draw('leg', 'back', 'cddc 5665 6665 5655 5554 bccb', 6)
    a.draw('leg', 'right', 'cddc 5666 6676 5666 5555 bccb', 6)
    a.draw('leg', 'left', 'bccb 5554 5555 5554 4444 abba', 6)
    a.draw('leg', 'bottom', 'abba abba abba abba')
    return a.canvas


def titanium_layer_2():
    a = Layer(TITANIUM, COMPOSITE, ANODIZED)
    a.draw('body', 'front', 'cccccccc 56666655 cddqpddc 45555544', 8)
    a.draw('body', 'back', 'cccccccc 56666655 cddddddc 45555544', 8)
    a.sides('body', 'cccc 5665 cddc 4554', 8)
    a.draw('leg', 'front', '6766 6876 7766 6765 6655 5554 2442 cddc 6766 6665 5655 5554')
    a.draw('leg', 'back', '5665 6666 6665 5665 5555 4554 cddc cddc 5665 5665 5555 4444')
    a.draw('leg', 'right', '5666 6766 6776 5666 5665 5555 2442 cddc 5666 5665 5555 4554')
    a.draw('leg', 'left', '5555 5555 5555 4554 4554 4444 bccb bccb 4554 4554 4444 4444')
    a.draw('leg', 'top', '5555 5555 5555 5555')
    return a.canvas


def hazmat_layer_1():
    a = Layer(HAZMAT, UNDERSUIT, VISOR, STEEL)
    a.draw('head', 'front', '66776666 6bbbbbb6 bqqpppob bqpooonb bponnnmb 6bbbbbb5 66bGFb55 55bFEb54')
    a.sides('head', '66666666 6677666c 6667766c 6666666c 5666666c 5566665c 55555555 44555555')
    a.draw('head', 'back', '66666666 67766666 67776666 66766665 66666665 56666655 55665555 45555554')
    a.draw('head', 'top', '66666666 66766666 67776666 67876666 66776666 66666766 66666666 66666666')
    a.draw('head', 'bottom', '44444444 44444444 44444444 44444444 44444444 44444444 44444444 44444444')
    a.draw('body', 'front', '6cbbbbc6 67cbbc66 677cc665 67666665 66666655 HHGGGGFF FFEEEEDD 66666655 edddGddc dcccFccb 66655554 55555444')
    a.draw('body', 'back', '66666666 66776666 67766665 66666665 66666655 GGGGGGFF EEEEEEDD 66666655 eddddddc dccccccb 66555554 55555444')
    a.sides('body', '5666 6676 6676 5666 5666 FGGF DEED 5665 dddd cccc 5555 4444')
    a.draw('body', 'top', '66666666 67cccc76 67cbbc76 66cbbc66')
    a.draw('body', 'bottom', '44444444 44444444 44444444 44444444')
    a.draw('arm', 'front', '6766 6776 6766 6665 6665 HGGF FEED 6655 5554 cddc deed cddc')
    a.draw('arm', 'back', '5665 6776 6766 6665 5665 GGFF EEDD 5665 5554 cddc cddc bccb')
    a.draw('arm', 'right', '6666 6776 6766 6665 5665 GHHG EFFE 5665 5555 cddc deed cddc')
    a.draw('arm', 'left', '5555 5555 5555 5555 4554 FFFF DDDD 4554 4444 bccb cddc bccb')
    a.draw('arm', 'top', '6666 6776 6766 6666')
    a.draw('arm', 'bottom', 'cddc cddc cddc cddc')
    a.draw('leg', 'front', '6765 dddc deed cddc cddc 6765', 6)
    a.draw('leg', 'back', '5665 cddc cddc cddc bccb 5655', 6)
    a.draw('leg', 'right', '5676 cddd deee cdde ccdd 5666', 6)
    a.draw('leg', 'left', '5555 bccb cddc bccb bccb 4555', 6)
    a.draw('leg', 'bottom', 'bccb bccb bccb bccb')
    return a.canvas


def hazmat_layer_2():
    a = Layer(HAZMAT, UNDERSUIT, VISOR, STEEL)
    a.draw('body', 'front', '66666655 66666655 66666555 55555544', 8)
    a.draw('body', 'back', '66666655 66666655 66666555 55555544', 8)
    a.sides('body', '5665 5665 5555 4554', 8)
    a.draw('leg', 'front', '6766 6776 6666 6665 5665 HGGF FEED 6665 6655 5655 5555 4554')
    a.draw('leg', 'back', '5665 6666 6665 5665 5655 GGFF EEDD 5665 5665 5555 5554 4444')
    a.draw('leg', 'right', '6666 6766 6776 5666 5665 GHHG EFFE 5666 5665 5555 5555 4554')
    a.draw('leg', 'left', '5555 5555 5555 4554 4554 FFFF DDDD 4554 4554 4444 4444 4444')
    a.draw('leg', 'top', '5555 5555 5555 5555')
    return a.canvas


def hydrogen_jetpack_layer_1():
    """Only the harness, the tanks are a model of their own."""
    a = Layer(BRASS, RUBBER, FILTER)
    a.draw('body', 'front', '.bc..cb. .bd..db. .65..54. .bc..cb. .bd..db. .bcbbcb. .bcd5cb. .bc..cb. bccccccb bb5665ba ..3443..')
    a.draw('body', 'back', '.bc..cb. .bc..cb. .kkkkkk. .kllllk. .kllllk. .kllllk. .kllllk. .kkkkkk. bccccccb bbbbbbba')
    a.sides('body', 'bccb abba', 8)
    a.draw('body', 'top', '.bc..cb. .bd..db. .bd..db. .bc..cb.')
    return a.canvas


LAYERS = ('titanium_layer_1', 'titanium_layer_2', 'hazmat_layer_1', 'hazmat_layer_2', 'hydrogen_jetpack_layer_1')


def gas_puff(frame):
    """Six frames of a cloud that swells and breaks up. White, the particle takes its color from the fluid."""
    rows = [
        ['........', '........', '...55...', '..5775..', '..5765..', '...55...', '........', '........'],
        ['........', '..555...', '.577655.', '.577765.', '.567765.', '..56655.', '...555..', '........'],
        ['..5555..', '.577665.', '57777655', '57776665', '56776665', '56666555', '.5665554', '..5554..'],
        ['..55.5..', '.7765655', '57766655', '57665565', '5665.655', '.5655554', '.5555455', '...4554.'],
        ['..5..5..', '.665.65.', '565..555', '.5..5.5.', '5...5644', '.565..5.', '.55.554.', '...4.4..'],
        ['........', '..5..5..', '.....4..', '.5....5.', '...4....', '.4...4..', '..5.5...', '........'],
    ][frame]
    colors = {'4': ('#c8ccd4', 120), '5': ('#dfe3ea', 170), '6': ('#f0f3f7', 215), '7': ('#ffffff', 245)}
    return Canvas(8, 8).stamp(rows, 0, 0, colors)


MARKS = (18, 27, 36)


def hud():
    """Fuel gauge of the jetpack: frame, glass over the fuel and two flames."""
    c = Canvas(64, 64)
    steel, brass, dark = FILTER, BRASS, RUBBER
    # frame with an upright window
    c.rect(2, 3, 14, 48, dark[1])
    c.frame(2, 3, 14, 48, dark[0])
    c.vline(3, 4, 46, steel[3])
    c.vline(14, 4, 46, steel[1])
    for y, h in ((1, 8), (46, 7)):
        c.rect(1, y, 16, h, brass[4])
        c.hline(1, y, 16, brass[6])
        c.hline(1, y + h - 1, 16, brass[2])
        c.vline(1, y, h, brass[5])
        c.vline(16, y, h, brass[2])
        c.frame(0, y - 1, 18, h + 2, dark[0])
        for x in (3, 14):
            c.set(x, y + 2, brass[7])
            c.set(x, y + 3, brass[1])
    c.stamp(['k.k...', 'k.k.kk', 'kkk..k', 'k.k.k.', 'k.k.kk'], 6, 2, {'k': dark[0]})
    c.rect(5, 10, 8, 35, '#0f141b')
    c.vline(5, 10, 35, '#05080c')
    for y in MARKS:
        c.hline(3, y, 2, brass[6])
    # glass and marks above the fuel
    for y in range(10, 45):
        c.set(18 + 6, y, '#ffffff', 90)
        c.set(18 + 11, y, '#0a1420', 90)
    for y in range(10, 28):
        c.set(18 + 7, y, '#ffffff', 45)
    for y in MARKS:
        c.rect(18 + 9, y, 3, 1, '#e8f4ff', 170)
    flames = (['..www...', '.wwwww..', '.wwwcw..', '.cwwcc..', '..ccc...', '..bcb...', '...bb...', '...b....', '........'],
              ['..www...', '.wwwww..', '.cwwww..', '.ccwcc..', '.bccc...', '..bcb...', '..bb....', '..bb....', '...b....'])
    for i, rows in enumerate(flames):
        c.stamp(rows, 36, i * 9, {'w': '#f4fbff', 'c': '#9fdcff', 'b': '#4f8cff'})
    return c
