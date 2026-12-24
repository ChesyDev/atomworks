"""Ion injector, the start of the ring. The beam runs along x, the shaft goes in at the back, gas at the front. Four high voltage insulators stand in the corners."""
from art.materials import *
from art.model import Machine
from content.beam_pipe import flange, glass_tube

POSTS = ((2.25, 2.25), (13.75, 2.25), (2.25, 13.75), (13.75, 13.75))


def insulator(b, x, z, y0, y1, w=3.6, core=2.2):
    """Ribbed ceramic post with a brass ball on top."""
    b.octagon(core, y0, y1, ceramic.facet(0, -1), 'y', (x, z))
    y = y0 + 0.5
    while y + 1 <= y1:
        b.octagon(w, y, y + 1, ceramic.facet(0), 'y', (x, z), ends=ceramic.lid(1, 0))
        y += 2
    b.octagon(2.6, y1, y1 + 0.5, dark_steel.facet(0), 'y', (x, z))
    b.octagon(2.4, y1 + 0.5, y1 + 3, brass.facet(0), 'y', (x, z), ends=brass.lid(1, 0))
    b.octagon(3.2, y1 + 1, y1 + 2.5, brass.facet(0), 'y', (x, z), ends=brass.lid(1, 0))


def base(b):
    slab = b.box((0, 0, 0), (16, 2, 16), dark_steel, down=dark_steel.panel(2))
    b.box((3, 2, 4), (13, 3.5, 12), dark_steel)
    return slab


def source(b):
    for far in (False, True):
        at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
        flange(b, 'x', far)
        b.octagon(6, *at(1.5, 4), ceramic.facet(0, -1), 'x')
        b.octagon(8.4, *at(2, 2.8), ceramic.facet(0), 'x', ends=ceramic.lid(1, 0))
        b.octagon(8.4, *at(3.2, 4), ceramic.facet(0), 'x', ends=ceramic.lid(1, 0))
        b.octagon(11, *at(4.4, 5.2), brass.facet(0), 'x', ends=brass.lid(1, 0))
    b.octagon(10, 4.6, 11.4, titanium.facet(0), 'x')
    b.stub('north', 3.2, w=6, collar=8, length=1)
    b.coil('z', (8, 8), 9, 11.5, 16, plate=steel, plate_w=10)


def build(g):
    m = Machine(g, 'ion_injector')
    b = m.part('block')
    base(b)
    source(b)
    for x, z in POSTS:
        insulator(b, x, z, 2, 10.5)
    m.item('block', extra=lambda i: i.shaft('z', 14, 16))
    m.state('horizontal')
    m.save()
    g.drop_self('ion_injector')
    g.name('block', 'ion_injector', 'Ion Injector')
