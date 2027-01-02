"""Texts for the recipe viewers JEI, EMI and REI and for Jade."""

VIEWER = {
    'seconds': '%s s', 'minutes': '%s min', 'hours': '%s h', 'su': '%s su', 'rpm': '%s RPM', 'mev': '%s MeV', 'mb': '%s mB', 'heat_levels': 'Heat %s', 'chance': 'Chance: %s',
    'cathode': 'Cathode', 'anode': 'Anode',
    'cathode_port': 'Leaves on the left side, seen from the front',
    'anode_port': 'Leaves on the right side, seen from the front',
    'tray': 'Leaves at tray %s, counted from the bottom',
    'leftover': 'Stays in the Distillation Base',
    'target': 'Target, goes into the Collision Chamber',
    'projectile': 'Projectile, goes into the Ion Injector',
    'catalyst': 'Catalyst, is not used up',
    'container': 'Only used up when it catches a new atom',
    'heated': 'Needs a burning Blaze Burner below',
    'superheated': 'Needs a Blaze Burner below that got a Blaze Cake',
    'min_speed': 'Needs at least %s RPM',
    'machine_time': 'Time at %s RPM, more speed is faster',
    'generates': 'Gives %s stress units',
    'generated_speed': 'Turns with %s RPM',
    'burn_time': 'This amount burns so long',
    'decay_time': 'Time until the isotope has decayed',
    'reactor_heat': 'Heats a boiler above the core with %s levels at full neutron flux',
    'cooling_time': 'Time under water. The rack keeps warm rods safe',
    'flux_time': 'Time at full neutron flux, less flux takes longer',
    'beam_energy': 'The beam needs at least %s MeV',
    'beam_time': 'Time to build up the beam in a ring that is just strong enough',
    'ignition': 'Needs %s RPM until the plasma burns on its own',
}
INFO = {
    'air': 'Put an Atmospheric Intake into the Overworld and keep the space in front of the fan free. More speed gives more air.',
    'nether_air': 'Put an Atmospheric Intake into the Nether and keep the space in front of the fan free. More speed gives more air.',
    'end_air': 'Put an Atmospheric Intake into the End and keep the space in front of the fan free. More speed gives more air.',
    'seawater': 'Point an Atmospheric Intake at water in an ocean or on a beach. Water in other places stays normal water.',
    'natural_gas': 'Comes from Natural Gas Vents in deserts, badlands and plains. Point an Atmospheric Intake at a vent, up to three blocks away. The vent may also be in the ground one block lower.',
    'sulfur_dioxide': 'Comes from Brimstone Vents in the Nether. Point an Atmospheric Intake at a vent, up to three blocks away. The vent may also be in the ground one block lower.',
    'accelerator': 'Build a closed ring of at least 12 blocks on one level with one Ion Injector and one Collision Chamber. The target and empty ion traps go into the chamber, the projectile into the injector. '
                   'Speed, a longer ring and magnets that are cooled with Liquid Helium make the beam stronger.',
    'fission': 'Put fuel rods into a Fission Core and a boiler on top of it. Cores and Graphite Moderators that touch it raise the neutron flux, a Control Rod Drive with a redstone signal lowers it. '
               'Too much heat ends in a meltdown.',
    'vessel': 'Build a closed box of Reactor Casing, 3 to 7 blocks on each side, with one Reactor Controller in a wall. Put Fission Cores, Graphite Moderators and Control Rod Drives inside. '
              'Walls can also be Lead Glass, Breeding Blankets and Reactor Ports. Click the controller with an empty hand, it shows what is missing. '
              'Pipe water into a port and the cores turn it into steam. The reactor stops on its own when it gets too hot.',
    'spent_fuel': 'Fuel rods come out of the reactor hot and stay dangerous. Put them into a Spent Fuel Rack under water for ten minutes. One more block of water above the rack stops the radiation. '
                  'Cold rods can then be recycled.',
    'steam': 'Steam from a reactor vessel drives Steam Turbines. Put up to seven in a row, a longer row gets more out of the same steam. Used steam leaves the turbine, a Cooling Tower turns it back into water.',
    'cryogenic': 'Very cold liquids slowly boil away in normal tanks and turn into gas. A Cryogenic Tank holds them without loss. Put an empty Fluid Tank next to a normal tank to catch the gas.',
    'helium_3': 'Tritium slowly decays to it. Keep tritium in a canister, or put an empty Fluid Tank right next to a Fluid Tank with tritium to catch the helium-3.',
    'decay': 'This element is not stable. In your inventory, in chests and in vaults it slowly turns into the next element. The tooltip shows how fast. '
             'It stops when there is no room for the new item. A Radioisotope Generator gets rotation out of it.',
    'waste': 'Recycled fuel leaves Nuclear Waste. Mix it with Molten Glass to get Vitrified Waste, put that into a Waste Cask and close it with a Lead Plate. Then it does not radiate any more.',
    'electricity': 'An Electric Generator makes energy (FE) from rotation, an Electric Motor makes rotation from it. Cables connect them with machines of all mods that use FE. '
                   'A line is as strong as its weakest cable. Superconducting Cables need a Cryogenic Tank with Liquid Nitrogen or Helium next to them.',
    'control_room': 'Click a reactor, turbine, battery, motor or generator with it, then place it up to 64 blocks away. Gauges show values, lights and sirens warn you, the Emergency Button stops the machine.',
    'bomb': 'Sneak and click with an empty hand to start the countdown of 60 seconds, do it again to stop it. Everything close to it is destroyed, and the crater stays radioactive.',
    'fusion': 'Place a Fusion Controller and click it with an empty hand, it shows where the other blocks go. Give it fuel and Liquid Helium and turn its shaft until the plasma burns on its own. '
              'The top of the middle column then gives rotation.',
}
JADE = {
    'input': 'Input', 'output': 'Output', 'cold': 'Cold and ready', 'overstressed': 'Overstressed', 'no_rotation': 'No rotation', 'speed': 'Speed: %s RPM', 'generates': 'Gives %s su at %s RPM',
}


def build(g):
    for key, text in VIEWER.items():
        g.lang('viewer.atomworks.' + key, text)
    for key, text in INFO.items():
        g.lang('viewer.atomworks.info.' + key, text)
    for key, text in JADE.items():
        g.lang('jade.atomworks.' + key, text)
    g.lang('config.jade.plugin_atomworks', 'Create: Atomworks')
    g.lang('config.jade.plugin_atomworks.machine', 'State of machines and elements')
