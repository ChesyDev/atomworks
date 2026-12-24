"""Materials and components: which drawing of pixels_items.py gets which colors, each one is a pair of body and shadow."""
import math

from . import sprites
from .core import mix_lab
from .gems import edged, paint
from .palette import fine_ramp, metal_ramp, solid_ramp
from .pixels import PLATES
from .pixels_items import PARTS, PELLET
from .sprites import Sprite, drawing, tones

STEEL, DARK = ('#b4bfcc', '#3d475c'), ('#6a7082', '#1b1d2a')
COPPER, BRASS, GOLD = ('#e08a58', '#6e2a1c'), ('#e9b95a', '#7e4a1a'), ('#ffd85e', '#8a4a14')
WIRE = ('#a48cf6', '#32208a')


def heap(color, *grains, contrast=1.0):
    """Powder with a few small patches of other minerals."""
    s = sprites.dust()
    for n, (x, y) in enumerate(((5, 8), (9, 7), (7, 10), (10, 10), (7, 5))[:2 * len(grains)] if grains else ()):
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            s.mat[y + dy, x + dx] = 1 + n % len(grains)
    return s.canvas(tones(color, contrast), *(tones(g) for g in grains))


def phosphor(body, shadow):
    """Glowing powder, brighter than a normal one and with a bright outline."""
    s = sprites.dust()
    s.ix[s.ix >= 3] = (s.ix[s.ix >= 3] + 1).clip(3, 8)
    s.ix[(s.ix >= 0) & (s.ix <= 2)] += 1
    return s.canvas(metal_ramp(body, shadow))


def pellets():
    """Three fuel pellets."""
    whole = Sprite()
    for x, y in ((5, 1), (2, 8), (8, 8)):
        whole.over(edged(drawing(PELLET, x, y)))
    return whole.canvas(fine_ramp(solid_ramp('#86cf4e', '#1c4e1a')))


def wafer(color, *shine):
    """Thin slice full of small chips. The light breaks on them, so every chip has a color of its own."""
    s, at = sprites.disc(8, 8, 6.2)
    ramps = [fine_ramp(solid_ramp(*color))]
    for n in range(12):
        place = n / 11 * (len(shine) - 1)
        low = min(len(shine) - 2, int(place))
        hue = mix_lab(shine[low], shine[low + 1], place - low)
        ramps.append(fine_ramp(solid_ramp(mix_lab(color[0], hue, 0.8), mix_lab(color[1], hue, 0.25))))
    for (x, y), (dx, dy) in at.items():
        band = dx + dy
        if math.hypot(dx, dy) > 5.3 and abs(band) > 3:
            s.set(x, y, 12 if band < 0 else 8, 0)
            continue
        light = 11 if abs(band + 2.5) < 1.6 else 9
        s.set(x, y, light - 2 * (x % 3 == 2) - 2 * (y % 3 == 2) + (x % 3 == 0 and y % 3 == 0), 1 + min(11, max(0, round((x // 3 + y // 3) * 1.5 - 1.5))))
    s = edged(s)
    s.mat[s.ix < 4] = 0
    return s.canvas(*ramps)


def part(name, *colors):
    return lambda: paint(PARTS[name], *colors)


COMPONENTS = {
    'alumina': lambda: heap('#dfe6ea'),
    'caustic_soda': part('caustic_soda', ('#dde4e8', '#6b7a88'), ('#4a7fd4', '#16285e'), ('#e2584a', '#6a1420')),
    'yellowcake': part('dish', ('#a4aebb', '#3e4a5e'), ('#f4d233', '#9a5a0c')),
    'enriched_uranium': pellets,
    'depleted_uranium': part('depleted_uranium', ('#7f8d5c', '#262e1c'), ('#f0c63e', '#8a5414')),
    'slag': part('slag', ('#8d857f', '#26242a')),
    'anode_sludge': part('anode_sludge', ('#66607c', '#15121f'), ('#ffdc72', '#8a5a1c')),
    'light_lanthanide_concentrate': lambda: heap('#dcd6cc', '#e7b6cc', '#d6e0a2', '#c9b9e4'),
    'heavy_lanthanide_concentrate': lambda: heap('#c0a296', '#d98e6e', '#cf7f9c', '#a9c486'),
    'platinum_group_residue': part('dish', ('#dfe3e6', '#66707c'), ('#62626e', '#17161f')),
    'graphite_electrode': part('graphite_electrode', ('#686874', '#1b1a24'), ('#ffb24a', '#a83412')),
    'carbon_fiber': part('carbon_fiber', ('#666a7a', '#191a26')),
    'polymer_sheet': lambda: drawing(PLATES['soft'], 0, 3).canvas(fine_ramp(solid_ramp('#e0ebe8', '#5c7a7c'))),
    'silicon_boule': part('boule', ('#97a6d6', '#272f5c')),
    'silicon_wafer': lambda: wafer(('#8b98ba', '#2c3454'), '#7fa8f0', '#6fd0d8', '#7fd68c', '#e6d068', '#ec9a6a', '#d87fc8'),
    'gallium_arsenide_boule': part('boule', ('#ab8ecc', '#38204e')),
    'gallium_arsenide_wafer': lambda: wafer(('#78649a', '#2a1c42'), '#7f7cf0', '#a86ce0', '#dc68b0', '#f08c6c'),
    'ruby_boule': part('boule', ('#f0506a', '#6c0e34')),
    'ruby_lens': part('lens', ('#ee3e58', '#7a0c2c'), BRASS),
    'garnet_boule': part('boule', ('#bf7cf2', '#46207c')),
    'garnet_lens': part('lens', ('#b266ea', '#461a7c'), STEEL),
    'empty_excimer_cell': part('empty_excimer_cell', STEEL, BRASS, ('#7fa6b6', '#22404e')),
    'excimer_cell': part('excimer_cell', STEEL, BRASS, ('#a860f0', '#3a1482')),
    'basic_circuit': part('basic_circuit', ('#4fb468', '#0d3e30'), DARK, GOLD, ('#f0604e', '#7a1c1c')),
    'processor': part('processor', ('#5e6680', '#171925'), ('#c4cfdc', '#465066'), GOLD),
    'quantum_processor': part('quantum_processor', ('#7060c0', '#1c1444'), ('#5ee4fa', '#0c5a9c'), GOLD),
    'solar_cell': part('solar_cell', ('#4470cc', '#14224e'), ('#c3ccd6', '#4e5a6c')),
    'lithium_cell': part('lithium_cell', STEEL, ('#e24a62', '#6c1230'), ('#ffe05a', '#b06a14')),
    'neodymium_magnet': part('horseshoe', ('#a9b4c2', '#3a4458'), ('#ea4a40', '#701420'), ('#4a80ee', '#182a72')),
    'samarium_magnet': part('horseshoe', STEEL, ('#ecc04e', '#7a4a16'), ('#cf9a3a', '#643812')),
    'superconducting_wire': part('superconducting_wire', WIRE, STEEL),
    'superconducting_coil': part('superconducting_coil', WIRE, STEEL),
    'turbine_blade': part('turbine_blade', ('#c3cfdc', '#4a5468'), ('#878d9c', '#2c3040')),
    'empty_fuel_rod': part('fuel_rod', ('#9db8c8', '#36505e'), STEEL),
    'uranium_fuel_rod': part('fuel_rod', ('#7ed03e', '#1c5214'), STEEL),
    'mox_fuel_rod': part('fuel_rod', ('#f07c34', '#7a2410'), STEEL),
    'thorium_fuel_rod': part('fuel_rod', ('#58ccaa', '#12503e'), STEEL),
    'spent_fuel_rod': part('fuel_rod', ('#7c5642', '#2a1614'), ('#8a90a0', '#2e3344')),
    'control_rod': part('control_rod', ('#5c6074', '#191a28'), STEEL, ('#f4bc36', '#8a4e10')),
    'empty_ion_trap': lambda: sprites.ion_trap().canvas(*sprites.TRAP_RAMPS, fine_ramp(solid_ramp('#6f94b8', '#22405c'))),
    'red_phosphor': lambda: phosphor('#ff6a52', '#a01430'),
    'green_phosphor': lambda: phosphor('#66f06a', '#0e7a3c'),
    'blue_phosphor': lambda: phosphor('#62a0ff', '#1c2ea8'),
    'fertilizer': part('fertilizer', ('#d2bd8e', '#6a4e2a'), ('#5cb84c', '#1c5424')),
    'iodine_tablets': part('iodine_tablets', ('#c4742e', '#54220e'), ('#e2e8ec', '#6e7c8a'), ('#eee4cc', '#8c7650'), ('#9054e0', '#34186e')),
}
