from PIL import Image, ImageDraw
import os, sys, math
sys.path.insert(0, os.path.expanduser("~/workspace/my-watermark-photo/icon2"))
from icon_bolder import compose
P = os.path.expanduser("~/workspace/my-watermark-photo")
res = f"{P}/app/src/main/res"

glyph = compose(44)
bbox = glyph.getbbox()
g = glyph.crop(bbox)
# radius of glyph pixels from bbox center, in master px
cx, cy = g.width/2, g.height/2
px = g.load(); rmax = 0
for yy in range(g.height):
    for xx in range(g.width):
        if px[xx,yy][3] > 10:
            rmax = max(rmax, math.hypot(xx-cx, yy-cy))
print("glyph bbox", g.size, "radius from bbox center:", round(rmax,1))

TARGET_R = 124  # fg canvas 432; safe circle radius is 132 (66dp/108dp) -> keep margin
scale = TARGET_R / rmax
gw, gh = int(g.width*scale), int(g.height*scale)
fg = Image.new("RGBA",(432,432),(0,0,0,0))
fg.alpha_composite(g.resize((gw,gh),Image.LANCZOS), ((432-gw)//2,(432-gh)//2))
fg.save(f"{res}/drawable/ic_launcher_foreground.png")

# verify final fg radius
px = fg.load(); fr = 0
for yy in range(432):
    for xx in range(432):
        if px[xx,yy][3] > 10:
            fr = max(fr, math.hypot(xx-216, yy-216))
print("fg glyph size:", gw, gh, "max radius:", round(fr,1), "(safe limit 132)")

# CORRECT adaptive simulation: launcher shows center 288x288 viewport of the
# 432 canvas (72dp of 108dp), mask applied inside the viewport.
def sim(kind):
    canvas = Image.new("RGB",(432,432),(255,255,255))
    canvas.paste(fg,(0,0),fg)
    view = canvas.crop((72,72,360,360))  # 288 viewport
    mask = Image.new("L",(288,288),0); md = ImageDraw.Draw(mask)
    if kind=="circle": md.ellipse([0,0,288,288],fill=255)
    elif kind=="squircle": md.rounded_rectangle([0,0,288,288],radius=100,fill=255)
    else: md.rounded_rectangle([0,0,288,288],radius=44,fill=255)
    out = Image.new("RGBA",(288,288),(0,0,0,0)); out.paste(view,(0,0),mask)
    return out

sheet = Image.new("RGB",(1420,520),(240,240,240))
for i,kind in enumerate(["circle","squircle","rounded"]):
    r = sim(kind).resize((440,440),Image.LANCZOS)
    sheet.paste(r,(20+i*470,20),r)
sheet.save(f"{P}/icon2/mask-check-v103.png")
print("sims done")
