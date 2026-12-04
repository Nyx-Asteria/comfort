#!/usr/bin/env python3
"""Approved sandstone airflow tile. Original fan icon stays byte-identical."""
from pathlib import Path
from io import BytesIO
from PIL import Image, ImageDraw, ImageFont
import cairosvg
root=Path(__file__).resolve().parent
S=4
svg="""<svg xmlns="http://www.w3.org/2000/svg" width="600" height="200">
<rect width="600" height="200" fill="#CBB79C"/>
<path d="M188 0C240 70 350 86 455 37S560 3 600 17V0Z" fill="#DDCCB4"/>
<path d="M190 200C290 105 368 192 468 147S570 93 600 106V200Z" fill="#B6A087"/>
<path d="M270 200C355 150 422 210 508 163S574 138 600 142V200Z" fill="#A9937B"/>
</svg>"""
tile=Image.open(BytesIO(cairosvg.svg2png(bytestring=svg.encode(),output_width=600*S,output_height=200*S))).convert("RGBA")
icon=Image.open(root/"comfort-source.png").convert("RGBA")
assert icon.size==(99,99)
box=icon.getbbox()
assert box
icon=icon.crop(box)
icon.thumbnail((114,114),Image.Resampling.LANCZOS) if max(icon.size)>114 else None
scale=114/max(icon.size)
icon=icon.resize(tuple(round(v*scale*S) for v in icon.size),Image.Resampling.LANCZOS)
tile.alpha_composite(icon,((226*S-icon.width)//2,(200*S-icon.height)//2))
layer=Image.new("RGBA",tile.size)
draw=ImageDraw.Draw(layer)
font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",68*S)
draw.text((208*S,100*S),"Comfort",font=font,anchor="lm",fill="#40352D",stroke_width=S//2,stroke_fill="#40352D")
b=layer.getbbox()
txt=layer.crop(b)
tile.alpha_composite(txt,(b[0],(tile.height-txt.height)//2))
tile.resize((600,200),Image.Resampling.LANCZOS).convert("RGB").save(root/"tile.png")
