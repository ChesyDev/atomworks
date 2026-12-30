"""Bunsen burner: iron foot, brass barrel with an air collar, gas tap and a rubber hose. The flame is drawn by a renderer.

Plume and heart are grey and get the colour of the element, the cone is always blue. All of them share the same frames.
"""
from art.core import Canvas, ramp
from art.materials import *
from art.model import Machine, Ref

MOUTH = 10
RUBBER_HOSE = Material('hose', ramp('#a34a34', 8, mid=4, contrast=0.9), 4, 'd', 0.45, 0.7, 0.0, 1)
GREY = ['#c6c6c6', '#e6e6e6', '#ffffff']
CONE = ['#3c8cf6', '#8ce4ff', '#f0ffff']

PLUME = [[
    '....1...',
    '...11...',
    '...121..',
    '..1221..',
    '..12321.',
    '.123321.',
    '.123321.',
    '.12331..',
    '..1331..',
    '...22...',
], [
    '........',
    '....1...',
    '...111..',
    '...121..',
    '..12221.',
    '..12331.',
    '.123321.',
    '.123321.',
    '..1331..',
    '...22...',
], [
    '...1....',
    '........',
    '...11...',
    '..121...',
    '..1221..',
    '.12321..',
    '.123321.',
    '.123321.',
    '..1331..',
    '...22...',
], [
    '...1....',
    '..11....',
    '..121...',
    '..1221..',
    '.12321..',
    '.123321.',
    '.123321.',
    '..13321.',
    '..1331..',
    '...22...',
], [
    '........',
    '...1....',
    '..111...',
    '..121...',
    '.12221..',
    '.13321..',
    '.123321.',
    '.123321.',
    '..1331..',
    '...22...',
], [
    '....1...',
    '........',
    '...11...',
    '...121..',
    '..1221..',
    '..12321.',
    '.123321.',
    '.123321.',
    '..1331..',
    '...22...',
]]
HEART = [[
    '....2...',
    '...22...',
    '...33...',
    '...33...',
    '..2332..',
    '...33...',
], [
    '........',
    '....2...',
    '...232..',
    '...33...',
    '...33...',
    '...33...',
], [
    '........',
    '...22...',
    '...33...',
    '..2332..',
    '...33...',
    '...33...',
], [
    '...2....',
    '...22...',
    '...33...',
    '...33...',
    '..2332..',
    '...33...',
], [
    '........',
    '...2....',
    '..232...',
    '...33...',
    '...33...',
    '...33...',
], [
    '........',
    '...22...',
    '...33...',
    '..2332..',
    '...33...',
    '...33...',
]]
INNER = [['...1....', '...21...', '...32...'], ['........', '...12...', '...33...'], ['....1...', '...12...', '...23...'],
         ['...1....', '...21...', '...32...'], ['........', '...21...', '...33...'], ['....1...', '...12...', '...23...']]


def picture(rows, shades):
    """Puts the flame at the lower edge in the middle of the texture."""
    return Canvas(16, 16).stamp(rows, 4, 16 - len(rows), {str(i + 1): c for i, c in enumerate(shades)})


def quads(part, texture, depth):
    """Two crossing pictures. A little depth keeps the layers apart, so the smaller flame is always in front."""
    height = len(PLUME[0])
    face = Ref(texture, [4, 16 - height, 12, 16])
    part.box((4, MOUTH, 8 - depth), (12, MOUTH + height, 8 + depth), None, solid=False, ao=False, shade=False, glow=True, north=face, south=face)
    part.box((8 - depth, MOUTH, 4), (8 + depth, MOUTH + height, 12), None, solid=False, ao=False, shade=False, glow=True, west=face, east=face)


def tap(w, h, rnd, edges):
    c = Canvas(w, h, RED[2])
    c.hline(0, 0, w, RED[3])
    return c


def rim(w, h, rnd, edges):
    """Upper end of the barrel with the opening."""
    c = brass.plate(1)(w, h, 0, edges)
    c.rect(1, 1, w - 2, h - 2, VOID[0])
    return c


def body(b):
    b.octagon(8, 0, 1, dark_steel.facet(), ends=dark_steel.lid())
    b.octagon(6, 1, 2, dark_steel.facet(tone=1), ends=dark_steel.lid(tone=1), close=(False, True))
    b.column(3, 2, 4, brass)
    collar = b.column(4, 4, 6, steel.round())
    for side in ('north', 'west', 'east'):
        b.decal(collar, side, 1, 0.5, 2, 1, void())
    b.column(2, 6, MOUTH - 1, brass.round(rims=0))
    b.column(3, MOUTH - 1, MOUTH, brass, up=Paint('rim', rim))

    b.rod('z', (8, 3), 2, 9.5, 12, brass.round(rims=0))
    b.rod('x', (3, 11), 1, 9, 10.5, brass)
    b.rod('x', (3, 11), 2, 10.5, 11.5, Paint('tap', tap))
    b.rod('z', (8, 3), 3, 12, 13, steel.plate())
    b.box((7, 1.3, 12.4), (9, 3.3, 15.0), RUBBER_HOSE, rot=('x', 45, (8, 3, 12.6)))
    b.rod('z', (8, 1), 2, 14, 16, RUBBER_HOSE.round(rims=0))


def build(g):
    for name, frames, shades in (('plume', PLUME, GREY), ('heart', HEART, GREY), ('cone', INNER, CONE)):
        g.animated('block/bunsen_burner_' + name, [picture(rows, shades) for rows in frames], frametime=2)
    gas = picture(PLUME[0], ['#6ca8ff', '#98d0ff', '#c4eaff'])
    gas.paste(picture(HEART[0], ['#c4eaff', '#e4f8ff', '#ffffff']), 0, 0)
    gas.paste(picture(INNER[0], ['#58a8ff', '#a0ecff', '#ffffff']), 0, 0)
    g.texture('block/bunsen_burner_gas', gas)

    m = Machine(g, 'bunsen_burner')
    body(m.part('block'))
    quads(m.part('plume'), 'atomworks:block/bunsen_burner_plume', 0)
    quads(m.part('heart'), 'atomworks:block/bunsen_burner_heart', 0.04)
    quads(m.part('cone'), 'atomworks:block/bunsen_burner_cone', 0.08)
    quads(m.part('gas', 'cutout'), 'atomworks:block/bunsen_burner_gas', 0)
    m.item('block', 'gas')
    m.state('horizontal', parts=['block'])
    m.save()

    g.drop_self('bunsen_burner')
    g.name('block', 'bunsen_burner', 'Bunsen Burner')
    g.lang('block.atomworks.bunsen_burner.tooltip.summary', 'Every element _colours the flame_ in its own way. Hold a _sample_ into it and see.')
    g.lang('block.atomworks.bunsen_burner.tooltip.condition1', 'When clicked with a Sample')
    g.lang('block.atomworks.bunsen_burner.tooltip.behaviour1', 'Shows the _flame colour_ of the element. The sample is not used up. An empty hand _cleans_ the flame.')
    g.lang('block.atomworks.bunsen_burner.tooltip.condition2', 'When powered by Redstone')
    g.lang('block.atomworks.bunsen_burner.tooltip.behaviour2', 'The flame goes _out_. Water does the same.')
    g.lang('goggles.atomworks.flame_off', 'No flame')
    g.lang('goggles.atomworks.flame_clean', 'Clean flame')
    g.lang('message.atomworks.flame_test', 'Flame test: %s')
    g.lang('message.atomworks.flame_clean', 'Clean flame')
    g.lang('block.atomworks.bunsen_burner.tooltip.condition3', 'When clicked while sneaking')
    g.lang('block.atomworks.bunsen_burner.tooltip.behaviour3', 'Turns the gas _off_ and _on_.')
    g.lang('message.atomworks.burner_closed', 'Gas off')
    g.lang('message.atomworks.burner_open', 'Gas on')
    g.lang('message.atomworks.burner_off', 'The burner is off')
