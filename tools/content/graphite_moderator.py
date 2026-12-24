"""Graphite moderator, one block. Square graphite bars laid crosswise like in the first reactors, every second layer shows its fuel holes.
The cap has the same round channel and corner holes as the fission core, so the pattern goes on in a grid.
"""
from art.materials import *
from art.model import Machine
from content.fission_core import sockets


def bar_end():
    """End of a bar with a drilled hole and a light burr around it."""
    def hole(c, rnd):
        for x in range(1, 3):
            for y in range(1, 3):
                c.set(x, y, VOID[0 if x + y < 4 else 1])
        for x, y, step in ((1, 0, -1), (0, 1, -1), (2, 3, 1), (3, 2, 1)):
            shift(c, x, y, step)
    return graphite.plate(1, streak=0.5, bevel=1) + hole


def build(g):
    m = Machine(g, 'graphite_moderator', particle=graphite)
    b = m.part('block')
    for layer in range(3):
        y = layer * 4
        for i in range(4):
            a = i * 4
            low, high, ends = ((a, y, 0), (a + 4, y + 4, 16), ('north', 'south')) if layer % 2 == 0 else ((0, y, a), (16, y + 4, a + 4), ('west', 'east'))
            b.box(low, high, graphite.plate(layer % 2, sheen=0), seed=layer * 4 + i, ao=False, **{face: bar_end() for face in ends})
    cap = b.box((0, 12, 0), (16, 15, 16), graphite.plate(1), up=graphite.plate(1, streak=0.5, sheen=0) + sockets(graphite, open=False))
    b.bore(cap, 'up', 8, 7, wall=graphite.dark(-2), round=True)
    for x in (2, 12):
        for z in (2, 12):
            b.bore(cap, 'up', 2, 3, x=x, y=z, wall=graphite.dark(-3))
    b.ring(11, 1.5, 15, 16, graphite.plate(1), inner=graphite.dark(-2))
    m.item('block')
    m.state()
    m.save()
    g.drop_self('graphite_moderator')
    g.name('block', 'graphite_moderator', 'Graphite Moderator')
