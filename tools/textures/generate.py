#!/usr/bin/env python3
"""Generates all 16x16 textures of the mod. Usage: generate.py [--preview OUT.png [VANILLA_BLOCK_DIR]]"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "src/main/resources/assets/zahnmark/textures"

# nine steps from outline shadow to specular white, hue drifting from violet to neutral
SILVER = ["#23263f", "#3a4061", "#565f83", "#7882a3", "#959fbc", "#aeb8d1", "#c6cfe2", "#e0e6f2", "#ffffff"]
# metal ramps follow the colours Create uses for its own brass, copper and gold items
BRASS = ["#602f24", "#76462d", "#995a3d", "#b57849", "#d3a155", "#fbcc68", "#ffeb94", "#fff9c7", "#fffef5"]
COPPER = ["#6d3421", "#8a4129", "#9c4e31", "#c15a36", "#e77c56", "#fc9982", "#fbc3b6", "#fde0d6", "#fff3ee"]
GOLD = ["#752802", "#974d0a", "#b26411", "#dc9613", "#e9b115", "#fad64a", "#fdf55f", "#fdf897", "#fffde0"]
COIN_SILVER = ["#2f3347", "#474d66", "#636b85", "#8690a6", "#a9b3c4", "#c9d1dc", "#e2e8ee", "#f3f6f9", "#ffffff"]
COINS = {"stueber": BRASS, "groschen": COPPER, "taler": COIN_SILVER, "dukat": GOLD}
WOOD = ["#3b2416", "#5a3a22", "#7b5231", "#9c6d42", "#bd8c5a"]
IRON = ["#26282d", "#3b3e45", "#565a62", "#757981", "#93979e", "#b0b3b9", "#cccfd3", "#e6e7ea", "#ffffff"]
LEATHER = ["#3a2015", "#56301d", "#774427", "#955a33", "#b17243", "#c98b58", "#deaa77", "#efcb9f", "#fbe9cf"]
CORD = ["#5a4a36", "#7d6a4e", "#a08a68", "#c2ad88", "#e0d0ae"]
ROCK = ["#2b2d38", "#3f424d", "#565964", "#6f727b", "#8b8d93"]


def rgb(hex_color, alpha=255):
    return tuple(int(hex_color[i:i + 2], 16) for i in (1, 3, 5)) + (alpha,)


INGOT = """
................
................
..........222...
.......2227762..
....22277777761.
..2267777777531.
..1587777543321.
..1458433332221.
..1446332222110.
..0345222110....
...034210.......
....000.........
................
................
................
................
"""

NUGGET = """
................
................
................
................
................
................
......22662.....
.....2677763....
....267777631...
....158876421...
....145543210...
.....0343210....
......00000.....
................
................
................
"""

SHEET = """
................
................
................
................
.........22.....
......226662....
...2226676662...
.2266667666662..
..1576766666631.
...157666664310.
....0157664310..
......013310....
.......0000.....
................
................
................
"""

RAW_SILVER = """
................
......2222......
...22267772222..
..2677667776dd2.
.26877655776edc1
.15776554466dcb1
.14665dd4355cba1
..1455edc3442a1.
.2213ddcb2277721
.26721cba2687761
.156621112677651
.145543201566541
..13443101455431
...00110..013310
...........0000.
................
"""

COIN = """
................
................
......2222......
....22788722....
...2788766652...
...2873444651...
..278344444651..
..287344444451..
..286444444451..
..276444444541..
...2654444541...
...1565555431...
...2313131320...
....21313120....
......0000......
................
"""

BLANK = """
................
................
......2222......
....22566522....
...2565444432...
...2644444431...
..264445444431..
..254454444431..
..254444444331..
..244444443331..
...2444443331...
...1344433320...
....12333220....
......1000......
................
................
"""

MOTIFS = {
    "sword": ".....#/....#./...#../#.#.../.#..../#.#...",
    "pickaxe": ".###../...##./..#.#./.#..#./#...../......",
    "cogwheel": ".#..#./######/.#..#./.#..#./######/.#..#.",
    "crown": "#.##.#/#.##.#/######/######/.####./......",
    "tree": "..##../.####./######/.####./..##../..##..",
    "star": "..#.../..#.../######/.####./.#..#./#....#",
    "sun": "#.##.#/.####./######/######/.####./#.##.#",
    "moon": "..###./.##.../##..../##..../.##.../..###.",
    "anchor": "..##../..##../.####./..##../#.##.#/.####.",
    "heart": ".#..#./######/######/.####./..##../......",
    "shield": "######/######/######/.####./.####./..##..",
    "key": ".##.../#..#../.##.../..#.../..##../..##..",
    "wheat": "..#.../.###../..#.../.###../..#.../..#...",
    "fish": ".##..#/####.#/######/####.#/.##..#/......",
    "tower": "#.##.#/######/.####./.#..#./.####./######",
    "flame": "..#.../..##../.###../.####./.####./..##..",
}

STAMP = """
................
......bbbb......
.....bdeedb.....
.....bdeecb.....
......bdcb......
......bdcb......
......bdcb......
......bdcb......
....22666622....
...2678777631...
...1566666421...
...1455555321...
...1344443210...
....00000000....
................
................
"""

LOUPE = """
................
................
.....22222......
...226666622....
..26778887631...
..267888887631..
..268888887631..
..268888877631..
..267888776431..
...1667776431...
....1133331bd...
..........bdcb..
...........bdcb.
............bba.
................
................
"""

POUCH = """
................
................
.....22..22.....
....267226762...
.....2666662....
......bddb......
.....26777652...
....2678766541..
...267776665541.
...267766655441.
...266665554431.
...156655544431.
...145555444320.
....1444443320..
.....00000000...
................
"""

ORE_SPOTS = [(1, 1, "abbb/.bbb"), (8, 1, "abb"), (12, 2, ".abb/abbb"), (5, 4, "abb/.bb"), (0, 6, "ab"),
             (9, 6, "abbb./.bbbb"), (3, 8, "abbb/.bb."), (13, 9, "abb/.bb"), (7, 10, "ab"), (1, 11, ".ab/abbb"),
             (9, 12, "abbb/.bbb"), (5, 14, "abb"), (14, 14, "ab")]


def template(art, ramp=None, alt=None):
    ramp = ramp or SILVER
    alt = alt or ROCK
    rows = art.strip().splitlines()
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c.isdigit():
                img.putpixel((x, y), rgb(ramp[int(c)]))
            elif c != ".":
                img.putpixel((x, y), rgb(alt[ord(c) - ord("a")]))
    return img


def motif_overlay(shape):
    """Engraved relief: recessed pixels in shadow, the lower right edge catching light."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    cells = {(5 + x, 5 + y) for y, row in enumerate(shape.split("/")) for x, c in enumerate(row) if c == "#"}
    for (x, y) in cells:
        if (x + 1, y + 1) not in cells and (x + 1, y) not in cells and (x, y + 1) not in cells:
            img.putpixel((x + 1, y + 1), (255, 255, 255, 110))
    for (x, y) in cells:
        img.putpixel((x, y), (0, 0, 0, 105))
    return img


def panel(height, slots, inventory_y, extras=()):
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    px = img.load()
    for y in range(height):
        for x in range(176):
            edge = min(x, y, 175 - x, height - 1 - y)
            lit = x == edge or y == edge
            px[x, y] = (0, 0, 0, 255) if edge == 0 else (255, 255, 255, 255) if edge < 3 and lit else \
                (85, 85, 85, 255) if edge < 3 else (198, 198, 198, 255)

    def slot(sx, sy):
        for y in range(18):
            for x in range(18):
                px[sx + x - 1, sy + y - 1] = (55, 55, 55, 255) if x == 0 or y == 0 else \
                    (255, 255, 255, 255) if x == 17 or y == 17 else (139, 139, 139, 255)

    for sx, sy in slots:
        slot(sx, sy)
    for row in range(3):
        for col in range(9):
            slot(8 + col * 18, inventory_y + row * 18)
    for col in range(9):
        slot(8 + col * 18, inventory_y + 58)
    for extra in extras:
        extra(px, slot)
    return img


def invoice(signed):
    img = receipt()
    for y in range(13, 14):
        for x in range(4, 12):
            img.putpixel((x, y), rgb("#b9b39f"))
    if signed:
        for x, y in ((8, 11), (9, 10), (10, 11), (9, 11), (9, 12)):
            img.putpixel((x, y), rgb("#a02a2a"))
    return img


def certificate():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paper = ["#6e5a3a", "#b89f6c", "#d9c595", "#efe2bb", "#fbf3d6"]
    for y in range(1, 15):
        for x in range(2, 14):
            edge = x in (2, 13) or y in (1, 14)
            img.putpixel((x, y), rgb(paper[0] if edge else paper[3 if (x + y) % 5 else 4]))
    for x in range(3, 13):
        img.putpixel((x, 13), rgb(paper[1]))
    for y in range(2, 14):
        img.putpixel((12, y), rgb(paper[2]))
    for x in range(4, 12):
        img.putpixel((x, 3), rgb(GOLD[3]))
    for y in (5, 7):
        for x in range(4, 11 if y == 5 else 9):
            img.putpixel((x, y), rgb(paper[0]))
    wax = ["#5e1414", "#8a1f1f", "#b83030", "#e0564f"]
    for x, y, c in ((8, 9, 1), (9, 9, 2), (10, 9, 1), (7, 10, 1), (8, 10, 3), (9, 10, 2), (10, 10, 2), (11, 10, 0),
                    (7, 11, 1), (8, 11, 2), (9, 11, 2), (10, 11, 1), (11, 11, 0), (8, 12, 0), (9, 12, 0), (10, 12, 0)):
        img.putpixel((x, y), rgb(wax[c]))
    return img


STEEL = ["#1f2024", "#2b2b2e", "#353438", "#3f3e42", "#4f4f4f", "#676161", "#8d8b8b"]
ANDESITE = ["#353b39", "#404543", "#494c4a", "#60635f", "#707570", "#8f9691", "#9aa49d", "#a8b3ab", "#c3cbc5"]
DARK_FRAME = ["#1f2024", "#2b2b2e", "#353438", "#3f3e42", "#4f4f4f", "#595858", "#676161", "#757171", "#8d8b8b"]

SAFE_DOOR = """
5555555555555552
5444444444444421
54edddddddddda21
54dfccccccccfa21
54dccccccccccb21
54dccBBBBcccHb21
54dcBGHGFBccFb21
54dcBHGFEBccFb21
54dcBGFEDBccFb21
54dcBFEDCBccEb21
54dccBBBBcccCb21
54dccccccccccb21
54dfccccccccfa21
54baaaaaaaaaaa21
5222222222222221
2111111111111110
"""

COUNTER_FRONT = """
8888888888888885
8666666666666652
86aaaaaaaaaaaa52
86abFbbFbbFbba52
86abFbbFbbFbba52
86abEbbEbbEbba52
86abEbbEbbEbba52
86abEbbEbbEbba52
86abDbbDbbDbba52
86aaaaaaaaaaaa52
8655555555555552
86HGGGGGGGGGGD52
86GaaaaaaaaaaC52
86DCCCCCCCCCCB52
8555555555555552
5222222222222221
"""


def faced(art, frame, accent):
    """Index map with three ramps: digits for the frame, lower case for dark steel, upper case for the accent metal."""
    rows = [row for row in art.strip("\n").split("\n")]
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), [len(row) for row in rows]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c.isdigit():
                img.putpixel((x, y), rgb(frame[int(c)]))
            elif c.islower():
                img.putpixel((x, y), rgb(STEEL[ord(c) - ord("a")]))
            elif c.isupper():
                img.putpixel((x, y), rgb(accent[ord(c) - ord("A")]))
    return img


def plate(base, shade):
    return Image.new("RGBA", (16, 16), rgb(base[shade]))


def register_display():
    img = plate(STEEL, 3)
    green = ["#10261a", "#1c3f2a", "#2f6b45", "#58b877"]
    for y in range(3, 10):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (3, 9)
            img.putpixel((x, y), rgb(STEEL[(5 if y == 3 or x == 3 else 1)] if edge else green[1 if y in (4, 8) else 0]))
    for x, y in ((5, 5), (5, 6), (5, 7), (7, 5), (7, 7), (8, 5), (8, 6), (8, 7), (10, 5), (10, 6), (10, 7), (7, 6)):
        img.putpixel((x, y), rgb(green[3 if y < 7 else 2]))
    return img


def register_keys():
    img = plate(BRASS, 2)
    for y in range(3, 10):
        for x in range(2, 14):
            edge = x in (2, 13) or y in (3, 9)
            img.putpixel((x, y), rgb(BRASS[(5 if y == 3 or x == 2 else 1)] if edge else BRASS[3]))
    for ky in (4, 6, 8):
        for kx in (3, 5, 7, 9):
            img.putpixel((kx, ky), rgb(ANDESITE[7]))
            img.putpixel((kx + 1, ky), rgb(ANDESITE[4]))
    for ky in (4, 6, 8):
        img.putpixel((11, ky), rgb("#a02a2a" if ky == 8 else "#58b877"))
        img.putpixel((12, ky), rgb("#6a1a1a" if ky == 8 else "#2f6b45"))
    return img


def counter_tray():
    img = plate(STEEL, 2)
    for y in range(3, 13):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (3, 12)
            img.putpixel((x, y), rgb(STEEL[0 if edge else 2 + (x + y) % 2]))
    for x in range(5, 11):
        img.putpixel((x, 7), rgb(STEEL[0]))
        img.putpixel((x, 8), rgb(BRASS[6]))
    return img


def receipt():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paper = ["#8a8474", "#b9b39f", "#dcd7c4", "#f2eedf", "#ffffff"]
    for y in range(2, 14):
        for x in range(4, 12):
            jag = y == 13 and x % 2 == 0
            if jag:
                continue
            edge = x in (4, 11) or y in (2, 13)
            img.putpixel((x, y), rgb(paper[(1 if x + y > 14 else 2) if edge else 3]))
    for y, width in ((4, 5), (6, 4), (8, 5), (10, 3)):
        for x in range(6, 6 + width):
            img.putpixel((x, y), rgb(paper[0]))
    return img


def card(ramp, chip):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(4, 12):
        for x in range(2, 14):
            corner = (x in (2, 13)) and (y in (4, 11))
            if corner:
                continue
            edge = x in (2, 13) or y in (4, 11)
            shade = (2 if x + y < 15 else 0) if edge else (6 if y == 5 else 4 if y < 9 else 3)
            img.putpixel((x, y), rgb(ramp[shade]))
    if chip:
        for x in range(2, 14):
            img.putpixel((x, 6), rgb(IRON[0]))
        for x, y in ((4, 8), (5, 8), (4, 9), (5, 9)):
            img.putpixel((x, y), rgb(GOLD[5 if y == 8 else 3]))
    return img


def lying_coins(layers, width):
    """Rows of coins lying flat on each other: one face on top, then a lit rim and a shaded edge per coin."""
    rim = "27" + "6" * (width - 5) + "541"
    edge = "14" + "3" * (width - 5) + "210"
    rows = [
        "..." + "2" * (width - 6) + "...",
        ".27" + "8" * (width - 7) + "652.",
        "276" + "4" * (width - 6) + "541",
        "287" + "6" * (width - 6) + "541",
        edge,
    ]
    for _ in range(layers - 1):
        rows += [rim, edge]
    return rows + [".." + "0" * (width - 4) + ".."]


def coin_stack(ramp, piles):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for layers, width, ox, oy in piles:
        for dy, row in enumerate(lying_coins(layers, width)):
            for dx, c in enumerate(row):
                if c != "." and 0 <= ox + dx < 16 and 0 <= oy + dy < 16:
                    img.putpixel((ox + dx, oy + dy), rgb(ramp[int(c)]))
    return img


def pouch(trim, emblem):
    img = template(POUCH, LEATHER, trim)
    if emblem:
        for (x, y), shade in {(7, 9): 3, (8, 9): 4, (7, 10): 1, (8, 10): 3}.items():
            img.putpixel((x, y), rgb(trim[shade]))
    return img


def slot_icon(art):
    img = template(art, LEATHER, CORD)
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y))[3]:
                img.putpixel((x, y), (55, 55, 55, 120))
    return img


def storage_block():
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            lit = (x == edge or y == edge) and 15 - x != edge and 15 - y != edge
            if edge == 0:
                shade = 6 if lit else 2
            elif edge == 1:
                shade = 7 if lit else 3
            elif edge == 2:
                shade = 3 if lit else 6
            else:
                shade = 7 if (x + y) in (11, 12) else 6 if (x + y) % 5 == 0 else 5
            px[x, y] = rgb(SILVER[shade])
    return img


def raw_block(seed):
    rnd = random.Random(seed)
    points = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.random() < 0.18) for _ in range(12)]
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            ranked = sorted((((x + 0.5 - cx + 8) % 16 - 8) ** 2 + ((y + 0.5 - cy + 8) % 16 - 8) ** 2, i)
                            for i, (cx, cy, _) in enumerate(points))
            (d1, i), (d2, _) = ranked[0], ranked[1]
            cx, cy, rocky = points[i]
            lean = ((x + 0.5 - cx + 8) % 16 - 8) + ((y + 0.5 - cy + 8) % 16 - 8)
            gap = math.sqrt(d2) - math.sqrt(d1)
            shade = 1 if gap < 0.6 and lean > 0 else 3 if gap < 0.6 else 7 if lean < -2.2 else 6 if lean < -0.6 else 5 if lean < 1.4 else 4
            px[x, y] = rgb(ROCK[shade // 2] if rocky else SILVER[shade])
    return img


def ore_overlay():
    cells = {}
    for ox, oy, shape in ORE_SPOTS:
        for dy, row in enumerate(shape.split("/")):
            for dx, c in enumerate(row):
                if c != "." and ox + dx < 16 and oy + dy < 16:
                    cells[(ox + dx, oy + dy)] = c
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), c in cells.items():
        shaded = (x, y + 1) not in cells or (x + 1, y) not in cells
        lit = (x, y - 1) not in cells
        img.putpixel((x, y), rgb(SILVER[7 if c == "a" else 3 if shaded else 6 if lit else 5]))
    for (x, y) in cells:
        if (x, y + 1) not in cells and y + 1 < 16:
            img.putpixel((x, y + 1), rgb(ROCK[0], 150))
    return img


PAPER = ["#6f6a58", "#a39d88", "#cfc9b4", "#e9e4d2", "#f8f5e8", "#ffffff"]
PULP = ["#2f3a30", "#4a5a48", "#6b7d64", "#8fa083", "#b4c2a4", "#d6dfc6"]
KRAFT = ["#4a2f1c", "#6e4a2b", "#94683c", "#b5874f", "#cfa56a", "#e2c48e"]
WAX = ["#5e1414", "#8a1f1f", "#b83030", "#e0564f"]
RED_PAINT = ["#4a1014", "#6e161b", "#962127", "#b83030", "#d64a44", "#ee7a68"]
TEAL = ["#14303a", "#1f4a54", "#2f6b70", "#4c9490", "#86c2b0"]
GLASS = ["#3d5b6b", "#6a93a3", "#a0c8d0", "#cfeaea", "#f2ffff"]
INK_GLASS = ["#0b1512", "#14261f", "#1f3b30", "#356050", "#5c8f7a", "#a8d6c0"]
FEATHER = ["#5b6470", "#8c97a3", "#c4ccd4", "#eef2f5"]
FORGED_GOLD = ["#5f3006", "#80500e", "#9c6a18", "#bd8e22", "#cfa830", "#e2c858", "#ebdc78", "#f2e8a4", "#fbf6dc"]
FORGED_WAX = ["#351219", "#561a24", "#7c2630", "#a0383e", "#bf5656"]
# banknote inks: outline, border, shade, body, light, then the pale window behind the motif
NOTE_INKS = {
    "10": ["#1f3b2c", "#2f6044", "#4c8a58", "#86b878", "#c9e0a8", "#e6f0cc"],
    "50": ["#1f2c4f", "#2f4a7a", "#4a78a8", "#7fb0cc", "#c2e0e6", "#deefee"],
    "100": ["#45203f", "#6e2f58", "#a04a6c", "#cf8590", "#efc8bc", "#f7e4d8"],
}
NOTE_PIPS = {"10": (7, 8), "50": (5, 6, 9, 10), "100": (4, 5, 7, 8, 10, 11)}


def keyed(art, digits=None, lower=None, upper=None, extra=None, fill=None):
    """Index map with up to three ramps (digits, lower case, upper case) and single colours for other characters."""
    rows = art.strip("\n").split("\n")
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), [len(row) for row in rows]
    img = Image.new("RGBA", (16, 16), rgb(fill) if fill else (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == ".":
                continue
            if extra and c in extra:
                img.putpixel((x, y), rgb(extra[c]))
            elif c.isdigit():
                img.putpixel((x, y), rgb(digits[int(c)]))
            elif c.islower():
                img.putpixel((x, y), rgb(lower[ord(c) - ord("a")]))
            else:
                img.putpixel((x, y), rgb(upper[ord(c) - ord("A")]))
    return img


def dots(img, cells, color):
    for x, y in cells:
        img.putpixel((x, y), rgb(color))
    return img


def blend(hex_a, hex_b, share):
    a, b = rgb(hex_a), rgb(hex_b)
    return "#" + "".join(f"{round(a[i] + (b[i] - a[i]) * share):02x}" for i in range(3))


MINT_FRONT = """
8777777777777775
7555555555555552
5444444444444421
54dcc677776ccb21
54dc67aaaa53cb21
54dc7aGHHGa3cb21
54dc7aHGEFa3cb21
54dc6aHEGEa2cb21
54dc6aFEEDa2cb21
54dc53aaaa32cb21
54dcc332222ccb21
54dc66666665cb21
54dc5aaaaaa2cb21
54dc5aaFEaa2cb21
5222766666632221
2111111111111110
"""

MINT_BACK = """
8777777777777775
7555555555555552
5444444444444421
54dccccccccccb21
54dccGHHHHGccb21
54dcGHFEEEFGcb21
54dcHEaaaaDEcb21
54dcHEaaaaDEcb21
54dcGEaabaDDcb21
54dcGEabbbDDcb21
54dcFDDDDDDCcb21
54dccDCCCCCccb21
54dccccccccccb21
54baaaaaaaaaaa21
5222222222222221
2111111111111110
"""

MINT_TOP = """
5555555555555555
8777777777777775
7666666666666652
7654444444444542
76aaaaaaaaaaab42
76abbbbbbbbbbc42
76abccccccccdc42
76abc333333cdc42
76abc3aaaa5cdc42
76abc3aaaa5cdc42
76abc555555cdc42
76abccccccccdc42
76abdddddddddc42
76bccccccccccc42
7544444444444442
5222222222222221
"""

PRESS_TOP = """
5555555555555555
5555555555555555
5555555555555555
5555555555555555
5555555555555555
5555555555555555
5555555555555555
8777777777777775
7655555555555542
7653aaaaaaaa5542
7653aaaaaaaa6542
7655666666665542
5222222222222221
5555555555555555
5555555555555555
5555555555555555
"""

PRESS_BED = """
cccccccccccccccc
ccbaaaaaaaaaabcc
ccbaaaaaaaaaabcc
cc6c!!!!!!!!c2cc
cc6c!++++++!c2cc
cc6c!+*!!*+!c2cc
cc6c!+*!!*+!c2cc
cc6c!++++++!c2cc
cc6c!!!!!!!!c2cc
cc6cccccccccc2cc
cc6cccccccccc2cc
cc6cccccccccc2cc
cc6cccccccccc2cc
cc6cccccccccc2cc
cc5222222222221c
cccccccccccccccc
"""

COIN_SLOT = """
4444444444444444
4444444444444444
4444444444444444
4444777777764444
4444757777524444
4444756aa3524444
4444756aa3524444
4444756aa3524444
4444756ab3524444
4444756222524444
444475aaaa224444
4444776666324444
4444522222214444
4444444444444444
4444444444444444
4444444444444444
"""

MAILBOX_FRONT = """
3333333333333333
3333333333333333
3333333333333333
3333333333333333
3335444444442333
3335333333331333
33353HGGGGF31333
33353EaaaaC31333
3335333333331333
3335322222231333
333532!!!!231333
333532;;;;231333
3335323333131333
333532333F131333
3335311111131333
3332111111110333
"""

POST_FRONT = """
HGGGGGGGGGGGGGGF
DCCCCCCCCCCCCCCB
7666666666666653
76aaa-aaaa-aaa53
76b!!-b!!b-bb!53
76++++++++++++53
76aaa-aaaa-aaa53
76!!b-bbbb-b!!53
++++++++++++++++
================
76aaaaaaaaaaaa53
76bcc;!!!!;ccb53
76bcc!;!!;!ccb53
76bcc!!**!!ccb53
76bcc;;;;;;ccb53
5333333333333331
"""

TUBE_GLASS = """
CCCCCCCCCCCCCCCC
CCCCCCCCCCCCCCCC
CCC7666666663CCC
CCC6DC5665CB2CCC
CCC6DC*++*CB2CCC
CCC6CC*+**CB2CCC
CCC6CC*+**CB2CCC
CCC6CC*++*BB2CCC
CCC6CC3553BB2CCC
CCC5222222221CCC
CCCCCCCCCCCCCCCC
CCCCCCCCCCCCCCCC
CCCCCCCCCCCCCCCC
CCCCCCCCCCCCCCCC
CCCCCCCCCCCCCCCC
CCCCCCCCCCCCCCCC
"""

TUBE_TOP = """
4444444444444444
4444444444444444
4487777777777544
4476555555554244
4475222222224244
44752aaaaaa64244
44752abbbbb64244
44752abbbbb64244
44752abbbbb64244
44752abbbbb64244
44752abbbbb64244
4475666666664244
4475444444444244
4452222222222144
4444444444444444
4444444444444444
"""

TUBE_OPENING = """
4444444444444444
4444444444444444
4444444444444444
4444444444444444
4444444444444444
4444476666544444
444446aaaa344444
444446abbb344444
444446abbb344444
444446abbb244444
4444453222144444
4444444444444444
4444444444444444
4444444444444444
4444444444444444
4444444444444444
"""

TUBE_JOINT = ["877775", "765542", "753242", "752642", "754442", "522221"]


def hex_of(c):
    return GLASS[ord(c) - ord("A")] if c.isalpha() else BRASS[int(c)]


def tube_sheet():
    """Centre: the joint plate. Around it the four arm faces, each running from the joint to a flange at the border."""
    img = Image.new("RGBA", (16, 16), rgb(BRASS[4]))
    across = "6DECB2"
    flange = "766542"
    for i in range(6):
        for j in range(6):
            img.putpixel((5 + j, 5 + i), rgb(hex_of(TUBE_JOINT[i][j])))
        for along in range(5):
            c = rgb(hex_of((flange if along == 0 else across)[i]))
            img.putpixel((along, 5 + i), c)
            img.putpixel((15 - along, 5 + i), c)
            img.putpixel((5 + i, along), c)
            img.putpixel((5 + i, 15 - along), c)
    return img


def press_roller():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            cap = x in (2, 13)
            img.putpixel((x, y), rgb((BRASS[5 if y % 2 else 2]) if cap else INK_GLASS[3 if y % 2 else 1]))
    return img


def mailbox_side():
    rows = [3, 4, 4, 1, 4, 3, 3, 3, 3, 2, 3, 3, 3, 3, 2, 1]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), rgb(RED_PAINT[rows[y]]))
    return img


def mailbox_top():
    img = Image.new("RGBA", (16, 16), rgb(RED_PAINT[3]))
    for (x1, z1, x2, z2) in ((2, 3, 13, 12), (4, 5, 11, 10)):
        for z in range(z1, z2 + 1):
            for x in range(x1, x2 + 1):
                lit = x == x1 or z == z1
                dark = x == x2 or z == z2
                img.putpixel((x, z), rgb(RED_PAINT[2 if dark else 5 if lit else 4]))
    return img


PULP_BLOB = """
................
................
................
................
.....11111......
...1134443211...
..134554433321..
.13454433543321.
.13443354333221.
.12335433322210.
.0123332232210..
..01222222110...
...00111100.....
................
................
................
"""

INK_BOTTLE = """
................
................
......bccb......
......bdcb......
......1441......
.....133331.....
....12344321....
....13522221....
....1CDDDDC0....
....1DEEEED0....
....1CDDDDB0....
....13222210....
....12222110....
.....000000.....
................
................
"""

NOTE_PLATE = """
................
................
..222222222222..
..2777777777761.
..2755555555541.
..2752222222541.
..2752555552541.
..2752555552541.
..2752555552541.
..2752222222541.
..2755555555541.
..2644444444431.
..1333333333320.
...0000000000...
................
................
"""

NOTE = """
................
................
................
.22222222222221.
.24455555555441.
.24455555555441.
.24455555555441.
.24455555555441.
.24455555555441.
.24455555555441.
.24455555555441.
.24455555555441.
.21111111111110.
................
................
................
"""

VERIFIER = """
................
................
...2222222222...
..277777777761..
..27a555555a41..
..2755bbbb5541..
..275bDEEDb541..
..275bEDCCb541..
..275bDCCBb541..
..275bCCBBb541..
..2755bbbb5541..
..27a555555a41..
..264444444431..
..133333333320..
...0000000000...
................
"""

MINT_LINK = """
................
..ff............
.f..e...........
.e..d222........
..ed27762.......
...276.761......
...27...61......
...266.651......
....2555761.....
.....1112761....
.........2761...
..........2761..
.........25651..
..........1251..
...........00...
................
"""

CHECKBOOK = """
................
................
................
..11111111111...
.1344444444431..
.13333333333321.
.1333DDDDD33321.
.1333DBBBD3EE21.
.1333DDDDD3EC21.
.13322222222221.
.12222222222210.
.1DEEEEEEEEEEC0.
.0CCCCCCCCCCCB0.
..000000000000..
................
................
"""

CHECK = """
................
................
................
................
................
.22222222222221.
.2ccc2cccccccc1.
.24441444444441.
.24442411111441.
.24441444444441.
.24442411144441.
.21111111111110.
................
................
................
................
"""

SEALED_LETTER = """
................
................
................
................
.22222222222221.
.21444444444121.
.24144444441421.
.24414bccb14421.
.2444bcddcb4421.
.2444abccba4421.
.24444aaaa44421.
.23333333333321.
.11111111111110.
................
................
................
"""

OPENED_LETTER = """
................
................
....22222222....
....25555551....
....25111551....
....25555551....
...1251111512...
..132555555131..
.12222222222221.
.24144444441421.
.24414444414421.
.24441444144421.
.24444111444421.
.23333333333321.
.11111111111110.
................
"""


def security_paper():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(1, 15):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (1, 14)
            shade = (2 if x == 3 or y == 1 else 1) if edge else 5 if y == 2 or x == 4 else 4
            img.putpixel((x, y), rgb(PAPER[shade]))
    for y in range(2, 14):
        if y % 3 != 1:
            img.putpixel((6, y), rgb(NOTE_INKS["10"][2]))
        if y % 3 != 0:
            img.putpixel((10, y), rgb(NOTE_INKS["50"][2]))
    return img


def note_plate(value):
    img = template(NOTE_PLATE, BRASS)
    xs = {"10": (8,), "50": (7, 9), "100": (6, 8, 10)}[value]
    return dots(img, [(x, y) for x in xs for y in (6, 7, 8)], NOTE_INKS[value][1])


def note(value, finished):
    ink = NOTE_INKS[value]
    ramp = ink if finished else [blend(c, PAPER[3], 0.55) for c in ink[:5]] + [blend(ink[5], PAPER[4], 0.6)]
    img = template(NOTE, ramp)
    dots(img, [(2, y) for y in NOTE_PIPS[value]] + [(13, y) for y in NOTE_PIPS[value] if not finished], ramp[2])
    if finished:
        dots(img, ((12, 9), (13, 10)), WAX[2])
        dots(img, ((13, 9),), WAX[3])
        dots(img, ((12, 10),), WAX[1])
    return img


def check(state):
    img = keyed(CHECK, digits=PAPER, lower=TEAL)
    ink = NOTE_INKS["50"][1]
    if state != "blank":
        dots(img, ((7, 8), (8, 8), (10, 8), (11, 8)), ink)
        dots(img, ((7, 10), (8, 9), (9, 10), (10, 10), (11, 9)), ink)
    if state == "bounced":
        for x in range(3, 13):
            y = 10 - (x - 3) // 2
            dots(img, ((x, y), (x, y - 1)), WAX[2])
    return img


def letter_paper():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 15):
        for x in range(2, 11):
            edge = x in (2, 10) or y in (2, 14)
            img.putpixel((x, y), rgb(PAPER[(2 if x == 2 or y == 2 else 1) if edge else 4]))
    for y in (5, 7, 9, 11):
        dots(img, [(x, y) for x in range(4, 8 if y == 11 else 9)], "#7f9cc0")
    spine = ((13, 2), (12, 3), (12, 4), (11, 5), (11, 6), (10, 7), (10, 8))
    for x, y in spine:
        dots(img, ((x - 1, y),), FEATHER[2])
        dots(img, ((x + 1, y),), FEATHER[1])
        dots(img, ((x + 2, y),), FEATHER[0])
        dots(img, ((x, y),), FEATHER[3])
    dots(img, ((13, 1), (14, 1)), FEATHER[1])
    dots(img, ((9, 9), (9, 10)), WOOD[3])
    dots(img, ((8, 11), (8, 12)), NOTE_INKS["50"][0])
    return img


def parcel(x0, y0, w, h, label):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    top = 2 if h < 8 else 3
    mid = x0 + w // 2
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            edge = x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)
            if edge:
                shade = 1 if (x == x0 or y == y0) and y < y0 + h - 1 and x < x0 + w - 1 else 0
            elif y < y0 + top:
                shade = 5 if y == y0 + 1 else 4
            else:
                shade = 4 if y == y0 + top else 2 if x == x0 + w - 2 else 3
            img.putpixel((x, y), rgb(KRAFT[shade]))
    band = y0 + top + (h - top) // 2
    for y in range(y0 + 1, y0 + h - 1):
        img.putpixel((mid, y), rgb(PAPER[5 if y < y0 + top else 3]))
    for x in range(x0 + 1, x0 + w - 1):
        img.putpixel((x, band), rgb(PAPER[1 if x == mid else 3]))
    dots(img, ((mid - 1, y0 - 1), (mid + 1, y0 - 1)), PAPER[3])
    dots(img, ((mid, y0),), PAPER[1])
    if label:
        lx, ly = x0 + 2, band + 1
        dots(img, ((lx, ly), (lx + 1, ly)), PAPER[4])
        if ly + 1 < y0 + h - 1:
            dots(img, ((lx, ly + 1), (lx + 1, ly + 1)), PAPER[2])
    if label > 1:
        dots(img, ((x0 + w - 4, y0 + top + 2), (x0 + w - 3, y0 + top + 2)), WAX[2])
        dots(img, ((x0 + w - 4, y0 + top + 3), (x0 + w - 3, y0 + top + 3)), WAX[1])
    return img


def postage_stamp():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 14):
        for x in range(3, 13):
            rim = x in (3, 12) or y in (2, 13)
            if rim and (x + y) % 2 == 0:
                continue
            inner = 5 <= x <= 10 and 4 <= y <= 11
            if inner:
                shade = WAX[3 if y == 4 or x == 5 else 1 if y == 11 or x == 10 else 2]
            else:
                shade = PAPER[2 if rim else 4]
            img.putpixel((x, y), rgb(shade))
    dots(img, ((7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)), PAPER[4])
    dots(img, ((7, 7), (8, 8)), GOLD[5])
    return img


def note_motif(shape):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(shape.split("/")):
        for x, c in enumerate(row):
            if c == "#":
                img.putpixel((5 + x, 5 + y), rgb("#1b2233", 190))
    return img


def build_money_and_post():
    paper = {"!": PAPER[4], ";": PAPER[1]}
    return {
        "block/mint_office_front": faced(MINT_FRONT, BRASS, GOLD),
        "block/mint_office_back": faced(MINT_BACK, BRASS, ANDESITE),
        "block/mint_office_top": faced(MINT_TOP, BRASS, BRASS),
        "block/printing_press_top": faced(PRESS_TOP, BRASS, BRASS),
        "block/printing_press_bed": keyed(PRESS_BED, BRASS, STEEL, extra={**paper, "+": NOTE_INKS["10"][2],
                                                                        "*": NOTE_INKS["10"][4]}),
        "block/printing_press_roller": press_roller(),
        "block/coin_slot_front": faced(COIN_SLOT, BRASS, BRASS),
        "block/mailbox_front": keyed(MAILBOX_FRONT, RED_PAINT, STEEL, BRASS, paper),
        "block/mailbox_side": mailbox_side(),
        "block/mailbox_top": mailbox_top(),
        "block/post_office_front": keyed(POST_FRONT, ANDESITE, STEEL, BRASS,
                                         {**paper, "*": WAX[2], "+": WOOD[3], "=": WOOD[2], "-": WOOD[1]}),
        "block/tube_station_glass": keyed(TUBE_GLASS, BRASS, STEEL, GLASS, {"*": WAX[1], "+": WAX[3]}),
        "block/tube_station_top": faced(TUBE_TOP, BRASS, BRASS),
        "block/pneumatic_tube": tube_sheet(),
        "block/pneumatic_tube_opening": faced(TUBE_OPENING, BRASS, BRASS),
        "item/security_pulp": template(PULP_BLOB, PULP),
        "item/security_paper": security_paper(),
        "item/printing_ink": keyed(INK_BOTTLE, INK_GLASS, WOOD, PAPER),
        **{f"item/note_plate_{value}": note_plate(value) for value in NOTE_INKS},
        **{f"item/raw_note_{value}": note(value, False) for value in NOTE_INKS},
        **{f"item/note_{value}": note(value, True) for value in NOTE_INKS},
        "item/forged_seal_stamp": template(STAMP, FORGED_GOLD, FORGED_WAX),
        "item/verifier_upgrade": keyed(VERIFIER, BRASS, STEEL, GLASS),
        "item/mint_link": template(MINT_LINK, BRASS, IRON),
        "item/checkbook": keyed(CHECKBOOK, TEAL, upper=PAPER[:3] + BRASS[4:6]),
        "item/check": check("blank"),
        "item/check_signed": check("signed"),
        "item/check_bounced": check("bounced"),
        "item/letter_paper": letter_paper(),
        "item/sealed_letter": template(SEALED_LETTER, PAPER, WAX),
        "item/opened_letter": template(OPENED_LETTER, PAPER, WAX),
        "item/small_parcel": parcel(5, 8, 7, 6, 0),
        "item/medium_parcel": parcel(3, 5, 9, 9, 1),
        "item/large_parcel": parcel(1, 2, 13, 12, 2),
        "item/postage_stamp": postage_stamp(),
        **{f"item/note_motif/{name}": note_motif(shape) for name, shape in MOTIFS.items()},
    }


def build():
    return {
        "item/silver_ingot": template(INGOT),
        "item/silver_nugget": template(NUGGET),
        "item/silver_sheet": template(SHEET),
        "item/raw_silver": template(RAW_SILVER),
        "block/silver_block": storage_block(),
        "block/raw_silver_block": raw_block(11),
        "block/silver_ore_overlay": ore_overlay(),
        "item/small_wallet": pouch(CORD, False),
        "item/wallet": pouch(BRASS[2:7], True),
        "item/large_wallet": pouch(GOLD[2:7], True),
        "slot/empty_wallet_slot": slot_icon(POUCH),
        "item/punch_stamp": template(STAMP, IRON, WOOD),
        "item/motif_stamp": template(STAMP, BRASS, WOOD),
        "item/seal_stamp": template(STAMP, GOLD, ["#3a0f12", "#5e161b", "#8a2026", "#b52e33", "#d64a4a"]),
        "item/loupe": template(LOUPE, BRASS, WOOD),
        "gui/bank": panel(222, (), 140, (lambda px, slot: slot(177, 1),)),
        "block/small_safe_door": faced(SAFE_DOOR, ANDESITE, IRON),
        "block/safe_door": faced(SAFE_DOOR, BRASS, BRASS),
        "block/large_safe_door": faced(SAFE_DOOR, DARK_FRAME, GOLD),
        "block/bank_counter_front": faced(COUNTER_FRONT, BRASS, BRASS),
        "block/cash_register_display": register_display(),
        "block/cash_register_keys": register_keys(),
        "block/money_counter_tray": counter_tray(),
        "item/colony_certificate": certificate(),
        "item/receipt": receipt(),
        "item/invoice_form": invoice(False),
        "item/invoice": invoice(True),
        "item/blank_card": card(IRON, False),
        "item/bank_card": card(BRASS, True),
        **{f"item/{name}": template(COIN, ramp) for name, ramp in COINS.items()},
        **{f"item/{name}_blank": template(BLANK, ramp) for name, ramp in COINS.items()},
        **{f"item/{name}_stack": coin_stack(ramp, [(3, 10, 3, 3)]) for name, ramp in COINS.items()},
        **{f"item/{name}_pile": coin_stack(ramp, [(5, 8, 1, 1), (3, 8, 7, 5)]) for name, ramp in COINS.items()},
        **{f"item/motif/{name}": motif_overlay(shape) for name, shape in MOTIFS.items()},
        **build_money_and_post(),
    }


def preview(textures, target, vanilla_dir):
    scale, pad = 10, 12
    shown = {name: img for name, img in textures.items() if img.size == (16, 16)}
    if vanilla_dir:
        overlay = shown.pop("block/silver_ore_overlay")
        for base in ("stone", "deepslate"):
            tile = Image.open(Path(vanilla_dir) / f"{base}.png").convert("RGBA")
            tile.alpha_composite(overlay)
            shown[f"block/{'deepslate_' if base == 'deepslate' else ''}silver_ore"] = tile
    names = sorted(shown, reverse=True)
    cell = 16 * scale + pad
    sheet_img = Image.new("RGBA", (len(names) * cell + pad, cell + pad), (198, 198, 198, 255))
    for i, name in enumerate(names):
        sheet_img.alpha_composite(shown[name].resize((16 * scale, 16 * scale), Image.NEAREST), (pad + i * cell, pad))
    sheet_img.save(target)
    print(" | ".join(names))


def main():
    textures = build()
    if len(sys.argv) > 1 and sys.argv[1] == "--preview":
        preview(textures, sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else None)
        return
    for name, img in textures.items():
        path = TEXTURES / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        img.save(path)


if __name__ == "__main__":
    main()
