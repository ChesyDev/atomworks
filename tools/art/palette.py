"""Two colors for every metal: the lit top and the shadow. Other mods and Create paint metals this way, each one gets a hue of its own."""
from .core import mix_lab, oklch, relight

# id: (body, shadow, finish). Finishes: polished, plain, rough, glow.
METALS = {
    'lithium': ('#ecd3d6', '#8f3f52', 'plain'),
    'sodium': ('#f3e2b4', '#a8642a', 'plain'),
    'potassium': ('#dccbf2', '#70489e', 'plain'),
    'rubidium': ('#f0aebb', '#962850', 'plain'),
    'cesium': ('#fbe07e', '#a0581c', 'polished'),
    'francium': ('#ee9c6c', '#7c2f2a', 'glow'),
    'beryllium': ('#9fd99a', '#2f6650', 'polished'),
    'magnesium': ('#dde8da', '#66796f', 'polished'),
    'calcium': ('#f6eed8', '#93836a', 'rough'),
    'strontium': ('#efd98e', '#9c4a34', 'plain'),
    'barium': ('#dbe68e', '#607630', 'rough'),
    'radium': ('#bff0b4', '#35805a', 'glow'),
    'aluminum': ('#b9d6ea', '#386690', 'polished'),
    'scandium': ('#f0d6c2', '#8f5f52', 'plain'),
    'titanium': ('#d6b8f5', '#54429a', 'polished'),
    'vanadium': ('#92cfcf', '#275a76', 'polished'),
    'chromium': ('#f9e2ea', '#9c6480', 'polished'),
    'manganese': ('#bd98a4', '#4f3049', 'rough'),
    'cobalt': ('#668ff0', '#1f2f8c', 'polished'),
    'nickel': ('#e8e2a8', '#746c38', 'polished'),
    'gallium': ('#b7caf6', '#3f52a0', 'polished'),
    'yttrium': ('#bcdcd0', '#3a666a', 'plain'),
    'zirconium': ('#dec39c', '#6c4a34', 'polished'),
    'niobium': ('#cc9fc6', '#58305e', 'polished'),
    'molybdenum': ('#b3bade', '#3b4272', 'polished'),
    'technetium': ('#9f88f0', '#35247e', 'glow'),
    'ruthenium': ('#9bd0e6', '#2a6a84', 'polished'),
    'rhodium': ('#f78fb6', '#9c1f5a', 'polished'),
    'palladium': ('#f3cfae', '#935a40', 'polished'),
    'silver': ('#eef3f8', '#66768a', 'polished'),
    'cadmium': ('#d9b26a', '#70431e', 'rough'),
    'indium': ('#a092ea', '#35267e', 'plain'),
    'tin': ('#eee9de', '#857a6a', 'plain'),
    'antimony': ('#dedaf6', '#6c66a4', 'polished'),
    'lanthanum': ('#eecba4', '#8a5236', 'plain'),
    'cerium': ('#f0dc82', '#8c6826', 'plain'),
    'praseodymium': ('#b2dd86', '#43682e', 'plain'),
    'neodymium': ('#d49ce2', '#662c80', 'plain'),
    'promethium': ('#84e6be', '#1f6856', 'glow'),
    'samarium': ('#e2df9a', '#34695e', 'plain'),
    'europium': ('#f59a7e', '#963030', 'plain'),
    'gadolinium': ('#b6c8da', '#425474', 'plain'),
    'terbium': ('#9ce294', '#246a4c', 'plain'),
    'dysprosium': ('#cdc684', '#565426', 'plain'),
    'holmium': ('#f8cb7c', '#985428', 'plain'),
    'erbium': ('#fac0d6', '#a04a7a', 'plain'),
    'thulium': ('#84c2e2', '#24507a', 'plain'),
    'ytterbium': ('#e4e0d4', '#746f62', 'plain'),
    'lutetium': ('#a2bdea', '#334a88', 'plain'),
    'hafnium': ('#aec2b0', '#3a5648', 'polished'),
    'tantalum': ('#8f9ecc', '#2b3464', 'polished'),
    'tungsten': ('#5f687a', '#1b202e', 'polished'),
    'rhenium': ('#d2d4da', '#4f525c', 'polished'),
    'osmium': ('#a9d2f7', '#365f9a', 'polished'),
    'iridium': ('#d6f2e6', '#467a6c', 'polished'),
    'platinum': ('#bcedf2', '#317e92', 'polished'),
    'thallium': ('#a6b294', '#4c4a3a', 'rough'),
    'lead': ('#5f6690', '#1d2042', 'rough'),
    'bismuth': ('#f2b2ce', '#7c4488', 'polished'),
    'polonium': ('#93a68c', '#2c3e38', 'glow'),
    'actinium': ('#b0d4f8', '#2f62a0', 'glow'),
    'thorium': ('#6d9078', '#1c3a2e', 'glow'),
    'protactinium': ('#ccb67c', '#5c4824', 'glow'),
    'uranium': ('#76c44c', '#1f5020', 'glow'),
    'neptunium': ('#5a9cdc', '#1a3a72', 'glow'),
    'plutonium': ('#e55e46', '#55142a', 'glow'),
    'americium': ('#ea8ca2', '#7c2648', 'glow'),
    'curium': ('#bf7ce2', '#4a2082', 'glow'),
    'berkelium': ('#a8a95a', '#41421c', 'glow'),
    'californium': ('#f5a43a', '#7e360e', 'glow'),
    'einsteinium': ('#66ccf4', '#1a5894', 'glow'),
    'steel': ('#929baa', '#2f3544', 'polished'),
    'stainless_steel': ('#dfe7ec', '#5f7080', 'polished'),
    'superalloy': ('#d9b9a0', '#5a4668', 'polished'),
    'tungsten_carbide': ('#6d7f7a', '#1c2c30', 'rough'),
    'neodymium_alloy': ('#b9a4d2', '#4c3a68', 'plain'),
    'niobium_titanium': ('#aab4ec', '#443a8c', 'polished'),
}


# Metals that Minecraft and Create have: (body, shadow) for their dusts.
EXISTING = {'iron': ('#dcdad8', '#565254'), 'copper': ('#f08a62', '#7c2e22'), 'zinc': ('#bfe6c6', '#33564f'), 'gold': ('#fde35a', '#a85a12')}
# Solids that are no metal: (body, shadow).
CRYSTALS = {
    'boron': ('#8a6d59', '#241a20'),
    'graphite': ('#62657a', '#1a1a26'),
    'silicon': ('#93a2d0', '#272f5c'),
    'phosphorus': ('#de5a3e', '#5c1222'),
    'sulfur': ('#fae54c', '#a36c0c'),
    'germanium': ('#d2cfc6', '#5c5862'),
    'arsenic': ('#aeb596', '#3f4642'),
    'selenium': ('#c4626a', '#401830'),
    'tellurium': ('#e2d2bc', '#6e5658'),
    'iodine': ('#9a5fd0', '#2a1050'),
    'astatine': ('#8a6a8c', '#241830'),
}

# (body, shadow, spots of the other mineral in it).
MINERALS = {
    'bauxite': ('#e07c4c', '#5e1c22', '#f6dfbc'),
    'cassiterite': ('#b07c5c', '#38191a', '#f4dcae'),
    'galena': ('#93a2cc', '#282e54', '#eaf2ff'),
    'ilmenite': ('#6b7096', '#1b1834', '#c0a4f8'),
    'chromite': ('#6f785a', '#1a221e', '#d6e88e'),
    'pentlandite': ('#e6b858', '#66361c', '#96705a'),
    'wolframite': ('#80695c', '#20171e', '#a8bee0'),
    'molybdenite': ('#b0bde2', '#3a4070', '#eef4ff'),
    'monazite': ('#f0a048', '#782e14', '#ffe680'),
    'pitchblende': ('#5f7054', '#14201c', '#a8ff48'),
    'coltan': ('#7a7294', '#201a36', '#ecb880'),
    'iridosmine': ('#d8eef2', '#486c90', '#86baf4'),
    'zircon': ('#ee8c5c', '#7a2622', None),
    'lepidolite': ('#deaef4', '#683890', None),
    'barite': ('#dceefa', '#587ca0', None),
    'halite': ('#ffdccf', '#ae6470', None),
    'sylvite': ('#ffb074', '#a0442e', None),
    'fluorite': ('#ba8af8', '#422290', '#6ce4ca'),
    'borax': ('#f4f7ea', '#848c84', None),
    'apatite': ('#5cdacb', '#0e5662', None),
    'stibnite': ('#b4c6e2', '#36446c', None),
    'cinnabar': ('#f04850', '#660c30', None),
}

# The light that radioactive metals give off.
GLOW = {
    'technetium': '#e6b0ff', 'promethium': '#e4ffa0', 'polonium': '#86ff70', 'francium': '#ffd66a', 'radium': '#f2ffb8', 'actinium': '#90f0ff',
    'thorium': '#9cf07c', 'protactinium': '#e6ff66', 'uranium': '#ccff52', 'neptunium': '#7ceaff', 'plutonium': '#ffb03c', 'americium': '#ffc890',
    'curium': '#ff94ee', 'astatine': '#ff7ab8', 'berkelium': '#e8ff5c', 'californium': '#fff06a', 'einsteinium': '#d8f8ff',
}


def metal_ramp(body, shadow):
    """Nine tones. 0 to 2 are the outline from the dark to the lit side, 6 is the top of the bar, 8 a glint."""
    light = oklch(body)[0]
    first, second = light + min(0.5 * (1 - light), 0.10), light + min(0.9 * (1 - light), 0.24)
    return [
        relight(shadow, oklch(shadow)[0] * 0.80), relight(shadow, oklch(shadow)[0] * 0.92), mix_lab(shadow, body, 0.13),
        mix_lab(shadow, body, 0.22), mix_lab(shadow, body, 0.42), mix_lab(shadow, body, 0.72), body,
        mix_lab(body, '#ffffff', (first - light) / max(0.001, 1 - light)), mix_lab(body, '#ffffff', (second - light) / max(0.001, 1 - light)),
    ]


def bar_ramp(body, shadow):
    """For ingots, plates and nuggets: a dark front, a calm top and white only in the glint."""
    light = oklch(body)[0]
    lifted = [mix_lab(body, '#ffffff', min(0.92, step / max(0.001, 1 - light))) for step in (0.045, 0.13)]
    outline = [relight(shadow, oklch(shadow)[0] * share) for share in (0.78, 0.93)]
    return outline + [mix_lab(shadow, body, t) for t in (0.14, 0.16, 0.36, 0.64, 0.93)] + lifted


def glow_over(ramp, id):
    """The same metal where its own light shines through."""
    glow = GLOW[id]
    return [mix_lab(c, glow, 0.7) for c in ramp[:6]] + [mix_lab(ramp[6], glow, 0.75), glow, mix_lab(glow, '#ffffff', 0.5)]


def gem_ramp(body, shadow):
    """Like a metal, but the light faces keep more color."""
    ramp = metal_ramp(body, shadow)
    return ramp[:7] + [mix_lab(body, ramp[7], 0.75), mix_lab(ramp[7], ramp[8], 0.4)]
