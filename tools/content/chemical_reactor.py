"""Chemical reactor, two blocks tall. Stainless pressure vessel on legs, the space below is open for a Blaze Burner. Shaft at the back of the lower half."""
from art.materials import *
from art.model import Machine


DIAL = ['.wkw.', 'kwwwo', 'wwwwr', 'kwwwr', '.vvv.']
DIAL_COLORS = {'w': PAPER[4], 'v': PAPER[2], 'k': PAPER[1], 'o': YELLOW[3], 'r': RED[3]}
GLINT = ((1, 3, 110), (2, 2, 140), (3, 1, 110), (1, 5, 60), (2, 4, 85), (3, 3, 110), (4, 2, 85), (5, 1, 60), (5, 7, 70), (6, 6, 60))


def oval(p, half, y0, y1, c, wall, z0, z1, paint, inner=None, ends=None):
    """Upright window frame with cut corners. Half is half the width, c the size of the corners."""
    x0, x1 = 8 - half, 8 + half
    inner = inner or paint
    flat = dict(north=ends, south=ends)
    z0, z1 = z0 - 0.02, z1 + 0.02
    p.box((x0, y0 + c, z0), (x0 + wall, y1 - c, z1), None, west=paint, east=inner, **flat)
    p.box((x1 - wall, y0 + c, z0), (x1, y1 - c, z1), None, east=paint, west=inner, **flat)
    p.box((x0 + c, y1 - wall, z0), (x1 - c, y1, z1), None, up=paint, down=inner, **flat)
    p.box((x0 + c, y0, z0), (x1 - c, y0 + wall, z1), None, down=paint, up=inner, **flat)
    long, r = c * 2 ** 0.5, 0.5 ** 0.5
    for sx in (-1, 1):
        for sy in (-1, 1):
            mx = 8 + sx * (half - c / 2 - wall / 2 * r)
            my = (y1 if sy > 0 else y0) - sy * (c / 2 + wall / 2 * r)
            face = {'up' if sy > 0 else 'down': paint, 'down' if sy > 0 else 'up': inner}
            p.box((mx - long / 2, my - wall / 2, z0 + 0.02), (mx + long / 2, my + wall / 2, z1 - 0.02), None, rot=('z', -45 * sx * sy), **face, **flat)


def stand(b):
    for x in (1, 12.5):
        for z in (1, 12.5):
            b.box((x, 0, z), (x + 2.5, 1, z + 2.5), dark_steel)
            leg = b.box((x + 0.25, 1, z + 0.25), (x + 2.25, 9, z + 2.25), steel)
            if x > 8 > z:
                b.decal(leg, 'north', 0.5, 2, 1, 5, lamp_off(), depth=0.1)
    gear = b.box((4, 3, 11.5), (12, 13, 16), dark_steel.panel(1) + rivets(0), east=dark_steel + vent(None, 3, 2, 5), west=dark_steel + vent(None, 3, 2, 5))
    b.bore(gear, 'south', depth=1)


def shell(b, y0, y1, sides, paint):
    """Some of the eight walls of the vessel."""
    walls = b.ring(13, 1.25, y0, y1, paint, inner=steel.dark(-3), ends=steel.dark(-3))
    names = {'w': 0, 'e': 1, 'n': 2, 's': 3, 'sw': 4, 'ne': 5, 'nw': 6, 'se': 7}
    keep = [walls[names[side]] for side in sides]
    walls[names['nw']].paints['east'] = walls[names['ne']].paints['north'] = steel.dark(-3)
    for wall in walls:
        if wall not in keep:
            b.boxes.remove(wall)


def vessel(b):
    b.octagon(8, 5, 6, copper)
    b.octagon(11, 6, 7.5, copper.facet())
    b.octagon(13.8, 7.5, 9, steel.plate(1), ends=steel.lid(tone=1))
    b.disc(10.6, 9.1, steel.dark(-2))
    shell(b, 9, 23, ('w', 'e', 's', 'sw', 'se'), steel.facet(0) + weld(7))
    for y0, y1, n0, n1 in ((9, 12.5, 9, 10.9), (18.5, 23, 20.1, 23)):
        shell(b, y0, y1, ('nw', 'ne'), steel.facet(0))
        shell(b, n0, n1, ('n',), steel.facet(0))
    b.octagon(13.8, 23, 24.5, steel.plate(1), ends=steel.lid(tone=1))
    b.studs([(8 + x, 8 + z) for x, z in ((2.4, 5.9), (-2.4, 5.9), (2.4, -5.9), (-2.4, -5.9), (4.4, 4.4), (-4.4, 4.4), (4.4, -4.4), (-4.4, -4.4))], 24.5, dark_steel)
    b.octagon(11, 24.5, 26, steel.facet())
    b.octagon(8, 26, 27, steel.facet())


def manifolds(b):
    """Copper risers on both sides, each with an open end in the lower and in the upper block."""
    for side, x0, x1 in (('east', 14, 15.5), ('west', 0.5, 2)):
        b.box((x0, 11, 6.5), (x1, 21, 9.5), copper.round())
        b.box((min(x0, x1 - 1.75), 15, 6), (max(x1, x0 + 1.75), 17, 10), brass)
        for y in (8, 24):
            b.ring(7, 1.5, *((15, 16) if side == 'east' else (0, 1)), copper.plate(), 'x', center=(y, 8), inner=copper.dark(-2))
            b.box((x0 if side == 'east' else 1, y - 2.5, 5.5), (15 if side == 'east' else 2, y + 2.5, 10.5), copper.plate(), **{side: void()})


def window(b):
    for x in (1.4, 13.1):
        b.box((x, 10.8, 4.4), (x + 1.5, 20.2, 5.75), dark_steel)
    oval(b, 6, 9, 22, 3, 1.75, 1.75, 5.5, dark_steel.plate(), steel.dark(-2), dark_steel.plate())
    oval(b, 5.5, 9.5, 21.5, 3, 1.5, 0.75, 1.75, brass.plate(), brass.dark(-2), brass.plate())


def top(b):
    b.box((6.75, 13, 13.5), (9.25, 30, 15.5), dark_steel, south=dark_steel + seam(5) + seam(11))
    b.box((6.75, 28, 11), (9.25, 30, 13.5), dark_steel)
    b.octagon(7, 27, 28, brass)
    b.octagon(6, 28, 31, dark_steel.facet(2))
    b.octagon(5, 31, 31.9, dark_steel)
    b.disc(4, 31.95, dark_steel.lathe(1, step=1), rim=1)

    b.column(1.5, 25, 26.5, brass.round(), at=(12.5, 4))
    b.octagon(6, 3, 4.5, brass, 'z', center=(12.5, 28.5))
    b.disc(5, 2.9, ceramic.plate(bevel=0) + art(DIAL, DIAL_COLORS, 0, 0), 'z', center=(12.5, 28.5), side='north')

    b.column(1.5, 25, 26.5, steel, at=(3.75, 4.5))
    b.column(3, 26.5, 28, brass, at=(3.75, 4.5))
    b.column(1.5, 28, 29.5, windings(), at=(3.75, 4.5))
    b.column(2.5, 29.5, 30.25, brass, at=(3.75, 4.5))


def agitator(a):
    a.column(2, 9.5, 23, steel.round())
    for s in (-1, 1):
        x0, x1 = sorted((8, 8 + s * 4.5))
        a.box((x0, 10.5, 7.5), (x1, 13.5, 8.5), brass, rot=('x', 45 * s))
        a.box((7.5, 10.5, x0), (8.5, 13.5, x1), brass, rot=('z', -45 * s))
    for angle in (-45, 45):
        a.box((4, 16, 7.5), (12, 18.5, 8.5), brass, rot=('y', angle, (8, 17, 8)))
    a.octagon(3.5, 11, 13, steel)
    a.octagon(3, 16.25, 18.25, steel)


def effects(m):
    """Small parts that the renderer tints and moves. The lamp is the lowest of five."""
    m.part('needle').box((12.2, 28, 2.45), (12.8, 30.4, 2.8), rubber.plate(-2, bevel=0))
    m.part('lamp').box((13.25, 2.12, 1.09), (14.25, 2.88, 1.5), glow('white'), south=None, solid=False)
    h = m.part('heat')
    for w, y0, y1 in ((8.1, 4.93, 6), (11.1, 5.93, 7.5)):
        h.octagon(w, y0, y1, glow('white', 'heat'), close=(False, False), solid=False)
        h.disc(w, y0, glow('white', 'heat'), side='down')


def build(g):
    m = Machine(g, 'chemical_reactor')
    b = m.part('block')
    stand(b)
    vessel(b)
    manifolds(b)
    window(b)
    top(b)
    agitator(m.part('agitator'))
    effects(m)
    p = m.part('glass', moving=True)
    pane = glass(rim=False, streaks=False, alpha=20)
    p.box((4, 11, 2.2), (12, 20, 2.4), None, north=pane + [dot(x, y, GLASS[4], a) for x, y, a in GLINT], south=pane)
    m.item('block', 'agitator', 'needle', 'glass')
    m.state('horizontal')
    m.save()
    g.drop_tall('chemical_reactor')
    g.name('block', 'chemical_reactor', 'Chemical Reactor')
    g.lang('block.atomworks.chemical_reactor.tooltip.summary', 'Turns up to _three items_ and _three fluids_ into something new.')
    g.lang('block.atomworks.chemical_reactor.tooltip.condition1', 'When powered from the back')
    g.lang('block.atomworks.chemical_reactor.tooltip.behaviour1', 'Stirs the contents. Many reactions need the heat of a _Blaze Burner_ directly below.')
    g.lang('block.atomworks.chemical_reactor.tooltip.condition2', 'With a catalyst inside')
    g.lang('block.atomworks.chemical_reactor.tooltip.behaviour2', 'Starts reactions that need it. The catalyst is _not used up_, take it back with an _empty hand_ while _sneaking_.')
