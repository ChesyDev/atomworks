"""Advancement tab, the hidden discovery advancement with one criterion per element, and their texts."""
from gen import ids
from gen.generator import ELEMENTS, MINERALS, rl

NOBLE = ('helium', 'neon', 'argon', 'krypton', 'xenon', 'radon')
TRAPPED = [e['id'] for e in ELEMENTS if e['kind'] == 'trapped']


def has(*items):
    """All of these items in the inventory at once. Tags start with #."""
    return {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': '#' + rl(i[1:]) if i.startswith('#') else rl(i)} for i in items]}}


def has_fluid(fluid):
    """Any container that holds this fluid, the amount does not matter."""
    return {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'predicates': {'atomworks:contains_fluid': {'fluid': rl(fluid)}}}]}}


def placed(block):
    return {'trigger': 'minecraft:placed_block', 'conditions': {'location': [{'condition': 'minecraft:block_state_property', 'block': rl(block)}]}}


def found(count):
    return {'trigger': 'atomworks:elements_found', 'conditions': {'count': count}}


def canister(fluid):
    return {'id': 'atomworks:canister', 'components': {'atomworks:fluid_contents': {'id': rl(fluid), 'amount': 2000}}}


def entry(g, id, parent, icon, title, text, criteria, frame='task', any_of=False, xp=0):
    """Criteria is one trigger or a dict of them. All are needed unless any_of is set."""
    if 'trigger' in criteria:
        criteria = {'done': criteria}
    key = 'advancement.atomworks.' + id
    g.lang(key, title)
    g.lang(key + '.text', text)
    display = {'icon': icon if isinstance(icon, dict) else {'id': rl(icon)}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    data = {'display': display, 'criteria': criteria}
    if parent:
        data = {'parent': rl(parent), **data}
    else:
        display.update(background='atomworks:textures/gui/advancements/backgrounds/atomworks.png', show_toast=False, announce_to_chat=False)
    if any_of:
        data['requirements'] = [list(criteria)]
    if xp:
        data['rewards'] = {'experience': xp}
    g.data('advancement/' + id, data)


def discovery(g):
    """Without a display the first one never shows up. The client only gets its progress because the second one below it is always done."""
    criteria = {}
    for e in ELEMENTS:
        criteria[e['id']] = has_fluid(e['id']) if e['kind'] == 'fluid' else has('#elements/' + e['id'])
    g.data('advancement/elements', {'criteria': criteria})
    g.data('advancement/elements_visible', {'parent': 'atomworks:elements', 'criteria': {'always': {'trigger': 'minecraft:tick'}}})


def build(g):
    discovery(g)
    add = lambda *a, **k: entry(g, *a, **k)

    add('root', None, 'periodic_handbook', 'Atomworks', 'There are 118 elements. Better start now.',
        {'handbook': has('periodic_handbook'), 'mineral': has('#minerals'), 'alloy': has('create:andesite_alloy')}, any_of=True)

    add('handbook', 'root', 'periodic_handbook', 'Light Reading', 'Make a Periodic Handbook', has('periodic_handbook'))
    add('element_display', 'handbook', 'element_display', 'Show and Tell', 'Place an element display and put a sample in it', placed('element_display'))
    add('elements_10', 'handbook', 'copper_dust', 'Ten Down', 'Find 10 elements', found(10))
    add('elements_30', 'elements_10', 'tin_ingot', 'Elementary', 'Find 30 elements', found(30))
    add('elements_60', 'elements_30', 'silver_ingot', 'More Than Half', 'Find 60 elements', found(60), 'goal', xp=50)
    add('elements_90', 'elements_60', 'uranium_ingot', 'Serious Collector', 'Find 90 elements. Natural ones will not be enough.', found(90), 'goal', xp=100)
    add('elements_118', 'elements_90', 'oganesson_ion_trap', 'Gotta Fuse Them All', 'Find all 118 elements', found(118), 'challenge', xp=500)
    add('mendeleev', 'elements_118', 'element_display', 'Mendeleev Would Be Proud', 'Hang up all 118 elements in the shape of the periodic table',
        {'wall': {'trigger': 'minecraft:impossible'}}, 'challenge', xp=1000)

    add('minerals', 'root', 'cassiterite', 'Rock Collection', 'Pick up a new mineral', has('#minerals'))
    add('all_minerals', 'minerals', 'monazite', 'Geology Rocks', 'Collect all %d minerals' % len(MINERALS), {m['id']: has('#minerals/' + m['id']) for m in MINERALS}, 'goal', xp=100)
    add('steel', 'minerals', 'steel_ingot', 'Iron, But Better', 'Make steel', has('steel_ingot'))
    add('stainless_steel', 'steel', 'stainless_steel_ingot', 'Rust in Peace', 'Make stainless steel', has('stainless_steel_ingot'))

    add('electrolyzer', 'stainless_steel', 'electrolyzer', 'It Is Electrifying', 'Place an electrolyzer. Water comes apart in two gases.', placed('electrolyzer'))
    add('aluminum', 'electrolyzer', 'aluminum_ingot', 'Foiled Again', 'Make aluminum', has('aluminum_ingot'))
    add('chemical_reactor', 'stainless_steel', 'chemical_reactor', 'Stir It Up', 'Place a chemical reactor', placed('chemical_reactor'))
    add('acid', 'chemical_reactor', canister('sulfuric_acid'), 'Do Not Lick', 'Fill a canister with sulfuric acid', has_fluid('sulfuric_acid'))
    add('centrifuge', 'chemical_reactor', 'centrifuge', 'You Spin Me Round', 'Place a centrifuge', placed('centrifuge'))
    add('titanium', 'centrifuge', 'titanium_ingot', 'Strong and Light', 'Make titanium', has('titanium_ingot'))

    add('atmospheric_intake', 'stainless_steel', 'atmospheric_intake', 'Out of Thin Air', 'Place an atmospheric intake. This ore is free.', placed('atmospheric_intake'))
    add('cryocooler', 'atmospheric_intake', 'cryocooler', 'Chill Out', 'Place a cryocooler', placed('cryocooler'))
    add('distillation', 'cryocooler', 'distillation_tray', 'Air, Sorted', 'Place a distillation base and stack some trays on it', placed('distillation_base'))
    add('cryogenic_tank', 'distillation', 'cryogenic_tank', 'Keep It Cool', 'Place a cryogenic tank. Nothing boils away in there.', placed('cryogenic_tank'))
    add('neon_lamp', 'distillation', 'neon_lamp', 'Open All Night', 'Make a neon lamp', has('neon_lamp'))
    add('noble_lamps', 'neon_lamp', 'xenon_lamp', 'Noble Lights', 'Own a lamp with every noble gas', {gas: has(gas + '_lamp') for gas in NOBLE}, 'goal', xp=50)
    add('jetpack', 'distillation', 'hydrogen_jetpack', 'No Smoking', 'Make a hydrogen jetpack', has('hydrogen_jetpack'), 'goal')

    add('arc_furnace', 'distillation', 'arc_furnace', 'Arc You Ready', 'Place an arc furnace', placed('arc_furnace'))
    add('tungsten', 'arc_furnace', 'tungsten_ingot', 'Heavy Metal', 'Make a tungsten ingot', has('tungsten_ingot'))
    add('magnet', 'arc_furnace', 'neodymium_magnet', 'Very Attractive', 'Make a neodymium magnet', has('neodymium_magnet'))

    add('crystal_puller', 'arc_furnace', 'crystal_puller', 'They Grow Up So Fast', 'Place a crystal puller', placed('crystal_puller'))
    add('laser_etcher', 'crystal_puller', 'laser_etcher', 'Pew Pew', 'Place a laser etcher', placed('laser_etcher'))
    add('processor', 'laser_etcher', 'processor', 'Sand That Thinks', 'Make a processor', has('processor'))
    add('quantum_processor', 'processor', 'quantum_processor', 'Yes and No', 'Make a quantum processor', has('quantum_processor'), 'goal', xp=100)

    add('yellowcake', 'chemical_reactor', 'yellowcake', 'Not a Dessert', 'Make yellowcake', has('yellowcake'))
    add('hazmat', 'yellowcake', 'hazmat_helmet', 'Dress Code', 'Own a full hazmat suit', has('hazmat_helmet', 'hazmat_chestplate', 'hazmat_leggings', 'hazmat_boots'))
    add('fission_core', 'hazmat', 'fission_core', 'What Could Go Wrong', 'Place a fission core', placed('fission_core'))
    add('spent_fuel_rack', 'fission_core', 'spent_fuel_rack', 'Too Hot to Handle', 'Place a spent fuel rack. Used fuel rods cool down in it, but only under water.', placed('spent_fuel_rack'))
    add('reactor_vessel', 'spent_fuel_rack', 'reactor_controller', 'Under Pressure', 'Place a reactor controller and build a closed vessel around your cores', placed('reactor_controller'), 'goal', xp=100)
    add('steam_turbine', 'reactor_vessel', 'steam_turbine', 'Full Steam Ahead', 'Place a steam turbine', placed('steam_turbine'))
    add('cooling_tower', 'steam_turbine', 'cooling_tower', 'Just a Cloud Factory', 'Place a cooling tower. That is water, not smoke.', placed('cooling_tower'))
    add('waste_cask', 'spent_fuel_rack', 'waste_cask', 'Not My Problem Anymore', 'Place a waste cask. Your grandchildren will thank you.', placed('waste_cask'))
    add('control_gauge', 'reactor_vessel', 'control_gauge', 'Everything Is Under Control', 'Place a control gauge', placed('control_gauge'))
    add('breeding_blanket', 'fission_core', 'breeding_blanket', 'Tucked In', 'Place a breeding blanket and make your own tritium', placed('breeding_blanket'))
    add('plutonium', 'fission_core', 'plutonium_ingot', 'Homemade', 'Breed plutonium in a reactor', has('#elements/plutonium'))
    add('radioisotope_generator', 'plutonium', 'radioisotope_generator', 'Hot Rock', 'Place a radioisotope generator', placed('radioisotope_generator'))

    add('nuclear_bomb', 'plutonium', 'nuclear_bomb', 'Now I Am Become Death', 'Place a nuclear bomb. Please do not click it.', placed('nuclear_bomb'), 'challenge', xp=200)

    add('electric_generator', 'electrolyzer', 'electric_generator', 'Watt Is This', 'Place an electric generator', placed('electric_generator'))
    add('lithium_battery', 'electric_generator', 'lithium_battery', 'Fully Charged', 'Place a lithium battery', placed('lithium_battery'))
    add('superconductor', 'quantum_processor', 'superconducting_coil', 'Resistance Is Gone', 'Make a superconducting coil', has('superconducting_coil'))
    add('superconducting_cable', 'superconductor', 'superconducting_cable', 'Cool Cable', 'Place a superconducting cable and keep it cold', placed('superconducting_cable'))
    add('ion_trap', 'superconductor', 'fermium_ion_trap', 'Caught One', 'Smash atoms together and trap a superheavy element', {id: has('#elements/' + id) for id in TRAPPED}, 'goal', any_of=True, xp=100)
    add('oganesson', 'ion_trap', 'oganesson_ion_trap', 'End of the Line', 'Make oganesson, element 118', has('#elements/oganesson'), 'challenge', xp=300)
    add('fusion', 'superconductor', 'fusion_controller', 'Star in a Bottle', 'Place a fusion controller and build the rest around it', placed('fusion_controller'), 'challenge', xp=300)
