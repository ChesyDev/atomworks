"""Steam turbine in rows, cooling tower and the tank for very cold liquids."""
from art.materials import *
from art.model import Machine


def turbine(g):
    """Every block is one stage. The ends close the hull and hold the bearing."""
    m = Machine(g, 'steam_turbine')
    b = m.part('block')
    for z in (0, 14):
        b.ring(16, 2, z, z + 2, steel.plate(1), 'z', inner=dark_steel.dark(-2))
    b.box((1, 0, 2), (15, 4, 14), dark_steel + rivets(1, 3), down=dark_steel.panel(2), up=dark_steel.dark(-2))
    b.box((4, 14, 2), (12, 16, 14), steel.plate(), down=dark_steel.dark(-2))
    for x in (0.5, 14.5):
        b.box((x, 4, 2), (x + 1, 6, 14), steel.plate(-1))
        b.box((x, 11, 2), (x + 1, 12, 14), steel.plate(-1))
        b.box((x, 6, 7.25), (x + 1, 11, 8.75), steel.plate(-1))
    for side in (1, -1):
        x = 8 + side * 5.2
        b.box((x - 2, 12.6, 2), (x + 2, 13.6, 14), steel.plate(-1), rot=('z', -45 * side, (x, 13.1, 8)))
    b.ring(7.8, 1.5, 15, 16.2, copper, inner=copper.dark(-2), close=(False, True))
    b.disc(5, 16.03, void())
    for x in (0.9, 15.1):
        b.box((x, 6, 2), (x, 11, 7.25), None, west=glass(rim=False), east=glass(rim=False), solid=False, ao=False)
        b.box((x, 6, 8.75), (x, 11, 14), None, west=glass(rim=False), east=glass(rim=False), solid=False, ao=False)
    end = m.part('end', moving=False)
    plate = end.octagon(12.6, 0.4, 1.6, dark_steel.plate(1), 'z')
    end.ring(8, 1.5, -0.2, 0.5, brass, 'z', inner=brass.dark(-2))
    end.disc(5, 0.35, void(), 'z', side='north')
    for x, y in ((4, 4), (12, 4), (4, 12), (12, 12)):
        end.box((x - 0.5, y - 0.5, 0), (x + 0.5, y + 0.5, 0.5), brass, ao=False)
    r = m.part('rotor')
    r.shaft('z')
    for z, w in ((3, 5), (7.5, 5), (12, 5)):
        r.octagon(w, z - 1, z + 1, brass, 'z')
        for n, angle in enumerate((0, 45)):
            for a, c in (((7, 2.6), (9, 13.4)), ((2.6, 7), (13.4, 9))):
                lift = 0.05 * n
                r.box((*a, z - 0.5 + lift), (*c, z + 0.5 - lift), titanium.plate(1), rot=('z', angle, (8, 8, z)) if angle else None)
    m.item('block', 'end', 'rotor')
    m.save()
    rules = []
    for axis, body, first, last in (('z', {}, {}, {'y': 180}), ('x', {'y': 90}, {'y': 270}, {'y': 90})):
        rules.append({'when': {'axis': axis}, 'apply': dict(model=m.model_id('block'), **body)})
        rules.append({'when': {'axis': axis, 'first': 'true'}, 'apply': dict(model=m.model_id('end'), **first)})
        rules.append({'when': {'axis': axis, 'last': 'true'}, 'apply': dict(model=m.model_id('end'), **last)})
    g.multipart('steam_turbine', rules)
    g.drop_self('steam_turbine')


def tower(g):
    """Basin below, slats on the sides, fan on top. The shaft comes in at the back and turns the fan."""
    m = Machine(g, 'cooling_tower', particle=steel)
    b = m.part('block')
    b.box((0, 0, 0), (16, 1.5, 16), dark_steel, down=dark_steel.panel(2), up=dark_steel.dark())
    b.around(lambda p: p.box((0, 1.5, 0), (14, 4, 2), dark_steel + rivets(1, 3)))
    b.legs((0, 4, 0), (16, 13, 16), 2, steel.plate())

    def slats(p):
        for y in (4.8, 7, 9.2, 11.4):
            p.box((2, y, 0.4), (14, y + 0.6, 2.2), ceramic.plate(-1), rot=('x', 22.5, (8, y, 1.3)), ao=False)
    b.around(slats, 1)
    b.around(slats, 2, start=1)
    b.box((2, 4, 14.4), (14, 13, 15.6), steel.panel(1))
    gear = b.box((5, 5, 12.5), (11, 11, 16), dark_steel.plate(1))
    b.bore(gear, 'south')
    b.box((7, 11, 12.5), (9, 13.2, 14.4), brass.round())
    b.box((7, 12.4, 7), (9, 13.2, 12.5), dark_steel)
    for x in (3.5, 6.5, 9.5, 12.5):
        b.box((x - 0.5, 10.4, 2.5), (x + 0.5, 11.2, 12), copper.round('h'))
    b.ring(16, 1.6, 13, 16, steel.plate(1), inner=dark_steel.dark(-1))
    for x in (0, 13):
        for z in (0, 13):
            b.box((x, 13, z), (x + 3, 14, z + 3), steel.plate())
    f = m.part('fan')
    f.octagon(4, 13.3, 15, brass)
    f.around(lambda p: p.box((7, 13.9, 2), (9.6, 14.3, 6.2), titanium.plate(1), rot=('z', 22.5, (8.3, 14.1, 4)), ao=False))
    m.item('block', 'fan', extra=lambda i: i.shaft('z', 14, 16))
    m.state('horizontal')
    m.save()
    g.drop_self('cooling_tower')


def cryogenic_tank(g):
    """White insulation with steel hoops and a narrow sight glass on each side. Tanks on top of each other become one column."""
    m = Machine(g, 'cryogenic_tank', particle=ceramic)
    b = m.part('block')

    def posts(p, low, high):
        for x in (1.5, 10):
            for z in (1.5, 10):
                p.box((x, low, z), (x + 4.5, high, z + 4.5), ceramic.plate(streak=0.3))
    posts(b, 3, 12)
    posts(m.part('join_bottom', moving=False), 0, 3)
    posts(m.part('join_top', moving=False), 12, 16)
    for y in (3.5, 10.5):
        b.around(lambda p: p.box((1, y, 1), (14, y + 1, 2), steel.plate(1)))
    low = m.part('bottom', moving=False)
    low.box((1, 0, 1), (15, 2, 15), dark_steel + rivets(1, 3), down=dark_steel.panel(2))
    low.box((1.3, 2, 1.3), (14.7, 3, 14.7), ceramic.plate(1))
    top = m.part('top', moving=False)
    top.box((1.3, 12, 1.3), (14.7, 13, 14.7), ceramic.plate(1))
    top.box((1, 13, 1), (15, 14.5, 15), steel + rivets(1, 3), up=steel.panel(1))
    top.ring(8, 1.5, 14.5, 16, copper, inner=copper.dark(-2))
    top.disc(5, 14.56, void())
    top.studs([(3, 3), (13, 3), (3, 13), (13, 13)], 14.5)
    glas = m.part('glass', 'translucent', moving=True)
    glas.around(lambda p: p.box((6, 0, 3.3), (10, 16, 3.3), None, north=glass(rim=False, alpha=40), solid=False, ao=False))
    m.item('block', 'bottom', 'top', 'glass')
    m.save()
    g.multipart('cryogenic_tank', [{'apply': {'model': m.model_id('block')}}] + [
        {'when': {side: str(end).lower()}, 'apply': {'model': m.model_id(side if end else 'join_' + side)}} for side in ('top', 'bottom') for end in (True, False)])
    g.drop_self('cryogenic_tank')


TOOLTIPS = {
    'steam_turbine': {
        'summary': 'Turns _steam_ from a reactor vessel into _rotation_. Put up to _seven_ in a row, more stages get more out of the same steam.',
        'condition1': 'While it runs',
        'behaviour1': '_Used steam_ comes out on all sides without the shaft. A _Cooling Tower_ turns it back into water.',
        'condition2': 'With redstone',
        'behaviour2': 'The turbine _stops_.',
    },
    'cooling_tower': {'summary': 'Cools down _used steam_ until it is _water_ again. More _speed_ cools faster.'},
    'cryogenic_tank': {
        'summary': 'Keeps very cold liquids without _boiling away_. Place tanks on top of each other for more room.',
        'condition1': 'In other tanks',
        'behaviour1': 'Cold liquids slowly turn into _gas_. An empty _Fluid Tank_ next to it catches the gas.',
    },
}


def build(g):
    for id, lines in TOOLTIPS.items():
        for key, text in lines.items():
            g.lang('block.atomworks.%s.tooltip.%s' % (id, key), text)
    turbine(g)
    tower(g)
    cryogenic_tank(g)
