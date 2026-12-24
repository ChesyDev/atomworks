"""Everything of the reactor and of radiation that is not a machine model: effect icon, damage types, tags and texts."""
import math

import numpy as np

from art.core import Canvas

LIME = ['#1c2a0c', '#3f5a12', '#6d9418', '#a4cc2a', '#d3ee56', '#f6ffb0']


def _covered(px, py, blades):
    """True inside the radiation sign, coordinates in pixels from its center."""
    r = math.hypot(px, py)
    if not blades:
        return r <= 1.7
    angle = math.degrees(math.atan2(-py, px)) % 360
    return 2.7 <= r <= 7.6 and any(abs((angle - c + 180) % 360 - 180) <= 29 for c in (30, 150, 270))


def effect_icon():
    """Glowing trefoil with a dark outline, 18 by 18 like the icons of Minecraft."""
    size, samples = 18, 8
    share = np.zeros((size, size))
    for y in range(size):
        for x in range(size):
            hits = 0
            for j in range(samples):
                for i in range(samples):
                    px, py = x + (i + 0.5) / samples - 9, y + (j + 0.5) / samples - 8.6
                    hits += _covered(px, py, True) or _covered(px, py, False)
            share[y, x] = hits / samples ** 2
    solid = share > 0.5
    c = Canvas(size, size)
    for y in range(size):
        for x in range(size):
            if solid[y, x]:
                light = 3 + (1 if x + y < 14 else 0) - (1 if x + y > 21 else 0)
                above = y == 0 or not solid[y - 1, x]
                below = y == size - 1 or not solid[y + 1, x]
                c.set(x, y, LIME[max(2, min(5, light + (1 if above else 0) - (1 if below else 0)))])
    for y in range(size):
        for x in range(size):
            if not solid[y, x] and any(0 <= x + dx < size and 0 <= y + dy < size and solid[y + dy, x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                c.set(x, y, LIME[0])
    return c


TOOLTIPS = {
    'fission_core': {
        'summary': 'Fuel channel of a reactor. _Fuel rods_ inside heat a _boiler_ on top of it. Cores that touch make each other stronger.',
        'condition1': 'With a sample inside',
        'behaviour1': 'The _neutrons_ slowly turn the sample into _another element_.',
        'condition2': 'When it gets too hot',
        'behaviour2': 'At _1200 °C_ it melts down. A _working boiler_, _water_ in the core or _control rods_ keep it cool.',
        'condition3': 'While it runs',
        'behaviour3': 'It _radiates_. Stay behind _lead_ or wear a _hazmat suit_.',
    },
    'graphite_moderator': {'summary': 'Slows down neutrons. Every _Fission Core_ that touches it gets _more flux_.'},
    'control_rod_drive': {
        'summary': 'Moves _control rods_ next to _Fission Cores_.',
        'condition1': 'With redstone',
        'behaviour1': 'The stronger the _signal_, the deeper the rods. A _full signal_ stops all cores that touch it.',
    },
}

GOGGLES = {
    'core_flux': 'Neutron flux: %s', 'core_temperature': 'Temperature: %s',
    'core_boiler_working': 'Boiler heat: %s', 'core_boiler_overloaded': 'Boiler heat: %s, more than it can use',
    'core_boiler_none': 'No boiler on top', 'core_boiler_no_engine': 'The boiler needs a steam engine',
    'core_boiler_too_small': 'The boiler needs four tanks or more', 'core_boiler_no_water': 'The boiler needs water',
    'core_no_fuel': 'No fuel', 'core_fuel': 'Fuel: %s, %s left', 'core_sample': 'Sample: %s, %s done', 'core_ready': 'Ready: %s',
    'core_neighbours': 'From other cores: +%s', 'core_moderators': 'From moderators: +%s', 'core_rods': 'Stopped by control rods: %s',
    'core_hot': 'Too hot!', 'core_alarm': 'Meltdown is close!', 'core_hot_hint': 'Lower control rods or add water',
    'core_meltdown': 'MELTDOWN in %s s', 'core_meltdown_hint': 'Cool it down now or run!',
    'core_blocked': 'Full of spent fuel', 'core_blocked_hint': 'Take out the spent fuel rods',
    'rod_depth': 'Control rods: %s in', 'rod_out': 'Touching cores run freely', 'rod_partly': 'Touching cores get less flux', 'rod_stopped': 'Touching cores are stopped',
}


def build(g):
    g.texture('mob_effect/radiation_sickness', effect_icon())
    g.name('effect', 'radiation_sickness', 'Radiation Sickness')
    for block, lines in TOOLTIPS.items():
        for key, text in lines.items():
            g.lang('block.atomworks.%s.tooltip.%s' % (block, key), text)
    for key, text in GOGGLES.items():
        g.lang('goggles.atomworks.' + key, text)

    g.data('damage_type/radiation', {'message_id': 'atomworks.radiation', 'scaling': 'never', 'exhaustion': 0.0})
    g.data('damage_type/meltdown', {'message_id': 'atomworks.meltdown', 'scaling': 'always', 'exhaustion': 0.1})
    g.lang('death.attack.atomworks.radiation', '%1$s took in too much radiation')
    g.lang('death.attack.atomworks.radiation.player', '%1$s took in too much radiation while fighting %2$s')
    g.lang('death.attack.atomworks.meltdown', '%1$s stood too close to a meltdown')
    g.lang('death.attack.atomworks.meltdown.player', '%1$s stood too close to a meltdown while fighting %2$s')
    for tag in ('bypasses_armor', 'no_knockback'):
        g.tag('damage_type', 'minecraft:' + tag, 'radiation')
    g.tag('damage_type', 'minecraft:is_explosion', 'meltdown')

    g.tag('block', 'radiation_shielding', 'lead_lined_casing', 'lead_glass', 'lead_block')
    g.tag('block', 'moderators', 'graphite_moderator')
