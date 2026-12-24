"""Laser etcher, one block that works two blocks down like a press. The gear housing lies along the shaft from front to back,
the laser tube crosses it from left to right with a lens at each end. Below, the cutting head moves on a small gantry."""
from art.core import Canvas
from art.materials import *
from art.model import Machine

MID = (8.5, 8)
RUBY = ['#36051f', '#6a0a30', '#a4123e', '#d92747', '#f4576a', '#ff9b9a', '#ffe3dc']
GARNET = ['#2c1450', '#50267f', '#7c43b0', '#a968d6', '#cd94ee', '#e8c2fb', '#fbedff']
VIOLET = ['#1c1240', '#33236e', '#5040a0', '#7a5ce0', '#a98aff', '#d6c6ff', '#ffffff']
CONVEX = ['1122211', '1244321', '2465322', '2453223', '2332234', '1222342', '1123321']
CELL = ['abbbbba', 'bcdddcb', '3345433', '4566654', '3345433', 'bcdddcb', 'abbbbba']


def drawn(name, rows, shades, metal=None):
    def fn(w, h, rnd, edges):
        colors = {str(i): c for i, c in enumerate(shades)}
        colors.update({k: (metal or steel).shade(s) for k, s in (('a', -3), ('b', -1), ('c', 1), ('d', 3))})
        return Canvas(w, h).stamp(rows, 0, 0, colors)
    return Paint('lens' + name, fn, ao=False)


def pane():
    def fn(w, h, rnd, edges):
        c = Canvas(w, h, GLASS[2])
        c.px[..., 3] = 34
        for x in range(w):
            c.set(x, 0, GLASS[4], 110)
        return c
    return Paint('tube_pane', fn, clear=True, ao=False)


def gantry(b):
    for x in (0, 13.5):
        b.box((x, 0, 0), (x + 2.5, 2.5, 16), dark_steel.plate(1))
    for z in (0, 14):
        b.box((2.5, 0, z), (13.5, 2.5, z + 2), dark_steel.plate(1))
    b.studs([(1.25, 1.25), (14.75, 1.25), (1.25, 14.75), (14.75, 14.75)], 2.5, brass, size=1.5)
    for x in (2.5, 12.5):
        b.box((x, 0.5, 2), (x + 1, 1.5, 14), steel.plate(1))


def housing(b):
    b.octagon(10.5, 1.5, 14.5, ceramic.facet(1), 'z', (8, 8.5), ends=ceramic.dark(-2))
    for a, c, look in ((0, 1.5, 'north'), (14.5, 16, 'south')):
        b.ring(11.5, 2.75, a, c, dark_steel.plate(1), 'z', (8, 8.5), inner=dark_steel.dark())
        flat = c - 0.1 if look == 'north' else a + 0.1
        b.box((5, 5.5, flat), (11, 11.5, flat), None, solid=False, ao=False, **{look: void()})
    for z in (2.25, 13):
        b.ring(11, 0.75, z, z + 0.75, titanium.plate(-1), 'z', (8, 8.5), inner=titanium.dark())
    b.box((5.5, 13, 3), (10.5, 15, 13), dark_steel.panel(1), up=dark_steel.panel(1) + vent(1, 2, 3, 6))


def tube(b, window):
    for a, c in ((0, 1.25), (14.75, 16)):
        b.ring(10, 1.5, a, c, brass.plate(), 'x', MID, inner=brass.dark(-2))
    for a, c in ((1.25, 4), (12, 14.75)):
        for wall in window.ring(8.5, 0.5, a, c, pane(), 'x', MID, close=(False, False)):
            middle = (wall.a + wall.b) / 2 - (0, *MID)
            wall.paints[{(1, 1): 'down', (1, -1): 'up', (2, 1): 'north', (2, -1): 'south'}[max((1, 2), key=lambda k: abs(middle[k])), 1 if max(middle[1:], key=abs) > 0 else -1]] = None
        b.octagon(2, a, c, ceramic.round(), 'x', MID)


def lens(part, paint):
    for x, side in ((0.75, 'west'), (15.25, 'east')):
        for look in ('west', 'east'):
            shift_ = 0 if look == side else (0.1 if side == 'west' else -0.1)
            part.box((x + shift_, 5, 4.5), (x + shift_, 12, 11.5), None, solid=False, ao=False, shade=False, **{look: paint})


def plasma(part, color):
    for a, c in ((1.25, 4), (12, 14.75)):
        part.octagon(5, a, c, glow(color, 'solid'), 'x', MID, ends=glow(color, 'solid'))


def head(p):
    p.box((5.75, -2, 5.75), (10.25, 2.5, 10.25), ceramic)
    p.octagon(4, -4.5, -2, steel.facet(1))
    p.octagon(3, -6, -4.5, brass.facet(0))
    p.octagon(1.75, -7.5, -6, dark_steel.facet(0))


def build(g):
    m = Machine(g, 'laser_etcher')
    b, window = m.part('block'), m.part('window')
    gantry(b)
    housing(b)
    tube(b, window)
    m.part('bridge').box((2, 0.25, 6.5), (14, 2.25, 9.5), titanium.plate())
    head(m.part('head'))
    m.part('ring').octagon(4.3, -3.75, -2.75, glow('white', 'solid'), ends=glow('white', 'solid'))
    plasma(m.part('plasma'), 'white')
    white = Paint('white', lambda w, h, rnd, edges: Canvas(w, h, '#ffffff'), glow=True, ao=False)
    m.part('beam').box((0, 0, 0), (1, 1, 1), white, up=None, down=None, solid=False)
    paints = {'ruby': drawn('ruby', CONVEX, RUBY), 'garnet': drawn('garnet', CONVEX, GARNET), 'excimer': drawn('excimer', CELL, VIOLET)}
    for name, paint in paints.items():
        lens(m.part('lens_' + name), paint)

    def extra(i):
        i.shaft('z', 0, 16)
        plasma(i, 'red')
        i.octagon(4.3, -3.75, -2.75, glow('red', 'solid'), ends=glow('red', 'solid'))
    m.item('block', 'bridge', 'head', 'lens_ruby', 'window', extra=extra)
    m.state('horizontal')
    m.save()
    g.drop_self('laser_etcher')
    text(g)


def text(g):
    g.name('block', 'laser_etcher', 'Laser Etcher')
    g.lang('block.atomworks.laser_etcher.tooltip.summary', 'Draws fine lines into items on _belts_ and _depots_ below, like a press but without touching them.')
    g.lang('block.atomworks.laser_etcher.tooltip.condition1', 'When rotated')
    g.lang('block.atomworks.laser_etcher.tooltip.behaviour1', 'Stops items _two blocks below_ and etches them. Items that do not fit the lens pass by.')
    g.lang('block.atomworks.laser_etcher.tooltip.condition2', 'When right clicked with a lens')
    g.lang('block.atomworks.laser_etcher.tooltip.behaviour2', 'Puts in a _Ruby Lens_, _Garnet Lens_ or _Excimer Cell_. The lens decides what is made. _Sneak_ with an empty hand to take it out.')
    g.lang('goggles.atomworks.lens', 'Lens: %s')
    g.lang('goggles.atomworks.no_lens', 'Needs a lens')
