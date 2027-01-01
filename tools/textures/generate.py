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


def machine_face(kind):
    rnd = random.Random(kind)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            lit = (x == edge or y == edge) and 15 - x != edge and 15 - y != edge
            if edge == 0:
                px[x, y] = rgb(IRON[4 if lit else 1])
            elif edge == 1:
                px[x, y] = rgb(IRON[5 if lit else 2])
            else:
                px[x, y] = rgb(IRON[3 if rnd.random() < 0.82 else 4])
    if kind == "side":
        for y in range(6, 10):
            for x in range(16):
                px[x, y] = rgb(BRASS[{6: 6, 7: 5, 8: 4, 9: 2}[y]])
        for x in (2, 13):
            for y in (7, 8):
                px[x, y] = rgb(BRASS[1])
    elif kind == "top":
        for y in range(3, 13):
            for x in range(3, 13):
                d = (x - 7.5) ** 2 + (y - 7.5) ** 2
                if d <= 25:
                    px[x, y] = rgb(BRASS[2 if d > 16 and x + y < 15 else 6 if d > 16 else 3 if d > 9 else 4])
    else:
        for y in range(5, 11):
            for x in range(5, 11):
                px[x, y] = rgb(IRON[0 if 6 <= x <= 9 and 6 <= y <= 9 else 2])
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


def press_arrows(px, slot):
    for origin, colour in (((76, 44), (139, 139, 139, 255)), ((176, 0), (255, 255, 255, 255))):
        for x in range(24):
            for y in range(17):
                if (x < 15 and 6 <= y <= 10) or (x >= 15 and abs(y - 8) <= 23 - x):
                    px[origin[0] + x, origin[1] + y] = colour


def press_gui():
    return panel(166, ((80, 17), (44, 44), (116, 44)), 84, (press_arrows,))


def counter_face(kind):
    rnd = random.Random("counter" + kind)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            plank = 2 + (1 if (y // 4 + x // 8) % 2 else 0) - (1 if y % 4 == 3 else 0)
            px[x, y] = rgb(WOOD[max(0, min(4, plank + (1 if rnd.random() < 0.12 else 0)))])
    if kind == "side":
        for x in range(16):
            for y, shade in ((0, 6), (1, 5), (2, 3), (3, 1)):
                px[x, y] = rgb(BRASS[shade])
        for y in range(6, 12):
            for x in range(4, 12):
                edge = x in (4, 11) or y in (6, 11)
                px[x, y] = rgb(BRASS[2]) if edge else rgb(IRON[1 if (x + y) % 2 else 0])
    elif kind == "top":
        for y in range(16):
            for x in range(16):
                edge = min(x, y, 15 - x, 15 - y)
                if edge < 2:
                    px[x, y] = rgb(BRASS[(5 if x == edge or y == edge else 2) if edge == 0 else 4])
        for x in range(5, 11):
            px[x, 7] = rgb(IRON[0])
            px[x, 8] = rgb(BRASS[6])
    return img


def device_face(kind):
    img = machine_face("bottom" if kind.endswith("top") else "plain" + kind)
    px = img.load()
    for y in range(2, 14):
        for x in range(2, 14):
            px[x, y] = rgb(IRON[3])
    if kind == "register_side":
        for y in range(3, 7):
            for x in range(3, 13):
                px[x, y] = rgb(["#1d2b22", "#2f4a38", "#4d7a5a"][1 if y in (3, 6) or x in (3, 12) else 2 if (x + y) % 3 == 0 else 0])
        for y in (9, 11):
            for x in (4, 7, 10):
                px[x, y] = rgb(BRASS[5])
                px[x + 1, y] = rgb(BRASS[3])
    elif kind == "register_top":
        for y in range(4, 12):
            for x in range(3, 13):
                px[x, y] = rgb(BRASS[2 if x in (3, 12) or y in (4, 11) else 4 + (x + y) % 2])
    elif kind == "counter_side":
        for y in range(5, 11):
            for x in range(4, 12):
                d = (x - 7.5) ** 2 + (y - 7.5) ** 2
                if d <= 9:
                    px[x, y] = rgb(BRASS[2 if d > 5 else 6 if x + y < 15 else 4])
    else:
        for x in range(4, 12):
            px[x, 7] = rgb(IRON[0])
            px[x, 8] = rgb(BRASS[5])
    return img


def safe_face(trim, door):
    img = machine_face("plainsafe")
    px = img.load()
    if door:
        for y in range(2, 14):
            for x in range(2, 14):
                edge = x in (2, 13) or y in (2, 13)
                px[x, y] = rgb(IRON[1] if edge else IRON[3 if (x + y) % 7 else 4])
        for y in range(5, 11):
            for x in range(5, 11):
                d = (x - 7.5) ** 2 + (y - 7.5) ** 2
                if d <= 8:
                    px[x, y] = rgb(trim[1 if d > 5 else 6 if x + y < 15 else 4])
        for y in (4, 11):
            px[12, y] = rgb(trim[5])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px[x, y] = rgb(trim[5])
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
        "block/minting_press_side": machine_face("side"),
        "block/minting_press_top": machine_face("top"),
        "block/minting_press_bottom": machine_face("bottom"),
        "gui/minting_press": press_gui(),
        "gui/bank": panel(222, (), 140, (lambda px, slot: slot(177, 1),)),
        "block/bank_counter_side": counter_face("side"),
        "block/bank_counter_top": counter_face("top"),
        "block/bank_counter_bottom": counter_face("bottom"),
        "item/receipt": receipt(),
        "item/invoice_form": invoice(False),
        "item/invoice": invoice(True),
        "block/small_safe_side": safe_face(IRON, True),
        "block/safe_side": safe_face(BRASS, True),
        "block/large_safe_side": safe_face(GOLD, True),
        "block/safe_top": safe_face(IRON, False),
        "block/cash_register_side": device_face("register_side"),
        "block/cash_register_top": device_face("register_top"),
        "block/money_counter_side": device_face("counter_side"),
        "block/money_counter_top": device_face("counter_top"),
        "item/blank_card": card(IRON, False),
        "item/bank_card": card(BRASS, True),
        **{f"item/{name}": template(COIN, ramp) for name, ramp in COINS.items()},
        **{f"item/{name}_blank": template(BLANK, ramp) for name, ramp in COINS.items()},
        **{f"item/{name}_stack": coin_stack(ramp, [(3, 10, 3, 3)]) for name, ramp in COINS.items()},
        **{f"item/{name}_pile": coin_stack(ramp, [(5, 8, 1, 1), (3, 8, 7, 5)]) for name, ramp in COINS.items()},
        **{f"item/motif/{name}": motif_overlay(shape) for name, shape in MOTIFS.items()},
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
