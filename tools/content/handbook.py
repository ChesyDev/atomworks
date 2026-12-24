"""Handbook screen: sprite sheet, fonts and all texts. HandbookSprites.java holds the same positions."""
from art import interface as ui
from art.core import Canvas, mix
from art.lettering import LARGE, LOWER, SMALL, UPPER, glyph
from art.materials import GLASS, GLOW, RED, YELLOW, brass, steel

SHEET = 512
CATEGORIES = list(ui.CATEGORIES)

ICONS = {
    'prev': ['...ww', '..ww.', '.ww..', 'ww...', '.ww..', '..ww.', '...ww'],
    'next': ['ww...', '.ww..', '..ww.', '...ww', '..ww.', '.ww..', 'ww...'],
    'close': ['ww...ww', 'www.www', '.wwwww.', '..www..', '.wwwww.', 'www.www', 'ww...ww'],
    'table': ['...w.....', '..ww.....', '.wwwwwwww', 'wwwwwwwww', '.wwwwwwww', '..ww.....', '...w.....'],
    'search': ['..www....', '.w...w...', 'w.....w..', 'w.....w..', 'w.....w..', '.w...w...', '..wwwww..', '......ww.', '.......ww'],
    'mass': ['...aaa...', '..a...b..', '..a...b..', '.aaaaaab.', '.awwwwwb.', 'aawwwwwbb', 'awwwwwwwb', 'awwwwwwbb', 'bbbbbbbbb'],
    'solid': ['....w....', '..wwwww..', 'wwwwwwwww', 'awwwwwwwb', 'aaawwwbbb', 'aaaawbbbb', 'aaaaabbbb', '..aaabb..', '....a....'],
    'liquid': ['....l....', '....l....', '...lll...', '..lmmll..', '..lmlll..', '.lmllllk.', '.llllllk.', '..llllk..', '...kkk...'],
    'gas': ['...ww....', '..wwwwa..', '.wwwwwwa.', 'wwwwwwwwa', 'awwwwwaaa', '.aaaaaaa.', '.........', '.w..w..w.', 'w..w..w..'],
    'unknown': ['..wwwww..', '.ww...ww.', '......ww.', '.....ww..', '....ww...', '....ww...', '.........', '....ww...', '....ww...'],
    'melting': ['...ww....', '..w..a...', '..wrra...', '..w..a...', '..wrra...', '..wrra...', '.wrrrra..', '.wrmrra..', '..aaaa...'],
    'boiling': ['..w...w..', '.w...w...', '..w...w..', '...w...w.', '.........', 'aoooooooa', 'aorooorra', '.arrrrra.', '..aaaaa..'],
    'half_life': ['bbbbbbbbb', '.w.....w.', '.wyyyyyw.', '..wyyyw..', '...wyw...', '..w.y.w..', '.w..y..w.', '.wyyyyyw.', 'bbbbbbbbb'],
    'radiation': ['.yy...yy.', 'yyyy.yyyy', 'yyyy.yyyy', '.yy.y.yy.', '...yyy...', '....y....', '...yyy...', '..yyyyy..', '...yyy...'],
    'found': ['.......g', '......gg', '.....gg.', 'g...gg..', 'gg.gg...', '.ggg....', '..g.....'],
    'missing': ['..aaa..', '.a...a.', 'a.....a', 'a.....a', 'a.....a', '.a...a.', '..aaa..'],
    'arrow': ['......a....', '......aa...', 'aaaaaaaaa..', 'bbbbbbbbbb.', 'cccccccccc.', 'ccccccccc..', '......cc...', '......c....'],
    'energy': ['....yy.', '...yy..', '..yy...', '.yyyyy.', '...yy..', '..yy...', '.yy....', '.y.....'],
    'speed': ['...ww....', 'ww.ww.ww.', 'wwwwwwww.', '.ww..ww..', 'www..www.', 'www..www.', '.ww..ww..', 'wwwwwwww.', 'ww.ww.ww.', '...ww....'],
    'time': ['..www..', '.w.w.w.', 'w..w..w', 'w..ww.w', 'w.....w', '.w...w.', '..www..'],
    'flame': ['...o...', '..oo...', '..ooo..', '.oyoo..', 'ooyyoo.', 'oyyyyo.', 'oywwyo.', '.oyyo..'],
    'beam': ['...m.m...', '.m..m..m.', '..m...m..', 'm...w...m', '.m.www.m.', 'm...w...m', '..m...m..', '.m..m..m.', '...m.m...'],
    'flux': ['..g...g..', '.g..g..g.', 'g..ggg..g', '.g.gwg.g.', 'g..ggg..g', '.g..g..g.', '..g...g..'],
}

DIM_RADIATION = {'y': '#3a3d49'}


def icon(rows, extra=None):
    colors = {
        'w': '#e9eee9', 'a': '#aab4bd', 'b': '#76808c', 'c': '#56606d', 'r': RED[3], 'o': GLOW['orange'][3], 'y': YELLOW[3], 'g': GLOW['green'][3],
        'l': GLOW['blue'][3], 'm': GLOW['blue'][4], 'k': GLOW['blue'][2],
    }
    colors.update(extra or {})
    return Canvas(len(rows[0]), len(rows)).stamp(rows, 0, 0, colors)


def shadow(canvas, alpha=120):
    """Adds a one pixel drop shadow, the result is one pixel larger."""
    out = Canvas(canvas.w + 1, canvas.h + 1)
    for y in range(canvas.h):
        for x in range(canvas.w):
            if canvas.px[y, x, 3] > 0:
                out.set(x + 1, y + 1, '#0b0c11', alpha)
    return out.paste(canvas, 0, 0)


def nucleus():
    rows = ['...nnpp...', '..npppnn..', '.nppnnppn.', 'nnpwnpwpnn', 'pnnnppnnpp', 'ppnpwnnpnp', 'nnppnnppnn', '.pnnppnnp.', '..ppnnpp..', '...npnn...']
    return Canvas(10, 10).stamp(rows, 0, 0, {'p': '#e2573e', 'n': '#7f8ea6', 'w': '#ffe0c8'})


def electron(shades):
    c = Canvas(7, 7)
    for y in range(7):
        for x in range(7):
            d = max(abs(x - 3), abs(y - 3)) + min(abs(x - 3), abs(y - 3)) * 0.5
            if d <= 0.5:
                c.set(x, y, '#ffffff')
            elif d <= 1.5:
                c.set(x, y, shades[4])
            elif d <= 2:
                c.set(x, y, shades[3], 130)
            elif d <= 3:
                c.set(x, y, shades[2], 55)
    return c


def machine_shadow(w=56, h=14):
    c = Canvas(w, h)
    for y in range(h):
        for x in range(w):
            d = ((x + 0.5 - w / 2) / (w / 2)) ** 2 + ((y + 0.5 - h / 2) / (h / 2)) ** 2
            if d < 1:
                c.set(x, y, '#000000', 34 if d > 0.62 else (58 if d > 0.3 else 82))
    return c


def progress_arrow(full):
    """Wide arrow between inputs and outputs of the recipe view."""
    c = Canvas(24, 13)
    rows = ['................o.......', '................oo......', '................oxo.....', 'ooooooooooooooooohho....', 'ohhhhhhhhhhhhhhhhxxxo...',
            'oxxxxxxxxxxxxxxxxxxxxo..', 'oxxxxxxxxxxxxxxxxxxxxxo.', 'oxxxxxxxxxxxxxxxxxxxxo..', 'osssssssssssssssssxso...', 'ooooooooooooooooosso....',
            '................oso.....', '................oo......', '................o.......']
    glow = GLOW['cyan']
    colors = {'o': ui.INK, 'x': glow[2], 'h': glow[4], 's': glow[1]} if full else {'o': ui.INK, 'x': '#3a4252', 'h': '#525c70', 's': '#2a303c'}
    return c.stamp(rows, 0, 0, colors)


def toast():
    """Notification background with a niche for the element tile."""
    c = Canvas(160, 32, ui.INK)
    s, b = steel.shade, brass.shade
    c.rect(1, 1, 158, 30, s(0))
    ui.border(c, 1, s(3), s(2), s(-3), s(-2))
    ui.border(c, 2, s(1), s(0), s(-1), s(-1))
    ui.border(c, 3, b(2), b(1), b(-1), b(-2))
    ui.border(c, 4, ui.INK, ui.INK, ui.INK, ui.INK)
    c.rect(5, 5, 150, 22, ui.LAB)
    c.hline(5, 5, 150, ui.LAB_SHADOW)
    for x in range(29, 155, 4):
        c.vline(x, 6, 21, ui.LAB_LINE)
    for x in (30, 156):
        c.vline(x - 1, 4, 24, ui.INK)
    c.vline(30, 5, 22, ui.LAB_LIGHT)
    return ui.cut_corners(c, 2)


def background():
    """Tile behind the advancement tab: dark steel plates with rivets."""
    from art.materials import dark_steel
    c = Canvas(16, 16)
    s = dark_steel.shade
    for y in range(16):
        for x in range(16):
            c.set(x, y, s(-2 if (x * 5 + y * 11) % 7 else -1))
    c.hline(0, 0, 16, s(-1))
    c.vline(0, 0, 16, s(-1))
    c.hline(0, 15, 16, s(-4))
    c.vline(15, 0, 16, s(-4))
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        c.set(x, y, s(1))
        c.set(x + 1, y + 1, s(-4))
        c.set(x + 1, y, s(-1))
        c.set(x, y + 1, s(-1))
    return c


def sprites():
    """Name to (x, y, canvas). Keep it in step with HandbookSprites.java."""
    result = {}

    def put(name, x, y, canvas):
        result[name] = (x, y, canvas)

    for i, name in enumerate(CATEGORIES):
        put('tile_' + name, i * 24, 0, ui.tile(ui.CATEGORIES[name], True))
        put('dim_' + name, i * 24, 24, ui.tile(ui.CATEGORIES[name], False))
        put('gem_' + name, i * 13, 48, ui.gem(ui.CATEGORIES[name], False))
        put('gem_on_' + name, i * 13, 61, ui.gem(ui.CATEGORIES[name], True))
    put('frame', 0, 80, ui.frame())
    put('corner', 64, 80, ui.corner_plate())
    put('nameplate', 80, 80, ui.nameplate())
    put('field', 112, 80, ui.field())
    put('field_focus', 144, 80, ui.field(focus=True))
    put('button', 176, 80, ui.button())
    put('button_hover', 191, 80, ui.button('hover'))
    put('button_off', 206, 80, ui.button('off'))
    put('slot', 221, 80, ui.slot())
    put('slot_brass', 239, 80, ui.slot('brass'))
    put('slot_chance', 257, 80, ui.slot('chance'))
    put('inset', 64, 98, ui.inset())
    put('row', 88, 98, ui.row_plate())
    put('row_hover', 112, 98, ui.row_plate(hover=True))
    put('ring_hover', 136, 98, ui.ring('#ffffff', glow='#bfe9ff'))
    put('ring_select', 164, 98, ui.ring(brass.shade(3), glow=brass.shade(1)))
    put('tube_left', 192, 98, ui.tube_cap())
    put('tube_right', 199, 98, ui.tube_cap(True))
    put('tube_glass', 206, 98, ui.tube_glass())
    put('tube_fluid', 214, 98, ui.tube_fluid(GLOW['cyan']))
    put('tube_shine', 222, 98, ui.tube_shine())
    put('thumb', 230, 98, ui.thumb())
    put('track', 235, 98, ui.track())
    put('nucleus', 240, 98, nucleus())
    put('electron', 250, 98, electron(GLOW['cyan']))
    put('valence', 257, 98, electron(GLOW['orange']))
    put('white', 264, 98, Canvas(4, 4, '#ffffff'))
    put('shine', 64, 128, ui.shine())
    put('disc_glow', 128, 128, ui.disc_glow())
    put('machine_shadow', 176, 128, machine_shadow())
    put('progress', 176, 144, progress_arrow(False))
    put('progress_full', 200, 144, progress_arrow(True))
    put('toast', 0, 192, toast())
    x, y, tall = 0, 226, 0
    for name, rows in ICONS.items():
        canvas = shadow(icon(rows))
        if x + canvas.w > 256:
            x, y, tall = 0, y + tall, 0
        put('icon_' + name, x, y, canvas)
        x, tall = x + canvas.w, max(tall, canvas.h)
    put('icon_radiation_off', x, y, icon(ICONS['radiation'], DIM_RADIATION))
    return result


def sheet():
    c = Canvas(SHEET, SHEET)
    taken = Canvas(SHEET, SHEET)
    for name, (x, y, canvas) in sprites().items():
        if taken.px[y:y + canvas.h, x:x + canvas.w, 3].any():
            raise ValueError('sprite %s overlaps another one' % name)
        taken.rect(x, y, canvas.w, canvas.h, '#ffffff')
        c.px[y:y + canvas.h, x:x + canvas.w] = canvas.px
    return c


TINY = {
    '0': '### #.# #.# #.# ###', '1': '.# ## .# .# .#', '2': '##. ..# .#. #.. ###', '3': '##. ..# .#. ..# ##.', '4': '#.# #.# ### ..# ..#',
    '5': '### #.. ##. ..# ##.', '6': '.## #.. ### #.# ###', '7': '### ..# .#. .#. .#.', '8': '### #.# ### #.# ###', '9': '### #.# ### ..# ##.',
    'A': '.#. #.# ### #.# #.#', 'B': '##. #.# ##. #.# ##.', 'C': '.## #.. #.. #.. .##', 'D': '##. #.# #.# #.# ##.', 'E': '### #.. ##. #.. ###',
    'F': '### #.. ##. #.. #..', 'G': '.## #.. #.# #.# .##', 'H': '#.# #.# ### #.# #.#', 'I': '### .#. .#. .#. ###', 'J': '..# ..# ..# #.# .#.',
    'K': '#.# #.# ##. #.# #.#', 'L': '#.. #.. #.. #.. ###', 'M': '#...# ##.## #.#.# #...# #...#', 'N': '#..# ##.# #.## #..# #..#',
    'O': '.#. #.# #.# #.# .#.', 'P': '##. #.# ##. #.. #..', 'Q': '.#. #.# #.# .#. ..#', 'R': '##. #.# ##. #.# #.#', 'S': '.## #.. .#. ..# ##.',
    'T': '### .#. .#. .#. .#.', 'U': '#.# #.# #.# #.# ###', 'V': '#.# #.# #.# #.# .#.', 'W': '#...# #...# #.#.# ##.## #...#', 'X': '#.# #.# .#. #.# #.#',
    'Y': '#.# #.# .#. .#. .#.', 'Z': '### ..# .#. #.. ###',
    'a': '... ##. .## #.# ###', 'b': '#.. ##. #.# #.# ##.', 'c': '... .## #.. #.. .##', 'd': '..# .## #.# #.# .##', 'e': '... ### #.# ##. .##',
    'f': '.# #. ## #. #.', 'g': '... .## #.# .## ..# ##.', 'h': '#.. ##. #.# #.# #.#', 'i': '# . # # #', 'j': '.# .. .# .# .# #.', 'k': '#.. #.# ##. #.# #.#',
    'l': '#. #. #. #. .#', 'm': '..... ####. #.#.# #.#.# #.#.#', 'n': '... ##. #.# #.# #.#', 'o': '... .#. #.# #.# .#.', 'p': '... ##. #.# #.# ##. #..',
    'q': '... .## #.# #.# .## ..#', 'r': '.. ## #. #. #.', 's': '... .## #.. ..# ##.', 't': '#. ## #. #. .#', 'u': '... #.# #.# #.# .##', 'v': '... #.# #.# #.# .#.',
    'w': '..... #.#.# #.#.# #.#.# .#.#.', 'x': '... #.# .#. .#. #.#', 'y': '... #.# #.# .## ..# ##.', 'z': '... ### .#. #.. ###',
    '.': '. . . . #', ',': '.. .. .. .# #.', ':': '. # . # .', '-': '.. .. ## .. ..', '+': '... .#. ### .#. ...', '%': '#.# ..# .#. #.. #.#', '/': '..# ..# .#. #.. #..',
    '(': '.# #. #. #. .#', ')': '#. .# .# .# #.', '[': '## #. #. #. ##', ']': '## .# .# .# ##', '?': '##. ..# .#. ... .#.', '!': '# # # . #',
    '\u00b0': '### #.# ### ... ...', "'": '# # . . .', '=': '... ### ... ### ...',
}


def font_sheet(glyphs, cell_w, cell_h, columns=16):
    """Bitmap font. Returns the canvas and the rows of characters for the font file."""
    names = list(glyphs)
    rows = [names[i:i + columns] for i in range(0, len(names), columns)]
    c = Canvas(columns * cell_w, len(rows) * cell_h)
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            for y, line in enumerate(glyphs[ch]):
                for x, mark in enumerate(line):
                    if mark == '#':
                        c.set(i * cell_w + x, j * cell_h + y, '#ffffff')
                    elif mark == '+':
                        c.set(i * cell_w + x, j * cell_h + y, '#ffffff', 1)
    chars = [''.join(row) + '\x00' * (columns - len(row)) for row in rows]
    return c, chars


def write_font(g, id, glyphs, cell_w, cell_h, ascent, space):
    canvas, chars = font_sheet(glyphs, cell_w, cell_h)
    g.texture('font/' + id, canvas)
    g.asset('font/' + id, {'providers': [
        {'type': 'space', 'advances': {' ': space}},
        {'type': 'bitmap', 'file': 'atomworks:font/%s.png' % id, 'height': cell_h, 'ascent': ascent, 'chars': chars}]})


def letter_rows(ch, size, extra):
    rows = [''.join('#' if v else '.' for v in line) for line in glyph(ch, size)]
    return [row + '+' * extra for row in rows]


def fonts(g):
    write_font(g, 'tiny', {ch: rows.split(' ') for ch, rows in TINY.items()}, 6, 6, 6, 2)
    write_font(g, 'symbol', {ch: letter_rows(ch, LARGE, 1) for ch in UPPER + LOWER}, 16, 18, 14, 4)
    write_font(g, 'symbol_small', {ch: letter_rows(ch, SMALL, 0) for ch in UPPER + LOWER}, 12, 13, 10, 3)


def build(g):
    g.texture('gui/handbook', sheet())
    g.texture('gui/advancements/backgrounds/atomworks', background())
    fonts(g)
