"""Accumulator, one block. Eight lithium cells around the shaft in a steel frame, the renderer lights the charge bars."""
import json

from art.materials import *
from art.model import Machine

SLEEVE = Material('lithium_sleeve', ['#2a0a24', '#4c0d30', '#7c1540', '#a81a48', '#d8305a', '#f25a78', '#ff94a0', '#ffd4d4'], 4, 'v', 0.3, 0.6, 0.0)
EMBLEM = ['....ww', '..www.', '.wwwk.', 'wwk...']
CELLS = [(u, v) for u in (4, 8, 12) for v in (4, 8, 12) if (u, v) != (8, 8)]
SEGMENTS = 8
MODELS = 'common/src/generated/resources/assets/atomworks/models/'


def sleeve():
    """Printed plastic around a cell with a cream coloured ring near the plus end."""
    def ring(c, rnd, px, py):
        for x in range(c.w):
            c.set(x, 1, '#fff6e2' if x < c.w - 1 else '#d9c3b4')
    return SLEEVE.facet(1) + Deco(ring)


def rack(b):
    for x in (0, 14):
        for z in (0, 14):
            for y in (0, 14):
                b.box((x, y, z), (x + 2, y + 2, z + 2), brass)
    for u in (1, 15):
        for v in (1, 15):
            for axis in 'xyz':
                b.rod(axis, (u, v), 1.5, 2, 14, steel)


def cells(b, axis):
    for u, v in CELLS:
        b.octagon(3.9, 3, 13, sleeve(), axis, (u, v))
        for start in (2, 13):
            b.rod(axis, (u, v), 3.2, start, start + 1, steel.round(), ends=steel.lathe(1))
        for start in (1.5, 14):
            b.rod(axis, (u, v), 1.4, start, start + 0.5, brass)
    for start in (0.5, 13.5):
        b.ring(7.6, 0.9, start, start + 2, dark_steel, axis, inner=dark_steel.dark())


def slots(p, x, paint, first=0, last=SEGMENTS):
    for i in range(first, last):
        y = 2.25 + 1.5 * i
        p.box((x, y, 6.5), (0.75, y + 1, 9.5), paint)


def bars(b, sides):
    """Dark housings with empty slots and a dark lamp above, on the sides without a shaft."""
    def side(p):
        p.box((0.75, 1.75, 5.5), (2, 14.25, 10.5), dark_steel)
        slots(p, 0.5, lamp_off())
        p.box((0, 14.5, 7), (0.25, 15.5, 9), lamp_off())
    b.around(side, sides)


def lying(b):
    rack(b)
    cells(b, 'z')
    bars(b, 2)
    for z in (4, 11):
        b.box((2, 13.5, z), (14, 14.25, z + 1), dark_steel)
    b.box((4, 13.5, 5), (12, 15, 11), steel, up=steel.plate(1) + inset(1, 1, 6, 4, SLEEVE.plate(bevel=0)) + art(EMBLEM, {'w': '#fffdf0', 'k': SLEEVE.shade(-2)}))


def standing(b):
    rack(b)
    cells(b, 'y')
    bars(b, 4)


def charged_icons(g):
    """The icon of a charged accumulator is the empty one plus lit segments."""
    key = lambda name: MODELS + 'block/accumulator/%s.json' % name
    empty = json.loads(g.files[key('item')])
    overrides = []
    for name, charge in (('half', 0.05), ('full', 0.55)):
        lit = json.loads(g.files.pop(key(name)))
        g.asset('models/block/accumulator/item_' + name, {**empty, 'elements': empty['elements'] + lit['elements']})
        overrides.append({'predicate': {'atomworks:charge': charge}, 'model': 'atomworks:block/accumulator/item_' + name})
    path = MODELS + 'item/accumulator.json'
    g.files[path] = (json.dumps({**json.loads(g.files[path]), 'overrides': overrides}, indent=2) + '\n').encode()


def loot(g):
    g.data('loot_table/blocks/accumulator', {
        'type': 'minecraft:block',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'atomworks:accumulator', 'functions': [
                {'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['atomworks:stored_rotation']}]}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}],
        }],
        'random_sequence': 'atomworks:blocks/accumulator',
    })


def build(g):
    m = Machine(g, 'accumulator')
    lying(m.part('lying', moving=False))
    standing(m.part('standing', moving=False))
    slots(m.part('segment'), 0.4, glow('white'), 0, 1)
    m.part('lamp').box((-0.1, 14.5, 7), (0.25, 15.5, 9), glow('white'))
    m.part('half').around(lambda p: slots(p, 0.4, glow('yellow'), 0, 4), 2)
    m.part('full').around(lambda p: slots(p, 0.4, glow('green')), 2)
    m.item('lying', extra=lambda i: i.shaft('z', 0, 16))
    m.save()
    charged_icons(g)
    g.blockstate('accumulator', {
        'axis=y': {'model': m.model_id('standing')},
        'axis=z': {'model': m.model_id('lying')},
        'axis=x': {'model': m.model_id('lying'), 'y': 90},
    })
    loot(g)
    g.name('block', 'accumulator', 'Accumulator')
    g.lang('block.atomworks.accumulator.tooltip.summary', 'Stores _rotation_ for later. It keeps its charge when you break it with a pickaxe.')
    g.lang('block.atomworks.accumulator.tooltip.condition1', 'Without a redstone signal')
    g.lang('block.atomworks.accumulator.tooltip.behaviour1', '_Charges_ from the shaft. More speed means faster charging. A full accumulator needs no stress.')
    g.lang('block.atomworks.accumulator.tooltip.condition2', 'With a redstone signal')
    g.lang('block.atomworks.accumulator.tooltip.behaviour2', 'Turns the shaft with _64 RPM_ until it is empty. It lasts _longer_ when less stress is used.')
    g.lang('item.atomworks.accumulator.charge', 'Charge: %s')
    g.lang('goggles.atomworks.accumulator_charging', 'Charging')
    g.lang('goggles.atomworks.accumulator_discharging', 'Giving rotation')
    g.lang('goggles.atomworks.accumulator_full', 'Full')
    g.lang('goggles.atomworks.accumulator_idle', 'Waiting for rotation')
    g.lang('goggles.atomworks.full_in', 'Full in %s')
    g.lang('goggles.atomworks.empty_in', 'Empty in %s')
