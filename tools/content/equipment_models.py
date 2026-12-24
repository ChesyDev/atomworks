"""3D item models of the canister, the hand held devices, the jetpack and the filter of the mask."""
import numpy as np

from art.core import Canvas, ramp
from art.materials import *
from art.materials import PAPER, Material, Paint, _art
from art.model import Box, Machine, _number
from art.preview import rotation_matrix

STEPS = 5

tint = Material('tint', ['#5c5c66', '#7c7c86', '#9c9ca6', '#bcbcc4', '#d8d8de', '#ececf0', '#fafafc', '#ffffff'], 4, 'd', 0.4, 0.8, 0.0)
yellow = Material('yellow', ['#4a2412', '#7d4312', '#b36a12', '#d8931a', '#f2b92a', '#fbd24c', '#ffe988', '#fff8cc'], 4, 'd', 0.55, 0.9, 0.5)
red = Material('red', ['#36101c', '#64141f', '#952022', '#c5342a', '#e2513a', '#f27a58', '#fbab86', '#ffdcc4'], 4, 'd', 0.5, 0.9, 0.5)


def tinted(paint):
    """The game multiplies this paint with the color of the fluid."""
    paint = paint.plate() if isinstance(paint, Material) else paint
    paint.tint = 1
    return paint


class Gadget(Machine):
    """3D item. Models are lists of parts, all parts share one sheet."""

    def __init__(self, g, id):
        super().__init__(g, id, folder='item/' + id)
        self.models = []

    def _elements(self, faces, textures, offset=(0, 0, 0)):
        elements = super()._elements(faces, textures, offset)
        order = {}
        for f in faces:
            element = elements[order.setdefault(id(f.box), len(order))]
            if getattr(f.paint, 'tint', None):
                element['faces'][f.name]['tintindex'] = f.paint.tint
            element['faces'][f.name].pop('cullface', None)
        return elements

    def model(self, path, parts, display=None, overrides=None):
        """Writes one model from several parts. An empty path is the item itself."""
        self.models.append((path, parts, display, overrides))

    def save(self):
        faces = [f for p in self.parts.values() for f in p.bake()]
        size = self._pack(faces)
        self._crumbs()
        for path, parts, display, overrides in self.models:
            textures = self._textures()
            elements = [e for name in parts for e in self._elements(self.parts[name].bake(), textures)]
            elements.sort(key=lambda e: 1 if self._see_through(e, size) else 0)
            model = {'parent': 'minecraft:block/block', 'gui_light': 'front', 'textures': textures, 'elements': elements}
            if display:
                model['display'] = display
            if overrides:
                model['overrides'] = overrides
            self.g.asset('models/%s%s' % (self.folder, '/' + path if path else ''), model)
        print('  %s: sheet %d, %d%% used, %s' % (self.id, size, math.ceil(self.used * 100), ', '.join('%s %d' % (n, len(p.boxes)) for n, p in self.parts.items())))

    def view(self, parts, rotation, scale=1.0):
        """Inventory transform that fills the slot with the given parts."""
        points = np.array([p for n in parts for box in self.parts[n].boxes for p in _corners(box)]) - 8
        m = _turn(rotation)
        seen = points @ m.T
        low, high = seen.min(axis=0), seen.max(axis=0)
        fit = 15.6 / max(high[0] - low[0], high[1] - low[1]) * scale
        center = (low + high) / 2 * fit
        return _entry(rotation, (-center[0], -center[1], 0), fit)


def _corners(box):
    corners = np.array([[(box.a, box.b)[i][0], (box.a, box.b)[j][1], (box.a, box.b)[k][2]] for i in (0, 1) for j in (0, 1) for k in (0, 1)])
    return box.world(corners)


def _turn(rotation):
    return rotation_matrix('x', rotation[0]) @ rotation_matrix('y', rotation[1]) @ rotation_matrix('z', rotation[2])


def _entry(rotation, translation, scale):
    return {'rotation': [_number(v) for v in rotation], 'translation': [_number(v) for v in translation], 'scale': [_number(scale)] * 3}


def hold(rotation, target, scale, grip=(8, 8, 8)):
    """Turns and scales the model and puts the pixel grip of the model at target, in pixels from the hand."""
    move = np.array(target, dtype=float) - _turn(rotation) @ ((np.array(grip, dtype=float) - 8) * scale)
    return _entry(rotation, move, scale)


def levels(id):
    """Overrides that pick the model with the right fluid level."""
    return [{'predicate': {'atomworks:fill': 0.001 if n == 1 else round((n - 0.5) / STEPS, 3)}, 'model': 'atomworks:item/%s/fill_%d' % (id, n)} for n in range(1, STEPS + 1)]


def sight_tube(rim=None):
    """Upright glass tube between two caps, the fluid in front of it is an own element."""
    rim = rim or brass

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        for x in range(w):
            k = 1 if x == 0 else (-2 if x == w - 1 else 0)
            out.set(x, 0, rim.shade(2 + min(k, 0)))
            out.set(x, h - 1, rim.shade(-1 + min(k, 0)))
            for y in range(1, h - 1):
                out.set(x, y, ['#2a3440', '#1b222c', '#141a22'][0 if x == 0 else (2 if x == w - 1 else 1)])
        out.set(0, 1, '#6d8494')
        return out
    return Paint('sighttube' + rim.name, fn, ao=False)


def fluid_column():
    """Bright contents of the tube, lighter on top and on the left."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        for y in range(h):
            for x in range(w):
                shade = 6 if y == 0 else (5 if x == 0 else (3 if x == w - 1 else 4))
                out.set(x, y, tint.ramp[shade])
        return out
    return tinted(Paint('fluidcolumn', fn, ao=False))


def tube(part, box, face, y, h, name, w=3):
    """Sight tube in the middle of a face plus one part per fluid level."""
    part.decal(box, face, None, y, w, h, sight_tube(), depth=0.35)
    for n in range(1, STEPS + 1):
        level = part.machine.parts.get('%s_%d' % (name, n)) or part.machine.part('%s_%d' % (name, n))
        tall = (h - 2) * n / STEPS
        level.decal(box, face, None, y + h - 1 - tall, w, tall, fluid_column(), lift=0.38)


def canister(g):
    m = Gadget(g, 'canister')
    b = m.part('body')
    b.octagon(8.4, 0, 1, rubber.facet(), ends=rubber.lid())
    tank = b.octagon(8, 1, 10, steel.facet(), ends=steel.lid())
    b.octagon(8.2, 1.5, 2.2, steel.facet(tone=1), ends=steel.lid(tone=1))
    b.octagon(8.3, 7.8, 9.2, tinted(tint.facet()), ends=tinted(tint.lid()))
    b.octagon(6.6, 10, 10.9, steel.facet(tone=1), ends=steel.lid(tone=1))
    b.octagon(4.6, 10.9, 11.6, steel.facet(), ends=steel.lid())
    b.octagon(2.8, 11.6, 12.3, brass.facet(), ends=brass.lid())
    b.rod('z', (8, 12.7), 1.8, 4.6, 9.4, brass.round())
    b.rod('z', (8, 12.7), 2.4, 4.2, 5.2, brass, ends=brass.mouth(wall=1))
    b.column(1, 13.4, 14, steel.round())
    b.octagon(5, 13.8, 14.6, red.facet(), ends=red.lid())
    for side in ('ne', 'sw'):
        tube(b, *b.facet(tank, side), 2.25, 7, 'level')
    display = {
        'gui': m.view(['body'], (22, 225, 0)),
        'ground': hold((0, 0, 0), (0, 3, 0), 0.5),
        'fixed': hold((0, 45, 0), (0, 0, 0), 0.9),
        'head': hold((0, 45, 0), (0, 13, 0), 0.9),
        'thirdperson_righthand': hold((75, 45, 0), (0, 3, 1), 0.55, (8, 7, 8)),
        'firstperson_righthand': hold((4, 200, 6), (-0.6, 4.6, -1), 0.56),
        'firstperson_lefthand': hold((4, 110, 6), (-0.6, 4.6, -1), 0.56),
    }
    m.model('', ['body'], display, levels('canister'))
    for n in range(1, STEPS + 1):
        m.model('fill_%d' % n, ['body', 'level_%d' % n], display)
    m.save()


def dial():
    """Round scale from green over yellow to red."""
    rows = ['..aaaa..', '.aggyra.', 'agwtwtra', 'agwwwwra', 'awwwwwwa', 'awwwwwwb', '.bwwwwb.', '..bbbb..']
    colors = {'a': brass.shade(2), 'b': brass.shade(-1), 'g': '#5fae3c', 'y': '#e9b72c', 'r': '#d2402c', 'w': PAPER[4], 't': PAPER[1]}
    return Paint('dial', lambda w, h, rnd, edges: Canvas(w, h).stamp(rows, 0, 0, colors), ao=False)


def geiger_counter(g):
    m = Gadget(g, 'geiger_counter')
    b = m.part('body')
    b.box((2, 0, 2), (14, 1, 15), dark_steel)
    stripes = yellow.plate() + hazard(0, 3, None, 2)
    b.box((2, 1, 2), (14, 6, 15), yellow, north=stripes, south=stripes, west=yellow.plate() + rivets(1), east=yellow.plate() + rivets(1))
    b.box((2.5, 6, 2.5), (13.5, 6.6, 14.5), yellow.plate(1))
    b.octagon(8.6, 6.6, 7.4, brass.facet(), center=(8, 7), ends=brass.lid())
    b.disc(8, 7.44, dial(), center=(8, 7))
    b.box((3.4, 6.6, 12), (5.4, 7.6, 14), dark_steel, up=dark_steel.cap())
    b.box((6.6, 6.6, 12.2), (8.6, 7.1, 13.8), dark_steel.plate(-1))
    b.octagon(2.2, 6.6, 7.2, dark_steel.facet(), center=(11.6, 13), ends=dark_steel.lid())
    # probe in its clips beside the case
    b.octagon(2.8, 1.5, 12, steel.facet(2), axis='z', center=(15.6, 4), ends=steel.lid())
    b.octagon(3.2, 11.4, 14.4, rubber.facet(), axis='z', center=(15.6, 4), ends=rubber.lid())
    b.octagon(3.2, 2.6, 3.4, brass.facet(), axis='z', center=(15.6, 4), ends=brass.lid())
    b.box((13.6, 3.2, 5), (15.2, 4.8, 6.4), dark_steel)
    b.box((13.6, 3.2, 9), (15.2, 4.8, 10.4), dark_steel)
    b.box((15.1, 3.5, 14.4), (16.1, 4.5, 15.6), rubber)
    b.box((12.6, 3.5, 15), (16.1, 4.5, 16), rubber)
    needle = m.part('needle')
    needle.box((7.7, 7.6, 5), (8.3, 7.8, 8.6), red.plate(-1), ao=False)
    needle.octagon(1.4, 7.5, 7.95, dark_steel.facet(), center=(8, 8.6), ends=dark_steel.lid())
    lamp = m.part('lamp')
    lamp.octagon(1.8, 7.2, 8, glow('red'), center=(11.6, 13), ends=glow('red', power=1))
    dark = m.part('lamp_off')
    dark.octagon(1.6, 7.2, 7.8, red.facet(tone=-2), center=(11.6, 13), ends=red.lid(tone=-2))
    display = {
        'gui': m.view(['body'], (52, 28, 0)),
        'ground': hold((0, 0, 0), (0, 2.5, 0), 0.4),
        'fixed': hold((-90, 180, 0), (0, 0, -1), 0.8, (8, 4, 8)),
        'head': hold((0, 180, 0), (0, 12, 0), 0.8),
        'thirdperson_righthand': hold((70, 0, 0), (0, 2.5, 1.5), 0.42, (8, 4, 10)),
        'firstperson_righthand': hold((38, 8, 0), (-1.2, 3.6, -2.2), 0.52, (8, 4, 8)),
        'firstperson_lefthand': hold((38, 8, 0), (-1.2, 3.6, -2.2), 0.52, (8, 4, 8)),
    }
    m.model('', ['body', 'lamp_off'], display)
    m.model('needle', ['needle'])
    m.model('lamp', ['lamp'])
    m.save()


def spectrum():
    """Dark screen with emission lines in the colors of the rainbow."""
    lines = {1: '#7a3cf0', 2: '#4a62ff', 4: '#38b8ff', 5: '#3ee6a0', 7: '#b6f03c', 8: '#ffe23c', 10: '#ff9a2e', 11: '#ff4a3a'}

    def fn(w, h, rnd, edges):
        out = Canvas(w, h, '#0c1622')
        for y in range(1, h, 2):
            out.hline(0, y, w, '#101d2b')
        for x, color in lines.items():
            tall = [h - 2, h - 4, h - 3, h - 5][x % 4]
            for y in range(h - 1 - max(1, tall), h - 1):
                if x < w - 1:
                    out.set(x, y, color)
        out.hline(1, h - 1, w - 2, '#4d6a80')
        return out
    return Paint('spectrumlines', fn, glow=True, ao=False)


def prism():
    """Cut glass that splits the light."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        colors = ['#ff6a5a', '#ffb050', '#ffee7a', '#7ae88a', '#6ac4ff', '#9a7aff']
        for y in range(h):
            for x in range(w):
                t = (x + y * 0.7) / (w + h * 0.7)
                out.set(x, y, colors[min(5, int(t * 6))] if 0.25 < t < 0.9 else '#e6f8ff')
        for x in range(w):
            out.set(x, 0, '#ffffff')
        return out
    return Paint('prism', fn, ao=False)


def spectrometer(g):
    m = Gadget(g, 'spectrometer')
    b = m.part('body')
    # housing with the lens in front
    b.box((5, 7, 4), (11, 13, 13), steel.plate() + seam(None, 'v'), west=steel.plate() + vent(2, 2, 4, 3) + rivets(0), east=steel.plate() + vent(3, 2, 4, 3) + rivets(0))
    b.box((4.6, 6.6, 9.1), (11.4, 13.4, 10.4), brass.plate())
    b.octagon(6, 2, 4, dark_steel.facet(), axis='z', center=(8, 10), ends=dark_steel.lid())
    b.octagon(5, 0.6, 2, brass.facet(), axis='z', center=(8, 10), ends=brass.lid())
    b.disc(3.6, 0.5, glow('cyan', 'core'), axis='z', center=(8, 10), side='north')
    # prism on top, the light path runs through it
    b.box((6, 13, 4.7), (10, 13.6, 8.6), dark_steel)
    b.box((6.6, 13.2, 5.2), (9.4, 16, 8), prism(), rot=('y', 45))
    b.box((6.2, 16, 4.8), (9.8, 16.6, 8.4), brass, rot=('y', 45))
    # screen, tilted toward the player
    tilt = ('x', -22.5, (8, 13, 14))
    b.box((2, 9.4, 13.4), (14, 17, 15), dark_steel, rot=tilt, north=dark_steel.panel(1) + vent(3, 3, 6, 3))
    b.box((3, 10.2, 14.4), (13, 16.2, 15.06), None, rot=tilt, south=spectrum(), solid=False)
    # grip with trigger
    lean = ('x', 22.5, (8, 7, 10))
    b.box((6.5, 0, 9), (9.5, 7.4, 12.4), rubber.plate() + band(3, 1, dark_steel) + band(5, 1, dark_steel), rot=lean)
    b.box((6.3, -0.8, 8.8), (9.7, 0.2, 12.6), brass, rot=lean)
    b.box((7.4, 4.6, 7.2), (8.6, 6.8, 8.2), red)
    b.box((7.4, 3.8, 6.2), (8.6, 4.6, 9), dark_steel)
    b.box((7.4, 4.6, 6.2), (8.6, 7, 6.9), dark_steel)
    display = {
        'gui': m.view(['body'], (22, 42, 0)),
        'ground': hold((0, 0, 0), (0, 2.5, 0), 0.45),
        'fixed': hold((0, 90, 0), (0, 0, 0), 0.8),
        'head': hold((0, 180, 0), (0, 12, 0), 0.8),
        'thirdperson_righthand': hold((58, 0, 0), (0, 2, 1), 0.5, (8, 4, 11)),
        'firstperson_righthand': hold((6, 10, 0), (-0.8, 4.4, -1), 0.5, (8, 9, 12)),
        'firstperson_lefthand': hold((6, 10, 0), (-0.8, 4.4, -1), 0.5, (8, 9, 12)),
    }
    m.model('', ['body'], display)
    m.save()


def plasma_cutter(g):
    m = Gadget(g, 'plasma_cutter')
    b = m.part('body')
    axis = (8, 8.5)
    # torch: copper tip in a ceramic nozzle
    b.ring(2.6, 0.8, -3, -1, copper.facet(tone=1), axis='z', center=axis, inner=copper.dark(-1))
    b.octagon(3.8, -1.6, 0.4, ceramic.facet(), axis='z', center=axis, ends=ceramic.lid())
    b.octagon(5, 0.4, 1.6, ceramic.facet(tone=-1), axis='z', center=axis, ends=ceramic.lid(tone=-1))
    b.octagon(6.6, 1.6, 2.6, brass.facet(), axis='z', center=axis, ends=brass.lid())
    # three bars hold the cage around the coil
    for x, y, w, h in ((7.2, 11.4, 1.6, 0.9), (4.2, 7.7, 0.9, 1.6), (10.9, 7.7, 0.9, 1.6)):
        b.box((x, y, 2.4), (x + w, y + h, 8.6), dark_steel)
    b.octagon(7.4, 8, 9, brass.facet(), axis='z', center=axis, ends=brass.lid())
    # housing
    body = b.box((4.5, 5, 9), (11.5, 12, 16), steel.plate() + seam(4, 'v'), west=steel.panel(1) + louvre(2, 2, 3, 3), east=steel.panel(1) + louvre(2, 2, 3, 3), up=steel.plate() + rivets(1))
    b.box((4.2, 4.7, 14), (11.8, 12.3, 15.2), brass.plate())
    b.decal(body, 'south', 1, 1, 5, 5, dark_steel + gauge(0, 0, 5), depth=0.4)
    b.box((7, 12, 8.4), (9, 13.6, 15.4), rubber.plate())
    b.box((7.2, 12, 5), (8.8, 13, 8.6), dark_steel)
    # gas bottle below with sight tube and color ring
    b.octagon(5.4, 0.6, 9.4, steel.facet(), axis='z', center=(8, 3.2), ends=steel.lid(), seed=2)
    b.octagon(5.7, 1.6, 2.8, tinted(tint.facet()), axis='z', center=(8, 3.2), ends=tinted(tint.lid()))
    b.octagon(4, -0.2, 0.6, steel.facet(tone=1), axis='z', center=(8, 3.2), ends=steel.lid(tone=1))
    b.octagon(3, 9.4, 10.6, brass.facet(), axis='z', center=(8, 3.2), ends=brass.lid())
    b.box((7, 2.4, 10.4), (9, 5.4, 11.8), brass.plate())
    for x, side in ((4.95, 'west'), (11.05, 'east')):
        b.box((min(x, 8), 2, 3.4), (max(x, 8), 4.4, 8.4), None, solid=False, **{side: bottle_window()})
    # grips
    lean = ('x', 22.5, (8, 5, 14))
    b.box((6.7, -2, 12.8), (9.3, 5.2, 15.6), rubber.plate() + band(2, 1, dark_steel) + band(4, 1, dark_steel), rot=lean)
    b.box((6.5, -2.8, 12.6), (9.5, -1.8, 15.8), brass, rot=lean)
    b.box((7.4, 2.8, 11.6), (8.6, 5, 12.4), red)
    # hose from the bottle to the torch
    for part in (((11.4, 5.8, 9.6), (12.6, 7, 12.4)), ((11.4, 5.8, 6.6), (12.4, 6.8, 9.8)), ((10.2, 5.6, 5.6), (12.4, 6.6, 6.8))):
        b.box(*part, copper.plate())
    for n in range(1, STEPS + 1):
        level = m.part('gas_%d' % n)
        long = 5 * n / STEPS
        for x, side in ((4.9, 'west'), (11.1, 'east')):
            level.box((min(x, 8), 2.5, 8.4 - long), (max(x, 8), 3.9, 8.4), None, solid=False, ao=False, **{side: fluid_row()})
    coil = m.part('coil')
    coil.octagon(3, 2.7, 7.9, dark_steel.facet(), axis='z', center=axis)
    for z in (3, 4.7, 6.4):
        coil.octagon(4.8, z, z + 1.1, copper.facet(tone=1), axis='z', center=axis, ends=copper.lid())
    for x, y in ((8, 11.1), (8, 5.9)):
        coil.box((x - 0.5, y - 0.4, 2.9), (x + 0.5, y + 0.4, 7.7), brass)
    plasma = m.part('plasma')
    plasma.octagon(1.4, -3.2, -1.2, glow('violet', 'core', 1), axis='z', center=axis, ends=glow('violet', 'core', 1))
    display = {
        'gui': m.view(['body'], (20, 235, 0)),
        'ground': hold((0, 0, 0), (0, 2.5, 0), 0.5),
        'fixed': hold((0, 90, 0), (0, 0, 0), 0.75, (8, 6, 7)),
        'head': hold((0, 180, 0), (0, 12, 0), 0.8),
        'thirdperson_righthand': hold((0, 0, 0), (0, 0.6, 1.2), 0.62, (8, 2, 14)),
        'firstperson_righthand': hold((8, 17, 0), (-0.2, 3, -2), 0.6, (8, 7, 11)),
        'firstperson_lefthand': hold((8, 17, 0), (-0.2, 3, -2), 0.6, (8, 7, 11)),
    }
    m.model('', ['body'], display, levels('plasma_cutter'))
    for n in range(1, STEPS + 1):
        m.model('fill_%d' % n, ['body', 'gas_%d' % n], display)
    m.model('coil', ['coil'])
    m.model('plasma', ['plasma'])
    m.save()


def bottle_window():
    """Lying sight glass, dark while the bottle is empty."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, '#1b222c')
        for x in range(w):
            out.set(x, 0, brass.shade(1))
            if h > 2:
                out.set(x, h - 1, brass.shade(-2))
        return out
    return Paint('bottlewindow', fn, ao=False)


def fluid_row():
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, tint.ramp[4])
        for x in range(w):
            out.set(x, 0, tint.ramp[6])
        return out
    return tinted(Paint('fluidrow', fn, ao=False))


def hydrogen_jetpack(g):
    m = Gadget(g, 'hydrogen_jetpack')
    b = m.part('body')
    # the north side points away from the back of the player
    b.box((5.4, 2.5, 8), (10.6, 13, 10.6), dark_steel, north=dark_steel.panel(1), south=dark_steel.plate())
    b.box((4.6, 11, 8.6), (11.4, 12.4, 10.9), brass.plate())
    b.box((4.6, 3.4, 8.6), (11.4, 4.8, 10.9), brass.plate())
    for x in (4, 12):
        spot = (x, 7)
        tank = b.octagon(6, 3, 12, steel.facet(), center=spot, ends=steel.lid(), seed=int(x))
        b.octagon(6.3, 9.8, 11, tinted(tint.facet()), center=spot, ends=tinted(tint.lid()))
        b.octagon(6.2, 4, 4.8, brass.facet(), center=spot, ends=brass.lid())
        b.octagon(4.6, 12, 13, steel.facet(tone=1), center=spot, ends=steel.lid(tone=1))
        b.octagon(2.4, 13, 14, brass.facet(), center=spot, ends=brass.lid())
        # burner
        b.octagon(4.2, 2, 3, dark_steel.facet(), center=spot, ends=dark_steel.lid())
        b.octagon(2.6, 1, 2, copper.facet(), center=spot, ends=copper.lid())
        b.ring(3.8, 0.8, -1, 1, dark_steel.facet(tone=1), center=spot, inner=dark_steel.dark(-2))
        side = 'nw' if x < 8 else 'ne'
        tube(b, *b.facet(tank, side), 2.6, 6, 'level', 2.4)
    # crossfeed on top and controls in the middle
    b.rod('x', (13.6, 7), 1.2, 4, 12, copper.round())
    b.box((6.9, 12.6, 6), (9.1, 14.8, 8.4), brass, up=brass.cap(1))
    b.octagon(2.8, 14.8, 15.6, red.facet(), center=(8, 7.2), ends=red.lid())
    b.box((6.4, 5.4, 6.6), (9.6, 10.6, 8.2), dark_steel, north=dark_steel.plate())
    b.octagon(4.2, 5.9, 6.7, brass.facet(), axis='z', center=(8, 8.6), ends=brass.lid())
    b.disc(3.4, 5.86, dial_small(), axis='z', center=(8, 8.6), side='north')
    b.box((7, 5.6, 6.3), (9, 6.4, 6.7), glow('green'))
    for x0, x1 in ((6.2, 7.2), (8.8, 9.8)):
        b.box((x0, 1.4, 7), (x1, 3, 8.4), copper.plate())
    b.box((5.4, 1.2, 6.4), (10.6, 2.2, 7.6), copper.plate())
    # small wings
    for x0, x1, turn in ((-2.6, 1.4, 22.5), (14.6, 18.6, -22.5)):
        pivot = (1.4 if x0 < 8 else 14.6, 8, 8.4)
        b.box((x0, 6.2, 8), (x1, 9.8, 8.8), steel.plate(), rot=('y', turn, pivot))
        b.box((x0 - (0.5 if x0 < 8 else 0), 5.6, 7.9), (x1 + (0 if x0 < 8 else 0.5), 6.2, 8.9), red, rot=('y', turn, pivot))
    flame = m.part('flame')
    for x in (4, 12):
        for turn in (0, 45):
            for u in (0, 1):
                a, c = ((x - 2, -8, 7), (x + 2, 1, 7)) if u == 0 else ((x, -8, 5), (x, 1, 9))
                flame.box(a, c, None, rot=('y', turn, (x, 0, 7)) if turn else None, solid=False, ao=False, **({'north': fire(), 'south': fire()} if u == 0 else {'west': fire(), 'east': fire()}))
    display = {
        'gui': m.view(['body'], (20, 212, 0)),
        'ground': hold((0, 0, 0), (0, 3, 0), 0.5),
        'fixed': hold((0, 0, 0), (0, 0, 0), 0.8, (8, 7, 8)),
        'head': hold((0, 180, 0), (0, 12, 0), 0.8),
        'thirdperson_righthand': hold((75, 45, 0), (0, 3, 1), 0.45, (8, 7, 8)),
        'firstperson_righthand': hold((4, 200, 0), (0, 3.6, -1), 0.45, (8, 7, 8)),
        'firstperson_lefthand': hold((4, 160, 0), (0, 3.6, -1), 0.45, (8, 7, 8)),
    }
    m.model('', ['body'], display, levels('hydrogen_jetpack'))
    for n in range(1, STEPS + 1):
        m.model('fill_%d' % n, ['body', 'level_%d' % n], display)
    m.model('flame', ['flame'])
    m.save()


def dial_small():
    rows = ['.www.', 'wgyrw', 'wwkww', 'wwwkw', '.www.']
    colors = {'g': '#5fae3c', 'y': '#e9b72c', 'r': '#d2402c', 'w': PAPER[4], 'k': '#3a2a2a'}
    return Paint('smalldial', lambda w, h, rnd, edges: Canvas(w, h).stamp(rows, (w - 5) // 2, (h - 5) // 2, colors), ao=False)


def fire():
    """Hydrogen burns pale blue, white at the nozzle and transparent at the tip."""
    rows = ['.ww.', 'wwww', 'cwwc', 'cwwc', 'bccb', 'bccb', '.bb.', '.bb.', '.b..']
    colors = {'w': ('#f4fbff', 235), 'c': ('#9fdcff', 200), 'b': ('#4f8cff', 130)}
    return Paint('fire', lambda w, h, rnd, edges: Canvas(w, h).stamp(rows, 0, 0, colors), clear=True, glow=True, ao=False)


def mask_filter(g):
    """Solid part of the hazmat mask, its front points to the north."""
    m = Gadget(g, 'hazmat_filter')
    b = m.part('filter')
    b.box((5, 5.4, 7), (11, 9.4, 8.6), rubber.plate())
    b.box((5.8, 9.2, 7.2), (10.2, 10.2, 8.4), rubber.plate())
    b.octagon(4, 4.2, 7.2, steel.facet(2), axis='z', center=(8, 7), ends=steel.lid())
    b.octagon(4.3, 5, 5.8, yellow.facet(), axis='z', center=(8, 7), ends=yellow.lid())
    b.disc(3, 4.14, dark_steel.dark() + grille(0, 0, 3, 3), axis='z', center=(8, 7), side='north')
    for x in (4.9, 11.1):
        b.octagon(2.2, x - 0.8, x + 0.8, dark_steel.facet(), axis='x', center=(7.6, 7.8), ends=dark_steel.lid())
    m.model('worn', ['filter'])
    m.save()


def build(g):
    canister(g)
    geiger_counter(g)
    spectrometer(g)
    plasma_cutter(g)
    hydrogen_jetpack(g)
    mask_filter(g)
