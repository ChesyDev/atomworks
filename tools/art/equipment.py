"""Icons and armour layers of the equipment. The icons are drawn in pixels_items.py.

Digits are the eight shades of the main ramp from dark to light, a to h, i to p and q to x the next ramps.
"""
from .core import Canvas, ramp
from .gems import paint
from .pixels_items import HANDBOOK, HAZMAT_SUIT, TITANIUM_SUIT, TOOLS

KEYS = ('01234567', 'abcdefgh', 'ijklmnop', 'qrstuvwx')


def shades(base, spark, mid=4, **options):
    """Seven shades of core.ramp and one bright spark for the highlights."""
    return ramp(base, 7, mid=mid, **options) + [spark]


TITANIUM = shades('#b49fe0', '#fcf8ff', contrast=1.05, cool=20)
ANODIZED = shades('#4f7df0', '#d9f6ff', contrast=0.85, cool=10)
CARBIDE = shades('#5d6a70', '#d6dfdf', contrast=1.0, chroma=1.2)
NITRIDE = shades('#eaae3c', '#fff6cd', contrast=1.0, cool=30)
RUBBER = shades('#4a4d60', '#a6a9b8', contrast=0.9)
GRIP = shades('#e67a2e', '#ffe0b8', contrast=1.0, cool=14)
HAZMAT = shades('#f4bf2c', '#fff3a8', contrast=1.0, cool=34)
VISOR = shades('#4fb4c8', '#eafdff', contrast=1.05, cool=30)
FILTER = shades('#76808c', '#e6ebee', contrast=1.0)
BRASS = shades('#dba850', '#fff4c4', contrast=1.0, cool=30)


# Body and shadow of the materials of the icons. The worn layers below use the shades above.
TITANIUM_TOOL = ('#c9adf2', '#4a3a92'), ('#5588f6', '#182a86'), ('#6a6d84', '#1c1d2c')
CARBIDE_TOOL = ('#8fa09f', '#1e2c32'), ('#f4bc48', '#8a4a14'), ('#ea7c30', '#6a2410')
HAZMAT_CLOTH = ('#f8c834', '#8a4512'), ('#52c4d4', '#123e5c'), ('#5e6176', '#1b1c28'), ('#b0bac4', '#3e4654')
BOOK = ('#4b7fd8', '#16245c'), ('#ffd95e', '#94521a'), ('#f2e6ca', '#8c7458')

SPRITES = {
    **{'titanium_' + tool: (TOOLS[tool], TITANIUM_TOOL) for tool in ('sword', 'pickaxe', 'axe', 'shovel', 'hoe')},
    'tungsten_carbide_sword': (TOOLS['heavy_sword'], CARBIDE_TOOL),
    **{'tungsten_carbide_' + tool: (TOOLS[tool], CARBIDE_TOOL) for tool in ('pickaxe', 'axe', 'shovel')},
    **{'titanium_' + piece: (rows, TITANIUM_TOOL) for piece, rows in TITANIUM_SUIT.items()},
    **{'hazmat_' + piece: (rows, HAZMAT_CLOTH) for piece, rows in HAZMAT_SUIT.items()},
    'periodic_handbook': (HANDBOOK, BOOK),
}


def icon(id):
    rows, colors = SPRITES[id]
    return paint(rows, *colors, x=0, y=0, grip=2 if rows in TOOLS.values() else None)


class Layer:
    """Sheet of worn armour, 64 by 32. Faces are named by body part and side as the wearer sees them.

    The left edge of a right side is at the back, the left edge of a left side is at the front, the last row of a top is at the front.
    """

    PARTS = {'head': (0, 0, 8, 8, 8), 'hat': (32, 0, 8, 8, 8), 'leg': (0, 16, 4, 12, 4), 'body': (16, 16, 8, 12, 4), 'arm': (40, 16, 4, 12, 4)}

    def __init__(self, *ramps, **extra):
        self.canvas = Canvas(64, 32)
        self.colors = dict(extra)
        for keys, shade in zip(KEYS, ramps):
            self.colors.update(zip(keys, shade))

    def face(self, part, side):
        u, v, w, h, d = self.PARTS[part]
        return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                'left': (u + d + w, v + d, d, h), 'back': (u + d * 2 + w, v + d, w, h)}[side]

    def draw(self, part, side, rows, y=0):
        """Rows start at y from the top of the face. Dots stay transparent."""
        u, v, w, h = self.face(part, side)
        if len(rows) + y > h or any(len(row) != w for row in rows):
            raise ValueError('%s %s needs rows of %d: %s' % (part, side, w, [(i, len(r)) for i, r in enumerate(rows) if len(r) != w]))
        self.canvas.stamp(rows, u, v + y, self.colors)
        return self

    def sides(self, part, rows, y=0):
        """The same drawing on the right and mirrored on the left side."""
        self.draw(part, 'right', rows, y)
        return self.draw(part, 'left', [row[::-1] for row in rows], y)


def titanium_layer_1():
    a = Layer(TITANIUM, ANODIZED, RUBBER)
    a.draw('head', 'front', ['66677655', '65566554', '54455443', 'abbbbbba', 'bdgfeedb', 'acddddca', '54344343', '43233232'])
    a.sides('head', ['56666655', '45555554', '4455544a', '45444bbc', '454444ab', '4454444a', '44444433', '23333332'])
    a.draw('head', 'back', ['56677655', '45566554', '45566554', '44555544', '44433444', '34ibbi43', '34ibbi43', '23333332'])
    a.draw('head', 'top', ['45577554', '56577565', '56577565', '56577565', '66577566', '66577566', '66577566', '56677665'])
    a.draw('head', 'bottom', ['22222222'] * 8)
    a.sides('hat', ['..665...', '.65543..', '.5ed43..', '.5dc32..', '..322...'], 2)
    a.draw('hat', 'front', ['........', '.665554.', '5......3'], 0)
    a.draw('body', 'front', ['66j00j55', '7665554 '.replace(' ', '4'), '766bb554', '66bgfb44', '65acca43', '32111123', '27655441', '2de44dc1', '26554431', '15544331', '2aabbaa2', '13322221'])
    a.draw('body', 'back', ['55666655', '56566554', '55544555', '45555554', '44433444', '32111123', '25544431', '25544431', '24444331', '14433321', '2aabbaa2', '13322221'])
    a.sides('body', ['5555', '4554', '3443', '1331', 'ijji', 'ikki', '1441', '1cb1', '1431', '1331', 'abba', '1221'])
    a.draw('body', 'top', ['56666665', '66677666', '66600666', '55000055'])
    a.draw('body', 'bottom', ['11111111'] * 4)
    plate = ['6765', '6655', '5544', 'cdcb', '1221', 'ikji', 'iljj', '1221', '5654', '5cc4', '4543', '3332']
    a.draw('arm', 'front', plate)
    a.draw('arm', 'back', plate)
    a.draw('arm', 'right', ['6776', '6665', '5dc4', 'cdcb', '1221', 'ikji', 'iljj', '1221', '5654', '5cc4', '4543', '3332'])
    a.draw('arm', 'left', ['5555', '4444', '3333', 'abba', '1111', 'ijji', 'ijji', '1111', '4443', '4333', '3332', '2222'])
    a.draw('arm', 'top', ['5665', '6776', '6776', '5665'])
    a.draw('arm', 'bottom', ['1ii1'] * 4)
    a.draw('leg', 'front', ['0bb0', '6765', '6654', '5cc4', '5544', '3332'], 6)
    a.draw('leg', 'back', ['0bb0', '5554', '5444', '4443', '4433', '2222'], 6)
    a.sides('leg', ['0bb0', '5665', '5555', '4554', 'accb', '2222'], 6)
    a.draw('leg', 'bottom', ['1ii1', 'ijji', 'ijji', '1ii1'])
    return a.canvas


def titanium_layer_2():
    a = Layer(TITANIUM, ANODIZED, RUBBER)
    a.draw('body', 'front', ['iiiiiiii', '6654ii45', 'cbbdebbc', '5543ii34'], 8)
    a.draw('body', 'back', ['iiiiiiii', '55544555', 'cbbbbbbc', '44433444'], 8)
    a.sides('body', ['iiii', '4554', 'bccb', '3443'], 8)
    a.draw('leg', 'front', ['6654', '7665', '6655', '5544', '1331', 'bdcb', 'acdb', '1221', '6655', '5544', '5443', '4433'])
    a.draw('leg', 'back', ['5554', '5544', '4444', '4433', 'ijji', 'ikki', 'ikki', 'ijji', '5544', '5444', '4443', '3333'])
    a.draw('leg', 'right', ['5665', '5665', '5dc4', '5dc4', '1441', 'ikki', 'ikki', '1221', '5654', '4544', '4543', '3332'])
    a.draw('leg', 'left', ['3333', '3333', '3333', '2222', '1111', 'ijji', 'ijji', '1111', '4433', '4333', '3333', '2222'])
    a.draw('leg', 'top', ['4444'] * 4)
    return a.canvas


def hazmat_layer_1():
    a = Layer(HAZMAT, VISOR, RUBBER, FILTER)
    a.draw('head', 'front', ['55666554', '5jjjjjj4', 'jdegfdcj', 'jefeedcj', 'jdedccbj', '5jkkkkj4', '4jlkkjj3', '34jjjj33'])
    a.sides('head', ['45555554', '55555545', '4555554j', '4555554j', '4455544j', '44jjjjjj', '44444433', '33333332'])
    a.draw('head', 'back', ['45566554', '45566554', '45544554', '45544554', '44544544', '44jjjj44', '44444444', '33333333'])
    a.draw('head', 'top', ['45544554', '55544555', '55544555', '56644665', '56644665', '56644665', '56644665', '55666655'])
    a.draw('head', 'bottom', ['33333333'] * 8)
    a.draw('hat', 'front', ['66666655', '5......4', 'j......j', 'j......j', '........', 'j......j'], 0)
    a.sides('hat', ['55555566', '5444444j', '.......j', '.......j'], 0)
    a.draw('hat', 'back', ['55555555', '44444444'], 0)
    a.draw('hat', 'top', ['45544554', '55544555', '55544555', '56644665', '56644665', '56644665', '66644666', '66666666'])
    a.draw('body', 'front', ['5jjjjjj4', '565jj554', '665kj554', '665kk544', 'wwvkkvut', 'vuukjtts', '655kj443', '655kk443', 'jkjxwjji', 'jjiusiii', '554jj433', '444jj333'])
    a.draw('body', 'back', ['5jjjjjj4', 'jj5555jj', 'jjj55jjj', '5jj54jj4', 'wvvjjvut', 'vuujjuts', '55jjjj44', '5jjjjjj4', 'jkkjjjji', 'jjjiiiii', '54444443', '44433333'])
    a.sides('body', ['4554', '4554', '4444', '4444', 'uvvu', 'tuut', '4444', '4444', 'ijji', 'iiii', '4443', '3333'])
    a.draw('body', 'top', ['45555554', '555jj555', '55jjjj55', '5jjjjjj5'])
    a.draw('body', 'bottom', ['33333333'] * 4)
    a.draw('arm', 'front', ['5665', '6655', '6555', 'wvvu', 'vuut', '6554', '5544', '5444', 'jjji', 'jkkj', 'kllj', 'jkji'])
    a.draw('arm', 'back', ['4554', '5555', '5554', 'vvvu', 'uuut', '5544', '4444', '4443', 'jjji', 'jkkj', 'kkkj', 'jjji'])
    a.draw('arm', 'right', ['5665', '5665', '5555', 'vwwv', 'uvvu', '5555', '4554', '4444', 'jjjj', 'jkkj', 'kllk', 'jkkj'])
    a.draw('arm', 'left', ['4444', '4444', '4444', 'uuuu', 'tttt', '4444', '3443', '3333', 'iiii', 'jjjj', 'jkkj', 'ijji'])
    a.draw('arm', 'top', ['4554', '5665', '5665', '4554'])
    a.draw('arm', 'bottom', ['ijji', 'jkkj', 'jkkj', 'ijji'])
    a.draw('leg', 'front', ['6554', 'jjji', 'kmkj', 'klkj', 'klkj', '5544'], 6)
    a.draw('leg', 'back', ['5544', 'jjji', 'jkkj', 'jkkj', 'jkjj', '4443'], 6)
    a.sides('leg', ['4554', 'ijjj', 'jkkk', 'jkkk', 'jklk', '4455'], 6)
    a.draw('leg', 'bottom', ['iiii', 'ijji', 'ijji', 'iiii'])
    return a.canvas


def hazmat_layer_2():
    a = Layer(HAZMAT, VISOR, RUBBER, FILTER)
    a.draw('body', 'front', ['55555544', '65555444', '55544443', '44433333'], 8)
    a.draw('body', 'back', ['55555554', '55544554', '54444444', '44433333'], 8)
    a.sides('body', ['4554', '4554', '4444', '3333'], 8)
    a.draw('leg', 'front', ['6554', '6554', '5555', 'wvvu', 'vuut', '1jj1', 'jlkj', 'jkkj', '1jj1', '5544', '5444', '4443'])
    a.draw('leg', 'back', ['5554', '5544', '5544', 'vvuu', 'uutt', '4544', '5444', '4444', '4444', '4443', '4433', '4333'])
    a.draw('leg', 'right', ['5665', '5555', '5555', 'vwwv', 'uvvu', '4554', '4554', '4544', '4444', '4444', '4443', '3333'])
    a.draw('leg', 'left', ['4444', '4444', '4444', 'uuuu', 'tttt', '4444', '4444', '3444', '3443', '3333', '3333', '3333'])
    a.draw('leg', 'top', ['4444'] * 4)
    return a.canvas


def hydrogen_jetpack_layer_1():
    """Only the harness, the tanks are a model of their own."""
    a = Layer(BRASS, GRIP, RUBBER, FILTER)
    a.draw('body', 'front', ['.jk..kj.', '.jl..lj.', '.65..54.', '.jk..kj.', '.jl..lj.', '.jkjjkj.', '.jkl5kj.', '.jk..kj.', 'jkkkkkkj', 'jj5665ji', '..3443..'])
    a.draw('body', 'back', ['.jk..kj.', '.jk..kj.', '.rrrrrr.', '.rssssr.', '.rssssr.', '.rssssr.', '.rssssr.', '.rrrrrr.', 'jkkkkkkj', 'jjjjjjji'])
    a.sides('body', ['jkkj', 'ijji'], 8)
    a.draw('body', 'top', ['.jk..kj.', '.jl..lj.', '.jl..lj.', '.jk..kj.'])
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
