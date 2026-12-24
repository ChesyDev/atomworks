"""Distillation column. The base is the heated boiler with the pump, trays are stacked on it and the top one gets a domed cap."""
from art.materials import *
from art.model import FACES, Machine

LEVELS = 6
WINDOW_Y = 7
SPLIT = 11
DIGITS = {
    1: ['010', '110', '010', '010', '111'], 2: ['111', '001', '111', '100', '111'], 3: ['111', '001', '111', '001', '111'],
    4: ['101', '101', '111', '001', '001'], 5: ['111', '100', '111', '001', '111'], 6: ['111', '100', '111', '101', '111'],
}
SIDES = {'north': ('z', 0), 'south': ('z', 16), 'west': ('x', 0), 'east': ('x', 16)}


def flange(b, y0, y1, w=16):
    """Bolted ring that closes a drum, two of them meet between the blocks of a column."""
    b.octagon(w, y0, y1, dark_steel.plate(1) + [rivet(x, 0) for x in (1, 3, 5)], ends=dark_steel.lid())


def inward(side, near, far):
    """Range on the axis of a side, measured from the block border to the inside."""
    border = SIDES[side][1]
    return tuple(sorted((abs(border - near), abs(border - far))))


def digit(n, shades):
    """Five pixel tall number on a clear background."""
    def fn(w, h, rnd, edges):
        canvas = Canvas(w, h)
        for y, row in enumerate(DIGITS[n]):
            for x, bit in enumerate(row):
                if bit == '1':
                    canvas.set(x, y, shades[0] if y < 3 else shades[1])
        return canvas
    return fn


# base

def boiler(b):
    base = b.box((0, 0, 0), (16, 2, 16), dark_steel, down=dark_steel.panel(2))
    b.bore(base, 'down', size=10, depth=1, wall=dark_steel.dark(-2), floor=copper.lathe())
    b.decal(base, 'north', None, 0, 5, 1, lamps('green', dim=(4,)))
    b.studs([(1, 1), (15, 1), (1, 15), (15, 15)], 2, brass, size=1.5)
    b.box((2.5, 2, 2.5), (13.5, 3.5, 13.5), dark_steel.dark(-3))
    b.box((1.5, 3.5, 1.5), (14.5, 11, 14.5), steel.plate(streak=0.25) + rivets(1))
    back = b.box((4, 4, 14), (12, 12, 16), dark_steel)
    b.bore(back, 'south', depth=2)
    for side, start in (('west', 2), ('east', 14)):
        b.stub(side, start, w=5, collar=7, length=1)
    b.octagon(14, 11, 12, dark_steel.plate(1))
    b.octagon(13, 12, 14.75, steel.facet())
    flange(b, 14.75, 16)
    b.ring(8, 1, 15.8, 16.06, brass, inner=void())
    b.disc(6.4, 16.05, void())


def pump(b, wheel):
    center = (11, 7)
    b.ring(6.6, 1, 0.4, 2, brass, 'z', center)
    b.disc(5.4, 1.4, dark_steel.dark(-2), 'z', center, side='north')
    b.rod('y', (12.4, 1), 1.6, 9.8, 14.9, copper.round())
    wheel.octagon(2, 7.4, 8.4, steel.plate(1), 'z')
    for k, turn in enumerate((0, 0, 45, -45)):
        a, c = ((5.9, 7.5), (10.1, 8.5)) if k == 1 else ((7.5, 5.9), (8.5, 10.1))
        z = 7.9 + k * 0.02
        wheel.box((*a, z - 0.2), (*c, z + 0.2), copper.plate(1), rot=('z', turn) if turn else None)


def sight_tube(b, panes):
    b.box((2, 3.6, 0.2), (7, 4.6, 1.6), brass)
    b.box((2, 9.4, 0.2), (7, 10.4, 1.6), brass)
    b.box((2.5, 4.6, 1), (6.5, 9.4, 1.6), dark_steel.dark(-2))
    panes.box((2.5, 4.6, 0.4), (6.5, 9.4, 1), glass(rim='post'), up=None, down=None, south=None)


def fire(part, color):
    """Hot gap below the boiler, the renderer shows it while a burner heats the column."""
    part.box((2.4, 2.1, 2.4), (13.6, 3.4, 13.6), glow(color, 'heat', 1))
    part.disc(9.8, 0.94, glow(color, 'core'), side='down')


# tray

def drum(b, y0, y1):
    return b.ring(13, 1.5, y0, y1, steel.facet(0), inner=dark_steel.dark(-3))


def tray(b, panes):
    """Drum with four round windows. Returns the number plates between them."""
    flange(b, 0, 1.25)
    drum(b, 1.25, 4.6)
    drum(b, 9.4, SPLIT)
    walls = drum(b, 4.6, 9.4)
    for box in walls[:4]:
        b.boxes.remove(box)
    for box in walls[4:]:
        for face in FACES:
            box.paints[face] = box.paints[face] or dark_steel.dark(-2)
    b.octagon(10.4, 2.6, 3.4, dark_steel.plate(1) + grille(0, 0, 11, 11))
    b.octagon(4, 3.4, 12, dark_steel.dark(-2))
    for side, (axis, _) in SIDES.items():
        a, z = inward(side, 0.8, 2)
        center = (WINDOW_Y, 8) if axis == 'x' else (8, WINDOW_Y)
        b.ring(7, 0.9, a, z, brass, axis, center, inner=brass.dark(-2))
        panes.disc(6, inward(side, 1.3, 1.3)[0], glass(rim=False), axis, center, side=side)
    return [b.decal(*b.facet(walls, side), None, None, 5, 7, dark_steel.panel(1, -2), depth=0.3) for side in ('ne', 'nw', 'se', 'sw')]


def upper(part):
    drum(part, SPLIT, 14.75)
    flange(part, 14.75, 16)


def cap(part):
    drum(part, SPLIT, 11.5)
    part.octagon(15, 11.5, 12.5, dark_steel.plate(1), ends=dark_steel.lid())
    part.octagon(12.6, 12.5, 13.8, steel.facet(), ends=steel.lid())
    part.octagon(9.6, 13.8, 14.8, steel.facet(tone=1), ends=steel.lid(tone=1))
    part.octagon(5, 14.8, 15.2, brass)
    part.ring(4, 1, 15.2, 16, brass, inner=brass.dark(-2))
    part.disc(2.4, 15.3, void())


def number(part, plates, n, lit):
    paint = Paint('digit%d%s' % (n, lit), digit(n, (GLOW['green'][4], GLOW['green'][3]) if lit else (steel.shade(1), steel.shade(0))), glow=lit, ao=False)
    faces = ('east', 'north', 'south', 'west')
    for box, face in zip(plates, faces):
        part.decal(box, face, None, None, 3, 5, paint, lift=0.08 if lit else 0.04)


def build(g):
    m = Machine(g, 'distillation_base')
    b = m.part('block')
    boiler(b)
    pump(b, m.part('pump'))
    sight_tube(b, m.part('glass', moving=True))
    fire(m.part('fire'), 'orange')
    fire(m.part('soul_fire'), 'blue')
    m.item('block', ('pump', (3, -1, -6.9)), 'glass', extra=lambda i: i.shaft('z', 14, 16))
    m.state('horizontal')
    m.save()
    g.drop_self('distillation_base')
    g.name('block', 'distillation_base', 'Distillation Base')
    tip = 'block.atomworks.distillation_base.tooltip.'
    g.lang(tip + 'summary', 'Boiler of a _distillation column_. It splits a fluid into its parts.')
    g.lang(tip + 'condition1', 'When powered from the back')
    g.lang(tip + 'behaviour1', 'Sends every part to its own _Distillation Tray_ above. Solid leftovers stay in the base.')
    g.lang(tip + 'condition2', 'When a recipe needs heat')
    g.lang(tip + 'behaviour2', 'Place a _Blaze Burner_ below.')
    g.lang('goggles.atomworks.column_trays', 'Trays: %s')
    g.lang('goggles.atomworks.column_missing', 'Trays missing: %s')
    g.lang('goggles.atomworks.column_blocked', 'Tray %s is full or holds another fluid')

    m = Machine(g, 'distillation_tray')
    plates = tray(m.part('block'), m.part('glass', moving=True))
    upper(m.part('upper', moving=False))
    cap(m.part('cap', moving=False))
    for n in range(1, LEVELS + 1):
        number(m.part('level_%d' % n, moving=False), plates, n, False)
        number(m.part('lit_%d' % n), plates, n, True)
    m.item('block', 'cap', 'level_1', 'glass')
    m.save()
    rules = [{'apply': {'model': m.model_id('block')}}]
    rules += [{'when': {'cap': 'false'}, 'apply': {'model': m.model_id('upper')}}, {'when': {'cap': 'true'}, 'apply': {'model': m.model_id('cap')}}]
    rules += [{'when': {'level': str(n)}, 'apply': {'model': m.model_id('level_%d' % n)}} for n in range(1, LEVELS + 1)]
    g.multipart('distillation_tray', rules)
    g.drop_self('distillation_tray')
    g.name('block', 'distillation_tray', 'Distillation Tray')
    tip = 'block.atomworks.distillation_tray.tooltip.'
    g.lang(tip + 'summary', 'Collects _one part_ of the fluid that is boiled in the _Distillation Base_ below.')
    g.lang(tip + 'condition1', 'When stacked on a base')
    g.lang(tip + 'behaviour1', 'The first output goes into tray _1_, the next one into tray _2_ and so on. A column has up to _6 trays_.')
    g.lang('goggles.atomworks.column_output', 'Holds output %s')
    g.lang('goggles.atomworks.column_loose', 'No distillation base below')
    g.lang('message.atomworks.column_full', 'A column has up to %s trays')
