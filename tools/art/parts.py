"""Materials and components. Same rules as the element items: clear shape, few tones, tinted outline, free space around it."""
import math

import numpy as np

from . import sprites
from .core import mix
from .gems import grains, lumps
from .palette import bar_ramp, gem_ramp, metal_ramp
from .sprites import EMPTY, SIZE, Sprite, disc, lathe, tones

STEEL, DARK, COPPER, BRASS, GLASS, PAPER = '#a3adb9', '#4a4f5e', '#c37a4e', '#d8a648', '#a5c3d2', '#dfe2e4'


def pic(rows, x, y, *colors, outline=True, contrast=1.0):
    s = Sprite().pic(rows, x, y)
    return (s.outline() if outline else s).canvas(*(tones(c, contrast) for c in colors))


def heap(color, *grains, contrast=1.0):
    """Powder, the other colors are mixed in as single grains."""
    s = sprites.dust()
    for y in range(SIZE):
        for x in range(SIZE):
            if grains and s.ix[y, x] > 3 and (x * 7 + y * 5) % 9 < 5:
                s.mat[y, x] = 1 + (x * 3 + y * 7) % len(grains)
    return s.canvas(tones(color, contrast), *(tones(g) for g in grains))


def rod(window, seed=0, tip=STEEL):
    """Fuel rod with metal ends and a row of pellets behind the glass."""
    s, at = lathe(lambda t: 2.1, (2.6, 13.4), (13.4, 2.6), (7, 6, 5, 4))
    for (x, y), t in at.items():
        if t < 3 or t > 12.3:
            s.mat[y, x] = 1
        elif int(t / 1.9 + seed) % 2 and s.ix[y, x] < 7:
            s.ix[y, x] -= 1
    return s.outline().canvas(tones(window, 1.15), tones(tip))


def boule(body, shadow):
    """Single crystal pulled from a melt: a pointed cone and a long round body with growth rings."""
    return Sprite().art([
        '...77...',
        '..8765..',
        '.877655.',
        '87766554',
        '87766554',
        '87666554',
        '76555443',
        '87666554',
        '87666544',
        '87665544',
        '76554433',
        '87665544',
        '76655443',
        '.655443.',
    ], 4, 1).outline().canvas(gem_ramp(body, shadow))


def wafer(color, shine):
    """Thin slice full of square chips, the light breaks into bands of color on them."""
    s, at = disc(8, 8, 6)
    for (x, y), (dx, dy) in at.items():
        band = dx + dy
        s.set(x, y, 7 if -4 < band < -1 else 6, 1 + min(len(shine) - 1, max(0, int((band + 7) / 14 * len(shine)))))
        if (x - 2) % 4 == 3 or (y - 2) % 4 == 3:
            s.ix[y, x] -= 2
        if math.hypot(dx, dy) > 5.2:
            s.set(x, y, 7 if band < -2 else 5, 0)
    s.ix[13, :] = EMPTY
    s.outline().mat[s.ix < 3] = 0
    return s.canvas(tones(color), *(tones(mix(color, c, 0.85)) for c in shine))


def lens(color, ring):
    """Polished crystal in a metal ring."""
    s, at = disc(8, 8, 5.9)
    for (x, y), (dx, dy) in at.items():
        r, side = math.hypot(dx, dy), dx + dy
        if r > 4.1:
            s.set(x, y, 7 if side < -3 else 6 if side < 1 else 4 if side < 4 else 3, 1)
        elif r > 3.2:
            s.set(x, y, 2 if side < 0 else 5, 1)
        else:
            s.set(x, y, 8 if (x, y) in ((6, 6), (7, 6), (6, 7)) else 6 if side < 0 else 5 if side < 2.4 else 7, 0)
    return s.outline().canvas(tones(color, 1.2), tones(ring))


def alumina():
    return heap('#dfe6ea')


def caustic_soda():
    return pic([
        '...abfed..',
        '...ffeed..',
        '....655...',
        '.86666555.',
        '8766666554',
        '876jj66554',
        '87jpqj6554',
        '8jpqqpj554',
        '87jpqj6554',
        '876jj66544',
        '.66555544.',
    ], 3, 3, '#e2e8ec', '#3f6fc0', '#d04a44')


def yellowcake():
    return pic([
        '....hhg...',
        '..hihggf..',
        '.higgfgff.',
        'hggfgffefe',
        '7888777665',
        '5766655544',
        'ofofofofof',
        '.55544443.',
    ], 3, 4, '#8d97a6', '#ecc92c', '#d9b23a')


def enriched_uranium():
    return sprites.Sprite().pic(['.788.', '87776', '65554', '65544', '.544.'], 6, 2).outline().over(
        Sprite().pic(['.788.', '87776', '65554', '65544', '.544.'], 2, 8).outline()).over(
        Sprite().pic(['.788.', '87776', '65554', '65544', '.544.'], 9, 8).outline()).canvas(tones('#74c23a', 1.2))


def depleted_uranium():
    return pic([
        '..77666..',
        '877766655',
        '766655544',
        '855555443',
        '6665h5443',
        '666hhh443',
        '66hh0gg43',
        '6hhggggf3',
        '655555443',
        '766655544',
        '.5544433.',
    ], 3, 3, '#66724c', '#e6bd3c')


def slag():
    return lumps('front', 9).canvas(gem_ramp('#7d7068', '#231c20'))


def anode_sludge():
    return grains(lumps('left', 8), 4, 6).canvas(gem_ramp('#5d5870', '#15121f'), gem_ramp('#ffe07a', '#8a5a1c'))


def light_lanthanide_concentrate():
    return heap('#dcd6cc', '#e7b6cc', '#d6e0a2', '#c9b9e4')


def heavy_lanthanide_concentrate():
    return heap('#c0a296', '#d98e6e', '#cf7f9c', '#a9c486')


def platinum_group_residue():
    return pic([
        '....fhf...',
        '..fegffd..',
        '.feffhfedd',
        '7efdffedde',
        '8877eedd76',
        '7666777665',
        '.55666655.',
        '...5555...',
    ], 3, 5, '#e3e6e8', '#5c5e6a')


def graphite_electrode():
    s, at = lathe(lambda t: 2 if t < 0.8 or t > 12.4 else 2.6, (3, 13), (12.6, 3.4), (6, 7, 6, 5, 4, 3))
    for (x, y), t in at.items():
        if t < 3.6:
            s.set(x, y, 8 if t < 1.7 else 6 if t < 2.7 else 5, 1 if t < 2.7 else 2)
    return s.outline().canvas(tones('#565863'), tones('#f3a63a', 1.2), tones('#b0502e'))


def carbon_fiber():
    s = Sprite()
    for y in range(3, 13):
        for x in range(3, 13):
            over = ((x - 3) // 2 + (y - 3) // 2) % 2
            s.set(x, y, (6 if (x - 3) % 2 == 0 else 4) if over else (5 if (y - 3) % 2 == 0 else 3))
    return s.outline().canvas(tones('#5a5e6c', 1.15))


def polymer_sheet():
    return sprites.plate().canvas(bar_ramp('#f2ae5a', '#8c4a1c'))


def silicon_boule():
    return boule('#93a2d0', '#272f5c')


def silicon_wafer():
    return wafer('#7f8cae', ('#7fa8f0', '#6fd0d8', '#7fd68c', '#e6d068', '#ec9a6a', '#d87fc8'))


def gallium_arsenide_boule():
    return boule('#a487c4', '#38204e')


def gallium_arsenide_wafer():
    return wafer('#6d5a86', ('#8f78e0', '#b070d8', '#d870a8', '#e88f6c'))


def ruby_boule():
    return boule('#f0506a', '#6c0e34')


def ruby_lens():
    return lens('#d8344e', BRASS)


def garnet_boule():
    return boule('#bf7cf2', '#46207c')


def garnet_lens():
    return lens('#a868dc', STEEL)


def excimer(gas=None):
    return pic([
        '..f......f..',
        '..e......e..',
        '876888888765',
        '876777777654',
        '866kkkkkk554',
        '866rrrrrr554',
        '766qqqqqq544',
        '766kkkkkk543',
        '655666666443',
        '..e......e..',
        '..d......d..',
    ], 2, 2, '#b4c3cc', BRASS, gas or '#8fa4b0')


def empty_excimer_cell():
    return pic([
        '..f......f..',
        '..e......e..',
        '876jjjjjj765',
        '876prqonn654',
        '866qoonnn554',
        '866onnnnm554',
        '766nnnnmm544',
        '655jjjjjj443',
        '..e......e..',
        '..d......d..',
    ], 2, 3, '#a9b4c0', BRASS, '#8fb0c0')


def excimer_cell():
    return pic([
        '..f......f..',
        '..e......e..',
        '876jjjjjj765',
        '876nopqpn654',
        '866prrrrp554',
        '866prrrrp554',
        '766nopqpn544',
        '655jjjjjj443',
        '..e......e..',
        '..d......d..',
    ], 2, 3, '#a9b4c0', BRASS, '#9a5ce6')


GOLD = ('#ffdc6e', '#8a4a14')
# Left, upper and lower corner of the tilted board, the right one follows from them.
BOARD = ((1.3, 7.2), (9.6, 2.9), (6.4, 10.6))


def slab(corners, height, face, side=0):
    """Tilted block. The function face(u, v) gives tone and material of the upper side, u runs along the long edge."""
    (lx, ly), (tx, ty), (bx, by) = corners
    ax, ay, cx, cy = tx - lx, ty - ly, bx - lx, by - ly
    size = ax * cy - ay * cx
    s = Sprite()
    for y in range(SIZE):
        for x in range(SIZE):
            for drop in range(height, -1, -1):
                px, py = x + 0.5 - lx, y + 0.5 - drop - ly
                u, v = (px * cy - py * cx) / size, (ax * py - ay * px) / size
                if 0 <= u <= 1 and 0 <= v <= 1:
                    s.set(x, y, *(face(u, v) if drop == 0 else (4 if u < 0.12 else 3, side)))
    return s


def chip(face, block, block_face, material=1):
    """Board with golden legs on the long edge in front and a block on top of it."""
    s = slab(BOARD, 2, face).outline()
    for x in (7, 9, 11, 13):
        low = int(np.nonzero(s.ix[:, x] != EMPTY)[0].max())
        for dy, tone in enumerate((8, 6, 4)):
            s.set(x, low - 1 + dy, tone, 2)
    return s.over(slab(block, 1, block_face, material))


def basic_circuit():
    def board(u, v):
        return (7, 2) if v < 0.2 and int(u * 9) % 2 == 0 else (7, 0) if v > 0.86 or 0.8 < u < 0.92 and 0.35 < v < 0.8 else (6 if u + v < 1 else 5, 0)
    s = chip(board, ((5, 6), (9.3, 3.8), (7.8, 7.9)), lambda u, v: (6 if u + v < 0.8 else 5, 1))
    for x, y, tone, material in ((11, 6, 7, 3), (12, 6, 5, 3), (10, 7, 6, 2)):
        s.set(x, y, tone, material)
    return s.canvas(metal_ramp('#5cc476', '#0f4a3a'), metal_ramp('#5a5f74', '#15151f'), metal_ramp(*GOLD), metal_ramp('#f0705a', '#7a1c1c'))


def processor():
    s = chip(lambda u, v: (6 if u < 0.1 or v < 0.12 else 5, 0), ((3.9, 6.5), (9.7, 3.5), (7.9, 9)),
             lambda u, v: (8 if u + v < 0.35 else 7 if abs(u - v - 0.25) < 0.13 else 6 if u + v < 1.2 else 5, 1))
    return s.canvas(metal_ramp('#5d6479', '#171923'), bar_ramp('#cfd9e4', '#4a566a'), metal_ramp(*GOLD))


def quantum_processor():
    def board(u, v):
        lit, rim = u < 0.1 or v < 0.14, u > 0.9 or v > 0.86
        return (7 if lit else 6 if rim else 4, 2 if lit or rim else 0)
    s = chip(board, ((5, 6.2), (9.6, 3.8), (8, 8.4)), lambda u, v: (8 if max(abs(u - 0.5), abs(v - 0.5)) < 0.22 else 7 if min(abs(u - 0.5), abs(v - 0.5)) < 0.2 else 5, 1))
    return s.canvas(metal_ramp('#6a5cb4', '#1a1440'), metal_ramp('#6ef0ff', '#0c5a9c'), metal_ramp(*GOLD))


def solar_cell():
    return pic([
        '87h76h65h54',
        '76h65h54h44',
        'aahaahaahaa',
        '76h65h55h44',
        '65h55h54h43',
        'aahaahaahaa',
        '65h55h44h43',
        '55h54h44h33',
        'aahaahaahaa',
        '55h44h43h33',
    ], 2, 3, '#3c62b8', '#c3ccd6')


def lithium_cell():
    return pic([
        '..8765..',
        '.877665.',
        '87766554',
        '76655443',
        'hggffeed',
        'hgffrfed',
        'hgfrqfed',
        'hgrqqped',
        'hgffqped',
        'hgfqpeed',
        'hgfpeeed',
        'gffeeedd',
        '76655443',
        '.655443.',
    ], 4, 1, STEEL, '#d8445e', '#f2cf4a')


def neodymium_magnet():
    """Bar magnet, one half red and one half blue."""
    s = sprites.ingot()
    for y in range(SIZE):
        for x in range(SIZE):
            along = x - (y - 7) * 0.55
            s.mat[y, x] = 0 if along < 7 else 1 if along < 9 else 2
    return s.canvas(bar_ramp('#f0685e', '#74142a'), bar_ramp('#e6ebf0', '#5a6474'), bar_ramp('#5f8ef0', '#1c2a80'))


def samarium_magnet():
    return pic([
        '886..886',
        '876..875',
        'hgf..gfe',
        'hgf..gfe',
        'hgf..gfe',
        'hgf..gfe',
        'hggffgfe',
        '.ggfffee',
        '..gffed.',
    ], 4, 4, '#ccd4da', '#c9a94e')


def superconducting_wire():
    """Drum seen from the side, the wire lies in tight turns."""
    s = Sprite()
    for y in range(4, 13):
        for x in range(2, 9):
            s.set(x, y, (7, 7, 6, 6, 5, 5, 4, 4, 3)[y - 4] - (2 if (x + y // 3) % 2 else 0), 0)
    for x, y in ((2, 4), (2, 12)):
        s.set(x, y, EMPTY)
    s.outline()
    drum = Sprite()
    for y in range(SIZE):
        for x in range(SIZE):
            r = math.hypot((x + 0.5 - 10.8) / 3.1, (y + 0.5 - 8.5) / 5.4)
            if r <= 1:
                side = (x - 10.3) / 3.1 + (y - 8) / 5.4
                drum.set(x, y, 1 if r < 0.3 else 3 if r < 0.5 and side < 0 else 7 if side < -0.6 else 6 if side < 0.1 else 5 if side < 0.7 else 4, 1)
    return s.over(drum.outline()).canvas(gem_ramp('#a994ff', '#32208a'), tones('#8d97a8'))


def superconducting_coil():
    s, at = disc(8, 8, 6)
    for (x, y), (dx, dy) in at.items():
        r = math.hypot(dx, dy)
        turn = int((math.atan2(dy, dx) + math.pi) / math.tau * 12)
        s.ix[y, x] = EMPTY if r < 2.6 else (7 if dx + dy < -3 else 6 if dx + dy < 1 else 5 if dx + dy < 4 else 4) - (2 if turn % 2 else 0)
        s.mat[y, x] = 1 if turn % 2 else 0
    return s.outline().canvas(tones('#8878dc'), tones(COPPER))


def turbine_blade():
    return pic([
        '..........76.',
        '.........8766',
        '........87665',
        '.......877654',
        '......8776544',
        '.....8776654.',
        '.....876654..',
        '....8776543..',
        '....876543...',
        '...8765443...',
        '..g766543....',
        '.hgfe54......',
        'hgffed.......',
        '.fedd........',
    ], 2, 1, '#b8c4d2', '#6c6f80')


def empty_fuel_rod():
    return rod('#4d5668')


def uranium_fuel_rod():
    return rod('#7ed03e')


def mox_fuel_rod():
    return rod('#e2702f')


def thorium_fuel_rod():
    return rod('#5cc4a4')


def spent_fuel_rod():
    return rod('#5a5250', tip='#7d8290')


def control_rod():
    """Same form as a fuel rod, but dark and with a warning band at the grip."""
    s, at = lathe(lambda t: 2.1, (2.6, 13.4), (13.4, 2.6), (7, 6, 5, 4))
    for (x, y), t in at.items():
        if t < 2.2 or t > 13:
            s.mat[y, x] = 1
        elif 7.6 < t < 12:
            s.mat[y, x] = 2 if int((t - 7.6) / 1.1) % 2 == 0 else 0
    return s.outline().canvas(tones('#4a4d5e', 1.1), tones(STEEL), tones('#f0b830'))


def empty_ion_trap():
    return sprites.ion_trap().canvas(tones('#7d879c'), tones(COPPER), tones('#4c6484'))


def phosphor(body, shadow):
    """Glowing powder, brighter than a normal one and with a bright outline."""
    s = sprites.dust()
    s.ix[s.ix >= 3] = (s.ix[s.ix >= 3] + 1).clip(3, 8)
    s.ix[(s.ix >= 0) & (s.ix <= 2)] += 1
    return s.canvas(metal_ramp(body, shadow))


def red_phosphor():
    return phosphor('#ff6a52', '#a01430')


def green_phosphor():
    return phosphor('#66f06a', '#0e7a3c')


def blue_phosphor():
    return phosphor('#62a0ff', '#1c2ea8')


def fertilizer():
    return pic([
        '.76.6655.5.',
        '.877666554.',
        '.633333333.',
        '.877666654.',
        '8766g666554',
        '876gh6g6554',
        '8766ghf6554',
        '87666f66544',
        '87666f66544',
        '.766555544.',
    ], 2, 3, '#d8c69c', '#5cae4c')


def iodine_tablets():
    return pic([
        '8777666655',
        'gffffffeee',
        '7666666555',
        '6ln66ln655',
        '6nq66nq655',
        '6666666555',
        '6ln66ln654',
        '6nq66nq654',
        '6666666554',
        '6655555544',
    ], 3, 3, '#c6cfd8', '#8a5cc4', '#b48fd8')


COMPONENTS = {name: f for name, f in list(globals().items()) if callable(f) and getattr(f, '__module__', '') == __name__ and f.__code__.co_argcount == 0}
