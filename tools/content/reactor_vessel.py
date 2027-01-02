"""Everything around the big reactor: controller, port, rack for spent fuel and breeding blanket. The casing itself is in art/blocks.py."""
import math

from art import blocks
from art.core import Canvas, mix
from art.materials import *
from art.model import Machine, Ref

from .fission_core import light

CASING = Ref('atomworks:block/reactor_casing')
WALL = Paint('reactorwall', lambda w, h, rnd, edges: blocks.single(blocks.reactor_casing), ao=False)
SIDES = ('north', 'east', 'south', 'west', 'up', 'down')


def controller(g):
    """Two models, the screen only works after the vessel is complete."""
    m = Machine(g, 'reactor_controller', particle=dark_steel)
    for name, on in (('block', False), ('formed', True)):
        b = m.part(name, moving=False)
        cube = b.box((0, 0, 0), (16, 16, 16), CASING, north=WALL)
        b.decal(cube, 'north', 2, 2, 12, 12, steel.panel(1), depth=0.5)
        face = b.boxes[-1]
        b.decal(face, 'north', 1, 1, 7, 6, screen('cyan') if on else Paint('screenoff', lambda w, h, rnd, edges: Canvas(w, h, '#10181c').stamp(['1' * w], 0, 0, {'1': '#1c282e'}), ao=False))
        b.decal(face, 'north', 9, 1, 2, 6, dark_steel.dark())
        for i, color in enumerate(('green', 'yellow', 'red')):
            b.decal(b.boxes[-1 - i], 'north', 0.5, 0.5 + i * 2, 1, 1, glow(color) if on and i == 0 else lamp_off())
        b.decal(face, 'north', 1, 8, 5, 3, dark_steel.dark())
        for x in (1.5, 3.5):
            b.decal(face, 'north', x, 8.5, 1, 2, brass.plate(1), depth=0.5)
        b.decal(face, 'north', 7, 8, 4, 3, RED_KEY, depth=0.7)
    m.item('formed')
    m.save()
    turns = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}}
    g.blockstate('reactor_controller', {'facing=%s,formed=%s' % (f, str(on).lower()): dict(model=m.model_id('formed' if on else 'block'), **t)
                                        for f, t in turns.items() for on in (False, True)})
    g.drop_self('reactor_controller')


RED_KEY = Paint('redkey', lambda w, h, rnd, edges: Canvas(w, h, RED[2]).stamp(['3' * w, '3' + '.' * (w - 2) + '1', '1' * w], 0, 0, {'3': RED[3], '1': RED[1]}), ao=False)


def port(g):
    m = Machine(g, 'reactor_port', particle=dark_steel)
    for name, on in (('block', False), ('connected', True)):
        b = m.part(name, moving=False)
        cube = b.box((0, 0, 0), (16, 16, 16), WALL)
        for side in SIDES:
            b.bore(cube, side, size=8, depth=1.5, wall=copper.dark(-1), floor=dark_steel.dark(-3) + grille(1, 1, 6, 6))
        for side in SIDES:
            axis = {'west': 'x', 'east': 'x', 'down': 'y', 'up': 'y'}.get(side, 'z')
            far = side in ('east', 'up', 'south')
            b.ring(9.6, 0.9, 15.9 if far else -0.35, 16.35 if far else 0.1, copper, axis, close=(far is False, far))
            for x, y in ((3, 3), (12, 12)):
                b.decal(cube, side, x, y, 1, 1, glow('green') if on else lamp_off())
    m.item('connected')
    m.save()
    g.blockstate('reactor_port', {'connected=%s' % str(on).lower(): {'model': m.model_id('connected' if on else 'block')} for on in (False, True)})
    g.drop_self('reactor_port')


def halo(x, y):
    return 0.95 - 0.8 * (x * x + y * y)


def curtain(x, y):
    return (0.75 - 0.5 * abs(y)) * (0.55 + 0.45 * math.cos(x * math.pi * 2))


def rack(g):
    """Open grid for four rods, made to stand on the floor of a pool."""
    m = Machine(g, 'spent_fuel_rack', particle=steel)
    b = m.part('block')
    b.box((0, 0, 0), (16, 1, 16), dark_steel.plate(1), down=dark_steel.panel(2))
    b.legs((0, 1, 0), (16, 15, 16), 1.5, steel.plate())
    for y in (3, 11):
        for z in (0.25, 14.75):
            b.box((1.5, y, z), (14.5, y + 2, z + 1), steel.plate(-1))
            b.box((z, y, 1.5), (z + 1, y + 2, 14.5), steel.plate(-1))
        b.box((7.5, y, 1.25), (8.5, y + 2, 14.75), dark_steel)
        b.box((1.25, y, 7.5), (7.5, y + 2, 8.5), dark_steel)
        b.box((8.5, y, 7.5), (14.75, y + 2, 8.5), dark_steel)
    for x in (4.5, 11.5):
        for z in (4.5, 11.5):
            b.ring(4.6, 0.8, 1, 2.5, brass, center=(x, z))
    for name, shades in (('rod_hot', ('#7a2410', '#d8561c', '#ffb050')), ('rod_cold', ('#3e342e', '#6a5c50', '#8f8070'))):
        register(shades)

        def mark(c, rnd, shades=shades):
            for x in range(c.w):
                for y in (0, 3, 6, 9):
                    c.set(x, y, shades[2 if x == 0 else 1 if x < c.w - 1 else 0])
        plug = Paint('rackplug' + name, lambda w, h, rnd, edges, s=shades: Canvas(w, h, s[1]).stamp(['22.', '2.0', '.00'], 0, 0, {'2': s[2], '0': s[0]}))
        r = m.part(name)
        r.column(2.6, 1.2, 13.6, dark_steel.round() + mark, at=(4.5, 4.5), up=plug)
        r.column(1, 13.6, 14.6, brass, at=(4.5, 4.5))
    q = m.part('glow')
    q.disc(13, 2, light(halo))
    for z in (2, 8, 14):
        for side in ('north', 'south'):
            q.box((1.5, 1.2, z), (14.5, 14.5, z), None, solid=False, ao=False, **{side: light(curtain)})
        for side in ('west', 'east'):
            q.box((z, 1.2, 1.5), (z, 14.5, 14.5), None, solid=False, ao=False, **{side: light(curtain)})
    m.item('block', *(('rod_cold', (x, 0, z)) for x in (0, 7) for z in (0, 7)))
    m.save()
    g.blockstate('spent_fuel_rack', {'': {'model': m.model_id('block')}})
    g.drop_self('spent_fuel_rack')


GREEN = ('#0c3a12', '#1f8a2c', '#5fe04a')


def cell_light(x, y):
    return 0.85 - 0.5 * y * y


def blanket(g):
    """Wall block with upright tubes behind a window on every side, pebbles of lithium fill the tubes."""
    m = Machine(g, 'breeding_blanket', particle=dark_steel)
    b = m.part('block')
    core = b.box((2, 2, 2), (14, 14, 14), graphite.dark(-1))
    b.frame((0, 0, 0), (16, 16, 16), 2, dark_steel.plate(1))
    caps = [b.box((2, y, 2), (14, y + 2, 14), dark_steel.panel(1)) for y in (0, 14)]
    for cap, face in zip(caps, ('down', 'up')):
        b.decal(cap, face, 3, 3, 6, 6, copper.cap(1))

    def holders(p):
        for x in (3.5, 6.5, 9.5, 12.5):
            p.box((x - 1, 2, 1), (x + 1, 3.5, 2), brass)
            p.box((x - 1, 12.5, 1), (x + 1, 14, 2), brass)
            p.box((x - 0.5, 3.5, 1.3), (x + 0.5, 12.5, 2), dark_steel.round())
    b.around(holders)

    def pebbles(w, h, rnd, edges):
        out = Canvas(w, h)
        shades = register(['#6e7078', '#8f9299', '#b4b7bb', '#d6d8d6'])
        for y in range(h):
            for x in range(w):
                out.set(x, y, shades[(3 if x == 0 else 1) if (y + x) % 3 else (2 if x == 0 else 0)])
        return out
    m.part('lithium').around(lambda p: [p.box((x - 1, 3.5, 0.9), (x + 1, 12.5, 2), Paint('pebbles', pebbles, ao=False)) for x in (3.5, 6.5, 9.5, 12.5)])

    def shine(p):
        for x in (5, 8, 11):
            p.box((x - 0.5, 2, 1.95), (x + 0.5, 14, 1.95), None, north=light(cell_light, GREEN), solid=False, ao=False)
        p.box((2, 2, 0.6), (14, 14, 0.6), None, north=light(lambda x, y: 0.3 - 0.2 * (x * x + y * y), GREEN), solid=False, ao=False)
    m.part('glow').around(shine)
    m.item('block', 'lithium')
    m.save()
    g.blockstate('breeding_blanket', {'': {'model': m.model_id('block')}})
    g.drop_self('breeding_blanket')


WASTE_GLASS = Material('waste_glass', ['#0b3a20', '#0f4d2a', '#166335', '#227a41', '#378f50', '#55a467', '#82bd88', '#b4dcb2'], 4, 'h', 0.3, 0.8, 0.2)

TREFOIL_ART = [
    '3333333333333332',
    '3..............1',
    '3..kk......kk..1',
    '3.kkkk....kkkk.1',
    '3.kkkk....kkkk.1',
    '3kkkkk....kkkkk1',
    '3kkkkkk..kkkkkk1',
    '3kkkkk.kk.kkkkk1',
    '3......kk......1',
    '3..............1',
    '3......kk......1',
    '3.....kkkk.....1',
    '3....kkkkkk....1',
    '3....kkkkkk....1',
    '3.....kkkk.....1',
    '2111111111111111',
]
TREFOIL = Paint('trefoil', None, ao=False)
TREFOIL.picture = Canvas(16, 16, YELLOW[2]).stamp(TREFOIL_ART, 0, 0, {'1': YELLOW[1], '2': YELLOW[2], '3': YELLOW[3], 'k': BLACK[1]})


def cask(g):
    """Thick barrel with cooling ribs. The open one shows the glass inside, the sealed one has a bolted lid."""
    m = Machine(g, 'waste_cask', particle=steel)
    b = m.part('block', moving=False)
    b.octagon(14, 0, 2, dark_steel.facet(1), ends=dark_steel.lid())
    b.ring(13, 2.5, 2, 13, steel.facet(1), inner=lead.dark(-1), close=(False, False))
    for y in (3.5, 6, 8.5, 11):
        b.ring(14, 0.5, y, y + 0.8, steel.facet(0), close=(True, True), inner=steel)
    b.around(lambda p: p.box((4.5, 4.2, 0.6), (11.5, 11.2, 2.2), YELLOW_PLATE, north=TREFOIL, ao=False), 2)
    for x in (0.4, 13.6):
        b.rod('x', (9, 8), 2.5, x, x + 2, brass.round(), ends=brass.lathe(1))
    b.ring(14, 3, 13, 14, dark_steel.facet(1), inner=lead.dark())
    b.disc(8, 2.2, lead.dark(-2))
    can = m.part('can', moving=False)
    can.octagon(7, 2.2, 11.5, WASTE_GLASS.facet(1), ends=WASTE_GLASS.lid())
    lid = m.part('lid', moving=False)
    lid.octagon(14, 14, 15.2, lead.facet(1), ends=lead.lid())
    lid.octagon(7, 15.2, 16, dark_steel.facet(0), ends=dark_steel.lid())
    lid.studs([(8 + 5.2 * math.cos(k * math.pi / 4 + 0.39), 8 + 5.2 * math.sin(k * math.pi / 4 + 0.39)) for k in range(8)], 15.2)
    m.item('block', 'lid')
    m.save()
    g.multipart('waste_cask', [{'apply': {'model': m.model_id('block')}}, {'when': {'sealed': 'true'}, 'apply': {'model': m.model_id('lid')}},
                               {'when': {'sealed': 'false', 'filled': 'true'}, 'apply': {'model': m.model_id('can')}}])
    g.data('loot_table/blocks/waste_cask', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                   'entries': [{'type': 'minecraft:item', 'name': 'atomworks:waste_cask', 'functions': [
                       {'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['atomworks:sealed_waste']}]}]}],
        'random_sequence': 'atomworks:blocks/waste_cask',
    })
    g.tag('item', 'cask_waste', 'vitrified_waste', 'spent_fuel_rod')
    tip = lambda key, text: g.lang('block.atomworks.waste_cask.tooltip.' + key, text)
    tip('summary', 'Holds _16_ pieces of _Vitrified Waste_ or _Spent Fuel Rods_.')
    tip('condition1', 'When clicked with a lead plate')
    tip('behaviour1', '_Seals_ the cask. Nothing _radiates_ out of it any more and you can carry it with everything inside.')
    tip('condition2', 'When wrenched')
    tip('behaviour2', '_Opens_ the cask again.')
    g.lang('item.atomworks.waste_cask.contents', 'Sealed: %s x%s')
    g.lang('goggles.atomworks.cask_sealed', 'Sealed, no radiation')
    g.lang('goggles.atomworks.cask_open', 'Open. Close it with a lead plate.')


YELLOW_PLATE = Paint('yellowplate', lambda w, h, rnd, edges: Canvas(w, h, YELLOW[2]).stamp(['3' * w, *['3' + '.' * (w - 2) + '1'] * (h - 2), '1' * w], 0, 0, {'3': YELLOW[3], '1': YELLOW[1]}), ao=False)


def build(g):
    controller(g)
    port(g)
    rack(g)
    blanket(g)
    cask(g)
