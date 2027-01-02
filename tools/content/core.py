from gen.generator import ELEMENTS
from gen.nbt import Structure

CATEGORIES = {
    'nonmetal': 'Nonmetal', 'noble_gas': 'Noble Gas', 'alkali_metal': 'Alkali Metal', 'alkaline_earth': 'Alkaline Earth Metal',
    'metalloid': 'Metalloid', 'halogen': 'Halogen', 'transition_metal': 'Transition Metal', 'post_transition': 'Post Transition Metal',
    'lanthanide': 'Lanthanide', 'actinide': 'Actinide', 'unknown': 'Unknown Properties',
}
RECIPES = {
    'liquefaction': 'Liquefaction', 'distillation': 'Distillation', 'electrolysis': 'Electrolysis', 'centrifuging': 'Centrifuging',
    'reacting': 'Chemical Reaction', 'arc_smelting': 'Arc Smelting', 'crystal_growing': 'Crystal Growing', 'laser_etching': 'Laser Etching',
    'turbine_fuel': 'Turbine Fuel', 'decay': 'Radioactive Decay', 'fission': 'Fission', 'irradiation': 'Neutron Irradiation',
    'collision': 'Particle Collision', 'fusion': 'Fusion', 'fuel_cooling': 'Fuel Cooling', 'breeding': 'Tritium Breeding', 'condensing': 'Condensing',
}


def build(g):
    for e in ELEMENTS:
        g.lang('element.atomworks.' + e['id'], e['name'])
    for id, name in CATEGORIES.items():
        g.lang('category.atomworks.' + id, name)
    for id, name in {'solid': 'Solid', 'liquid': 'Liquid', 'gas': 'Gas', 'unknown': 'Unknown'}.items():
        g.lang('state.atomworks.' + id, name)
    for id, name in RECIPES.items():
        g.lang('recipe.atomworks.' + id, name)
    for id, name in {'none': 'No Heat', 'heated': 'Heated', 'superheated': 'Super-Heated'}.items():
        g.lang('heat.atomworks.' + id, name)
    g.lang('goggles.atomworks.empty', 'Empty')
    g.lang('goggles.atomworks.needs_heat', 'Needs heat from below: %s')
    g.lang('goggles.atomworks.needs_speed', 'Needs at least %s RPM')
    g.lang('goggles.atomworks.output_full', 'Output is full')
    g.lang('goggles.atomworks.missing_catalyst', 'Missing catalyst: %s')
    g.lang('goggles.atomworks.catalyst', 'Catalyst: %s')
    room = Structure(9, 7, 9).fill(0, 0, 0, 8, 0, 8, 'minecraft:smooth_stone').fill(0, 1, 0, 8, 6, 8, 'minecraft:air')
    g.binary('data/atomworks/structure/room.nbt', room.bytes())
