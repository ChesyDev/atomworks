"""The bomb on its cradle and the puffs of the mushroom cloud."""
import math

from art.core import Canvas as Plain
from art.materials import *
from art.model import Machine

olive = Material('bomb_olive', ['#23291a', '#333c24', '#455030', '#58653c', '#6b7a49', '#808f59', '#97a56e', '#b2bd8b'], 4, 'h', 0.3, 0.9, 0.2)
yellow = Material('bomb_yellow', ['#6b4a0c', '#8f6511', '#b38217', '#d09c1f', '#e5b32c', '#f1c645', '#f8d869', '#fdea9a'], 4, 'h', 0.3, 0.8, 0.2)
DARK = Paint('bombscreen', lambda w, h, rnd, edges: Canvas(w, h, '#160c0c').stamp(['1' * w], 0, 0, {'1': '#2a1515'}), ao=False)


def bomb(g):
    """A fat round body from left to right with tail fins, the box with the clock is at the front."""
    m = Machine(g, 'nuclear_bomb', particle=olive)
    b = m.part('block', moving=False)
    b.box((1.5, 0, 2), (14.5, 1.5, 14), dark_steel.plate(1), down=dark_steel.panel(2))
    for x in (3, 10):
        b.box((x, 1.5, 3.5), (x + 2, 4, 12.5), steel.plate(1))
    at = (9, 8)
    for x0, x1, w, paint in ((-1, 0, 5, yellow), (0, 1.5, 8, yellow), (1.5, 3, 10.5, olive), (3, 9.5, 12, olive), (9.5, 11, 10.5, olive), (11, 12.5, 8, olive), (12.5, 15, 5.5, olive)):
        b.octagon(w, x0, x1, paint.facet(0), 'x', center=at, ends=paint.lid())
    b.octagon(12.5, 4, 5, yellow.facet(0), 'x', center=at, close=(True, True))
    for y, z, h, d in ((4, 7.6, 10, 0.8), (8.6, 3, 0.8, 10)):
        b.box((13, y, z), (16.5, y + h, z + d), olive.plate(1))
    b.ring(10.5, 0.8, 15, 17, olive.facet(0), 'x', center=at, inner=olive.dark(-2))
    box = b.box((3.5, 3.6, 0.6), (12.5, 11, 4), dark_steel.plate(1) + rivets(1))
    b.box((4.4, 5.5, 0.35), (11.6, 9.5, 0.6), DARK, ao=False)
    b.decal(box, 'north', None, 1, 2, 1, RED_LAMP)
    for x in (4, 11):
        b.rod('x', (11.2, 3), 1, x - 0.5, x + 1.5, copper)
    lamp = m.part('lamp')
    lamp.box((7, 10.0, 0.3), (9, 10.9, 0.58), glow('white'))
    m.item('block')
    m.save()
    turns = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}}
    g.blockstate('nuclear_bomb', {'facing=' + f: dict(model=m.model_id('block'), **t) for f, t in turns.items()})
    g.drop_self('nuclear_bomb')


RED_LAMP = Paint('bomblamp', lambda w, h, rnd, edges: Canvas(w, h, '#4a1512'), ao=False)


def puff(seed):
    """Round cloud made of a few lumps, light at the upper left and darker below. Grey, the particle gives it a colour."""
    c = Plain(24, 24)
    lumps = [(11.5, 11.5, 7.5)] + [(11.5 + 5 * math.cos(seed + k * 1.25), 11.5 + 5 * math.sin(seed + k * 1.25), 4.6 + 1.2 * math.sin(seed * 3 + k * 2.1)) for k in range(5)]
    for y in range(24):
        for x in range(24):
            best = None
            for lx, ly, r in lumps:
                dx, dy = x - lx, y - ly
                if dx * dx + dy * dy <= r * r:
                    tone = (-dx - 1.3 * dy) / r
                    best = tone if best is None else max(best, tone)
            if best is not None:
                c.set(x, y, '#ffffff' if best > 0.75 else '#ececec' if best > 0.1 else '#d2d2d2' if best > -0.6 else '#b6b6b6', 255)
    return c


TOOLTIP = {
    'summary': 'Destroys _everything_ around it and leaves a deep crater full of _radiation_. Servers can turn it off in the config.',
    'condition1': 'When sneaking and clicking with an empty hand',
    'behaviour1': 'Starts a countdown of _60 seconds_. Do it again to _stop_ it.',
    'condition2': 'With redstone',
    'behaviour2': 'Starts the countdown. Taking the signal away does _not_ stop it.',
}
MESSAGES = {
    'bomb_disabled': 'Nuclear bombs are turned off in the config', 'bomb_how_to_arm': 'Sneak and click to start the countdown', 'bomb_how_to_disarm': 'Sneak and click to stop the countdown',
    'bomb_disarmed': 'The bomb is safe again', 'bomb_warning': 'Nuclear bomb explodes in %s. Run!',
}


def build(g):
    bomb(g)
    for i in range(3):
        g.texture('block/blast_cloud_%d' % i, puff(1 + i * 2.3))
    for key, text in TOOLTIP.items():
        g.lang('block.atomworks.nuclear_bomb.tooltip.' + key, text)
    for key, text in MESSAGES.items():
        g.lang('message.atomworks.' + key, text)
    g.lang('goggles.atomworks.bomb_armed', 'Armed! %s left')
    g.lang('goggles.atomworks.bomb_safe', 'Safe')
