"""Materials and components. Same rules as the element items: clear shape, few tones, tinted outline, free space around it."""
import math

from . import sprites
from .core import mix
from .sprites import EMPTY, SIZE, Sprite, disc, lathe, tones

STEEL, DARK, COPPER, BRASS, GLASS, PAPER = '#a3adb9', '#4a4f5e', '#c37a4e', '#d8a648', '#a5c3d2', '#dfe2e4'


def pic(rows, x, y, *colors, outline=True, contrast=1.0):
    s = Sprite().pic(rows, x, y)
    return (s.outline() if outline else s).canvas(*(tones(c, contrast) for c in colors))


def heap(kind, color, *grains, contrast=1.0):
    """Powder, the other colors are mixed in as single grains."""
    s = sprites.dust(kind)
    if grains:
        for y in range(SIZE):
            for x in range(SIZE):
                if s.ix[y, x] > 3 and (x * 7 + y * 5) % 9 < 5:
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


def boule(color):
    """Single crystal pulled from a melt: a long point that ends in a round body."""
    return Sprite().art([
        '...76...',
        '...76...',
        '..8765..',
        '..8765..',
        '.887654.',
        '.887654.',
        '88776554',
        '87876554',
        '87876554',
        '87876554',
        '87866544',
        '76665544',
        '.555444.',
    ], 4, 1).outline().canvas(tones(color, 1.15))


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
    return s.outline().canvas(tones(color), *(tones(mix(color, c, 0.85)) for c in shine))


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
    return heap(1, '#dfe6ea')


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
    return pic([
        '....766...',
        '..7766555.',
        '.876532555',
        '8765323555',
        '7665555444',
        '6532566543',
        '532356543.',
        '.55554443.',
        '..544.43..',
    ], 3, 4, '#6a5f59')


def anode_sludge():
    return pic([
        '....777...',
        '..7766655.',
        '.78666h555',
        '87h6655554',
        '7665n55h44',
        '6655555443',
        '.5n5h54433',
        '..5444433.',
    ], 3, 5, '#4f4a58', '#e2ba4c', '#c3d2dc')


def light_lanthanide_concentrate():
    return heap(1, '#dcd6cc', '#e7b6cc', '#d6e0a2', '#c9b9e4')


def heavy_lanthanide_concentrate():
    return heap(1, '#c0a296', '#d98e6e', '#cf7f9c', '#a9c486')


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
    return sprites.plate().canvas(tones('#e39a40', 1.1))


def silicon_boule():
    return boule('#6e7a9c')


def silicon_wafer():
    return wafer('#7f8cae', ('#7fa8f0', '#6fd0d8', '#7fd68c', '#e6d068', '#ec9a6a', '#d87fc8'))


def gallium_arsenide_boule():
    return boule('#75608f')


def gallium_arsenide_wafer():
    return wafer('#6d5a86', ('#8f78e0', '#b070d8', '#d870a8', '#e88f6c'))


def ruby_boule():
    return boule('#c92f4c')


def ruby_lens():
    return lens('#d8344e', BRASS)


def garnet_boule():
    return boule('#a25fd2')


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


def basic_circuit():
    return pic([
        '66666666665',
        '6e65555565e',
        '65lkkkk5g54',
        '65kqpok5554',
        'e5kponk5e55',
        '65kkkkj5554',
        '655555555g4',
        '6gg5e5e5e54',
        '65555555554',
        '.g.g.g.f.f.',
    ], 2, 3, '#3f9a5a', '#e0b654', '#4a4e5c')


def processor():
    return pic([
        '..h.h.h.h..',
        '.444444443.',
        'h488777764h',
        '.487777654.',
        'h477776554h',
        '.477765554.',
        'h476655544h',
        '.465555444.',
        'h444444443h',
        '..f.f.f.f..',
    ], 2, 3, '#7f8a9a', '#d8ac4a')


def quantum_processor():
    return pic([
        '..h.h.h.h..',
        '.ihhhhhhgf.',
        'hh2222222fh',
        '.h22mpm22f.',
        'hh2mprpm2fh',
        '.h2prrrp2f.',
        'hh2mprpm2eh',
        '.g22mpm22e.',
        'hf2222222eh',
        '.ffffeeeee.',
        '..f.f.f.f..',
    ], 2, 2, '#5a6a9c', '#dcb04c', '#46c8dc')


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
        '..5764...',
        '876665544',
        'ghgffffee',
        'ghfffrfee',
        'ghffrrfee',
        'ghfrrrree',
        'ghffrrfee',
        'ghffrfffd',
        'gffffffed',
        'fffeeeedd',
        '655554443',
    ], 3, 3, STEEL, '#d63f5c', '#f4f1e6')


def neodymium_magnet():
    s, at = lathe(lambda t: 2.4 if t < 0.8 or t > 11 else 3, (2.8, 11.4), (13.4, 5.2), (7, 7, 6, 5, 4, 3))
    for (x, y), t in at.items():
        s.mat[y, x] = 0 if t < 5.2 else 1 if t < 7.2 else 2
    return s.outline().canvas(tones('#d64a48'), tones('#d5dbe0'), tones('#4a70cc'))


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
    return pic([
        'hgg......ff',
        'hgf887766fe',
        'hgf333333fe',
        'hgf877665fe',
        'hgf333333fe',
        'hgf877665fe',
        'hgf333333fe',
        'hgf776554fe',
        'gfe......ed',
        '.......65..',
    ], 2, 3, '#7e6ed6', STEEL)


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
        '........77.',
        '......87766',
        '.....877665',
        '....8776655',
        '...8776655.',
        '..87766554.',
        '..8766554..',
        '.8766554...',
        '.766554....',
        'fe6554.....',
        'gfeed......',
        '.gfed......',
        '..fe.......',
    ], 3, 1, '#a9b3be', '#7d7f8a')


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
    return pic([
        '...7665...',
        '.87666554.',
        '8766655544',
        '.fe.fe.fe.',
        '.fe.fe.fe.',
        '.fe.fe.fe.',
        '.fe.fe.fe.',
        '.fe.fe.fe.',
        '.fe.fe.fe.',
        '.ed.ed.ed.',
    ], 3, 3, STEEL, '#54586a')


def empty_ion_trap():
    return sprites.ion_trap().canvas(tones('#7d879c'), tones(COPPER), tones('#4c6484'))


def phosphor(color, kind):
    """Glowing powder, brighter than a normal one and with a bright outline."""
    s = sprites.dust(kind)
    s.ix[s.ix >= 3] = s.ix[s.ix >= 3].clip(3, 7) + 1
    s.ix[(s.ix >= 0) & (s.ix <= 2)] += 2
    return s.canvas(tones(color, 1.3))


def red_phosphor():
    return phosphor('#f0503c', 0)


def green_phosphor():
    return phosphor('#4ed850', 1)


def blue_phosphor():
    return phosphor('#4a7cf4', 0)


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
