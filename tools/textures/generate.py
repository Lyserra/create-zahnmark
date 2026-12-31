#!/usr/bin/env python3
"""Generates all 16x16 textures of the mod. Usage: generate.py [--preview OUT.png [VANILLA_BLOCK_DIR]]"""
import random
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "src/main/resources/assets/zahnmark/textures"

# ramps: outline, shadow, dark, mid, light, highlight
METALS = {
    "tin": ["#2c3a40", "#4d6168", "#748a8d", "#9db1ae", "#c5d5cc", "#edf5e8"],
    "silver": ["#3d3f5c", "#666a92", "#9096bb", "#b9c0dc", "#dde3f3", "#ffffff"],
    "bronze": ["#43230f", "#74431a", "#a56627", "#cc8d3a", "#e7b75c", "#fbe497"],
}
RAW = {
    "tin": ["#27343a", "#42555c", "#62797d", "#879c9a", "#afc2ba", "#d9e6da"],
    "silver": ["#35364f", "#565a7d", "#7d83a6", "#a6adca", "#cfd6ea", "#f6f8ff"],
}

INGOT = """
................
................
................
................
................
....00000000000.
...0555555544410
..05555444444110
.055444444443110
0333333333332110
0322222222222100
022222222222100.
0000000000000...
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
......0000......
.....055540.....
....05544430....
....05443320....
....04332210....
.....0221100....
......0000......
................
................
................
"""

RAW_CHUNK = """
................
................
......0000......
....00554400....
...0554443300...
..055444332210..
..0544332221100.
.054433202112210
.04433205542110.
.04332054432210.
.0322104332110..
..021103221100..
..00110021100...
....00.0000.....
................
................
"""

SHEET = """
................
................
................
.......00.......
.....005500.....
...0055444400...
.00554444443300.
0554444444333320
0244444433333210
.00224433332210.
...00223322100..
.....0022100....
.......0000.....
................
................
................
"""

TIN_ORE = [(3, 2, "aab/.bb"), (10, 3, ".ab/abb/.b."), (6, 7, "aab/abb/.bb"), (12, 9, "ab/bb"),
           (2, 10, ".a/ab/bb"), (8, 12, "aab./.bbb"), (13, 13, "a/b"), (1, 5, "a")]
SILVER_ORE = [(2, 2, ".a./abb/.b."), (8, 2, "ab"), (12, 4, ".a/ab/.b"), (5, 6, "a..../bab../.bbab/...b."),
              (11, 9, "ab./.bb"), (3, 11, "ab/b."), (7, 12, ".a./abb"), (13, 13, "ab")]


def rgb(hex_color):
    return tuple(int(hex_color[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def from_template(template, ramp):
    rows = template.strip().splitlines()
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), rgb(ramp[int(c)]))
    return img


def storage_block(ramp):
    img = Image.new("RGBA", (16, 16), rgb(ramp[3]))
    px = img.load()
    for i in range(16):
        px[i, 0] = px[0, i] = rgb(ramp[5])
        px[i, 15] = px[15, i] = rgb(ramp[1])
    for i in range(1, 15):
        px[i, 1] = px[1, i] = rgb(ramp[4])
        px[i, 14] = px[14, i] = rgb(ramp[2])
    for i in range(3, 13):
        px[i, 3] = px[3, i] = rgb(ramp[2])
        px[i, 12] = px[12, i] = rgb(ramp[5])
    for y in range(4, 12):
        for x in range(4, 12):
            px[x, y] = rgb(ramp[4] if x + y < 13 else ramp[3] if x + y < 18 else ramp[2])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px[x, y] = rgb(ramp[1])
    px[0, 15] = px[15, 0] = rgb(ramp[3])
    return img


def raw_block(ramp, seed):
    rnd = random.Random(seed)
    points = [(rnd.uniform(0, 16), rnd.uniform(0, 16)) for _ in range(11)]

    def nearest(x, y):
        best = []
        for i, (cx, cy) in enumerate(points):
            dx = (x - cx + 8) % 16 - 8
            dy = (y - cy + 8) % 16 - 8
            best.append((dx * dx + dy * dy, i, dx, dy))
        best.sort()
        return best[0], best[1]

    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            (d1, i, dx, dy), (d2, _, _, _) = nearest(x + 0.5, y + 0.5)
            if d2 ** 0.5 - d1 ** 0.5 < 0.7:
                shade = 1 if dx + dy > 0 else 2
            else:
                lean = dx + dy
                shade = 5 if lean < -2.6 else 4 if lean < -0.8 else 3 if lean < 1.2 else 2
                if i % 3 == 0 and shade < 5:
                    shade -= 1
            px[x, y] = rgb(ramp[max(shade, 1)])
    return img


def ore_overlay(ramp, blobs):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    cells = {}
    for ox, oy, shape in blobs:
        for dy, row in enumerate(shape.split("/")):
            for dx, c in enumerate(row):
                if c != ".":
                    cells[(ox + dx, oy + dy)] = c
    for (x, y), c in cells.items():
        lit = (x, y - 1) not in cells
        px[x, y] = rgb(ramp[5] if c == "a" and lit else ramp[4] if c == "a" or lit else ramp[2])
    for (x, y) in cells:
        for nx, ny, alpha in ((x, y + 1, 200), (x + 1, y, 120)):
            if (nx, ny) not in cells and nx < 16 and ny < 16 and px[nx, ny][3] < alpha:
                px[nx, ny] = rgb(ramp[0])[:3] + (alpha,)
    return img


def build():
    out = {}
    for metal, ramp in METALS.items():
        out[f"item/{metal}_ingot"] = from_template(INGOT, ramp)
        out[f"item/{metal}_nugget"] = from_template(NUGGET, ramp)
        out[f"item/{metal}_sheet"] = from_template(SHEET, ramp)
        out[f"block/{metal}_block"] = storage_block(ramp)
    for i, (metal, ramp) in enumerate(RAW.items()):
        out[f"item/raw_{metal}"] = from_template(RAW_CHUNK, ramp)
        out[f"block/raw_{metal}_block"] = raw_block(ramp, 7 + i)
    out["block/tin_ore_overlay"] = ore_overlay(METALS["tin"], TIN_ORE)
    out["block/silver_ore_overlay"] = ore_overlay(METALS["silver"], SILVER_ORE)
    return out


def preview(textures, target, vanilla_dir):
    scale, pad, cols = 8, 12, 6
    shown = dict(textures)
    if vanilla_dir:
        for metal in RAW:
            overlay = shown.pop(f"block/{metal}_ore_overlay")
            for base in ("stone", "deepslate"):
                tile = Image.open(Path(vanilla_dir) / f"{base}.png").convert("RGBA")
                tile.alpha_composite(overlay)
                shown[f"block/{'deepslate_' if base == 'deepslate' else ''}{metal}_ore"] = tile
    names = sorted(shown)
    cell = 16 * scale + pad
    sheet = Image.new("RGBA", (cols * cell + pad, -(-len(names) // cols) * cell + pad), (198, 198, 198, 255))
    for i, name in enumerate(names):
        tile = shown[name].resize((16 * scale, 16 * scale), Image.NEAREST)
        sheet.alpha_composite(tile, (pad + (i % cols) * cell, pad + (i // cols) * cell))
    sheet.save(target)
    print("\n".join(f"{i // cols + 1}/{i % cols + 1} {n}" for i, n in enumerate(names)))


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
