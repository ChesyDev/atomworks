"""Control rod drive, one block. The same frame as the fission core, open on all sides. A thick motor stands in the middle, its gear turns
the lead screws, and a brass carriage travels around it with four absorber rods. Pulled up, the rods look out of the lid.

Parts for the renderer: carriage in its upper position with the rods, gear, lamp for the lowest light on all four sides.
"""
from art.core import Canvas
from art.materials import *
from art.model import Machine
from content.fission_core import chassis, sockets

TOP = 9.8
STROKE = 6.4


def thread():
    """Lead screw, light and dark turns."""
    return Paint('thread', lambda w, h, rnd, edges: _thread(w, h), material=steel)


def _thread(w, h):
    out = Canvas(w, h)
    for y in range(h):
        for x in range(w):
            out.set(x, y, steel.shade(2 if y % 2 == 0 else -2))
    return out


def absorber():
    """Black rod with steel bands."""
    def bands(c, rnd):
        for x in range(c.w):
            for y in (0, 5):
                c.set(x, y, steel.shade(2 if x == 0 else 0))
            c.set(x, c.h - 1, steel.shade(1 if x == 0 else -1))
    return graphite.round() + bands


def lamp_strip():
    """Dark channel on a post with five lamps, the renderer lights the one next to the carriage."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, dark_steel.shade(-2))
        for y in range(h):
            out.set(1, y, dark_steel.shade(-1))
            if y % 2 == 0:
                out.set(0, y, OFF[3])
        return out
    return Paint('lampstrip', fn, ao=False)


def build(g):
    m = Machine(g, 'control_rod_drive', particle=steel)

    b = m.part('block')
    base, top = chassis(b, steel.plate(-1, streak=0.45, sheen=0) + sockets())
    b.octagon(8, 3, 5, dark_steel, close=(False, True))
    b.octagon(7.4, 5, 9, windings(), close=(False, False))
    b.octagon(8, 9, 11, dark_steel)
    b.octagon(9, 15, 15.9, dark_steel, ends=dark_steel.lid())
    b.disc(6, 15.96, brass.plate(-1, bevel=0, streak=0.4, sheen=0), rim=1)
    b.column(2, 15.9, 16, brass.plate(1))
    b.around(lambda p: p.box((7.5, 3, 2.4), (8.5, 13, 3.4), thread()))

    c = m.part('carriage')
    c.box((2, TOP, 2), (14, TOP + 1.2, 3.8), brass)
    c.box((2, TOP, 12.2), (14, TOP + 1.2, 14), brass)
    c.box((2, TOP, 3.8), (3.8, TOP + 1.2, 12.2), brass)
    c.box((12.2, TOP, 3.8), (14, TOP + 1.2, 12.2), brass)
    for x in (3, 13):
        for z in (3, 13):
            c.column(1.9, STROKE + 0.3, 15.8, absorber(), at=(x, z), up=steel.cap())

    k = m.part('gear')
    k.cog(center=(8, 12, 8), w=11, thickness=1, paint=brass)

    b.around(lambda p: p.box((14, 3.5, -0.04), (16, 12.5, -0.04), None, north=lamp_strip(), solid=False, ao=False))
    m.part('lamp').around(lambda p: p.box((15, 3.5, -0.1), (16, 4.5, -0.1), None, north=glow('white', power=1), solid=False, ao=False))

    def lit(i):
        i.around(lambda p: p.box((15, 11.5, -0.1), (16, 12.5, -0.1), None, north=glow('red', power=1), solid=False, ao=False))

    m.item('block', 'carriage', 'gear', extra=lit)
    m.state()
    m.save()
    g.drop_self('control_rod_drive')
    g.name('block', 'control_rod_drive', 'Control Rod Drive')
