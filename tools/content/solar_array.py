"""Solar array, one block with a panel of 28 pixels. The panel turns around the north south axis through its pivot at y 13."""
from art.materials import *
from art.materials import Paint
from art.model import Machine

SILICON = register(['#0a1030', '#101b50', '#1b3080', '#2c50b4', '#4d82de', '#93c0f6', '#e2f2ff'])
SILVER = ('#eef4f8', '#b4c2d0')
PIVOT = 13


def cells():
    """Four modules of four cells in a metal frame. One long glint runs over the whole glass."""
    def fn(w, h, rnd, edges):
        c = steel.plate(1, bevel=1)(w, h, 1)
        for x0 in (1, 15):
            for y0 in (1, 15):
                for y in range(12):
                    for x in range(12):
                        gx, gy = x0 + x, y0 + y
                        glint = gx + gy
                        k = 5 if glint in (22, 23) else 4 if glint in (18, 19, 20, 21, 26) else 3 if glint < 34 else 2
                        if x in (2, 8):
                            color = SILVER[0 if 16 < glint < 28 else 1]
                        elif x in (5, 11) or y in (5, 11):
                            color = SILICON[max(0, k - 3)]
                        else:
                            color = SILICON[k - y % 2]
                        c.set(gx, gy, color)
                for i in range(12):
                    shift(c, x0 - 1, y0 + i, -1)
                    shift(c, x0 + i, y0 - 1, -1)
        return c
    return Paint('cells', fn, material=steel, ao=False)


def lamp_box(p, i, paint, depth):
    p.box((5 + i * 1.75, 3.5, 4 - depth), (5.75 + i * 1.75, 4.5, 4), paint)


def base(b):
    foot = b.box((2, 0, 2), (14, 2, 14), dark_steel, down=dark_steel.panel(2))
    b.bore(foot, 'down')
    b.studs([(3, 3), (13, 3), (3, 13), (13, 13)], 2, brass, size=1)
    b.box((4, 2, 4), (12, 6, 12), steel)
    b.around(lambda p: [lamp_box(p, i, lamp_off(), 0.25) for i in range(4)], 4)
    b.octagon(7, 6, 7, brass)


def post(b):
    b.octagon(6, 7, 8.25, dark_steel)
    b.octagon(4, 8.25, 10, dark_steel.facet(1))
    b.box((7, 10, 4.5), (9, 11, 11.5), dark_steel)
    for z in (4.5, 10.5):
        b.box((7, 11, z), (9, PIVOT + 1, z + 1), dark_steel)
    b.box((10, 6, 7.5), (11, 9.5, 8.5), rubber)
    b.box((9, 9.5, 7.5), (11, 10.5, 8.5), rubber)


def panel(p):
    p.box((-6, PIVOT + 1.5, -6), (22, PIVOT + 2.5, 22), steel, up=cells(), down=steel.panel(2, -2))
    p.rod('z', (8, PIVOT), 1.5, 3.5, 12.5, steel.round())
    for z in (-2, 5.75, 9.25, 17):
        p.box((-3, PIVOT + 0.75, z), (19, PIVOT + 1.5, z + 1), dark_steel)
    p.box((7.25, PIVOT + 0.75, -3), (8.75, PIVOT + 1.5, 19), dark_steel.plate(-1))
    p.octagon(4.6, 7, 9, brass, 'z', (8, PIVOT))


def build(g):
    m = Machine(g, 'solar_array')
    b = m.part('block')
    base(b)
    post(b)
    panel(m.part('panel'))
    lamp_box(m.part('lamp'), 0, glow('green'), 0.3)
    m.item('block', 'panel', extra=lambda i: i.shaft('y', 0, 2))
    m.state()
    m.save()
    g.drop_self('solar_array')
    g.name('block', 'solar_array', 'Solar Array')
    g.lang('block.atomworks.solar_array.tooltip.summary', 'Follows the sun and gives a little _rotation_ for free. The shaft is at the _bottom_.')
    g.lang('block.atomworks.solar_array.tooltip.condition1', 'By day under open sky')
    g.lang('block.atomworks.solar_array.tooltip.behaviour1', 'Turns the shaft below. It is strongest at _noon_ and weaker in _rain_.')
    g.lang('goggles.atomworks.solar_light', 'Sunlight: %s')
    g.lang('goggles.atomworks.solar_covered', 'Needs open sky')
