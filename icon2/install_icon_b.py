from PIL import Image, ImageDraw
import os, sys
sys.path.insert(0, os.path.expanduser("~/workspace/my-watermark-photo/icon2"))
from make_icon2 import rainbow_m, draw_camera, watermark_lines, S

P = os.path.expanduser("~/workspace/my-watermark-photo")
res = f"{P}/app/src/main/res"

# Full-bleed white square master (legacy icons)
master = Image.new("RGB",(S,S),(255,255,255))
d = ImageDraw.Draw(master)
m = rainbow_m(300,230)
master.paste(m,(512-m.width//2,96),m)
draw_camera(d,512,606,0.92)
watermark_lines(d,150,856,0.72,color=(30,90,110))
master.save(f"{P}/icon-master.png")

sizes={"mdpi":48,"hdpi":72,"xhdpi":96,"xxhdpi":144,"xxxhdpi":192}
for name,sz in sizes.items():
    os.makedirs(f"{res}/mipmap-{name}",exist_ok=True)
    master.resize((sz,sz),Image.LANCZOS).save(f"{res}/mipmap-{name}/ic_launcher.png")
    mask=Image.new("L",(sz,sz),0); ImageDraw.Draw(mask).ellipse([0,0,sz,sz],fill=255)
    r=Image.new("RGBA",(sz,sz),(0,0,0,0)); r.paste(master.resize((sz,sz),Image.LANCZOS),(0,0)); r.putalpha(mask)
    r.save(f"{res}/mipmap-{name}/ic_launcher_round.png")

# Adaptive foreground: glyph only, safe-zone padded (108dp canvas, glyph ~66%)
fg = Image.new("RGBA",(432,432),(0,0,0,0))
glyph_src = Image.new("RGBA",(S,S),(0,0,0,0))
gd = ImageDraw.Draw(glyph_src)
gm = rainbow_m(300,230)
glyph_src.paste(gm,(512-gm.width//2,96),gm)
draw_camera(gd,512,606,0.92)
watermark_lines(gd,150,856,0.72,color=(30,90,110))
bbox = glyph_src.getbbox()
glyph = glyph_src.crop(bbox)
# scale glyph to fit 300x300 box centered
scale = min(300/glyph.width, 300/glyph.height)
gw, gh = int(glyph.width*scale), int(glyph.height*scale)
glyph = glyph.resize((gw,gh),Image.LANCZOS)
fg.alpha_composite(glyph,((432-gw)//2,(432-gh)//2))
fg.save(f"{res}/drawable/ic_launcher_foreground.png")

# adaptive icon xml: white background
xml = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
'''
for f in ["ic_launcher.xml","ic_launcher_round.xml"]:
    open(f"{res}/mipmap-anydpi-v26/{f}","w").write(xml)
print("icon B installed")
