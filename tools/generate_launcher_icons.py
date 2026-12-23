#!/usr/bin/env python3
"""Generate every Why1Time launcher icon from the master logo.png.

logo.png in the repository root is the single source of truth.
All ic_launcher assets, the round variants and the adaptive-icon layers are
derived from it. Run from the repository root:

    python tools/generate_launcher_icons.py
"""
from pathlib import Path
import shutil

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
MASTER = ROOT / "logo.png"
RES = ROOT / "app" / "src" / "main" / "res"

DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
ADAPTIVE_CANVAS = 432  # 108 dp at xxxhdpi
ADAPTIVE_GLASS = 212   # glass square inside the 66 dp safe-zone circle

ADAPTIVE_XML = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
"""

COLORS_XML = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#FF000000</color>
</resources>
"""


def glass_box(img):
    rgb = img.convert("RGB")
    w, h = rgb.size
    px = rgb.load()
    min_x, min_y, max_x, max_y = w, h, -1, -1
    for y in range(h):
        for x in range(w):
            r, g, b = px[x, y]
            if r + g + b > 45:
                if x < min_x:
                    min_x = x
                if y < min_y:
                    min_y = y
                if x > max_x:
                    max_x = x
                if y > max_y:
                    max_y = y
    if max_x < 0:
        raise SystemExit("logo.png has no visible content")
    return (min_x, min_y, max_x + 1, max_y + 1)


def round_icon(img, size):
    big = size * 4
    resized = img.resize((big, big), Image.LANCZOS)
    mask = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, big - 1, big - 1), fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)
    flat = resized.resize((size, size), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(flat, (0, 0), mask)
    return out


def main():
    master = Image.open(MASTER).convert("RGBA")
    if master.size != (1024, 1024):
        print(f"warning: logo.png is {master.size}, expected 1024x1024")

    for density, size in DENSITIES.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        master.resize((size, size), Image.LANCZOS).save(
            folder / "ic_launcher.png", optimize=True)
        round_icon(master, size).save(
            folder / "ic_launcher_round.png", optimize=True)

    box = glass_box(master)
    foreground = Image.new("RGBA", (ADAPTIVE_CANVAS, ADAPTIVE_CANVAS), (0, 0, 0, 0))
    glass = master.crop(box).resize((ADAPTIVE_GLASS, ADAPTIVE_GLASS), Image.LANCZOS)
    offset = (ADAPTIVE_CANVAS - ADAPTIVE_GLASS) // 2
    foreground.paste(glass, (offset, offset), glass)
    drawable = RES / "drawable-xxxhdpi"
    drawable.mkdir(parents=True, exist_ok=True)
    foreground.save(drawable / "ic_launcher_foreground.png", optimize=True)

    adaptive = RES / "mipmap-anydpi-v26"
    adaptive.mkdir(parents=True, exist_ok=True)
    (adaptive / "ic_launcher.xml").write_text(ADAPTIVE_XML, encoding="utf-8")
    (adaptive / "ic_launcher_round.xml").write_text(ADAPTIVE_XML, encoding="utf-8")

    values = RES / "values"
    values.mkdir(parents=True, exist_ok=True)
    (values / "colors.xml").write_text(COLORS_XML, encoding="utf-8")

    nodpi = RES / "drawable-nodpi"
    nodpi.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(MASTER, nodpi / "logo.png")

    print(f"master {MASTER.relative_to(ROOT)} size={master.size} glass={box}")
    for path in sorted(RES.rglob("*")):
        if path.is_file():
            print(" ", path.relative_to(ROOT))


if __name__ == "__main__":
    main()
