"""Tooltips of decoration blocks that can do more than look good."""
GLOW = {
    'helium': 'a warm _peach_', 'neon': 'the _orange red_ of old shop signs', 'argon': 'a soft _violet_', 'krypton': 'a pale _green_', 'xenon': 'a clear _blue_',
    'radon': 'a poisonous _green_', 'hydrogen': 'a bright _pink_', 'nitrogen': 'a deep _purple_', 'mercury': 'a cold _blue white_', 'sodium': 'the _yellow_ of street lamps',
}
SUMMARY = {
    'empty_lamp': 'Glass tube without gas. Fill it to get _light_.',
    'lead_lined_casing': 'Thick lead inside steel. It stops _radiation_.',
    'reactor_casing': 'Wall of a _reactor vessel_. Build a closed box of it around your _Fission Cores_. It also stops _radiation_.',
    'lead_glass': 'A window that stops _radiation_.',
    'reinforced_glass': 'Glass with a steel mesh. Even _TNT_ does not break it.',
    'vent_grate': 'You can walk on it, but _air_, _light_ and _water_ go through. Create fans blow through it as well.',
}


def build(g):
    for gas, glow in GLOW.items():
        key = 'block.atomworks.%s_lamp.tooltip.' % gas
        g.lang(key + 'summary', 'Glows in %s.' % glow)
        g.lang(key + 'condition1', 'When powered by Redstone')
        g.lang(key + 'behaviour1', 'The lamp turns _off_.')
    for id, text in SUMMARY.items():
        g.lang('block.atomworks.%s.tooltip.summary' % id, text)
