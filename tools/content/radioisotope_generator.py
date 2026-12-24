"""Radioisotope generator, one block. A hot core behind graphite fins, four windows and a shaft through the middle."""
from art.core import Canvas
from art.materials import *
from art.materials import Paint, _noise
from art.model import Machine

CENTER = (8, 8, 8)
PELLETS = (4.5, 7, 9.5)


def ends(b):
    b.ring(14, 4, 0, 2, dark_steel.facet(1) + hazard(0, 0, None, 1, 2), inner=dark_steel.dark(-3), ends=dark_steel.lip())
    b.ring(13, 3.5, 2, 3, brass, inner=dark_steel.dark(-3))
    b.ring(13, 3.5, 13, 14, brass, inner=dark_steel.dark(-3))
    b.ring(12, 3, 14, 15, dark_steel, inner=dark_steel.dark(-3))
    b.ring(8, 1, 15, 16, steel, inner=dark_steel.dark(-3))


def body(b):
    for y in (3, 11.5):
        b.ring(9.4, 1.5, y, y + 1.5, graphite.facet(1), inner=graphite.dark())
    b.ring(6.4, 0.6, 3, 13, graphite.dark(-2), inner=graphite.dark())


def fins(b):
    def quarter(p):
        p.box((7.6, 3, 1.2), (8.4, 13, 4), graphite.plate(1), rot=('y', 45, CENTER))
        p.box((7.6, 3, 1.2), (8.4, 13, 4), graphite.plate(1), rot=('y', 22.5, CENTER))
        p.box((1.2, 3, 7.6), (4, 13, 8.4), graphite.plate(1), rot=('y', -22.5, CENTER))
        for x in (5.4, 9.6):
            p.box((x, 4, 2.4), (x + 1, 12, 3.6), dark_steel.plate(1))
        for y in (4, 11):
            p.box((6.4, y, 2.4), (9.6, y + 1, 3.6), dark_steel.plate(1))
    b.around(quarter, 4)


def hot_spots():
    """White patches on see through ground, they lie over the coloured core and keep their colour."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        heat = _noise(rnd, w, h, 2.4, 1.5)
        for y in range(h):
            for x in range(w):
                if heat[y, x] > -0.05:
                    out.set(x, y, '#fffaf0', 215 if heat[y, x] > 0.3 else 120)
        return out
    return Paint('hotspots', fn, clear=True, glow=True, ao=False)


def core(p, color='white', power=0):
    """Three hot pellets. White in the game, where the renderer gives them the colour of the element."""
    paint = glow(color, 'plasma', power)
    for y in PELLETS:
        p.octagon(8, y, y + 2, paint, ends=paint)


def embers(p):
    for i, y in enumerate(PELLETS):
        p.octagon(8.1, y, y + 2, hot_spots(), seed=i, close=(False, False))


def build(g):
    m = Machine(g, 'radioisotope_generator')
    b = m.part('block')
    ends(b)
    body(b)
    fins(b)
    core(m.part('core'))
    embers(m.part('embers'))
    m.part('window').around(lambda p: p.box((6.4, 5, 2.7), (9.6, 11, 2.8), None, north=glass(rim=False)), 4)
    m.item('block', 'window', extra=lambda i: (i.shaft('y', 0, 16), core(i, 'orange', 1)))
    m.state()
    m.save()
    g.drop_self('radioisotope_generator')
    g.name('block', 'radioisotope_generator', 'Radioisotope Generator')
    g.lang('block.atomworks.radioisotope_generator.tooltip.summary', 'Uses the heat of _decaying isotopes_ to turn its shaft. Weak isotopes last _very long_, strong ones give more _stress capacity_.')
    g.lang('block.atomworks.radioisotope_generator.tooltip.condition1', 'When filled with an isotope')
    g.lang('block.atomworks.radioisotope_generator.tooltip.behaviour1', 'Turns the shafts on _both ends_ without a break. The isotope becomes its _daughter element_.')
    g.lang('block.atomworks.radioisotope_generator.tooltip.condition2', 'When touched without shoes')
    g.lang('block.atomworks.radioisotope_generator.tooltip.behaviour2', 'The fins are _hot_ and hurt.')
    g.lang('goggles.atomworks.decays_in', 'Decays in %s')
