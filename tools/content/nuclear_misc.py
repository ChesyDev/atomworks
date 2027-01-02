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
    'reactor_controller': {
        'summary': 'Brain of a _reactor vessel_. Goes into a wall of the box, every vessel needs exactly _one_.',
        'condition1': 'When clicked with an empty hand',
        'behaviour1': 'Checks the vessel and shows _what is missing_.',
        'condition2': 'With redstone',
        'behaviour2': 'Lowers the _control rods_ inside, a _full signal_ stops the reactor.',
    },
    'reactor_port': {
        'summary': 'Opening in the wall of a _reactor vessel_ for pipes, funnels and belts.',
        'condition1': 'On a complete vessel',
        'behaviour1': 'Takes _water_ and _fuel rods_, gives _steam_ and _spent fuel_.',
    },
    'spent_fuel_rack': {
        'summary': 'Holds four _hot fuel rods_ while they cool down. Place it under _water_.',
        'condition1': 'With water around and above it',
        'behaviour1': 'The rods cool down in _ten minutes_ and do _not radiate_.',
        'condition2': 'Without water',
        'behaviour2': 'The rods stay hot and _radiate_.',
    },
    'breeding_blanket': {
        'summary': 'Makes _tritium_ and _helium_ out of _lithium dust_. Place it next to a _Fission Core_ or into the wall of a _reactor vessel_.',
        'condition1': 'With more neutron flux',
        'behaviour1': 'It works _faster_.',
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
    'core_xenon': 'Xenon poisoning: -%s', 'core_decay_heat': 'Still makes %s heat after the stop', 'core_vessel': 'Cooled by the reactor vessel',
    'vessel_cores': 'Fission Cores: %s', 'vessel_hottest': 'Hottest core: %s', 'vessel_rods': 'Control rods: %s in', 'vessel_steam_rate': 'Steam: %s',
    'vessel_scram': 'Emergency stop! Waits until the cores are cold', 'vessel_no_water': 'No water!',
    'port_connected': 'Connected to the reactor', 'port_loose': 'Not part of a complete vessel',
    'rack_dry': 'Needs water!', 'rack_rods': 'Hot rods: %s, cold rods: %s', 'rack_open': 'Needs one more block of water above it',
    'blanket_no_flux': 'No neutrons, needs a running Fission Core', 'blanket_no_lithium': 'Needs lithium dust',
    'turbine_stages': 'Stages: %s, efficiency: %s', 'turbine_flow': 'Steam: %s', 'turbine_output': 'Output: %s su', 'turbine_no_steam': 'No steam',
    'turbine_venting': 'Used steam escapes, connect a Cooling Tower',
    'engine_thrust': 'Thrust: %s of %s', 'engine_no_signal': 'Needs a redstone signal', 'engine_no_fuel': 'No fuel', 'engine_no_oxygen': 'No oxygen',
    'engine_no_core': 'Needs a Fission Core at its back', 'engine_cold_core': 'The core is too cold', 'engine_no_hydrogen': 'No hydrogen',
    'valve_no_gas': 'Needs helium or hydrogen', 'valve_no_signal': 'Needs a redstone signal',
    'core_blocked': 'Full of spent fuel', 'core_blocked_hint': 'Take out the spent fuel rods',
    'rod_depth': 'Control rods: %s in', 'rod_out': 'Touching cores run freely', 'rod_partly': 'Touching cores get less flux', 'rod_stopped': 'Touching cores are stopped',
}


READOUTS = {
    'core_temperature': 'Core Temperature',
    'core_flux': 'Neutron Flux',
    'vessel_temperature': 'Hottest Core',
    'vessel_steam': 'Steam Production',
    'vessel_water': 'Water Level',
    'turbine_output': 'Turbine Output',
    'turbine_flow': 'Steam Use',
    'generator_output': 'Generator Output',
    'motor_use': 'Energy Use',
    'battery_charge': 'Battery Charge',
}
MESSAGES = {
    'unchecked': 'The vessel was not checked yet', 'blocked': 'Something is in the way inside the vessel', 'too_big': 'The vessel is not closed or bigger than %s blocks',
    'wall_missing': 'A wall block is missing', 'second_controller': 'A vessel can only have one controller', 'no_cores': 'There is no Fission Core inside', 'complete': 'The reactor vessel is complete',
}


def build(g):
    for key, text in READOUTS.items():
        g.lang('atomworks.display_source.' + key, text)
    for key, text in MESSAGES.items():
        g.lang('message.atomworks.vessel_' + key, text)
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
    g.data('damage_type/nuclear_bomb', {'message_id': 'atomworks.nuclear_bomb', 'scaling': 'never', 'exhaustion': 0.1})
    g.lang('death.attack.atomworks.nuclear_bomb', '%1$s was too close to a nuclear bomb')
    g.lang('death.attack.atomworks.nuclear_bomb.player', '%1$s was too close to a nuclear bomb while fighting %2$s')
    for tag in ('bypasses_armor', 'no_knockback'):
        g.tag('damage_type', 'minecraft:' + tag, 'radiation')
    g.tag('damage_type', 'minecraft:is_explosion', 'meltdown', 'nuclear_bomb')

    g.tag('block', 'radiation_shielding', 'lead_lined_casing', 'lead_glass', 'lead_block', 'reactor_casing', 'reactor_controller', 'reactor_port', 'breeding_blanket')
    g.tag('block', 'reactor_walls', 'reactor_casing', 'lead_glass', 'breeding_blanket', 'control_rod_drive', 'reactor_controller', 'reactor_port')
    g.tag('block', 'moderators', 'graphite_moderator')
