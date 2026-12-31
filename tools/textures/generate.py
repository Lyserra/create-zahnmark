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

ORE_SPOTS = [(1, 1, "abbb/.bbb"), (8, 1, "abb"), (12, 2, ".abb/abbb"), (5, 4, "abb/.bb"), (0, 6, "ab"),
             (9, 6, "abbb./.bbbb"), (3, 8, "abbb/.bb."), (13, 9, "abb/.bb"), (7, 10, "ab"), (1, 11, ".ab/abbb"),
             (9, 12, "abbb/.bbb"), (5, 14, "abb"), (14, 14, "ab")]


def template(art):
    rows = art.strip().splitlines()
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c.isdigit():
                img.putpixel((x, y), rgb(SILVER[int(c)]))
            elif c != ".":
                img.putpixel((x, y), rgb(ROCK[ord(c) - ord("a")]))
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
    }


def preview(textures, target, vanilla_dir):
    scale, pad = 10, 12
    shown = dict(textures)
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
