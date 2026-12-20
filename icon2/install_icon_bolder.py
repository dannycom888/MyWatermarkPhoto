from PIL import Image, ImageDraw
import os, sys, math
sys.path.insert(0, os.path.expanduser("~/workspace/my-watermark-photo/icon2"))
from icon_bolder import compose
from make_icon2 import S
P = os.path.expanduser("~/workspace/my-watermark-photo")
res = f"{P}/app/src/main/res"

glyph = compose(44)
px=glyph.load(); worst=0; wxy=None
for yy in range(0,S,2):
    for xx in range(0,S,2):
        if px[xx,yy][3]>10:
            r=math.hypot(xx-512,yy-512)
            if r>worst: worst,wxy=r,(xx,yy)
print("max glyph radius:",round(worst,1),"at",wxy,"(limit 512)")

master = Image.new("RGB",(S,S),(255,255,255))
master.paste(glyph,(0,0),glyph)
master.save(f"{P}/icon-master.png")

sizes={"mdpi":48,"hdpi":72,"xhdpi":96,"xxhdpi":144,"xxxhdpi":192}
for name,sz in sizes.items():
    master.resize((sz,sz),Image.LANCZOS).save(f"{res}/mipmap-{name}/ic_launcher.png")
    mask=Image.new("L",(sz,sz),0); ImageDraw.Draw(mask).ellipse([0,0,sz,sz],fill=255)
    r=Image.new("RGBA",(sz,sz),(0,0,0,0)); r.paste(master.resize((sz,sz),Image.LANCZOS),(0,0)); r.putalpha(mask)
    r.save(f"{res}/mipmap-{name}/ic_launcher_round.png")

fg = Image.new("RGBA",(432,432),(0,0,0,0))
bbox = glyph.getbbox(); g2 = glyph.crop(bbox)
scale = min(252/g2.width, 252/g2.height)
gw, gh = int(g2.width*scale), int(g2.height*scale)
g2 = g2.resize((gw,gh),Image.LANCZOS)
fg.alpha_composite(g2,((432-gw)//2,(432-gh)//2))
fg.save(f"{res}/drawable/ic_launcher_foreground.png")

def adaptive_render(kind):
    canvas = Image.new("RGB",(432,432),(255,255,255)); canvas.paste(fg,(0,0),fg)
    mask = Image.new("L",(432,432),0); md = ImageDraw.Draw(mask)
    if kind=="circle": md.ellipse([0,0,432,432],fill=255)
    elif kind=="squircle": md.rounded_rectangle([0,0,432,432],radius=150,fill=255)
    else: md.rounded_rectangle([0,0,432,432],radius=60,fill=255)
    out = Image.new("RGBA",(432,432),(0,0,0,0)); out.paste(canvas,(0,0),mask); return out

sheet = Image.new("RGB",(1420,520),(240,240,240))
for i,kind in enumerate(["circle","squircle","rounded"]):
    r = adaptive_render(kind).resize((440,440),Image.LANCZOS)
    sheet.paste(r,(20+i*470,20),r)
sheet.save(f"{P}/icon2/mask-check.png")
print("installed")
