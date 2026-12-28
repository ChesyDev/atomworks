"""Crafting of machines, decoration, components and equipment."""
from gen.ids import LAMPS

STAINLESS = '#plates/stainless_steel'
PANE = '#glass_panes/colorless'
CASING = 'stainless_steel_casing'
TOOLS = {'sword': ['I', 'I', 'S'], 'pickaxe': ['III', ' S ', ' S '], 'axe': ['II', 'IS', ' S'], 'shovel': ['I', 'S', 'S'], 'hoe': ['II', ' S', ' S']}
ARMOR = {'helmet': ['III', 'I I'], 'chestplate': ['I I', 'III', 'III'], 'leggings': ['III', 'I I', 'I I'], 'boots': ['I I', 'I I']}


def casings(g):
    for casing, metal in ((CASING, 'stainless_steel'), ('titanium_casing', 'titanium')):
        for wood in ('log', 'wood'):
            g.create_recipe('%s_from_%s' % (casing, wood), 'item_application', ['#stripped_%ss' % wood, '#ingots/' + metal], out=[casing])
    g.create_recipe('lead_lined_casing', 'item_application', [CASING, '#plates/lead'], out=['lead_lined_casing'])


def early_machines(g):
    g.shaped('bunsen_burner', [' F ', ' P ', 'III'], {'F': 'minecraft:flint_and_steel', 'P': 'create:fluid_pipe', 'I': '#plates/iron'}, 'bunsen_burner')
    g.shaped('element_display', ['GGG', 'IRI'], {'G': PANE, 'I': '#plates/iron', 'R': '#dusts/redstone'}, 'element_display', 6)
    g.shaped('electrolyzer', ['ETE', 'PCP', 'SGS'], {
        'E': 'graphite_electrode', 'T': 'create:fluid_tank', 'P': '#plates/copper', 'C': CASING, 'S': STAINLESS, 'G': 'create:cogwheel'}, 'electrolyzer')
    g.shaped('chemical_reactor', ['SMS', 'TCT', 'SBS'], {
        'S': STAINLESS, 'M': 'create:mechanical_mixer', 'T': 'create:fluid_tank', 'C': CASING, 'B': 'create:basin'}, 'chemical_reactor')
    g.shaped('centrifuge', ['SLS', 'SBS', 'PCP'], {
        'S': STAINLESS, 'L': 'create:large_cogwheel', 'B': 'create:basin', 'P': '#plates/brass', 'C': CASING}, 'centrifuge')
    g.shaped('atmospheric_intake', ['SFS', 'SCS', 'PTP'], {
        'S': STAINLESS, 'F': 'create:encased_fan', 'C': CASING, 'P': 'create:fluid_pipe', 'T': 'create:fluid_tank'}, 'atmospheric_intake')


def cryogenic_machines(g):
    g.shaped('cryocooler', ['AKA', 'TCT', 'AKA'], {'A': '#plates/aluminum', 'K': 'create:mechanical_piston', 'T': 'create:fluid_tank', 'C': CASING}, 'cryocooler')
    g.shaped('distillation_base', ['STS', 'PCP', 'SBS'], {
        'S': STAINLESS, 'T': 'create:fluid_tank', 'P': 'create:fluid_pipe', 'C': 'create:copper_casing', 'B': 'minecraft:blast_furnace'}, 'distillation_base')
    g.shaped('distillation_tray', ['AGA', 'P P', 'AGA'], {'A': '#plates/aluminum', 'G': 'vent_grate', 'P': 'create:fluid_pipe'}, 'distillation_tray', 2)
    g.shaped('arc_furnace', ['EEE', 'SCS', 'MBM'], {
        'E': 'graphite_electrode', 'S': '#plates/steel', 'C': CASING, 'M': '#ingots/magnesium', 'B': 'create:basin'}, 'arc_furnace')
    g.shaped('gas_turbine', ['BBB', 'SCS', 'PHP'], {
        'B': 'turbine_blade', 'S': STAINLESS, 'C': CASING, 'P': 'create:fluid_pipe', 'H': 'create:shaft'}, 'gas_turbine')


def electronic_machines(g):
    g.shaped('crystal_puller', ['BMB', 'RCR', 'KQK'], {
        'B': 'basic_circuit', 'M': 'create:precision_mechanism', 'R': 'reinforced_glass', 'C': 'titanium_casing', 'K': '#plates/molybdenum',
        'Q': 'minecraft:quartz_block'}, 'crystal_puller')
    g.shaped('laser_etcher', ['BMB', 'ACA', 'TNT'], {
        'B': 'basic_circuit', 'M': 'create:precision_mechanism', 'A': '#plates/silver', 'C': 'titanium_casing', 'T': '#plates/titanium',
        'N': 'neodymium_magnet'}, 'laser_etcher')
    g.shaped('accumulator', ['PAP', 'PCP', 'PFP'], {'P': '#plates/lead', 'A': '#ingots/antimony', 'C': 'create:brass_casing', 'F': 'create:flywheel'}, 'accumulator')
    g.shaped('accumulator_from_lithium', ['LFL', 'LCL', 'LBL'], {'L': 'lithium_cell', 'F': 'create:flywheel', 'C': 'create:brass_casing', 'B': 'basic_circuit'},
             'accumulator', 2)
    g.shaped('solar_array', ['SSS', 'ACA', ' H '], {'S': 'solar_cell', 'A': '#plates/aluminum', 'C': 'create:andesite_casing', 'H': 'create:shaft'},
             'solar_array', 4)


def nuclear_machines(g):
    g.shaped('radioisotope_generator', ['TIT', 'NCN', 'PHP'], {
        'T': 'tellurium', 'I': '#ingots/iridium', 'N': 'neodymium_magnet', 'C': 'lead_lined_casing', 'P': '#plates/copper', 'H': 'create:shaft'},
             'radioisotope_generator')
    g.shaped('fission_core', ['ZSZ', 'RCB', 'ZSZ'], {
        'Z': '#plates/zirconium', 'S': '#plates/superalloy', 'R': '#nuggets/radium', 'C': 'lead_lined_casing', 'B': '#nuggets/beryllium'}, 'fission_core')
    g.shaped('graphite_moderator', ['GGG', 'GBG', 'GGG'], {'G': 'graphite', 'B': '#nuggets/beryllium'}, 'graphite_moderator', 2)
    g.shaped('control_rod_drive', ['BKB', 'NCN', 'PRP'], {
        'B': 'basic_circuit', 'K': 'create:mechanical_piston', 'N': 'neodymium_magnet', 'C': 'lead_lined_casing', 'P': '#plates/steel', 'R': 'control_rod'},
             'control_rod_drive')


def high_energy_machines(g):
    g.shaped('ion_injector', ['TOT', 'MCM', 'SPL'], {
        'T': '#plates/titanium', 'O': '#ingots/osmium', 'M': 'neodymium_magnet', 'C': 'titanium_casing', 'S': '#ingots/cesium', 'P': 'processor',
        'L': '#ingots/lanthanum'}, 'ion_injector')
    g.shaped('beam_pipe', ['SBS', 'P P', 'SBS'], {'S': STAINLESS, 'B': '#nuggets/beryllium', 'P': '#plates/copper'}, 'beam_pipe', 4)
    g.shaped('superconducting_magnet', ['SHS', 'KCK', 'SHS'], {
        'S': STAINLESS, 'H': '#nuggets/holmium', 'K': 'superconducting_coil', 'C': CASING}, 'superconducting_magnet', 2)
    g.shaped('fusion_vessel', ['WBW', 'SCS', 'WBW'], {
        'W': '#plates/tungsten', 'B': '#ingots/beryllium', 'S': '#plates/superalloy', 'C': CASING}, 'fusion_vessel', 4)
    g.shaped('fusion_coil', ['TKT', 'NCN', 'TKT'], {
        'T': '#plates/tin', 'K': 'superconducting_coil', 'N': '#plates/niobium', 'C': CASING}, 'fusion_coil', 2)
    g.shaped('fusion_glass', [' G ', 'GAG', ' G '], {'G': 'lead_glass', 'A': 'alumina'}, 'fusion_glass', 4)


def decoration(g):
    for tiles, color in (('lab_tiles', 'white'), ('dark_lab_tiles', 'black')):
        key = {'D': '#dyes/' + color}
        g.shaped(tiles, ['SSS', 'SDS', 'SSS'], {'S': 'minecraft:smooth_stone', **key}, tiles, 8, 'building')
        g.shaped(tiles + '_from_slag', ['SSS', 'SDS', 'SSS'], {'S': 'slag', **key}, tiles, 16, 'building')
    g.shaped('hazard_block', ['YB', 'BY'], {'Y': 'minecraft:yellow_concrete', 'B': 'minecraft:black_concrete'}, 'hazard_block', 4, 'building')
    g.shaped('reinforced_glass', [' G ', 'GPG', ' G '], {'G': '#glass_blocks/colorless', 'P': '#plates/steel'}, 'reinforced_glass', 4, 'building')
    g.shaped('lead_glass', [' G ', 'GPG', ' G '], {'G': '#glass_blocks/colorless', 'P': '#plates/lead'}, 'lead_glass', 4, 'building')
    g.shaped('vent_grate', [' B ', 'BPB', ' B '], {'B': 'minecraft:iron_bars', 'P': '#plates/steel'}, 'vent_grate', 4, 'building')
    g.shaped('server_rack', ['PCP', 'PEP', 'PCP'], {'P': '#plates/steel', 'C': 'basic_circuit', 'E': '#nuggets/erbium'}, 'server_rack', 2, 'building')
    for color in ('red', 'green', 'blue'):
        g.shaped(color + '_led_panel', [' G ', 'FWF', ' P '], {'G': PANE, 'F': color + '_phosphor', 'W': 'gallium_arsenide_wafer', 'P': 'polymer_sheet'},
                 color + '_led_panel', 8, 'building')
    g.shaped('white_led_panel', [' G ', 'RWB', ' V '], {
        'G': PANE, 'R': 'red_phosphor', 'W': 'gallium_arsenide_wafer', 'B': 'blue_phosphor', 'V': 'green_phosphor'}, 'white_led_panel', 8, 'building')
    g.shaped('white_led_panel_from_cerium', [' G ', 'CWC', ' P '], {'G': PANE, 'C': '#dusts/cerium', 'W': 'gallium_arsenide_wafer', 'P': 'polymer_sheet'},
             'white_led_panel', 8, 'building')


def lamps(g):
    g.shaped('empty_lamp', [' G ', 'GWG', ' N '], {'G': PANE, 'W': '#nuggets/tungsten', 'N': '#plates/nickel'}, 'empty_lamp', 2, 'building')
    for lamp in LAMPS:
        gas = lamp[:-len('_lamp')]
        if gas not in ('empty', 'sodium'):
            g.create_recipe(lamp, 'filling', ['empty_lamp'], [(gas, 250)], out=[lamp])
    g.create_recipe('sodium_lamp', 'deploying', ['empty_lamp', '#dusts/sodium'], out=['sodium_lamp'])


def components(g):
    g.create_recipe('graphite_electrode', 'cutting', ['#storage_blocks/graphite'], out=[('graphite_electrode', 4)], time=200)
    g.shaped('basic_circuit', ['TET', 'CPC'], {'T': '#nuggets/tin', 'E': 'create:electron_tube', 'C': '#plates/copper', 'P': 'polymer_sheet'}, 'basic_circuit')
    g.shaped('empty_excimer_cell', ['NFN', ' P ', 'NFN'], {'N': '#plates/nickel', 'F': '#atomworks:minerals/fluorite', 'P': 'create:fluid_pipe'}, 'empty_excimer_cell')
    g.shaped('empty_ion_trap', [' G ', 'MCM', ' G '], {'G': '#plates/gold', 'M': 'samarium_magnet', 'C': 'basic_circuit'}, 'empty_ion_trap', 2)
    g.shaped('superconducting_coil', ['WWW', 'WSW', 'WWW'], {'W': 'superconducting_wire', 'S': '#ingots/stainless_steel'}, 'superconducting_coil')
    g.shaped('empty_fuel_rod', ['ZTZ', 'Z Z', 'ZTZ'], {'Z': '#plates/zirconium', 'T': '#nuggets/tin'}, 'empty_fuel_rod', 4)
    g.shaped('control_rod', ['SBS', 'SGS', 'SBS'], {'S': STAINLESS, 'B': 'boron', 'G': 'graphite'}, 'control_rod', 2)
    g.shaped('control_rod_from_hafnium', ['H', 'H'], {'H': '#ingots/hafnium'}, 'control_rod', 2)
    g.shaped('control_rod_from_silver', ['SAS', 'SIS', 'SCS'], {
        'S': STAINLESS, 'A': '#ingots/silver', 'I': '#ingots/indium', 'C': '#ingots/cadmium'}, 'control_rod', 3)
    g.shaped('control_rod_from_gadolinium', ['SGS', 'SAS', 'SGS'], {'S': STAINLESS, 'G': '#ingots/gadolinium', 'A': 'alumina'}, 'control_rod', 3)
    g.create_recipe('iodine_tablets', 'compacting', ['#dusts/iodine', '#dusts/potassium', 'minecraft:sugar'], out=[('iodine_tablets', 8)])


def equipment(g):
    g.shapeless('periodic_handbook', ['minecraft:book', '#atomworks:minerals'], 'periodic_handbook')
    g.shaped('canister', [' P ', 'STS', ' S '], {'P': 'create:fluid_pipe', 'S': '#plates/steel', 'T': 'create:fluid_tank'}, 'canister', 2, 'equipment')
    g.shaped('spectrometer', [' P ', 'IGT', 'BCB'], {
        'P': PANE, 'I': 'iodine', 'G': 'germanium', 'T': '#nuggets/thallium', 'B': '#plates/brass', 'C': 'basic_circuit'}, 'spectrometer', 1, 'equipment')
    g.shaped('geiger_counter', [' A ', 'SCS', 'SLS'], {'A': 'argon_lamp', 'S': STAINLESS, 'C': 'basic_circuit', 'L': 'lithium_cell'}, 'geiger_counter', 1, 'equipment')
    for tool, pattern in TOOLS.items():
        g.shaped('titanium_' + tool, pattern, {'I': '#ingots/titanium', 'S': '#rods/wooden'}, 'titanium_' + tool, 1, 'equipment')
        if tool != 'hoe':
            g.shaped('tungsten_carbide_' + tool, pattern, {'I': '#ingots/tungsten_carbide', 'S': '#ingots/steel'}, 'tungsten_carbide_' + tool, 1, 'equipment')
    for piece, pattern in ARMOR.items():
        g.shaped('titanium_' + piece, pattern, {'I': '#ingots/titanium'}, 'titanium_' + piece, 1, 'equipment')
    sheet = {'P': 'polymer_sheet', 'L': '#plates/lead'}
    g.shaped('hazmat_helmet', ['PLP', 'GFG'], {**sheet, 'G': PANE, 'F': '#dusts/graphite'}, 'hazmat_helmet', 1, 'equipment')
    g.shaped('hazmat_chestplate', ['P P', 'PLP', 'PPP'], sheet, 'hazmat_chestplate', 1, 'equipment')
    g.shaped('hazmat_leggings', ['PLP', 'P P', 'P P'], sheet, 'hazmat_leggings', 1, 'equipment')
    g.shaped('hazmat_boots', ['P P', 'L L'], sheet, 'hazmat_boots', 1, 'equipment')
    g.shaped('plasma_cutter', ['HTT', 'TCP', ' LT'], {
        'H': '#ingots/hafnium', 'T': '#plates/titanium', 'C': 'canister', 'P': 'processor', 'L': 'lithium_cell'}, 'plasma_cutter', 1, 'equipment')


def build(g):
    casings(g)
    early_machines(g)
    cryogenic_machines(g)
    electronic_machines(g)
    nuclear_machines(g)
    high_energy_machines(g)
    decoration(g)
    lamps(g)
    components(g)
    equipment(g)
