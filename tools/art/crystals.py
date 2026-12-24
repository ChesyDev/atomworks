"""Drawings of the elements that come as crystals. Every one has its own habit."""
import itertools
import math

import numpy as np

from .masters import Form, glow, shades

LIGHT = np.array([-0.52, 0.70, 0.49])


def planes(*groups):
    """Faces of a crystal. A group is (distance, normal, ...), every normal also stands for its opposite."""
    result = []
    for distance, *normals in groups:
        for normal in normals:
            n = np.array(normal, dtype=float)
            n /= np.linalg.norm(n)
            result += [(n, distance), (-n, distance)]
    return result


def ring(count, tilt=0.0, turn=0.0):
    """Normals around the upright axis, tilt lifts them like the faces of a pyramid."""
    angles = [math.radians(turn + 360 * i / count) for i in range(count)]
    return [(math.cos(a), tilt, math.sin(a)) for a in angles]


CUBE = [(1, 0, 0), (0, 1, 0), (0, 0, 1)]
OCTAHEDRON = [(1, 1, 1), (1, 1, -1), (1, -1, 1), (-1, 1, 1)]


def solid(form, faces, x, y, size, yaw=0.0, pitch=0.0, roll=0.0, mat=0, stretch=(1, 1, 1), contrast=1.0, bias=0.0, soft=2, dark=0, ridge=1):
    """Draws a convex crystal from its face planes. Every face gets one shade from its angle to the light."""
    a, b, c = (math.radians(v) for v in (yaw, pitch, roll))
    turn = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]]) \
        @ np.array([[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]]) \
        @ np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    corners = [[] for _ in faces]
    for trio in itertools.combinations(range(len(faces)), 3):
        m = np.array([faces[i][0] for i in trio])
        if abs(np.linalg.det(m)) < 1e-6:
            continue
        point = np.linalg.solve(m, np.array([faces[i][1] for i in trio]))
        if all(n @ point <= d + 1e-6 for n, d in faces):
            for i in trio:
                corners[i].append(point)
    drawn = []
    for (n, _), points in zip(faces, corners):
        if len(points) < 3:
            continue
        normal = n / np.array(stretch)
        normal = turn @ (normal / np.linalg.norm(normal))
        if normal[2] < 0.02:
            continue
        points = [turn @ (p * np.array(stretch)) for p in points]
        flat = [(x + p[0] * size, y - p[1] * size) for p in points]
        mx, my = sum(p[0] for p in flat) / len(flat), sum(p[1] for p in flat) / len(flat)
        flat.sort(key=lambda p: math.atan2(p[1] - my, p[0] - mx))
        shade = max(1, min(6, round(3.7 + bias + 3.4 * contrast * float(normal @ LIGHT))))
        drawn.append((shade, flat))
    return form.crystal(*drawn, mat=mat, soft=soft, dark=dark, ridge=ridge)


def boron():
    """Icosahedron, the shape of the boron cluster."""
    return Form('''
......2222......
....22654422....
..226555444432..
.26555556444332.
.25555577633332.
.24555776622330.
.24457766652220.
.24457666655220.
.23476666555210.
.23766655555510.
.12333333333331.
.11233333322210.
..112233322210..
....11233211....
......1221......
.......00.......
''').paint(shades('#5f4e42'))


def graphite():
    """Stack of loose flakes with a metallic top."""
    return Form('''
................
....22222222....
...2777666551...
..277766665541..
.27766666555441.
2666666555544431
526666555544431.
151155555444112.
4156111111113312
1411655444431121
314511111111221.
0311544433331120
.03400000000220.
..004333322200..
....00000000....
................
''').paint(shades('#585a66', gloss=0.9))


def silicon():
    """Broken piece of a polycrystalline block with mirror like faces."""
    return Form('''
................
....222222......
...27777642.....
..2777766442....
..27776664443...
.277766655444311
.277666554433321
.265555444433221
.254444443332220
2554444433322210
2554444333322210
.24444333322210.
.1333322222110..
..11221111100...
....00000.......
................
''').paint(shades('#6a7398'))


def phosphorus():
    """Red phosphorus, a porous lump that starts to smoulder."""
    return Form('''
................
.....2222.......
...226665221....
..276655445541..
..266455344431..
.2655335544341..
.2663113554432..
2654ee225443321.
2556fd455443210.
144455444311220.
14431443de2320..
.1331133ec3210..
.123332323210.12
..11223221100154
....0111100.1431
.............00.
''').paint(shades('#b23e2f', gloss=0.55), shades('#f59a3c', gloss=0.8))


def sulfur():
    form = Form()

    def spindle(x, top, bottom, width, middle):
        left, right, front = (x - width, middle), (x + width, middle - 0.8), (x - width * 0.15, middle + 1.4)
        form.crystal((5, [(x, top), front, left]), (3, [(x, top), right, front]),
                     (4, [left, front, (x + 0.3, bottom)]), (2, [front, right, (x + 0.3, bottom)]))
    spindle(12.0, 4.6, 14.9, 2.9, 9.6)
    spindle(3.4, 6.6, 14.9, 2.5, 10.8)
    spindle(7.4, 0.5, 15.4, 4.2, 7.8)
    form.line(7, 1, 4, 7, 7).line(7, 3, 6, 8, 6).line(12, 6, 11, 9, 6).line(3, 8, 2, 10, 7)
    return form.paint(shades('#e6cc3c'))


def germanium():
    """Grey metal like crystal with square and six sided faces."""
    form = Form()
    gem = planes((1.02, *CUBE), (0.86, *OCTAHEDRON))
    solid(form, gem, 11.6, 11.2, 3.6, 10, 30, 14, bias=-0.4)
    solid(form, gem, 6.8, 7.4, 6.2, 34, 30, bias=-0.6)
    for x, y in form.spots('f'):
        if form.ix[y, x] == 5 and x < 10 and 9 < x + y < 12:
            form.ix[y, x] = 6
    return form.paint(shades('#8f8d88'))


def arsenic():
    """Piece of a kidney shaped nodule, the broken side shows its shells."""
    form = Form()
    form.crystal((4, [(1.6, 6), (6, 1.4), (12, 1.2), (15, 5.4), (14.4, 11.4), (10.4, 14.8), (4.4, 14.4), (1, 10.6)]))
    for x, y in form.spots('f'):
        shell = math.hypot(x - 14, (y - 16) * 1.05) / 1.5
        tone = 5.4 if int(shell) % 2 else 3.0
        form.ix[y, x] = max(1, min(7, round(tone + (13 - x - y) * 0.11)))
        if shell > 9.4:
            form.ix[y, x] = 2 if (x + y) % 3 else 3
    return form.paint(shades('#7f857b', gloss=0.95))


def selenium():
    """Dark needles, thin edges let red light through."""
    form = Form()
    for root, tip, width in (((4.2, 14.6), (1.8, 3.6), 1.7), ((10.6, 14.6), (14.4, 4.2), 1.8), ((7.2, 15.2), (8.6, 0.6), 2.3)):
        form.prism(*root, *tip, width, light=5, front=3)
    for x, y in form.spots('f'):
        if form.ix[y, x] == 2:
            form.mat[y, x] = 1
            form.ix[y, x] = 4 if (x + y) % 3 else 5
    form.line(7, 3, 6, 10, 6).line(2, 6, 3, 10, 6).line(13, 7, 12, 10, 6)
    return form.paint(shades('#7d5458', gloss=0.8), shades('#c23440', gloss=0.8))


def tellurium():
    """Bundle of silvery blades that grew side by side."""
    form = Form()
    for foot, top, bottom in ((9, 5, 13), (1, 7, 13), (5, 1, 14)):
        body = {}
        for y in range(top, bottom + 1):
            shine = (7, 7, 6, 4) if y == top else (7, 6, 5, 3) if (y - top) % 6 < 4 else (6, 5, 4, 2)
            for i, shade in enumerate(shine):
                body[foot + (14 - y) // 3 + i, y] = shade
        for x, y in body:
            for dx, dy, shade in ((-1, 0, 2), (0, -1, 2), (1, 0, 0), (0, 1, 0)):
                if (x + dx, y + dy) not in body:
                    form.put(x + dx, y + dy, shade, zone='o')
        for (x, y), shade in body.items():
            form.put(x, y, shade)
    return form.paint(shades('#aa9d90'))


def iodine():
    """Shiny plates, violet vapor rises from them."""
    form = Form()

    def plate(left, back, right, front, light, dark):
        low = [(x, y + 1.6) for x, y in (left, front, right)]
        half = [((a[0] + b[0]) / 2, (a[1] + b[1]) / 2) for a, b in ((back, right), (left, front))]
        form.crystal((2, [left, front, low[1], low[0]]), (1, [front, right, low[2], low[1]]),
                     (dark, [left, back, right, front]), (light, [left, back, *half]))
    plate((5.4, 6.6), (10.4, 4.0), (15, 7.0), (10.2, 9.8), 5, 3)
    plate((1.0, 9.8), (7.2, 6.6), (14.6, 10.4), (8.0, 13.2), 6, 4)
    form.line(3, 9, 7, 7, 7).line(5, 10, 8, 8, 7).line(8, 5, 10, 4, 6)
    canvas = form.paint(shades('#6c4696'))
    for x, y, alpha in ((4, 5, 150), (3, 4, 130), (3, 3, 110), (4, 2, 90), (5, 1, 70), (5, 0, 45), (4, 4, 70), (2, 3, 50),
                        (8, 3, 130), (9, 2, 110), (9, 1, 85), (8, 0, 60), (8, 2, 55), (10, 1, 45)):
        if canvas.px[y, x, 3] == 0:
            canvas.set(x, y, '#b06ae6', alpha)
    return canvas


def astatine():
    """A few dark spikes that light up from their own decay."""
    form = Form()
    for dx, dy, width in ((-6.0, -4.4, 1.7), (6.2, -4.0, 1.7), (6.0, 4.0, 1.7), (-6.0, 4.2, 1.7), (-0.6, -7.6, 2.0), (0.8, 6.0, 1.9)):
        length = math.hypot(dx, dy)
        nx, ny = dy / length * width, -dx / length * width
        if nx + ny * 1.2 > 0:
            nx, ny = -nx, -ny
        tip, root = (8 + dx, 8.4 + dy), (8, 8.4)
        form.crystal((6, [(8 + nx, 8.4 + ny), tip, root]), (3, [(8 - nx, 8.4 - ny), tip, root]))
    form.stamp('..f..\n.fgf.\nfghgf\n.fgf.\n..f..', 5, 6)
    return glow(form.paint(shades('#5d5270', gloss=0.9), shades('#ff4c9a')), '#ff4c9a', 1.2)


CRYSTALS = {f.__name__: f for f in (boron, graphite, silicon, phosphorus, sulfur, germanium, arsenic, selenium, tellurium, iodine, astatine)}
