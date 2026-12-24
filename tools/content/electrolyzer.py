"""Electrolyzer, one block. The dynamo with the shaft sits at the back, the cathode port is on the left and the anode port on the right, seen from the front."""
from art.materials import *
from art.model import Machine

MINUS = Material('minus_enamel', ['#1a2145', '#233368', '#2f4890', '#3d61b8', '#5680cf', '#7c9fdd', '#a9c0ea', '#dbe6f6'], 3, 'd', 0.5, 0.8, 0.0)
PLUS = Material('plus_enamel', ['#3d1520', '#5f1f27', '#872d2e', '#b04137', '#c95d48', '#dc8064', '#ecab8c', '#f8dcc6'], 3, 'd', 0.5, 0.8, 0.0)
CATHODE, ANODE = 11, 5
GRATE = ['7776', '6665', '3223', '7776', '6665', '3223', '7765']
RODS = ['6545', '4123', '4123', '4123', '4123', '4123', '3012']
GLINT = ((1, 3, 90), (2, 2, 120), (3, 1, 90), (1, 5, 60), (2, 4, 90), (3, 3, 120), (4, 2, 90), (5, 1, 60), (8, 6, 70), (7, 7, 60))


def picture(rows, material):
    return art(rows, {str(i): c for i, c in enumerate(material.ramp)}, 0, 0)


def base(b):
    foot = b.box((0, 0, 0), (16, 3, 16), dark_steel, down=dark_steel.panel(2))
    b.studs([(1.5, 1.5), (14.5, 1.5), (1.5, 14.5), (14.5, 14.5)], 3, brass, size=2)
    b.decal(foot, 'north', None, 1, 5, 1, lamp_off())


def cell(b):
    b.box((1, 3, 1), (15, 4, 11), steel, up=steel.plate(-2))
    b.box((1, 12, 1), (15, 13, 2.5), steel, north=steel.plate() + rivet(1, 0) + rivet(-2, 0))
    for x in (1, 13.5):
        b.box((x, 4, 3), (x + 1.5, 13, 10), steel, up=steel.plate())
        b.box((min(x, 13), 4, 1), (min(x, 13) + 2, 4.75, 3), brass)
        b.box((min(x, 13), 11.25, 1), (min(x, 13) + 2, 12, 3), brass)
    b.box((1, 4, 10), (15, 13, 11), steel, north=steel.plate(-2, bevel=0), south=steel.panel(2))
    b.box((7.5, 4, 2.5), (8.5, 12, 10), ceramic)
    for side, enamel, start in (('east', MINUS, 14), ('west', PLUS, 2)):
        b.ring(9, 1.5, *((14.5, 15.25) if side == 'east' else (0.75, 1.5)), enamel, 'x')
        b.stub(side, start, w=6, collar=7, length=0.9)


def dynamo(b):
    b.ring(12, 2, 15, 15.75, steel, 'z')
    bearing = b.box((4, 4, 14.5), (12, 12, 16), dark_steel, south=dark_steel + rivets(0))
    b.bore(bearing, 'south', depth=1)
    for x in (2, 12):
        b.box((x, 3, 11), (x + 2, 5, 16), dark_steel)
        b.box((x, 11.5, 11), (x + 2, 13, 15), dark_steel)


def terminals(b):
    b.box((7, 13, 3), (9, 15.5, 8), fins(ceramic), up=ceramic)
    for x, enamel, sign in ((CATHODE, MINUS, '-'), (ANODE, PLUS, '+')):
        a, c, e = (9, 14.5, x - 1.5) if x > 8 else (1.5, 7, x - 3.5)
        b.box((a, 13, 4), (c, 14.5, 7), copper)
        b.box((x, 13, 7), (x + 1.5, 14, 14), copper)
        b.box((e, 14.5, 3), (e + 5, 16, 8), enamel, up=enamel + port(0, 0, sign, 5))


def electrodes(b):
    b.box((CATHODE - 2, 5, 3.5), (CATHODE + 2, 12, 4.5), steel.plate(1), north=steel.plate(1) + picture(GRATE, steel))
    b.box((ANODE - 2, 5, 3.5), (ANODE + 2, 12, 5.5), graphite, north=graphite.plate() + picture(RODS, graphite))
    for x in (CATHODE, ANODE):
        b.box((x - 1, 12, 4), (x + 1, 13, 6), copper)


def rotor(r):
    for n, (angle, u, v) in enumerate(((0, 9.5, 2.5), (0, 2.5, 9.5), (45, 9.5, 2.5), (45, 2.5, 9.5))):
        a, c = r._rod('z', (8, 8), u, v, 11.6 + n * 0.02, 14.4 - n * 0.02)
        r.box(a, c, windings(), rot=('z', angle) if angle else None)
    r.octagon(6, 11.4, 14.6, steel, 'z')
    r.shaft('z', 11, 16)


def panes(p):
    front = glass(rim=False, streaks=False, alpha=20) + [dot(x, y, GLASS[4], a) for x, y, a in GLINT]
    p.box((3, 4, 1.25), (13, 12, 1.75), None, north=front, south=glass(rim=False, streaks=False, alpha=10))
    p.box((2.5, 12.5, 2.5), (13.5, 12.75, 10), None, up=glass(rim=False, streaks=False), down=glass(rim=False, streaks=False, alpha=10))
    for x in (1, 13):
        p.box((x, 4.75, 1), (x + 2, 11.25, 3), glass(rim='post', streaks=False), up=None, down=None)


def effects(m):
    """Small parts that the renderer tints and moves. The lamp is the first of five, the bubble sits in the corner of the block."""
    m.part('lamp').box((9.62, 1, -0.06), (10.38, 2, 0.5), glow('white'), south=None, solid=False)
    m.part('bubble').box((0, 0, 0), (1, 1, 1), ceramic.plate(2, bevel=0))
    for name, x, depth in (('cathode_glow', CATHODE, 4.5), ('anode_glow', ANODE, 5.5)):
        m.part(name).box((x - 2.03, 4.97, 3.47), (x + 2.03, 12.03, depth + 0.03), glow('white', 'plasma'), up=None, down=None, solid=False)


def build(g):
    m = Machine(g, 'electrolyzer')
    b = m.part('block')
    base(b)
    cell(b)
    dynamo(b)
    terminals(b)
    electrodes(b)
    rotor(m.part('rotor'))
    panes(m.part('glass', moving=True))
    effects(m)
    s = m.part('sample')
    s.box((2.55, 4.05, 1.8), (13.45, 10, 9.95), liquid('#4fa8c8', 90))
    s.box((1.25, 4, 1.25), (2.75, 9, 2.75), liquid('#c2dd4c', 230))
    s.box((13.25, 4, 1.25), (14.75, 10, 2.75), liquid('#8fc4f0', 230))
    m.item('block', 'rotor', 'sample', 'glass')
    m.state('horizontal')
    m.save()
    g.drop_self('electrolyzer')
    g.name('block', 'electrolyzer', 'Electrolyzer')
    g.lang('block.atomworks.electrolyzer.tooltip.summary', 'Splits _fluids_ into their parts with _electricity_ from its own dynamo.')
    g.lang('block.atomworks.electrolyzer.tooltip.condition1', 'When powered from the back')
    g.lang('block.atomworks.electrolyzer.tooltip.behaviour1', 'The _blue_ port on the _left_ gives the gas of the _cathode_, the _red_ port on the _right_ the gas of the _anode_. The fluid goes in on any other side.')
    g.lang('goggles.atomworks.cathode', 'Left side: %s')
    g.lang('goggles.atomworks.anode', 'Right side: %s')
