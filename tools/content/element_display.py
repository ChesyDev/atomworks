"""Wall tile for one element: steel frame, brass corners and a dark niche behind glass. The writing and the sample are drawn by a renderer."""
from art.core import Canvas, mix
from art.materials import *
from art.model import Machine

FLOOR = {'south': 0, 'west': 90, 'north': 180, 'east': 270}
WALL = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def niche(lit):
    """Back wall of the niche with a fine grid, darker toward the edges."""
    base, line = ('#161a24', '#1f2532') if lit else ('#12151d', '#191d28')

    def fn(w, h, rnd, edges):
        c = Canvas(w, h, base)
        for y in range(h):
            for x in range(w):
                if x % 4 == 0 or y % 4 == 0:
                    c.set(x, y, line)
                if min(x, y) == 0:
                    c.set(x, y, '#0a0b10')
                elif max(x - w, y - h) == -1:
                    c.set(x, y, mix(line, '#3a4358', 0.45))
        return c
    return Paint('niche%s' % lit, fn, ao=False)


def pane():
    """Very clear glass, only the corners glint, so the writing stays readable."""
    def fn(w, h, rnd, edges):
        c = Canvas(w, h)
        c.rect(0, 0, w, h, GLASS[2], 10)
        for x, y, alpha in ((0, 3, 70), (1, 2, 110), (2, 1, 110), (3, 0, 70), (0, 5, 40), (1, 4, 55), (4, 1, 55), (5, 0, 40), (w - 1, h - 3, 45), (w - 2, h - 2, 60), (w - 3, h - 1, 45)):
            c.set(x, y, GLASS[5], alpha)
        return c
    return Paint('pane', fn, clear=True, ao=False)


def light(size=24):
    """Light on the back wall, white with alpha. It is brightest at the lower edge and gets the colour of the category in game."""
    c = Canvas(size, size)
    for y in range(size):
        for x in range(size):
            dx, dy = (x + 0.5 - size / 2) / (size / 2), (size - y - 0.5) / size
            value = 0.30 + 0.62 * max(0.0, 1 - (dx * dx * 0.75 + dy * dy * 1.5) ** 0.5)
            ring = min(x, y, size - 1 - x, size - 1 - y)
            value += {0: 0.42, 1: 0.10}.get(ring, 0)
            c.set(x, y, '#ffffff', int(min(1.0, int(value * 10) / 10) * 235))
    return c


def frame(b, lit):
    beams = steel.plate(-1)
    for x in (0, 14):
        b.box((x, 0, 13), (x + 2, 16, 16), beams, seed=x)
    lower = b.box((2, 0, 13), (14, 2, 16), beams, up=steel.dark(-3))
    b.box((2, 14, 13), (14, 16, 16), beams, down=steel.dark(-4))
    b.box((2, 2, 15), (14, 14, 16), dark_steel, north=niche(lit), south=dark_steel.panel(2))
    for x in (0, 14):
        for y in (0, 14):
            b.box((x, y, 12.75), (x + 2, y + 2, 13.25), brass.plate(1))
    b.decal(lower, 'north', None, 0, 4, 1, lamps('green', gap=0) if lit else lamp_off(), depth=0.2)


def build(g):
    m = Machine(g, 'element_display')
    frame(m.part('block'), False)
    frame(m.part('lit', moving=False), True)
    m.part('glass').box((2, 2, 13.5), (14, 14, 13.7), None, north=pane(), solid=False, ao=False)
    m.item('lit', 'glass')
    m.save()

    rules = []
    for face, turns, x in (('wall', WALL, 0), ('floor', FLOOR, 270), ('ceiling', {k: v for k, v in zip(('north', 'east', 'south', 'west'), (0, 90, 180, 270))}, 90)):
        for facing, y in turns.items():
            turn = {k: v for k, v in (('x', x), ('y', y)) if v}
            where = {'face': face, 'facing': facing}
            rules.append({'when': dict(where, lit='false'), 'apply': dict(model=m.model_id('block'), **turn)})
            rules.append({'when': dict(where, lit='true'), 'apply': dict(model=m.model_id('lit'), **turn)})
            rules.append({'when': where, 'apply': dict(model=m.model_id('glass'), **turn)})
    g.texture('effect/element_display', light())
    g.multipart('element_display', rules)
    g.drop_self('element_display')
    g.lang('block.atomworks.element_display.tooltip.summary', 'Shows a _sample_ of one element behind glass. Hang up all _118_ in the shape of the _periodic table_ and see what happens.')
    g.lang('block.atomworks.element_display.tooltip.condition1', 'When used with an element')
    g.lang('block.atomworks.element_display.tooltip.behaviour1', 'Takes _one item_, or a _canister_ with a pure element. _Sneak_ and use it with an empty hand to get the sample back.')
    g.lang('block.atomworks.element_display.tooltip.condition2', 'When used while it is lit')
    g.lang('block.atomworks.element_display.tooltip.behaviour2', 'Opens the _handbook page_ of the element. A _Comparator_ reads a full signal.')
