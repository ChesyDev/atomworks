"""Drawings of the minerals. Each one shows the crystal habit it is known for."""
import math
import random

from .crystals import CUBE, OCTAHEDRON, planes, ring, solid
from .masters import Form, bead, lump, shades

BOX = planes((1, *CUBE))
OCTA = planes((0.62, *OCTAHEDRON))


def rock(form, seed, *lumps, mat=1):
    rnd = random.Random(seed)
    for cx, cy, r, squash in lumps:
        lump(form, cx, cy, r, rnd, squash, mat)


def bauxite():
    """Earthy lump full of round iron rich peas."""
    return Form('''
................
................
.....2222222....
...22665ggf521..
..26655gffed541.
.2665544feed4431
.266gf5444cc4431
265gffe4445gf331
255ffed445gffe30
2444edc444ffed20
14444cc4gg4edc20
.14gf44gffe4c320
.13fed4ffed33220
..13cc33edc2220.
...113333222....
.....000000.....
''').paint(shades('#a94f34', gloss=0.4), shades('#dc9a62', gloss=0.6))


def cassiterite():
    """Two stubby crystals grown together like a knee."""
    form = Form()
    gem = planes((0.52, *ring(4)[:2]), (0.86, *ring(4, 0.8)))
    solid(form, gem, 10.4, 8.2, 5.5, 32, 16, 32)
    solid(form, gem, 5.8, 8.4, 5.6, 26, 16, -26)
    return form.paint(shades('#7a5237', gloss=0.85, sat=1.15))


def galena():
    """Metallic cubes grown into each other."""
    form = Form()
    solid(form, BOX, 11.6, 5.2, 2.5, 38, 28)
    solid(form, BOX, 6.7, 8.8, 4.1, 45, 30)
    solid(form, BOX, 12.6, 12.0, 1.8, 50, 28)
    form.line(1, 9, 3, 10, 3).line(2, 12, 5, 13, 5).line(9, 12, 11, 11, 1).line(8, 5, 10, 6, 5)
    return form.paint(shades('#6f7789'))


def ilmenite():
    """Thick black tablets with a violet shine, standing like books."""
    form = Form()
    slab = planes((0.86, *ring(6)[:3]), (0.3, (0, 1, 0)), (0.84, *ring(6, 1.0, 30)))
    for x, y, size in ((11.4, 6.2, 5.0), (7.8, 7.6, 6.0), (4.4, 10.2, 4.6)):
        solid(form, slab, x, y, size, 10, 30, -58, bias=-1.2)
    for x, y in form.spots('f'):
        if form.ix[y, x] == 3 and (x - y) % 7 < 3:
            form.put(x, y, 4 if (x - y) % 7 == 0 else 3, 1)
    return form.paint(shades('#666d84', gloss=0.95), shades('#6f63a0', gloss=0.95))


def chromite():
    """Black eight sided crystals on green serpentine."""
    form = Form()
    rock(form, 8, (8, 11.0, 7.0, 0.62))
    solid(form, OCTA, 12.2, 8.6, 3.6, 38, 16, contrast=0.85, bias=-0.7)
    solid(form, OCTA, 6.2, 6.6, 5.8, 22, 16, contrast=0.85, bias=-0.7)
    solid(form, OCTA, 9.0, 12.6, 2.6, 30, 16, contrast=0.85, bias=-0.7)
    return form.paint(shades('#5b5956', gloss=0.85), shades('#a3bb96', gloss=0.6))


def pentlandite():
    """Bronze blocks that shine in dull brown ore."""
    form = Form()
    rock(form, 15, (8.2, 9.8, 7.2, 0.74))
    block = planes((0.86, *CUBE), (1.2, *OCTAHEDRON))
    solid(form, block, 11.8, 9.6, 2.9, 24, 34, 22, bias=-0.3)
    solid(form, block, 5.8, 6.0, 4.3, 48, 30, -14, bias=-0.3)
    solid(form, block, 6.4, 12.4, 2.0, 30, 34, 10, bias=-0.3)
    form.line(3, 7, 5, 8, 3).line(7, 8, 9, 6, 2).line(4, 4, 7, 5, 5)
    return form.paint(shades('#b58a4c', gloss=0.8), shades('#7a6456', gloss=0.6))


def wolframite():
    """Dark blades that stand in white quartz."""
    form = Form()
    blade = planes((0.3, (1, 0, 0)), (0.16, (0, 0, 1)), (0.9, (0.4, 1, 0)), (0.28, (1, 0, 1), (1, 0, -1)))
    solid(form, blade, 11.6, 7.4, 5.8, 35, 12, 24)
    solid(form, blade, 4.4, 7.4, 5.8, 25, 12, -20)
    solid(form, blade, 8.0, 8.0, 7.0, 30, 10, 3)
    for x0, y0, x1, y1, width in ((3.6, 15, 2.2, 10.4, 1.7), (12.6, 15, 13.8, 10.6, 1.7), (9.6, 15.2, 10.4, 11.4, 1.6), (6.4, 15.2, 5.8, 9.8, 1.9)):
        form.prism(x0, y0, x1, y1, width, light=6, front=5, side=4, tip=1.1, mat=1)
    return form.paint(shades('#5e4f44', gloss=0.95), shades('#d3d8dc', gloss=0.9))


def molybdenite():
    """Soft six sided flakes with the shine of polished lead."""
    form = Form()
    flake = planes((0.85, *ring(6)[:3]), (0.13, (0, 1, 0)))
    solid(form, flake, 9.6, 6.4, 6.0, 30, 56, -20)
    solid(form, flake, 7.0, 8.6, 6.8, 12, 58, 10)
    form.line(3, 9, 8, 4, 7).line(5, 11, 11, 5, 6).line(6, 11, 11, 6, 4)
    return form.paint(shades('#7f8da5'))


def monazite():
    """Resin colored wedges."""
    form = Form()
    gem = planes((0.42, (1, 0, 0)), (0.75, (0, 0, 1)), (0.85, (0.5, 0, 1), (-0.5, 0, 1)), (0.85, (0.35, 1, 0)), (0.8, (-0.8, 1, 0.3)))
    solid(form, gem, 11.4, 9.8, 3.9, 50, 20, 25)
    solid(form, gem, 6.0, 7.8, 6.0, 40, 24, -18)
    return form.paint(shades('#c57d3a', gloss=0.8))


def pitchblende():
    """Heavy black grapes with a yellow green bloom."""
    form = Form()
    for x, y, r in ((11.0, 4.8, 3.0), (5.2, 5.0, 3.6), (12.2, 9.4, 3.0), (3.6, 10.2, 2.9), (8.4, 9.2, 3.8), (6.0, 13.0, 2.2), (11.4, 13.0, 2.2)):
        bead(form, x, y, r, r * 0.92)
    form.patch(3, 7, 6, 5, 1, 1).patch(5, 10, 12, 4, 1, 1).patch(8, 3, 12, 3, 1, 1)
    return form.paint(shades('#4a5440', gloss=0.95), shades('#b4c83c', gloss=0.7))


def coltan():
    """Ribbed black tablets with a rainbow tarnish."""
    form = Form()
    slab = planes((0.62, (1, 0, 0)), (0.88, (0, 1, 0)), (0.3, (0, 0, 1)), (0.62, (1, 0, 0.9), (1, 0, -0.9)), (0.98, (0, 1, 0.8), (0, 1, -0.8)))
    solid(form, slab, 10.8, 8.8, 5.0, -34, 18, 34, bias=-0.6)
    solid(form, slab, 6.2, 7.8, 6.6, 34, 18, -14, bias=-0.6)
    for x, y in form.spots('f'):
        if form.ix[y, x] in (2, 3) and x < 11:
            form.shift(x, y, 1 if (x * 4 - y) % 12 < 4 else 0)
        band = x + y * 1.6
        if form.ix[y, x] > 1 and 13 < band < 19:
            form.mat[y, x] = 1 + int((band - 13) / 2)
            form.shift(x, y, 1)
    return form.paint(shades('#5a5a70', gloss=0.95), shades('#c08a50'), shades('#9a62a4'), shades('#5a80c0'))


def zircon():
    """Four sided prism with a pyramid on both ends."""
    form = Form()
    gem = planes((0.4, *ring(4)[:2]), (0.72, *ring(4, 0.78)))
    solid(form, gem, 12.2, 11.4, 4.4, 36, 14, 28)
    solid(form, gem, 6.8, 7.6, 7.4, 40, 14, -30)
    return form.paint(shades('#b8603c', gloss=0.9))


def lepidolite():
    """Little books of lilac mica."""
    form = Form()
    book = planes((0.85, *ring(6)[:3]), (0.5, (0, 1, 0)))
    for x, y, size, yaw, pitch, roll in ((11.0, 5.4, 3.6, 10, 42, -22), (4.8, 7.6, 3.8, 25, 46, 24), (9.8, 11.0, 4.1, 0, 36, 4)):
        solid(form, book, x, y, size, yaw, pitch, roll)
    for x, y in form.spots('f'):
        if form.ix[y, x] <= 4 and (y * 3 + x) % 6 < 3 and form.filled(x, y - 1):
            form.shift(x, y, -1 if y % 2 else 1)
    return form.paint(shades('#b28ac8', gloss=0.85))


def barite():
    """Crest of thin pale blades."""
    form = Form()
    blade = planes((0.2, (0, 0, 1)), (0.8, (1, 0.9, 0), (-1, 0.9, 0)), (0.86, (0, 0.4, 1), (0, -0.4, 1)))
    for x, y, size, yaw, roll in ((11.6, 8.4, 4.9, -54, 26), (4.3, 8.6, 4.9, 56, -24), (8.2, 8.0, 6.3, 60, 4)):
        solid(form, blade, x, y, size, yaw, 14, roll, bias=0.6)
    form.line(10, 5, 8, 9, 5).line(11, 7, 9, 11, 5).line(3, 10, 2, 12, 5)
    return form.paint(shades('#bccdda'))


def halite():
    """Pink cubes with a sunken top."""
    form = Form()
    solid(form, BOX, 12.0, 5.2, 2.5, 34, 26, contrast=0.7, bias=0.6)
    solid(form, BOX, 6.8, 8.4, 4.4, 45, 30, contrast=0.7, bias=0.6)
    solid(form, BOX, 12.2, 12.2, 2.0, 50, 26, contrast=0.7, bias=0.6)
    form.crystal((4, [(6.8, 3.2), (10.6, 5.0), (6.8, 6.8), (3.0, 5.0)]), soft=None)
    form.crystal((3, [(6.8, 3.2), (10.6, 5.0), (8.6, 5.8), (5.0, 4.2)]), soft=None)
    form.line(2, 11, 5, 13, 6).line(2, 9, 2, 10, 6).line(9, 13, 10, 12, 5).line(8, 12, 9, 12, 5)
    return form.paint(shades('#efc3ba'))


def sylvite():
    """Cubes with cut corners."""
    form = Form()
    cut = planes((1, *CUBE), (1.46, *OCTAHEDRON))
    solid(form, cut, 12.0, 11.4, 2.3, 30, 26)
    solid(form, cut, 6.8, 7.2, 4.4, 42, 28)
    return form.paint(shades('#e08a5c', gloss=0.85))


def fluorite():
    """Octahedron with a green zone at its foot."""
    form = Form()
    solid(form, OCTA, 12.4, 11.6, 3.2, 25, 14)
    solid(form, OCTA, 6.8, 7.6, 6.6, 24, 14)
    for x, y in form.spots('fo'):
        if y > 10 or (y == 10 and x % 2):
            form.mat[y, x] = 1
    return form.paint(shades('#9a6ad8', gloss=0.95), shades('#4fb8b0', gloss=0.95))


def borax():
    """Short white prisms with a chalky skin."""
    form = Form()
    gem = planes((0.62, (1, 0, 0)), (0.5, (0, 0, 1)), (0.66, (1, 0, 1), (1, 0, -1)), (0.82, (0.15, 1, 0.1)), (0.9, (0.7, 1, 0.8), (-0.7, 1, 0.8)))
    solid(form, gem, 11.4, 9.8, 4.3, 40, 24, 24, contrast=0.8, bias=0.4)
    solid(form, gem, 5.8, 8.2, 6.4, 28, 26, -12, contrast=0.8, bias=0.4)
    form.line(6, 7, 6, 10, 5).line(8, 9, 8, 12, 3).line(12, 9, 12, 11, 5)
    form.stamp('55\n.5', 3, 11).stamp('3', 7, 6).stamp('5.\n55', 9, 12)
    return form.paint(shades('#dcdfd5'))


def apatite():
    """Six sided prisms with a flat end."""
    form = Form()
    gem = planes((0.46, *ring(6)[:3]), (0.94, (0, 1, 0)), (0.94, *ring(6, 1.2)))
    solid(form, gem, 11.8, 9.6, 4.8, 10, 28, 26)
    solid(form, gem, 6.4, 7.8, 7.2, 16, 28, -14)
    return form.paint(shades('#3fa8a0', gloss=0.95))


def stibnite():
    """Sheaf of long steel grey needles."""
    form = Form()
    for angle, length, width in ((4, 12.4, 1.0), (86, 12.4, 1.0), (24, 14.6, 1.05), (66, 14.6, 1.05), (45, 17.4, 1.2)):
        dx, dy = math.sin(math.radians(angle)), -math.cos(math.radians(angle))
        form.prism(2.6 + dx, 13.4 + dy, 2.6 + dx * length, 13.4 + dy * length, width, light=7, front=5, side=3, tip=2.2, share=0.1)
    return form.paint(shades('#7f8ba0'))


def cinnabar():
    """Scarlet crystals on white dolomite."""
    form = Form()
    rock(form, 6, (8, 11.4, 6.6, 0.56))
    gem = planes((0.7, *ring(3, 0.62)))
    solid(form, gem, 11.4, 6.6, 3.7, 42, 20, 12, bias=-0.7)
    solid(form, gem, 5.8, 6.6, 4.9, 12, 24, -14, bias=-0.7)
    solid(form, gem, 9.4, 11.8, 2.0, 30, 20, 0, bias=-0.7)
    form.line(3, 6, 6, 3, 6).line(4, 6, 5, 5, 7).line(11, 7, 13, 5, 6)
    return form.paint(shades('#d8283a', gloss=0.75), shades('#d8d4cc', gloss=0.8))


def iridosmine():
    """Bright flat grains of metal in pale end rock."""
    form = Form()
    rock(form, 12, (8, 8.8, 7.0, 0.82))
    flake = planes((0.85, *ring(6)[:3]), (0.26, (0, 1, 0)))
    for x, y, size, yaw, pitch, roll in ((10.8, 5.0, 3.4, 0, 48, -24), (4.8, 7.4, 3.6, 20, 54, 26), (10.4, 10.8, 3.8, 10, 46, 8)):
        solid(form, flake, x, y, size, yaw, pitch, roll, bias=-0.5)
    form.line(3, 8, 6, 5, 7).line(10, 6, 12, 4, 7).line(9, 10, 11, 8, 7)
    return form.paint(shades('#b8c8dc'), shades('#d6d79c', gloss=0.5))


MINERALS = {f.__name__: f for f in (
    bauxite, cassiterite, galena, ilmenite, chromite, pentlandite, wolframite, molybdenite, monazite, pitchblende, coltan, zircon,
    lepidolite, barite, halite, sylvite, fluorite, borax, apatite, stibnite, cinnabar, iridosmine)}
