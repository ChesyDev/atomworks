"""Blocks for a control room: gauge, warning light, siren and emergency button. All models but the gauge stand on the floor."""
import math

from art.materials import *
from art.model import Machine

TURNS = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 270}}
WALLS = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}}


def states(g, m, id, active='block', turns=TURNS):
    g.blockstate(id, {'facing=%s,active=%s' % (f, str(on).lower()): dict(model=m.model_id(active if on else 'block'), **turns.get(f, {}))
                      for f in TURNS for on in (False, True)})
    g.drop_self(id)


def dial(w, h, rnd, edges):
    """Cream scale with a red end, the needle turns around the middle of the lower edge."""
    c = Canvas(w, h, '#e8e0c8').stamp(['1' * w] + ['.' * w] * (h - 1), 0, 0, {'1': '#cfc6aa'})
    for i in range(7):
        a = math.radians(-62 + i * 62 / 3)
        # Seen from the front the texture of the north side already runs from left to right.
        x, y = w / 2 + 5.3 * math.sin(a), h - 0.5 - 5.6 * math.cos(a)
        c = c.stamp(['1'], int(min(w - 1, max(0, x))), int(max(0, y)), {'1': '#c8331f' if i >= 5 else '#3a3840'})
    return c


def border(b, y0, y1, paint):
    for y in (y0, y1 - 1):
        b.box((1, y, 11.9), (15, y + 1, 12.6), paint)
    for x in (1, 14):
        b.box((x, y0 + 1, 11.9), (x + 1, y1 - 1, 12.6), paint)


def gauge(g):
    m = Machine(g, 'control_gauge', particle=dark_steel)
    b = m.part('block', moving=False)
    b.box((0, 0, 12.6), (16, 16, 16), dark_steel.plate(1))
    border(b, 6, 15, brass)
    b.box((2, 7, 12.3), (14, 14, 12.6), DIAL, north=DIAL, ao=False)
    border(b, 1, 5.99, steel)
    b.box((2, 2, 12.3), (14, 5, 12.6), DARK, ao=False)
    b.box((7, 7, 11.7), (9, 8.4, 12.6), brass.plate(1))
    needle = m.part('needle', moving=True)
    needle.box((7.7, 7.5, 12.05), (8.3, 13.2, 12.2), NEEDLE, ao=False)
    m.item('block', 'needle')
    m.save()
    states(g, m, 'control_gauge', turns=WALLS)


DIAL = Paint('controldial', dial, ao=False)
DARK = Paint('controlscreen', lambda w, h, rnd, edges: Canvas(w, h, '#12181b').stamp(['1' * w], 0, 0, {'1': '#1d262a'}), ao=False)
NEEDLE = Paint('controlneedle', lambda w, h, rnd, edges: Canvas(w, h, '#c8331f'), ao=False)


AMBER = liquid('#ff6a1e', 165)


def light(g):
    """Rotating beacon below an orange glass dome."""
    m = Machine(g, 'warning_light', particle=dark_steel)
    b = m.part('block')
    b.octagon(10, 0, 2, dark_steel.facet(1), ends=dark_steel.lid())
    b.octagon(8, 2, 3, steel.facet(0), ends=steel.lid())
    b.column(2, 3, 5, dark_steel)
    b.octagon(7, 3, 10, AMBER, ends=AMBER, close=(False, True))
    b.octagon(5, 10.02, 11, AMBER, ends=AMBER, close=(False, True))
    for x, z in ((4, 4), (11, 4), (4, 11), (11, 11)):
        b.box((x, 2, z), (x + 1, 3.5, z + 1), brass, ao=False)
    m.part('bulb').box((7, 5, 7), (9, 8.5, 9), glow('white'))
    mirror = m.part('mirror')
    mirror.box((6.2, 4.5, 6.3), (6.7, 9.3, 9.7), titanium.plate(1))
    mirror.box((9.3, 4.5, 6.3), (9.8, 9.3, 9.7), titanium.plate(1))
    m.item('block', 'mirror')
    m.save()
    states(g, m, 'warning_light')


def siren(g):
    """Red horn on a steel driver."""
    m = Machine(g, 'alarm_siren', particle=RED_METAL)
    b = m.part('block')
    b.box((2, 0, 2), (14, 1.5, 14), dark_steel.plate(1) + rivets(1))
    b.octagon(7, 1.5, 4.5, dark_steel.facet(1), ends=dark_steel.lid())
    b.around(lambda p: p.box((7, 1.5, 3), (9, 4, 4.5), steel), 4)
    b.octagon(5, 4.5, 6.5, RED_METAL.facet(0))
    b.ring(7, 1, 6.5, 8.5, RED_METAL.facet(0), inner=RED_METAL.dark(-2))
    b.ring(9, 1, 8.5, 10.5, RED_METAL.facet(0), inner=RED_METAL.dark(-2))
    b.ring(11.5, 1, 10.5, 12.3, RED_METAL.facet(1), inner=RED_METAL.dark(-1))
    b.disc(5, 6.55, void())
    b.column(2, 6.5, 9.5, brass)
    b.disc(3, 9.55, brass.lathe(1))
    m.item('block')
    m.save()
    states(g, m, 'alarm_siren')


RED_METAL = Material('red_metal', ['#4d0f12', '#701618', '#931f1c', '#b32a22', '#cb3a2b', '#dd5038', '#ea6b4b', '#f58f6b'], 4, 'h', 0.3, 0.8, 0.2)
YELLOW_METAL = Material('yellow_metal', ['#6b4a0c', '#8f6511', '#b38217', '#d09c1f', '#e5b32c', '#f1c645', '#f8d869', '#fdea9a'], 4, 'h', 0.3, 0.8, 0.2)


def button(g):
    """Yellow box with a big red mushroom button."""
    m = Machine(g, 'emergency_button', particle=YELLOW_METAL)
    for name, sink in (('block', 0), ('pressed', 1.8)):
        b = m.part(name, moving=False)
        b.box((2, 0, 2), (14, 1, 14), dark_steel.plate(1))
        b.box((2.5, 1, 2.5), (13.5, 4, 13.5), YELLOW_METAL.plate(1), up=YELLOW_METAL.plate(1) + rivets(1))
        b.octagon(8.5, 4, 4.6, dark_steel.facet(0), ends=dark_steel.lid())
        b.column(3, 4.6, 7.2 - sink, steel)
        b.octagon(8, 6.6 - sink, 8 - sink, RED_METAL.facet(1), ends=RED_METAL.lid())
        b.octagon(6, 8 - sink, 8.8 - sink, RED_METAL.facet(1), ends=RED_METAL.lid())
    m.item('block')
    m.save()
    states(g, m, 'emergency_button', 'pressed')


READINGS = {
    'none': 'No value', 'temperature': 'Temperature', 'flux': 'Neutron Flux', 'fuel': 'Fuel Left', 'steam': 'Steam', 'water': 'Water', 'rods': 'Control Rods', 'output': 'Output',
    'flow': 'Steam Use', 'exhaust': 'Used Steam', 'charge': 'Charge', 'battery_flow': 'Energy Flow', 'use': 'Energy Use', 'speed': 'Speed', 'plasma': 'Plasma Heat', 'coolant': 'Coolant',
}
LINK = 'First click a _reactor_, _turbine_ or _battery_, then place it up to _64_ blocks away.'
TOOLTIPS = {
    'control_gauge': {
        'summary': 'Shows a value of a machine that is far away. ' + LINK,
        'condition1': 'When clicked with an empty hand', 'behaviour1': 'Shows the _next value_.',
        'condition2': 'With a comparator', 'behaviour2': 'Gives a signal as strong as the _needle_.'},
    'warning_light': {
        'summary': 'Turns while a machine is in _danger_. ' + LINK,
        'condition1': 'With redstone', 'behaviour1': 'Turns without a machine too.'},
    'alarm_siren': {
        'summary': 'Loud alarm while a machine is in _danger_. You hear it from far away. ' + LINK,
        'condition1': 'With redstone', 'behaviour1': 'Sounds without a machine too.'},
    'emergency_button': {
        'summary': 'Stops a machine at once, even through walls. First click a _reactor_ or _turbine_, then place it up to _64_ blocks away.',
        'condition1': 'When pressed', 'behaviour1': 'All control rods drop in and the machine stays _off_ until you pull the button out again. It also gives a _redstone signal_.'},
}
GOGGLES = {
    'control_none': 'Not connected to a machine', 'control_no_signal': 'No signal from %s', 'control_lost': 'The machine is gone', 'control_connected': 'Connected to %s',
    'alarm_on': 'Alarm!', 'alarm_off': 'Everything is fine', 'emergency_pressed': 'Pressed, the machine has to stop',
}
MESSAGES = {
    'control_selected': '%s selected. Now place the block.', 'control_cleared': 'Connection removed', 'control_too_far': 'Too far away, at most %s blocks are possible',
    'control_cannot_stop': 'This machine has no emergency stop', 'gauge_empty': 'This gauge is not connected to a machine',
    'emergency_on': 'Emergency stop!', 'emergency_off': 'Emergency stop released',
}


def build(g):
    gauge(g)
    light(g)
    siren(g)
    button(g)
    for id, texts in TOOLTIPS.items():
        for key, text in texts.items():
            g.lang('block.atomworks.%s.tooltip.%s' % (id, key), text)
    for prefix, texts in (('control.atomworks.reading.', READINGS), ('goggles.atomworks.', GOGGLES), ('message.atomworks.', MESSAGES)):
        for key, text in texts.items():
            g.lang(prefix + key, text)
    g.lang('item.atomworks.control.target', 'Connected to the machine at %s')
