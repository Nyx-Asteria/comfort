#!/usr/bin/env python3
"""Render the standard Nyx tile from the approved source artwork."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
root = Path(__file__).resolve().parent
icon = Image.open(root / "comfort-source.png").convert("RGBA")
assert icon.size == (99, 99)
canvas = Image.new("RGBA", (600, 200), "#191b21")
icon = icon.resize((112, 112), Image.Resampling.LANCZOS)
canvas.alpha_composite(icon, (70, 44))
draw = ImageDraw.Draw(canvas)
font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 54)
draw.text((214, 100), "Comfort", font=font, anchor="lm", fill="#f2f2f2")
canvas.convert("RGB").save(root / "tile.png")
