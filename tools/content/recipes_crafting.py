"""Crafting of machines, decoration, components and equipment."""
from gen.ids import LAMPS

STAINLESS = '#c:plates/stainless_steel'
PANE = '#c:glass_panes/colorless'
CASING = 'stainless_steel_casing'
TOOLS = {'sword': ['I', 'I', 'S'], 'pickaxe': ['III', ' S ', ' S '], 'axe': ['II', 'IS', ' S'], 'shovel': ['I', 'S', 'S'], 'hoe': ['II', ' S', ' S']}
ARMOR = {'helmet': ['III', 'I I'], 'chestplate': ['I I', 'III', 'III'], 'leggings': ['III', 'I I', 'I I'], 'boots': ['I I', 'I I']}


def casings(g):
    for casing, metal in ((CASING, 'stainless_steel'), ('titanium_casing', 'titanium')):
        for wood in ('log', 'wood'):
            g.create_recipe('%s_from_%s' % (casing, wood), 'item_application', ['#c:stripped_%ss' % wood, '#c:ingots/' + metal], out=[casing])
    g.create_recipe('lead_lined_casing', 'item_application', [CASING, '#c:plates/lead'], out=['lead_lined_casing'])


def early_machines(g):
    g.shaped('bunsen_burner', [' F ', ' P ', 'III'], {'F': 'minecraft:flint_and_steel', 'P': 'create:fluid_pipe', 'I': '#c:plates/iron'}, 'bunsen_burner')
    g.shaped('element_display', ['GGG', 'IRI'], {'G': PANE, 'I': '#c:plates/iron', 'R': '#c:dusts/redstone'}, 'element_display', 6)
    g.shaped('electrolyzer', ['ETE', 'PCP', 'SGS'], {
        'E': 'graphite_electrode', 'T': 'create:fluid_tank', 'P': '#c:plates/copper', 'C': CASING, 'S': STAINLESS, 'G': 'create:cogwheel'}, 'electrolyzer')
    g.shaped('chemical_reactor', ['SMS', 'TCT', 'SBS'], {
        'S': STAINLESS, 'M': 'create:mechanical_mixer', 'T': 'create:fluid_tank', 'C': CASING, 'B': 'create:basin'}, 'chemical_reactor')
    g.shaped('centrifuge', ['SLS', 'SBS', 'PCP'], {
        'S': STAINLESS, 'L': 'create:large_cogwheel', 'B': 'create:basin', 'P': '#c:plates/brass', 'C': CASING}, 'centrifuge')
    g.shaped('atmospheric_intake', ['SFS', 'SCS', 'PTP'], {
        'S': STAINLESS, 'F': 'create:encased_fan', 'C': CASING, 'P': 'create:fluid_pipe', 'T': 'create:fluid_tank'}, 'atmospheric_intake')


def cryogenic_machines(g):
    g.shaped('cryocooler', ['AKA', 'TCT', 'AKA'], {'A': '#c:plates/aluminum', 'K': 'create:mechanical_piston', 'T': 'create:fluid_tank', 'C': CASING}, 'cryocooler')
    g.shaped('distillation_base', ['STS', 'PCP', 'SBS'], {
        'S': STAINLESS, 'T': 'create:fluid_tank', 'P': 'create:fluid_pipe', 'C': 'create:copper_casing', 'B': 'minecraft:blast_furnace'}, 'distillation_base')
    g.shaped('distillation_tray', ['AGA', 'P P', 'AGA'], {'A': '#c:plates/aluminum', 'G': 'vent_grate', 'P': 'create:fluid_pipe'}, 'distillation_tray', 2)
    g.shaped('arc_furnace', ['EEE', 'SCS', 'MBM'], {
        'E': 'graphite_electrode', 'S': '#c:plates/steel', 'C': CASING, 'M': '#c:ingots/magnesium', 'B': 'create:basin'}, 'arc_furnace')
    g.shaped('gas_turbine', ['BBB', 'SCS', 'PHP'], {
        'B': 'turbine_blade', 'S': STAINLESS, 'C': CASING, 'P': 'create:fluid_pipe', 'H': 'create:shaft'}, 'gas_turbine')
    g.shaped('steam_turbine', ['BPB', 'BHB', 'SCS'], {
        'B': 'turbine_blade', 'S': '#c:plates/steel', 'C': CASING, 'P': 'create:fluid_pipe', 'H': 'create:shaft'}, 'steam_turbine')
    g.shaped('cooling_tower', ['VFV', 'P P', 'SCS'], {
        'V': 'vent_grate', 'F': 'create:propeller', 'P': 'create:fluid_pipe', 'S': '#c:plates/steel', 'C': CASING}, 'cooling_tower')
    g.shaped('cryogenic_tank', ['APA', 'WTW', 'APA'], {
        'A': '#c:plates/aluminum', 'P': STAINLESS, 'W': '#minecraft:wool', 'T': 'create:fluid_tank'}, 'cryogenic_tank')


def electronic_machines(g):
    g.shaped('crystal_puller', ['BMB', 'RCR', 'KQK'], {
        'B': 'basic_circuit', 'M': 'create:precision_mechanism', 'R': 'reinforced_glass', 'C': 'titanium_casing', 'K': '#c:plates/molybdenum',
        'Q': 'minecraft:quartz_block'}, 'crystal_puller')
    g.shaped('laser_etcher', ['BMB', 'ACA', 'TNT'], {
        'B': 'basic_circuit', 'M': 'create:precision_mechanism', 'A': '#c:plates/silver', 'C': 'titanium_casing', 'T': '#c:plates/titanium',
        'N': 'neodymium_magnet'}, 'laser_etcher')
    g.shaped('accumulator', ['PAP', 'PCP', 'PFP'], {'P': '#c:plates/lead', 'A': '#c:ingots/antimony', 'C': 'create:brass_casing', 'F': 'create:flywheel'}, 'accumulator')
    g.shaped('accumulator_from_lithium', ['LFL', 'LCL', 'LBL'], {'L': 'lithium_cell', 'F': 'create:flywheel', 'C': 'create:brass_casing', 'B': 'basic_circuit'},
             'accumulator', 2)
    g.shaped('solar_array', ['SSS', 'ACA', ' H '], {'S': 'solar_cell', 'A': '#c:plates/aluminum', 'C': 'create:andesite_casing', 'H': 'create:shaft'},
             'solar_array', 4)


def electric_machines(g):
    g.shaped('copper_cable', ['KKK', 'CCC', 'KKK'], {'K': 'minecraft:dried_kelp', 'C': '#c:plates/copper'}, 'copper_cable', 6)
    g.shaped('aluminum_cable', ['APA', 'APA', 'APA'], {'A': '#c:plates/aluminum', 'P': 'polymer_sheet'}, 'aluminum_cable', 6)
    g.shaped('superconducting_cable', ['TAT', 'WWW', 'TAT'], {'T': '#c:plates/titanium', 'A': 'alumina', 'W': 'superconducting_wire'}, 'superconducting_cable', 6)
    g.shaped('electric_generator', ['WIW', 'WCW', 'SHS'], {
        'W': 'copper_cable', 'I': '#c:storage_blocks/iron', 'C': 'create:brass_casing', 'S': '#c:plates/steel', 'H': 'create:shaft'}, 'electric_generator')
    g.shaped('electric_motor', ['WEW', 'WCW', 'SHS'], {
        'W': 'copper_cable', 'E': 'create:electron_tube', 'C': 'create:brass_casing', 'S': '#c:plates/steel', 'H': 'create:shaft'}, 'electric_motor')
    g.shaped('lithium_battery', ['LWL', 'BCB', 'LLL'], {
        'L': 'lithium_cell', 'W': 'copper_cable', 'B': 'basic_circuit', 'C': CASING}, 'lithium_battery')


def control_room(g):
    """Cheap, a control room needs many of them."""
    g.shaped('control_gauge', ['SSS', 'BEC', 'SSS'], {'S': '#c:plates/steel', 'B': '#c:plates/brass', 'E': 'create:electron_tube', 'C': 'basic_circuit'}, 'control_gauge', 4)
    g.shaped('warning_light', [' G ', 'GEG', 'SCS'], {'S': '#c:plates/steel', 'G': 'minecraft:orange_stained_glass', 'E': 'create:electron_tube', 'C': 'basic_circuit'}, 'warning_light', 2)
    g.shaped('alarm_siren', ['P P', 'PNP', 'SCS'], {'S': '#c:plates/steel', 'P': '#c:plates/copper', 'N': 'minecraft:note_block', 'C': 'basic_circuit'}, 'alarm_siren', 2)
    g.shaped('emergency_button', [' R ', 'YLY', 'SCS'], {
        'S': '#c:plates/steel', 'R': 'minecraft:red_dye', 'Y': 'minecraft:yellow_dye', 'L': 'minecraft:lever', 'C': 'basic_circuit'}, 'emergency_button', 2)


def nuclear_machines(g):
    g.shaped('radioisotope_generator', ['TIT', 'NCN', 'PHP'], {
        'T': 'tellurium', 'I': '#c:ingots/iridium', 'N': 'neodymium_magnet', 'C': 'lead_lined_casing', 'P': '#c:plates/copper', 'H': 'create:shaft'},
             'radioisotope_generator')
    g.shaped('fission_core', ['ZSZ', 'RCB', 'ZSZ'], {
        'Z': '#c:plates/zirconium', 'S': '#c:plates/superalloy', 'R': '#c:nuggets/radium', 'C': 'lead_lined_casing', 'B': '#c:nuggets/beryllium'}, 'fission_core')
    g.shaped('graphite_moderator', ['GGG', 'GBG', 'GGG'], {'G': 'graphite', 'B': '#c:nuggets/beryllium'}, 'graphite_moderator', 2)
    g.shaped('control_rod_drive', ['BKB', 'NCN', 'PRP'], {
        'B': 'basic_circuit', 'K': 'create:mechanical_piston', 'N': 'neodymium_magnet', 'C': 'lead_lined_casing', 'P': '#c:plates/steel', 'R': 'control_rod'},
             'control_rod_drive')
    g.shaped('reactor_casing', ['SLS', 'LCL', 'SLS'], {'S': '#c:plates/steel', 'L': '#c:plates/lead', 'C': 'lead_lined_casing'}, 'reactor_casing', 8)
    g.shaped('reactor_controller', ['BPB', 'GCG', 'BRB'], {
        'B': 'basic_circuit', 'P': 'processor', 'G': PANE, 'C': 'reactor_casing', 'R': 'minecraft:redstone_block'}, 'reactor_controller')
    g.shaped('reactor_port', [' P ', 'HCH', ' P '], {'P': 'create:fluid_pipe', 'H': 'minecraft:hopper', 'C': 'reactor_casing'}, 'reactor_port')
    g.shaped('spent_fuel_rack', ['S S', 'BZB', 'SBS'], {'S': STAINLESS, 'B': 'boron', 'Z': '#c:plates/zirconium'}, 'spent_fuel_rack', 2)
    g.shaped('breeding_blanket', ['SBS', 'GCG', 'SBS'], {'S': STAINLESS, 'B': '#c:nuggets/beryllium', 'G': 'create:fluid_pipe', 'C': 'reactor_casing'}, 'breeding_blanket')


def weapons(g):
    """Needs plutonium and the best electronics."""
    g.shaped('nuclear_bomb', ['TQT', 'PCP', 'TLT'], {
        'T': 'minecraft:tnt', 'Q': 'quantum_processor', 'P': '#c:ingots/plutonium', 'C': 'create:precision_mechanism', 'L': 'lead_lined_casing'}, 'nuclear_bomb')


def ship_machines(g):
    g.needs = 'sable'
    g.shaped('rocket_engine', ['STS', 'PCP', 'WTW'], {
        'S': '#c:plates/steel', 'T': '#c:plates/titanium', 'P': 'create:mechanical_pump', 'C': CASING, 'W': '#c:plates/tungsten'}, 'rocket_engine')
    g.shaped('nuclear_thermal_engine', ['LCL', 'PSP', 'WTW'], {
        'L': '#c:plates/lead', 'C': 'lead_lined_casing', 'P': 'create:mechanical_pump', 'S': '#c:plates/superalloy', 'W': '#c:plates/tungsten',
        'T': '#c:plates/titanium'}, 'nuclear_thermal_engine')
    g.needs = 'aeronautics'
    g.shaped('lifting_gas_valve', [' B ', 'PCP', ' S '], {
        'B': '#c:plates/brass', 'P': 'create:fluid_pipe', 'C': 'create:copper_casing', 'S': '#c:plates/steel'}, 'lifting_gas_valve')
    g.needs = None


def high_energy_machines(g):
    g.shaped('ion_injector', ['TOT', 'MCM', 'SPL'], {
        'T': '#c:plates/titanium', 'O': '#c:ingots/osmium', 'M': 'neodymium_magnet', 'C': 'titanium_casing', 'S': '#c:ingots/cesium', 'P': 'processor',
        'L': '#c:ingots/lanthanum'}, 'ion_injector')
    g.shaped('beam_pipe', ['SBS', 'P P', 'SBS'], {'S': STAINLESS, 'B': '#c:nuggets/beryllium', 'P': '#c:plates/copper'}, 'beam_pipe', 4)
    g.shaped('superconducting_magnet', ['SHS', 'KCK', 'SHS'], {
        'S': STAINLESS, 'H': '#c:nuggets/holmium', 'K': 'superconducting_coil', 'C': CASING}, 'superconducting_magnet', 2)
    g.shaped('fusion_vessel', ['WBW', 'SCS', 'WBW'], {
        'W': '#c:plates/tungsten', 'B': '#c:ingots/beryllium', 'S': '#c:plates/superalloy', 'C': CASING}, 'fusion_vessel', 4)
    g.shaped('fusion_coil', ['TKT', 'NCN', 'TKT'], {
        'T': '#c:plates/tin', 'K': 'superconducting_coil', 'N': '#c:plates/niobium', 'C': CASING}, 'fusion_coil', 2)
    g.shaped('fusion_glass', [' G ', 'GAG', ' G '], {'G': 'lead_glass', 'A': 'alumina'}, 'fusion_glass', 4)


def decoration(g):
    for tiles, color in (('lab_tiles', 'white'), ('dark_lab_tiles', 'black')):
        key = {'D': '#c:dyes/' + color}
        g.shaped(tiles, ['SSS', 'SDS', 'SSS'], {'S': 'minecraft:smooth_stone', **key}, tiles, 8, 'building')
        g.shaped(tiles + '_from_slag', ['SSS', 'SDS', 'SSS'], {'S': 'slag', **key}, tiles, 16, 'building')
    g.shaped('hazard_block', ['YB', 'BY'], {'Y': 'minecraft:yellow_concrete', 'B': 'minecraft:black_concrete'}, 'hazard_block', 4, 'building')
    g.shaped('reinforced_glass', [' G ', 'GPG', ' G '], {'G': '#c:glass_blocks/colorless', 'P': '#c:plates/steel'}, 'reinforced_glass', 4, 'building')
    g.shaped('lead_glass', [' G ', 'GPG', ' G '], {'G': '#c:glass_blocks/colorless', 'P': '#c:plates/lead'}, 'lead_glass', 4, 'building')
    g.shaped('vent_grate', [' B ', 'BPB', ' B '], {'B': 'minecraft:iron_bars', 'P': '#c:plates/steel'}, 'vent_grate', 4, 'building')
    g.shaped('server_rack', ['PCP', 'PEP', 'PCP'], {'P': '#c:plates/steel', 'C': 'basic_circuit', 'E': '#c:nuggets/erbium'}, 'server_rack', 2, 'building')
    for color in ('red', 'green', 'blue'):
        g.shaped(color + '_led_panel', [' G ', 'FWF', ' P '], {'G': PANE, 'F': color + '_phosphor', 'W': 'gallium_arsenide_wafer', 'P': 'polymer_sheet'},
                 color + '_led_panel', 8, 'building')
    g.shaped('white_led_panel', [' G ', 'RWB', ' V '], {
        'G': PANE, 'R': 'red_phosphor', 'W': 'gallium_arsenide_wafer', 'B': 'blue_phosphor', 'V': 'green_phosphor'}, 'white_led_panel', 8, 'building')
    g.shaped('white_led_panel_from_cerium', [' G ', 'CWC', ' P '], {'G': PANE, 'C': '#c:dusts/cerium', 'W': 'gallium_arsenide_wafer', 'P': 'polymer_sheet'},
             'white_led_panel', 8, 'building')


def lamps(g):
    g.shaped('empty_lamp', [' G ', 'GWG', ' N '], {'G': PANE, 'W': '#c:nuggets/tungsten', 'N': '#c:plates/nickel'}, 'empty_lamp', 2, 'building')
    for lamp in LAMPS:
        gas = lamp[:-len('_lamp')]
        if gas not in ('empty', 'sodium'):
            g.create_recipe(lamp, 'filling', ['empty_lamp'], [(gas, 250)], out=[lamp])
    g.create_recipe('sodium_lamp', 'deploying', ['empty_lamp', '#c:dusts/sodium'], out=['sodium_lamp'])


def components(g):
    g.create_recipe('graphite_electrode', 'cutting', ['#c:storage_blocks/graphite'], out=[('graphite_electrode', 4)], time=200)
    g.shaped('basic_circuit', ['TET', 'CPC'], {'T': '#c:nuggets/tin', 'E': 'create:electron_tube', 'C': '#c:plates/copper', 'P': 'polymer_sheet'}, 'basic_circuit')
    g.shaped('empty_excimer_cell', ['NFN', ' P ', 'NFN'], {'N': '#c:plates/nickel', 'F': '#atomworks:minerals/fluorite', 'P': 'create:fluid_pipe'}, 'empty_excimer_cell')
    g.shaped('empty_ion_trap', [' G ', 'MCM', ' G '], {'G': '#c:plates/gold', 'M': 'samarium_magnet', 'C': 'basic_circuit'}, 'empty_ion_trap', 2)
    g.shaped('superconducting_coil', ['WWW', 'WSW', 'WWW'], {'W': 'superconducting_wire', 'S': '#c:ingots/stainless_steel'}, 'superconducting_coil')
    g.shaped('empty_fuel_rod', ['ZTZ', 'Z Z', 'ZTZ'], {'Z': '#c:plates/zirconium', 'T': '#c:nuggets/tin'}, 'empty_fuel_rod', 4)
    g.shaped('control_rod', ['SBS', 'SGS', 'SBS'], {'S': STAINLESS, 'B': 'boron', 'G': 'graphite'}, 'control_rod', 2)
    g.shaped('control_rod_from_hafnium', ['H', 'H'], {'H': '#c:ingots/hafnium'}, 'control_rod', 2)
    g.shaped('control_rod_from_silver', ['SAS', 'SIS', 'SCS'], {
        'S': STAINLESS, 'A': '#c:ingots/silver', 'I': '#c:ingots/indium', 'C': '#c:ingots/cadmium'}, 'control_rod', 3)
    g.shaped('control_rod_from_gadolinium', ['SGS', 'SAS', 'SGS'], {'S': STAINLESS, 'G': '#c:ingots/gadolinium', 'A': 'alumina'}, 'control_rod', 3)
    g.create_recipe('iodine_tablets', 'compacting', ['#c:dusts/iodine', '#c:dusts/potassium', 'minecraft:sugar'], out=[('iodine_tablets', 8)])


def equipment(g):
    g.shapeless('periodic_handbook', ['minecraft:book', '#atomworks:minerals'], 'periodic_handbook')
    g.shaped('canister', [' P ', 'STS', ' S '], {'P': 'create:fluid_pipe', 'S': '#c:plates/steel', 'T': 'create:fluid_tank'}, 'canister', 2, 'equipment')
    g.shaped('spectrometer', [' P ', 'IGT', 'BCB'], {
        'P': PANE, 'I': 'iodine', 'G': 'germanium', 'T': '#c:nuggets/thallium', 'B': '#c:plates/brass', 'C': 'basic_circuit'}, 'spectrometer', 1, 'equipment')
    g.shaped('geiger_counter', [' A ', 'SCS', 'SLS'], {'A': 'argon_lamp', 'S': STAINLESS, 'C': 'basic_circuit', 'L': 'lithium_cell'}, 'geiger_counter', 1, 'equipment')
    for tool, pattern in TOOLS.items():
        g.shaped('titanium_' + tool, pattern, {'I': '#c:ingots/titanium', 'S': '#c:rods/wooden'}, 'titanium_' + tool, 1, 'equipment')
        if tool != 'hoe':
            g.shaped('tungsten_carbide_' + tool, pattern, {'I': '#c:ingots/tungsten_carbide', 'S': '#c:ingots/steel'}, 'tungsten_carbide_' + tool, 1, 'equipment')
    for piece, pattern in ARMOR.items():
        g.shaped('titanium_' + piece, pattern, {'I': '#c:ingots/titanium'}, 'titanium_' + piece, 1, 'equipment')
    sheet = {'P': 'polymer_sheet', 'L': '#c:plates/lead'}
    g.shaped('hazmat_helmet', ['PLP', 'GFG'], {**sheet, 'G': PANE, 'F': '#c:dusts/graphite'}, 'hazmat_helmet', 1, 'equipment')
    g.shaped('hazmat_chestplate', ['P P', 'PLP', 'PPP'], sheet, 'hazmat_chestplate', 1, 'equipment')
    g.shaped('hazmat_leggings', ['PLP', 'P P', 'P P'], sheet, 'hazmat_leggings', 1, 'equipment')
    g.shaped('hazmat_boots', ['P P', 'L L'], sheet, 'hazmat_boots', 1, 'equipment')
    g.shaped('plasma_cutter', ['HTT', 'TCP', ' LT'], {
        'H': '#c:ingots/hafnium', 'T': '#c:plates/titanium', 'C': 'canister', 'P': 'processor', 'L': 'lithium_cell'}, 'plasma_cutter', 1, 'equipment')


def build(g):
    casings(g)
    early_machines(g)
    cryogenic_machines(g)
    electronic_machines(g)
    electric_machines(g)
    control_room(g)
    nuclear_machines(g)
    weapons(g)
    ship_machines(g)
    high_energy_machines(g)
    decoration(g)
    lamps(g)
    components(g)
    equipment(g)
