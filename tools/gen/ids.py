"""Every item, block and fluid id of the mod with its English name."""
from .generator import ALLOYS, ELEMENTS, FLUIDS, MINERALS

CRYSTAL_ITEM = {'carbon': 'graphite'}
CRYSTAL_NAME = {'carbon': 'Graphite'}


def crystal_id(element):
    return CRYSTAL_ITEM.get(element['id'], element['id'])


def element_items(e):
    """Maps item id to name for all item forms of one element. Storage blocks are in element_blocks."""
    id, name, kind = e['id'], e['name'], e['kind']
    if kind == 'metal':
        items = {id + '_ingot': name + ' Ingot', id + '_nugget': name + ' Nugget', id + '_dust': name + ' Dust'}
        if e['plate']:
            items[id + '_plate'] = name + ' Plate'
        return items
    if kind == 'crystal':
        base, label = crystal_id(e), CRYSTAL_NAME.get(id, name)
        return {base: label, base + '_dust': label + ' Dust'}
    if kind == 'existing':
        return {id + '_dust': name + ' Dust'}
    if kind == 'trapped':
        return {id + '_ion_trap': name + ' Ion Trap'}
    return {}


def element_blocks(e):
    if not e['block']:
        return {}
    if e['kind'] == 'crystal':
        return {crystal_id(e) + '_block': 'Block of ' + CRYSTAL_NAME.get(e['id'], e['name'])}
    return {e['id'] + '_block': 'Block of ' + e['name']}


def alloy_items(a):
    items = {a['id'] + '_ingot': a['name'] + ' Ingot'}
    if a['nugget']:
        items[a['id'] + '_nugget'] = a['name'] + ' Nugget'
    if a['plate']:
        items[a['id'] + '_plate'] = a['name'] + ' Plate'
    return items


def alloy_blocks(a):
    return {a['id'] + '_block': 'Block of ' + a['name']} if a['block'] else {}


def mineral_items():
    return {m['id']: m['name'] for m in MINERALS if m['id'] not in ('native_sulfur', 'manganese_nodule')}


def ores():
    """Maps ore block id to (mineral id, base block, name)."""
    result = {}
    for m in MINERALS:
        if not m['ore']:
            continue
        if m['host'] == 'overworld':
            result[m['id'] + '_ore'] = (m['id'], 'minecraft:stone', m['name'] + ' Ore')
            result['deepslate_' + m['id'] + '_ore'] = (m['id'], 'minecraft:deepslate', 'Deepslate ' + m['name'] + ' Ore')
        elif m['id'] == 'native_sulfur':
            result['nether_sulfur_ore'] = (m['id'], 'minecraft:netherrack', 'Nether Sulfur Ore')
        elif m['host'] == 'nether':
            result['nether_' + m['id'] + '_ore'] = (m['id'], 'minecraft:netherrack', 'Nether ' + m['name'] + ' Ore')
        else:
            result['end_' + m['id'] + '_ore'] = (m['id'], 'minecraft:end_stone', 'End ' + m['name'] + ' Ore')
    return result


COMPONENTS = {
    'alumina': 'Alumina', 'caustic_soda': 'Caustic Soda', 'yellowcake': 'Yellowcake', 'enriched_uranium': 'Enriched Uranium',
    'depleted_uranium': 'Depleted Uranium', 'slag': 'Slag', 'anode_sludge': 'Anode Sludge',
    'light_lanthanide_concentrate': 'Light Lanthanide Concentrate', 'heavy_lanthanide_concentrate': 'Heavy Lanthanide Concentrate',
    'platinum_group_residue': 'Platinum Group Residue', 'graphite_electrode': 'Graphite Electrode', 'carbon_fiber': 'Carbon Fiber',
    'polymer_sheet': 'Polymer Sheet', 'silicon_boule': 'Silicon Boule', 'silicon_wafer': 'Silicon Wafer',
    'gallium_arsenide_boule': 'Gallium Arsenide Boule', 'gallium_arsenide_wafer': 'Gallium Arsenide Wafer',
    'ruby_boule': 'Ruby Boule', 'ruby_lens': 'Ruby Lens', 'garnet_boule': 'Garnet Boule', 'garnet_lens': 'Garnet Lens',
    'empty_excimer_cell': 'Empty Excimer Cell', 'excimer_cell': 'Excimer Cell', 'basic_circuit': 'Basic Circuit', 'processor': 'Processor',
    'quantum_processor': 'Quantum Processor', 'solar_cell': 'Solar Cell', 'lithium_cell': 'Lithium Cell',
    'neodymium_magnet': 'Neodymium Magnet', 'samarium_magnet': 'Samarium Magnet', 'superconducting_wire': 'Superconducting Wire',
    'superconducting_coil': 'Superconducting Coil', 'turbine_blade': 'Turbine Blade', 'empty_fuel_rod': 'Empty Fuel Rod',
    'uranium_fuel_rod': 'Uranium Fuel Rod', 'mox_fuel_rod': 'MOX Fuel Rod', 'thorium_fuel_rod': 'Thorium Fuel Rod',
    'hot_spent_fuel_rod': 'Hot Spent Fuel Rod', 'spent_fuel_rod': 'Spent Fuel Rod', 'nuclear_waste': 'Nuclear Waste', 'vitrified_waste': 'Vitrified Waste', 'control_rod': 'Control Rod', 'empty_ion_trap': 'Empty Ion Trap',
    'red_phosphor': 'Red Phosphor', 'green_phosphor': 'Green Phosphor', 'blue_phosphor': 'Blue Phosphor',
    'fertilizer': 'NPK Fertilizer', 'iodine_tablets': 'Iodine Tablets',
}

EQUIPMENT = {
    'canister': 'Canister', 'periodic_handbook': 'Periodic Handbook', 'spectrometer': 'Spectrometer', 'geiger_counter': 'Geiger Counter',
    'hazmat_helmet': 'Hazmat Mask', 'hazmat_chestplate': 'Hazmat Suit', 'hazmat_leggings': 'Hazmat Pants', 'hazmat_boots': 'Hazmat Boots',
    'titanium_sword': 'Titanium Sword', 'titanium_pickaxe': 'Titanium Pickaxe', 'titanium_axe': 'Titanium Axe',
    'titanium_shovel': 'Titanium Shovel', 'titanium_hoe': 'Titanium Hoe', 'titanium_helmet': 'Titanium Helmet',
    'titanium_chestplate': 'Titanium Chestplate', 'titanium_leggings': 'Titanium Leggings', 'titanium_boots': 'Titanium Boots',
    'tungsten_carbide_pickaxe': 'Tungsten Carbide Pickaxe', 'tungsten_carbide_axe': 'Tungsten Carbide Axe',
    'tungsten_carbide_shovel': 'Tungsten Carbide Shovel', 'tungsten_carbide_sword': 'Tungsten Carbide Sword',
    'plasma_cutter': 'Plasma Cutter', 'hydrogen_jetpack': 'Hydrogen Jetpack',
}

MACHINES = {
    'atmospheric_intake': 'Atmospheric Intake', 'cryocooler': 'Cryocooler', 'distillation_base': 'Distillation Base',
    'distillation_tray': 'Distillation Tray', 'electrolyzer': 'Electrolyzer', 'centrifuge': 'Centrifuge',
    'chemical_reactor': 'Chemical Reactor', 'arc_furnace': 'Arc Furnace', 'crystal_puller': 'Crystal Puller',
    'laser_etcher': 'Laser Etcher', 'gas_turbine': 'Gas Turbine', 'accumulator': 'Accumulator', 'solar_array': 'Solar Array',
    'radioisotope_generator': 'Radioisotope Generator', 'fission_core': 'Fission Core', 'graphite_moderator': 'Graphite Moderator',
    'control_rod_drive': 'Control Rod Drive', 'reactor_controller': 'Reactor Controller', 'reactor_port': 'Reactor Port',
    'spent_fuel_rack': 'Spent Fuel Rack', 'breeding_blanket': 'Breeding Blanket', 'steam_turbine': 'Steam Turbine',
    'cooling_tower': 'Cooling Tower', 'cryogenic_tank': 'Cryogenic Tank', 'ion_injector': 'Ion Injector', 'beam_pipe': 'Beam Pipe',
    'superconducting_magnet': 'Superconducting Magnet', 'collision_chamber': 'Collision Chamber',
    'fusion_controller': 'Fusion Controller', 'fusion_vessel': 'Fusion Vessel', 'fusion_coil': 'Fusion Coil', 'fusion_glass': 'Fusion Glass',
    'element_display': 'Element Display', 'bunsen_burner': 'Bunsen Burner',
    'electric_generator': 'Electric Generator', 'electric_motor': 'Electric Motor', 'copper_cable': 'Copper Cable', 'aluminum_cable': 'Aluminum Cable',
    'superconducting_cable': 'Superconducting Cable', 'lithium_battery': 'Lithium Battery', 'waste_cask': 'Waste Cask', 'nuclear_bomb': 'Nuclear Bomb', 'control_gauge': 'Control Gauge', 'warning_light': 'Warning Light', 'alarm_siren': 'Alarm Siren', 'emergency_button': 'Emergency Button',
    'natural_gas_vent': 'Natural Gas Vent', 'brimstone_vent': 'Brimstone Vent',
}

# Only exist together with the mods for ships.
SHIP_MACHINES = {'rocket_engine': 'Rocket Engine', 'nuclear_thermal_engine': 'Nuclear Thermal Engine', 'lifting_gas_valve': 'Lifting Gas Valve'}

DECOR = {
    'stainless_steel_casing': 'Stainless Steel Casing', 'titanium_casing': 'Titanium Casing', 'lead_lined_casing': 'Lead Lined Casing',
    'reactor_casing': 'Reactor Casing',
    'lab_tiles': 'Lab Tiles', 'dark_lab_tiles': 'Dark Lab Tiles', 'hazard_block': 'Hazard Block', 'reinforced_glass': 'Reinforced Glass',
    'lead_glass': 'Lead Glass', 'server_rack': 'Server Rack', 'vent_grate': 'Vent Grate', 'red_led_panel': 'Red LED Panel',
    'green_led_panel': 'Green LED Panel', 'blue_led_panel': 'Blue LED Panel', 'white_led_panel': 'White LED Panel',
}

LAMPS = {gas + '_lamp': gas.capitalize() + ' Lamp' for gas in (
    'empty', 'helium', 'neon', 'argon', 'krypton', 'xenon', 'radon', 'hydrogen', 'nitrogen', 'mercury', 'sodium')}


def all_items():
    """Items that are not block items."""
    result = {}
    for e in ELEMENTS:
        result.update(element_items(e))
    for a in ALLOYS:
        result.update(alloy_items(a))
    result.update(mineral_items())
    result.update(COMPONENTS)
    result.update(EQUIPMENT)
    return result


def all_blocks():
    result = {}
    for e in ELEMENTS:
        result.update(element_blocks(e))
    for a in ALLOYS:
        result.update(alloy_blocks(a))
    result.update({id: name for id, (_, _, name) in ores().items()})
    result['manganese_nodule'] = 'Manganese Nodule'
    result.update(MACHINES)
    result.update(DECOR)
    result.update(LAMPS)
    return result


def all_fluids():
    return {f['id']: f['name'] for f in FLUIDS}
