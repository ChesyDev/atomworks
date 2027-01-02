"""Sprites, language and data of tools, armour and gadgets. The 3D models are in equipment_models."""
from art import equipment
from art.sprites import lit_outline
from gen.generator import NS

TOOLS = ('sword', 'pickaxe', 'axe', 'shovel', 'hoe')


def sprites(g):
    for id, sprite in {**equipment.SPRITES, 'periodic_handbook': lit_outline(equipment.periodic_handbook())}.items():
        g.texture('item/' + id, sprite)
        g.flat_item(id, parent='minecraft:item/handheld' if id.rsplit('_', 1)[-1] in TOOLS else 'minecraft:item/generated')


def worn(g):
    for id in equipment.LAYERS:
        g.texture('models/armor/' + id, getattr(equipment, id)())


def effects(g):
    for frame in range(6):
        g.texture('particle/gas_%d' % frame, equipment.gas_puff(frame))
    g.texture('gui/equipment', equipment.hud())


def damage(g):
    g.data('damage_type/corrosion', {'message_id': NS + '.corrosion', 'exhaustion': 0.1, 'scaling': 'when_caused_by_living_non_player', 'effects': 'burning'})
    g.data('damage_type/alkali', {'message_id': NS + '.alkali', 'exhaustion': 0.1, 'scaling': 'when_caused_by_living_non_player', 'effects': 'burning'})
    g.lang('death.attack.atomworks.alkali', '%1$s took a sodium bath')
    g.lang('death.attack.atomworks.alkali.player', '%1$s took a sodium bath while fighting %2$s')
    g.data('damage_type/toxic_gas', {'message_id': NS + '.toxic_gas', 'exhaustion': 0.0, 'scaling': 'never'})
    g.lang('death.attack.atomworks.toxic_gas', '%1$s breathed in too much toxic gas')
    g.lang('death.attack.atomworks.toxic_gas.player', '%1$s breathed in too much toxic gas while fighting %2$s')
    g.tag('damage_type', 'minecraft:bypasses_armor', 'toxic_gas')
    g.lang('message.atomworks.toxic_gas', 'The gas burns in your lungs. Get out of here!')
    g.lang('spectrometer.atomworks.seawater', 'Sea Water')
    g.lang('command.atomworks.gas.count', 'Gas clouds in this dimension: %s')
    g.lang('command.atomworks.gas.none', 'No gas in the air')
    g.lang('command.atomworks.gas.show_on', 'Gas clouds are shown to you now. Use the command again to hide them')
    g.lang('command.atomworks.gas.show_off', 'Gas clouds are hidden again')
    g.lang('command.atomworks.gas.cleared', 'Removed gas clouds: %s')
    g.lang('command.atomworks.gas.closed', '%s: %s mB, closed room')
    g.lang('command.atomworks.gas.open', '%s: %s mB, open air')
    g.lang('spectrometer.atomworks.air.explosive', '%s: %s mB, can explode!')
    g.lang('spectrometer.atomworks.air.flammable', '%s: %s mB, can burn')
    g.lang('death.attack.atomworks.corrosion', '%1$s was dissolved by acid')
    g.lang('death.attack.atomworks.corrosion.player', '%1$s was dissolved by acid while fighting %2$s')


def tags(g):
    """The usual tool and armour tags are in tags_base."""
    g.tag('item', 'minecraft:trimmable_armor', *('?titanium_' + piece for piece in ('helmet', 'chestplate', 'leggings', 'boots')))
    for kind in ('mining', 'mining_loot'):
        g.tag('item', 'minecraft:enchantable/' + kind, '?plasma_cutter')


def text(g):
    g.lang('item.atomworks.canister.filled', '%s Canister')
    g.lang('tooltip.atomworks.tank', '%s / %s mB')
    g.lang('tooltip.atomworks.tank_empty', 'Empty, holds %s mB')
    g.lang('tooltip.atomworks.decay', 'Becomes %s, half-life %s')
    g.lang('tooltip.atomworks.minutes', '%s min')
    g.lang('tooltip.atomworks.hours', '%s h')
    for id, name in {'flammable': 'Flammable', 'toxic': 'Toxic', 'corrosive': 'Corrosive', 'oxidizer': 'Oxidizer', 'cryogenic': 'Very Cold', 'radioactive': 'Radioactive'}.items():
        g.lang('hazard.atomworks.' + id, name)
    g.lang('message.atomworks.dose', 'Radiation: %s ')
    g.lang('message.atomworks.dose_shielded', ' (%s through your suit)')
    for id, name in {'clean': 'Clean', 'low': 'Low', 'high': 'High', 'deadly': 'Deadly'}.items():
        g.lang('message.atomworks.dose_' + id, name)
    g.lang('spectrometer.atomworks.traces', 'Traces')


def tooltip(g, id, summary, *pairs):
    """Text behind the shift key, words between underscores are highlighted."""
    key = 'item.atomworks.%s.tooltip.' % id
    g.lang(key + 'summary', summary)
    for i, (condition, behaviour) in enumerate(pairs, 1):
        g.lang(key + 'condition%d' % i, condition)
        g.lang(key + 'behaviour%d' % i, behaviour)


def tooltips(g):
    tooltip(g, 'canister', 'Holds _2000 mB_ of any _liquid_ or _gas_. Works with _pipes_, _spouts_, _drains_ and all machines.',
            ('When used while sneaking', 'Opens the valve and _blows_ the contents out. _Toxic_ gases get worse with every breath. _Flammable_ ones collect in the air and _explode_ near a flame.'),
            ('When used on a liquid', 'Takes a _source block_ like a bucket.'))
    tooltip(g, 'geiger_counter', '_Clicks_ faster near _radiation_. Works in the hand and in the hotbar.', ('When used', 'Shows the exact _dose_.'))
    tooltip(g, 'spectrometer', 'Finds out which _elements_ something is made of.',
            ('When used on a block, liquid or creature', 'Lists the elements with their _share_ of the mass. Inside a cloud of _flammable gas_ it also measures the gas. _Sneak_ in front of blocks that open a menu.'), ('When used in the air while sneaking', 'Measures _yourself_.'))
    tooltip(g, 'plasma_cutter', 'Cuts _3 by 3_ blocks of stone, ore, metal and soil. Runs on _argon_ or _hydrogen_ and never wears out.',
            ('When sneaking', 'Cuts only _one block_.'), ('When filled with hydrogen', 'Cuts _faster_ but needs a little more gas.'))
    tooltip(g, 'hydrogen_jetpack', 'Burns _hydrogen_ to lift you into the air. Fill it like a canister.',
            ('When holding jump', '_Rises_ and slows down a fall.'), ('When sneaking in the air', '_Hovers_ at the same height with half of the gas.'))
    suit = 'Every piece stops _a quarter_ of the radiation. The full suit also keeps out _toxic_, _corrosive_ and _very cold_ gases.'
    tooltip(g, 'hazmat_helmet', suit, ('When worn', 'The visor works like _goggles_.'))
    for id in ('hazmat_chestplate', 'hazmat_leggings', 'hazmat_boots'):
        tooltip(g, id, suit)
    tooltip(g, 'fertilizer', 'Feeds all plants in a _3 by 3_ area, _stronger_ than bone meal.')
    tooltip(g, 'iodine_tablets', 'Eat them to cure _radiation sickness_.')
    tooltip(g, 'periodic_handbook', 'Everything about all _118 elements_, where to find them and what to do with them.')


def build(g):
    sprites(g)
    worn(g)
    effects(g)
    damage(g)
    tags(g)
    text(g)
    tooltips(g)
