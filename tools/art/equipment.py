"""Item sprites and armour layers of the equipment. Every item has its own drawing.

Digits are the eight shades of the main ramp from dark to light, a to h, i to p and q to x the next ramps.
"""
from .core import Canvas, ramp

KEYS = ('01234567', 'abcdefgh', 'ijklmnop', 'qrstuvwx')


def shades(base, spark, mid=4, **options):
    """Seven shades of core.ramp and one bright spark for the highlights."""
    return ramp(base, 7, mid=mid, **options) + [spark]


TITANIUM = shades('#a3abc8', '#f7f9ff', contrast=1.05, cool=20, chroma=1.1)
ANODIZED = shades('#4f7df0', '#d9f6ff', contrast=1.0, cool=14)
CARBIDE = shades('#5d6a70', '#d6dfdf', contrast=1.0, chroma=1.2)
NITRIDE = shades('#eaae3c', '#fff6cd', contrast=1.0, cool=30)
RUBBER = shades('#4a4d60', '#a6a9b8', contrast=0.9)
GRIP = shades('#e67a2e', '#ffe0b8', contrast=1.0, cool=14)
HAZMAT = shades('#f4bf2c', '#fff3a8', contrast=1.0, cool=34)
VISOR = shades('#4fb4c8', '#eafdff', contrast=1.05, cool=30)
FILTER = shades('#76808c', '#e6ebee', contrast=1.0)
COVER = shades('#2f5f8f', '#a9d4f0', contrast=1.0, cool=18)
PAGES = shades('#dfd2b4', '#fffdf2', mid=5, contrast=0.8)
CATEGORY = {'N': '#8fd66b', 'G': '#7fd9f2', 'A': '#f2785c', 'E': '#f2b45c', 'M': '#5cc9a7', 'H': '#e8e05c', 'T': '#7c9ce8', 'P': '#9bb3c4', 'L': '#e08cd0'}
BRASS = shades('#dba850', '#fff4c4', contrast=1.0, cool=30)


def draw(rows, *ramps, **extra):
    if len(rows) > 16 or max(map(len, rows)) > 16:
        raise ValueError('too big: ' + ' '.join('%d:%d' % (i, len(r)) for i, r in enumerate(rows) if len(r) > 16))
    colors = {}
    for keys, shade in zip(KEYS, ramps):
        colors.update(zip(keys, shade))
    colors.update(extra)
    return Canvas(16, 16).stamp(rows, 0, 0, colors)


def titanium_sword():
    return draw([
        '..............00',
        '............0760',
        '...........07650',
        '..........07640.',
        '.........07640..',
        '........07640...',
        '..00...0764d....',
        '.0fe0.0764d.....',
        '..0ed0764d0.....',
        '...0dc64d0......',
        '....0cdc0.......',
        '...im0cdc0......',
        '..ikj.0cdb0.....',
        '.imj...0bb0.....',
        '05j.....00......',
        '020.............',
    ], TITANIUM, ANODIZED, RUBBER)


def titanium_pickaxe():
    return draw([
        '................',
        '....0000000.....',
        '..007766655400..',
        '.0e765544454430.',
        '.0d0000000354440',
        '..0......1425330',
        '........14110430',
        '.......141..0430',
        '......141...0430',
        '.....imj....0430',
        '....ikj.....0530',
        '...imj......0540',
        '..ikj.......0e0.',
        '.imj........0d0.',
        '05j..........0..',
        '020.............',
    ], TITANIUM, ANODIZED, RUBBER)


def titanium_axe():
    return draw([
        '......00........',
        '....00760.......',
        '...077650.......',
        '..07764330......',
        '.077643330.0....',
        '.07643333303b0..',
        '0776333332bfeb0.',
        '0d654333321eb0..',
        '0de5422001410...',
        '.0dd00..141.....',
        '..00...141......',
        '......imj.......',
        '.....ikj........',
        '....imj.........',
        '...05j..........',
        '...020..........',
    ], TITANIUM, ANODIZED, RUBBER)


def titanium_shovel():
    return draw([
        '...........0000.',
        '.........0077630',
        '........07776350',
        '.......077663540',
        '.......076635440',
        '.......06535430.',
        '.......0534330..',
        '......0b344300..',
        '......bfeb00....',
        '.....1ebb0......',
        '....141b........',
        '...141..........',
        '..imj...........',
        '.ikj............',
        '05j.............',
        '020.............',
    ], TITANIUM, ANODIZED, RUBBER)


def titanium_hoe():
    return draw([
        '................',
        '....0000000.....',
        '..007766655400..',
        '.0e76544444bb0..',
        '.0d0000001bfeb0.',
        '..0......1ebb0..',
        '........141b0...',
        '.......141......',
        '......141.......',
        '.....imj........',
        '....ikj.........',
        '...imj..........',
        '..ikj...........',
        '.imj............',
        '05j.............',
        '020.............',
    ], TITANIUM, ANODIZED, RUBBER)


def tungsten_carbide_sword():
    return draw([
        '............000.',
        '...........0gfe0',
        '..........0f55d0',
        '.........0f543d0',
        '........0f543d0.',
        '.......0f543d0..',
        '..00..0f543d0...',
        '.07500f543d0....',
        '.0540f543d0.....',
        '..05405430......',
        '...054020.......',
        '...i05430.......',
        '..ilk05430......',
        '.ilk..05440.....',
        '05j....0550.....',
        '020.....00......',
    ], CARBIDE, NITRIDE, GRIP)


def tungsten_carbide_pickaxe():
    return draw([
        '................',
        '.0000000000.....',
        '0gf655444440....',
        '0fe5444433340...',
        '0ed4333324654300',
        '.000000003643330',
        '.......142023330',
        '......141..03320',
        '.....141...03320',
        '....imj....03320',
        '...ilk.....0ddd0',
        '..imj......0eed0',
        '.ilk.......0fe0.',
        '05j.........00..',
        '020.............',
        '................',
    ], CARBIDE, NITRIDE, GRIP)


def tungsten_carbide_axe():
    return draw([
        '...00000........',
        '..0gff650.......',
        '..0gf55400......',
        '.0gf554333000...',
        '.0gf5433365430..',
        '.0fe5433354330..',
        '.0fe4333233230..',
        '.0fe4332142200..',
        '.0ee43201410....',
        '..0de320141.....',
        '..00000141......',
        '......imj.......',
        '.....ilk........',
        '....imj.........',
        '...05j..........',
        '...020..........',
    ], CARBIDE, NITRIDE, GRIP)


def tungsten_carbide_shovel():
    return draw([
        '..........00000.',
        '.........0gggfe0',
        '........0gf555e0',
        '.......0f55443e0',
        '......0754443330',
        '......0544433320',
        '......054433320.',
        '......04333220..',
        '.......0222200..',
        '......1540000...',
        '.....141........',
        '....141.........',
        '...imj..........',
        '..ilk...........',
        '.05j............',
        '.020............',
    ], CARBIDE, NITRIDE, GRIP)


def titanium_helmet():
    return draw([
        '................',
        '................',
        '.....000000.....',
        '...0077766500...',
        '..077666555440..',
        '..076655554430..',
        '.07665555444330.',
        '.076abbbbbba330.',
        '.07bdghfeeddb30.',
        '.065bdeeddcb330.',
        '.0654aabbaa4330.',
        '.06544433333230.',
        '..045430033320..',
        '...0000..0000...',
        '................',
        '................',
    ], TITANIUM, ANODIZED, RUBBER)


def titanium_chestplate():
    return draw([
        '................',
        '..0000....0000..',
        '.077760..065540.',
        '0777665005554430',
        '0766555665544330',
        '0654066665440330',
        '0dc0076ed5400cb0',
        '.000076fe540000.',
        '....06655440....',
        '....04333220....',
        '....07665540....',
        '....0de54dc0....',
        '....06554430....',
        '....05443320....',
        '.....000000.....',
        '................',
    ], TITANIUM, ANODIZED, RUBBER)


def titanium_leggings():
    return draw([
        '................',
        '...0000000000...',
        '...0cdeffedc0...',
        '...0776655440...',
        '...0766555430...',
        '...0766005430...',
        '...0765005430...',
        '...0ded00dcb0...',
        '...0cdc00cbb0...',
        '...0765005430...',
        '...0655004430...',
        '...0654004330...',
        '...0554004320...',
        '...0543004320...',
        '...0000000000...',
        '................',
    ], TITANIUM, ANODIZED, RUBBER)


def titanium_boots():
    return draw([
        '................',
        '................',
        '...0000..0000...',
        '...0760..0540...',
        '...0de0..0dc0...',
        '...0760..0540...',
        '...0750..0430...',
        '...0650..0430...',
        '..07650..05430..',
        '.077650..054430.',
        '.076550..054430.',
        '.0cddc0..0dcbb0.',
        '.000000..000000.',
        '................',
        '................',
        '................',
    ], TITANIUM, ANODIZED, RUBBER)


def hazmat_helmet():
    return draw([
        '................',
        '.....000000.....',
        '...0066655400...',
        '..076665555440..',
        '..066555555430..',
        '.06jjjjjjjjj430.',
        '.05jeggfeedck30.',
        '.05jefeeedcck30.',
        '.05jdeeddccbj30.',
        '.054jjcccbjj320.',
        '.0644jqttrj4330.',
        '..0534tvusq320..',
        '..0423susrq220..',
        '...000qrrq000...',
        '.....0qqqq0.....',
        '................',
    ], HAZMAT, VISOR, RUBBER, FILTER)


def hazmat_chestplate():
    return draw([
        '................',
        '..0000....0000..',
        '.066650..055440.',
        '0666555005554430',
        '0655555ll5544330',
        '0554065kk5440330',
        '0mk0065kk5400lj0',
        '.0000wwkkvu0000.',
        '....0vukkut0....',
        '....0665k440....',
        '....0655k440....',
        '....0lkxwkj0....',
        '....0655k430....',
        '....0554k330....',
        '.....000000.....',
        '................',
    ], HAZMAT, VISOR, RUBBER, FILTER)


def hazmat_leggings():
    return draw([
        '................',
        '...0000000000...',
        '...0lkkxwkkj0...',
        '...0665555440...',
        '...0655554430...',
        '...0655005430...',
        '...0655005430...',
        '...0wvu00vut0...',
        '...0655005430...',
        '...0lkk00kkj0...',
        '...0kkj00kjj0...',
        '...0655004430...',
        '...0554004330...',
        '...0444003330...',
        '...0000000000...',
        '................',
    ], HAZMAT, VISOR, RUBBER, FILTER)


def hazmat_boots():
    return draw([
        '................',
        '................',
        '...0000..0000...',
        '...0660..0540...',
        '...0550..0440...',
        '...ikji..ikji...',
        '...inli..imki...',
        '...imki..ilji...',
        '..imlki..ilkji..',
        '.inmlki..illkji.',
        '.immlki..ilkkji.',
        '.i4455i..i5443i.',
        '.iiiiii..iiiiii.',
        '................',
        '................',
        '................',
    ], HAZMAT, VISOR, RUBBER, FILTER)


def periodic_handbook():
    return draw([
        '................',
        '..000000000000..',
        '.03op5555555np0.',
        '.02o444444444n0.',
        '.025N1111111G30.',
        '.0n5AE111MNHG30.',
        '.0l5AE111PNHG30.',
        '.025AETTTPMHG30.',
        '.025AETTTPPHG30.',
        '.0n511111111130.',
        '.0l511LLLLLL130.',
        '.02n444444444m0.',
        '.01mm3333333lm0.',
        '.0defgfffffffe0.',
        '.0cdeeeeeeeeed0.',
        '..000000000000..',
    ], COVER, PAGES, BRASS, **CATEGORY)


SPRITES = ('titanium_sword', 'titanium_pickaxe', 'titanium_axe', 'titanium_shovel', 'titanium_hoe',
           'tungsten_carbide_sword', 'tungsten_carbide_pickaxe', 'tungsten_carbide_axe', 'tungsten_carbide_shovel',
           'titanium_helmet', 'titanium_chestplate', 'titanium_leggings', 'titanium_boots',
           'hazmat_helmet', 'hazmat_chestplate', 'hazmat_leggings', 'hazmat_boots', 'periodic_handbook')
