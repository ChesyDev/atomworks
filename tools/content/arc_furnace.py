"""Arc furnace, two blocks tall. Brick lined crucible below, A shaped legs carry a gantry with three graphite electrodes on a lifting yoke."""
import math
import random

from art.core import Canvas
from art.materials import *
from art.model import Machine, Ref

ELECTRODES = ((8, 5.5), (5.25, 9.75), (10.75, 9.75))
LINING = bricks('#c08a5c', '#6a4a40', (5, 3))
SOOT = bricks('#7d5a48', '#40302f', (5, 3))
MELT = ['#a92a08', '#d9480c', '#f47414', '#ff9d2b', '#ffc451', '#ffe38a', '#fff6cf']


def melt_frames(count=24, cells=7, seed=11):
    """Slow bright cells with darker crust between them. Tiles on all sides and loops without a jump."""
    rnd = random.Random(seed)
    spots = []
    while len(spots) < cells:
        x, y = rnd.uniform(0, 16), rnd.uniform(0, 16)
        if all(math.hypot(min(abs(x - u), 16 - abs(x - u)), min(abs(y - v), 16 - abs(y - v))) > 4.6 for u, v, *_ in spots):
            spots.append((x, y, rnd.uniform(0, math.tau), rnd.choice((-1, 1)), rnd.uniform(1, 1.7)))
    frames = []
    for i in range(count):
        t = math.tau * i / count
        at = [(x + r * math.cos(p + d * t), y + r * math.sin(p + d * t), 1 + 0.12 * math.sin(p + t)) for x, y, p, d, r in spots]
        frame = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                near = sorted(math.hypot((x + 0.5 - u + 8) % 16 - 8, (y + 0.5 - v + 8) % 16 - 8) * k for u, v, k in at)
                crust = near[1] - near[0]
                shade = 2 if crust < 0.5 else 3 if crust < 1.25 else 4 if crust < 2.6 else 5 if near[0] > 1.1 else 6
                frame.set(x, y, MELT[shade])
        frames.append(frame)
    return frames


def pane(shine=False):
    """Side of a round glass wall. Only a few sides get a highlight, so the things behind stay clear."""
    def fn(w, h, rnd, edges):
        c = Canvas(w, h, GLASS[2])
        c.px[..., 3] = 26
        for y in range(h):
            c.set(0, y, GLASS[4], 95)
            if shine and 1 <= y < h - 3 and y != h // 2 + 1:
                c.set(1, y, GLASS[5], 170)
                if y < h // 2 - 1:
                    c.set(2, y, GLASS[5], 80)
        return c
    return Paint('pane%s' % shine, fn, clear=True, ao=False)


def crucible(b):
    b.octagon(8, 2, 3, dark_steel.facet(0, -2), close=(False, False))
    b.octagon(10.5, 3, 4, dark_steel.facet(0, -1), close=(True, True))
    b.octagon(12, 4, 5, steel.facet(0, -1), close=(True, True))
    b.octagon(10, 4.5, 5.5, SOOT, ends=SOOT, close=(False, True))
    walls = (
        (b.ring(13, 0.75, 5, 11, steel.facet(1), inner=dark_steel.dark()), 9.3, steel.plate()),
        (b.ring(14, 1.5, 10, 11.75, dark_steel.plate(1) + rivets(1, 3, sides='t'), inner=dark_steel.dark()), 9.35, dark_steel.plate(1)),
        (b.ring(11.5, 1.25, 5, 12, LINING, inner=SOOT, ends=LINING), 9.4, LINING),
    )
    for ring, top, cheek in walls:
        ring[2].b[1] = top
        ring[2].link()
        ring[5].paints['north'], ring[6].paints['east'] = cheek.flat(), cheek.flat()
    b.ring(13.5, 0.75, 6, 7, brass.facet(0), inner=dark_steel.dark())
    b.box((5.5, 8, 0), (10.5, 9.5, 3.55), steel.plate(), up=LINING, south=SOOT)
    for x in (4.5, 10.5):
        b.box((x, 8, 0), (x + 1, 11, 2.75), steel.plate())


def base(b):
    b.box((0, 0, 0), (16, 2, 16), dark_steel, down=dark_steel.panel(2))
    b.box((3, 2, 0.5), (13, 3, 3), dark_steel.plate(-1), up=graphite.dark(-2))
    b.box((3, 3, 0.5), (13, 4, 1), steel)
    for x in (3, 12.5):
        b.box((x, 3, 1), (x + 0.5, 4, 3), steel)


def leg_frame(b, x, side):
    for z, angle in ((3.6, 22.5), (12.4, -22.5)):
        b.box((x + 0.1, 0.6, z - 1), (x + 1.9, 14, z + 1), dark_steel, rot=('x', angle))
    low, high = (0, 2.25) if side == 'west' else (13.75, 16)
    for z in (0.5, 12):
        b.box((low, 2, z), (high, 3, z + 3.5), steel.plate(-1))
    for z in (6, 9):
        b.box((x, 13, z), (x + 2, 20, z + 1), dark_steel)
    b.box((x + 0.5, 13, 7), (x + 1.5, 20, 9), dark_steel.dark(-2))
    b.stub(side, 2 if side == 'west' else 14, w=4, collar=6, length=1)
    if side == 'west':
        for y in (13, 19):
            b.box((0, y, 3.75), (2, y + 1, 5.75), brass)


def gantry(b):
    b.box((0, 20, 3), (16, 23, 5), dark_steel.plate(1), north=dark_steel.plate(1) + hazard(2, 1, 12, 2, 2))
    b.box((0, 20, 11), (16, 23, 13), dark_steel.plate(1))
    for x in (0, 14):
        b.box((x, 20, 5), (x + 2, 23, 11), dark_steel.plate(1))
    b.box((2, 20.5, 5), (14, 21.5, 11), steel.plate(-1))
    for x, z in ELECTRODES:
        b.octagon(4.5, 20.25, 22, ceramic.facet(1), center=(x, z))
        b.octagon(4, 22, 24, ceramic.facet(1), center=(x, z))


def dynamo(b):
    b.octagon(11, 13, 13.75, dark_steel, 'z')
    b.octagon(10, 13.75, 15, windings(), 'z', ends=dark_steel.lid())
    b.octagon(9.5, 15, 15.75, dark_steel, 'z')
    b.octagon(6, 15.5, 15.85, dark_steel.dark(-3), 'z', ends=dark_steel.dark(-3), close=(False, True))
    b.box((5, 2, 12.75), (11, 4, 15.5), dark_steel.plate(-1))
    for x in (5.25, 8, 10.75):
        b.column(2, 12, 22, dark_steel.round(), at=(x, 14.3))
        b.column(2.5, 21.5, 22.5, brass, at=(x, 14.3))


def yoke(p):
    p.box((1.5, 28.5, 7), (14.5, 30, 9), steel.plate())
    for x, z in ELECTRODES:
        p.column(4, 28, 30.5, copper, at=(x, z), north=copper + seam(2, 'v'), south=copper + seam(2, 'v'))
        p.box((x - 0.75, 28.75, z + 2), (x + 0.75, 30.25, 13.5), rubber.plate(1))
        p.column(1.5, 21, 30.25, rubber.plate(1), at=(x, 14.3))


def electrode(p, at=(8, 8)):
    p.column(3, 17.5, 32, graphite.round(low=1, high=6), at=at, up=graphite.cap(1))


def tip(p):
    """Hot end of an electrode, drawn over it with the heat as opacity."""
    def fn(w, h, rnd, edges):
        c = Canvas(w, h)
        for y in range(h):
            for x in range(w):
                shade, alpha = ((6, 255), (5, 255), (3, 215), (2, 140), (0, 75))[min(4, h - 1 - y)]
                c.set(x, y, MELT[max(0, shade - (1 if x == w - 1 and shade < 6 else 0))], alpha)
        return c
    hot = Paint('hot_tip', fn, clear=True, glow=True, ao=False)
    p.column(3.08, 17.45, 22.45, hot, solid=False, up=None, down=glow('orange', 'solid', 1))


def build(g):
    m = Machine(g, 'arc_furnace')
    b = m.part('block')
    base(b)
    crucible(b)
    leg_frame(b, 0, 'west')
    leg_frame(b, 14, 'east')
    gantry(b)
    dynamo(b)
    yoke(m.part('yoke'))
    electrode(m.part('electrode'))
    tip(m.part('tip'))
    m.part('melt').box((3.45, 0, 3.45), (12.55, 0, 12.55), None, solid=False, up=Ref('atomworks:block/arc_furnace_melt', [3.45, 3.45, 12.55, 12.55]))
    m.part('shaft').shaft('z', 13, 16)
    m.part('window').box((0.25, 14, 4), (1.75, 19, 5.5), pane(True), up=None, down=None)
    g.animated('block/arc_furnace_melt', melt_frames(), 3, True)
    m.item('block', 'yoke', ('melt', (0, 8.75, 0)), 'shaft', 'window', *[('electrode', (x - 8, 0, z - 8)) for x, z in ELECTRODES])
    m.state('horizontal')
    m.save()
    g.drop_tall('arc_furnace')
    text(g)


def text(g):
    g.name('block', 'arc_furnace', 'Arc Furnace')
    g.lang('block.atomworks.arc_furnace.tooltip.summary', 'Melts metals that are too hard for a normal furnace with three _electric arcs_. Makes _alloys_ from up to _four_ different items.')
    g.lang('block.atomworks.arc_furnace.tooltip.condition1', 'When rotated from behind')
    g.lang('block.atomworks.arc_furnace.tooltip.behaviour1', 'Lowers its electrodes and melts the items in the crucible. Some metals need a _shield gas_ such as _argon_, pipe it in from any side.')
    g.lang('block.atomworks.arc_furnace.tooltip.condition2', 'When items fall into the crucible')
    g.lang('block.atomworks.arc_furnace.tooltip.behaviour2', 'Takes them in. Belts, funnels and your hand work too.')
