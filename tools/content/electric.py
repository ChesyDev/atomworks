"""Everything that works with electricity: generator, motor, three cables and the battery."""
import json

from art.materials import *
from art.model import Machine

from .beam_pipe import cage

SEGMENTS = 8
TURNS = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
aluminum = Material('aluminum_wire', ['#4a5058', '#69717a', '#87909a', '#a2abb3', '#bac2c8', '#cfd5d9', '#e2e6e8', '#f4f6f6'], 4, 'h', 0.5, 0.8, 0.5)


def mouth(b, w, paint):
    """Bearing around the hole for the shaft at the front."""
    b.ring(w, 1.5, 0, 1, paint, 'z', inner=paint.dark(-2), close=(True, False))
    b.disc(w - 3, 0.95, void(), 'z', side='north')


def terminals(b, y):
    """White insulators with copper tips."""
    for x in (6.5, 9.5):
        b.octagon(2.4, y, y + 1, ceramic, center=(x, 8))
        b.column(1, y + 1, y + 1.6, copper, at=(x, 8))


def generator(g):
    """Copper windings in a steel cage between two heavy end plates."""
    m = Machine(g, 'electric_generator', particle=steel)
    b = m.part('block')
    b.box((2, 0, 2), (14, 2, 14), dark_steel + rivets(1, 3), down=dark_steel.panel(2))
    for z, far in ((1, False), (12.5, True)):
        b.octagon(14, z, z + 2.5, steel.facet(1), 'z', ends=steel.lid())
        for x in (3, 11):
            b.box((x, 1.5, z + 0.25), (x + 2, 5, z + 2.25), dark_steel)
    mouth(b, 9, brass)
    b.octagon(11, 3.5, 12.5, windings(), 'z', close=(False, False))
    for z in (6, 9):
        b.octagon(11.6, z, z + 1, dark_steel.facet(0), 'z')
    cage(b, 'z', 13.4, 3.5, 12.5, steel.facet(0), 1.2, 2.4)
    b.ring(8, 1.2, 15, 15.8, dark_steel, 'z', inner=dark_steel.dark(-2), close=(False, True))
    b.disc(6, 15.1, dark_steel.dark(-1) + grille(1, 1, 4, 4), 'z', side='south')
    box = b.box((4.5, 12.5, 4.5), (11.5, 14.4, 11.5), dark_steel.plate(1), up=dark_steel.panel(1))
    for side in ('west', 'east'):
        b.decal(box, side, None, None, 3, 1, lamp_off())
    terminals(b, 14.4)
    lamp = m.part('lamp')
    lamp.box((4.3, 13, 6.5), (4.55, 13.9, 9.5), glow('white'))
    lamp.box((11.45, 13, 6.5), (11.7, 13.9, 9.5), glow('white'))
    m.item('block', extra=lambda i: i.shaft('z', 0, 2))
    m.save()
    faces(g, m, 'electric_generator')


def motor(g):
    """Round body with cooling fins and flat plates for the speed on four sides."""
    m = Machine(g, 'electric_motor', particle=titanium)
    b = m.part('block')
    b.octagon(11, 2, 13, titanium.facet(0), 'z', close=(False, False))
    for i in range(5):
        z = 3.2 + i * 1.95
        b.octagon(13, z, z + 0.8, titanium.facet(0), 'z')
    b.octagon(13, 0.8, 2.4, dark_steel.facet(1), 'z', ends=dark_steel.lid())
    mouth(b, 8, copper)
    b.octagon(13, 13, 15, dark_steel.facet(1), 'z', ends=dark_steel.lid())
    b.disc(8, 15.05, dark_steel.dark(-1) + grille(1, 1, 6, 6), 'z', side='south', rim=1)
    for a, c in (((5, 13.6, 5), (11, 15.4, 11)), ((5, 0.6, 5), (11, 2.4, 11)), ((0.6, 5, 5), (2.4, 11, 11)), ((13.6, 5, 5), (15.4, 11, 11))):
        b.box(a, c, steel.plate(1))
    for x in (3, 11):
        b.box((x, 0, 3.5), (x + 2, 3.6, 12.5), dark_steel)
    for x, y in ((4.2, 11.8), (11.8, 11.8), (4.2, 4.2), (11.8, 4.2)):
        b.box((x - 0.5, y - 0.5, 0.4), (x + 0.5, y + 0.5, 0.8), brass, ao=False)
    b.ring(13.4, 0.6, 12, 12.6, lamp_off(), 'z')
    m.part('lamp').ring(13.5, 0.6, 11.95, 12.65, glow('white'), 'z')
    m.item('block', extra=lambda i: i.shaft('z', 0, 2))
    m.save()
    faces(g, m, 'electric_motor')


def faces(g, m, id):
    g.blockstate(id, {'facing=' + f: dict(model=m.model_id('block'), **t) for f, t in TURNS.items()})
    g.drop_self(id)


def copper_parts(p, z0, z1):
    p.rod('z', (8, 8), 4, z0, z1, rubber.round())


def aluminum_parts(p, z0, z1):
    for x in (6.5, 9.5):
        for y in (6.5, 9.5):
            p.rod('z', (x, y), 2.6, z0, z1, aluminum.round())


def cold_parts(stripe):
    def build(p, z0, z1):
        p.rod('z', (8, 8), 7, z0, z1, ceramic.round())
        for x, y, w, h in ((8, 11.55, 2, 0.3), (8, 4.45, 2, 0.3), (11.55, 8, 0.3, 2), (4.45, 8, 0.3, 2)):
            p.rod('z', (x, y), (w, h), z0, z1, stripe, ao=False)
    return build


def cable(g, id, width, body, core, clamp, conductor, variants=('',)):
    """A center, an arm for each side and a plug at machines."""
    m = Machine(g, id, particle=rubber)
    rules = []
    low, high = 8 - width / 2, 8 + width / 2
    for name in variants:
        cold = name == 'cold_'
        parts = body[cold] if isinstance(body, tuple) else body
        center = m.part(name + 'core', moving=False)
        core(center, cold)
        arm = m.part(name + 'arm', moving=False)
        parts(arm, 0.5, low)
        arm.rod('z', (8, 8), width + 1, 0, 0.75, clamp)
        plug = m.part(name + 'plug', moving=False)
        parts(plug, 1, low)
        plug.rod('z', (8, 8), width + 4, 0, 1, dark_steel.plate(1))
        plug.rod('z', (8, 8), width + 1.5, 1, 2.5, clamp)
        plug.rod('z', (8, 8), width + 2.5, 2.5, 3, conductor)
        state = {'cold': str(cold).lower()} if len(variants) > 1 else {}
        rules.append({**({'when': state} if state else {}), 'apply': {'model': m.model_id(name + 'core')}})
        for side, turn in TURNS.items():
            for kind, model in (('cable', 'arm'), ('plug', 'plug')):
                rules.append({'when': {**state, side: kind}, 'apply': dict(model=m.model_id(name + model), **turn)})
    m.item('core', 'arm', extra=lambda i: (parts_of(body)(i, high, 15.5), i.rod('z', (8, 8), width + 1, 15.25, 16, clamp)))
    m.save()
    g.multipart(id, rules)
    g.drop_self(id)


def parts_of(body):
    return body[0] if isinstance(body, tuple) else body


def cables(g):
    cable(g, 'copper_cable', 4, copper_parts, lambda p, cold: p.box((6, 6, 6), (10, 10, 10), rubber.plate(bevel=0)), copper, copper)
    cable(g, 'aluminum_cable', 6, aluminum_parts, lambda p, cold: p.box((4.8, 4.8, 4.8), (11.2, 11.2, 11.2), dark_steel.plate(1)), dark_steel, aluminum)
    stripes = glow('cyan'), Paint('coldoff', lambda w, h, rnd, edges: Canvas(w, h, '#3b6c86'), ao=False)

    def core(p, cold):
        p.box((4, 4, 4), (12, 12, 12), ceramic.plate(1))
        for a, c in (((6, 3.8, 6), (10, 12.2, 10)), ((3.8, 6, 6), (12.2, 10, 10)), ((6, 6, 3.8), (10, 10, 12.2))):
            p.box(a, c, stripes[0] if cold else stripes[1], ao=False)
    cable(g, 'superconducting_cable', 8, (cold_parts(stripes[1]), cold_parts(stripes[0])), core, titanium, copper, ('', 'cold_'))


def bar(p, paint, first=0, last=SEGMENTS, x=0.5):
    for i in range(first, last):
        p.box((6, 3 + i * 1.25, x), (10, 4 + i * 1.25, 1), paint)


def battery(g):
    """White module with a charge bar on three sides and one big plug at the front."""
    m = Machine(g, 'lithium_battery', particle=ceramic)
    b = m.part('block')
    b.box((0, 0, 0), (16, 2, 16), dark_steel + rivets(1, 3), down=dark_steel.panel(2))
    b.box((1, 2, 1), (15, 14, 15), ceramic.panel(1))
    for x in (0, 14):
        for z in (0, 14):
            b.box((x, 2, z), (x + 2, 14, z + 2), dark_steel.plate(1))
    lid = b.box((0, 14, 0), (16, 15, 16), dark_steel.plate(1), up=dark_steel.panel(2))
    for x, sign_ in ((4.5, '+'), (11.5, '-')):
        b.octagon(4, 15, 15.5, ceramic, center=(x, 8))
        b.octagon(2.4, 15.5, 16, copper if sign_ == '+' else steel, center=(x, 8))
    b.decal(lid, 'up', None, 2, 7, 1, Paint('redline', lambda w, h, rnd, edges: Canvas(w, h, RED[3]), ao=False))

    def side(p):
        p.box((5, 2.4, 0.7), (11, 13.6, 1.5), dark_steel.dark())
        bar(p, lamp_off(), x=0.6)
    b.around(side, 1, start=1)
    b.around(side, 1, start=2)
    b.around(side, 1, start=3)
    b.ring(8, 1.5, 0, 1.2, copper.facet(0), 'z', inner=copper.dark(-2))
    b.disc(5, 0.9, dark_steel.dark(-3) + grille(1, 1, 3, 3), 'z', side='north')
    for x in (2.6, 12.4):
        b.box((x, 3, 0.7), (x + 1, 13, 1.1), YELLOW_BAR)
    bar(m.part('segment'), glow('white'), 0, 1)
    for name, last, color in (('half', 4, 'yellow'), ('full', 8, 'green')):
        part = m.part(name)
        for turn in (1, 2, 3):
            part.around(lambda p: bar(p, glow(color), 0, last), 1, start=turn)
    m.item('block')
    m.save()
    charged_icons(g)
    g.blockstate('lithium_battery', {'facing=' + f: dict(model=m.model_id('block'), **TURNS[f]) for f in ('north', 'east', 'south', 'west')})
    g.data('loot_table/blocks/lithium_battery', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                   'entries': [{'type': 'minecraft:item', 'name': 'atomworks:lithium_battery', 'functions': [
                       {'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['atomworks:stored_energy']}]}]}],
        'random_sequence': 'atomworks:blocks/lithium_battery',
    })


YELLOW_BAR = Paint('yellowbar', lambda w, h, rnd, edges: Canvas(w, h, YELLOW[2]), ao=False)
MODELS = 'common/src/generated/resources/assets/atomworks/models/'


def charged_icons(g):
    key = lambda name: MODELS + 'block/lithium_battery/%s.json' % name
    empty = json.loads(g.files[key('item')])
    overrides = []
    for name, charge in (('half', 0.05), ('full', 0.55)):
        lit = json.loads(g.files.pop(key(name)))
        g.asset('models/block/lithium_battery/item_' + name, {**empty, 'elements': empty['elements'] + lit['elements']})
        overrides.append({'predicate': {'atomworks:charge': charge}, 'model': 'atomworks:block/lithium_battery/item_' + name})
    path = MODELS + 'item/lithium_battery.json'
    g.files[path] = (json.dumps({**json.loads(g.files[path]), 'overrides': overrides}, indent=2) + '\n').encode()


TOOLTIPS = {
    'electric_generator': {
        'summary': 'Turns _rotation_ into _electricity_ (FE). It fills cables and machines of all mods that use FE.',
        'condition1': 'When rotated',
        'behaviour1': 'Makes more _FE_ with more _speed_. It rests while nobody needs energy.',
        'condition2': 'With redstone',
        'behaviour2': 'The generator _stops_.',
    },
    'electric_motor': {
        'summary': 'Turns _electricity_ (FE) into _rotation_. Set the _speed_ on its sides.',
        'condition1': 'While it runs',
        'behaviour1': 'Only uses as much energy as the _stress_ on the shaft needs. A part of the energy is always _lost_.',
        'condition2': 'With redstone',
        'behaviour2': 'The motor _stops_.',
    },
    'copper_cable': {'summary': 'Brings electricity to machines of all mods that use FE. Carries up to _1,024 FE/t_.',
                     'condition1': 'When clicked with an empty hand', 'behaviour1': 'Shows how much _energy_ goes through.'},
    'aluminum_cable': {'summary': 'Thick cable for more power. Carries up to _8,192 FE/t_. The _weakest_ cable of a line sets the limit.',
                       'condition1': 'When clicked with an empty hand', 'behaviour1': 'Shows how much _energy_ goes through.'},
    'superconducting_cable': {
        'summary': 'Carries up to _262,144 FE/t_, but only while it is very cold.',
        'condition1': 'Next to a Cryogenic Tank with liquid nitrogen or helium',
        'behaviour1': 'The whole line gets _cold_ and slowly uses up the liquid. Warm, it is as weak as a _Copper Cable_.',
    },
    'lithium_battery': {
        'summary': 'Stores _4,000,000 FE_ and keeps it when you break the block. Gives energy at the _front_ and takes it on all other sides.',
        'condition1': 'With redstone',
        'behaviour1': 'The battery _keeps_ its energy.',
    },
}
GOGGLES = {
    'generator_output': 'Output: %s', 'generator_resting': 'Resting, nobody needs energy', 'motor_use': 'Uses: %s', 'motor_no_energy': 'Not enough energy',
    'battery_in': 'Charging: %s', 'battery_out': 'Giving: %s', 'battery_held': 'Held back by redstone',
}


def build(g):
    for id, lines in TOOLTIPS.items():
        for key, text in lines.items():
            g.lang('block.atomworks.%s.tooltip.%s' % (id, key), text)
    for key, text in GOGGLES.items():
        g.lang('goggles.atomworks.' + key, text)
    g.lang('message.atomworks.cable_flow', 'Energy flow: %s of %s')
    g.lang('message.atomworks.cable_warm', 'Too warm. Put a Cryogenic Tank with liquid nitrogen or helium next to the line.')
    generator(g)
    motor(g)
    cables(g)
    battery(g)
