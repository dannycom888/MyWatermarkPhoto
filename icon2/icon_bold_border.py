from PIL import Image, ImageDraw
import os, sys, math
sys.path.insert(0, os.path.expanduser("~/workspace/my-watermark-photo/icon2"))
from make_icon2 import rainbow_m, S

P = os.path.expanduser("~/workspace/my-watermark-photo")

def draw_camera_bold(d, cx, cy, scale=0.90):
    body=(245,248,250); line=(10,20,24)
    bw, bh = int(664*scale), int(430*scale)
    x0,y0,x1,y1 = cx-bw//2, cy-bh//2, cx+bw//2, cy+bh//2
    lw = 30  # bold outline (was ~14)
    d.rounded_rectangle([x0,y0,x1,y1],radius=int(70*scale),fill=body,outline=line,width=lw)
    tw2, th2 = int(224*scale), int(90*scale)
    d.rounded_rectangle([cx-tw2//2,y0-th2+int(24*scale),cx+tw2//2,y0+int(24*scale)],radius=int(36*scale),fill=body,outline=line,width=lw)
    d.rectangle([cx-tw2//2+6,y0-int(14*scale),cx+tw2//2-6,y0+int(34*scale)],fill=body)
    r = int(150*scale)
    d.ellipse([cx-r,cy-r+int(10*scale),cx+r,cy+r+int(10*scale)],fill=(16,42,54),outline=line,width=22)
    r2 = int(92*scale)
    d.ellipse([cx-r2,cy-r2+int(10*scale),cx+r2,cy+r2+int(10*scale)],fill=(44,122,148))
    r3 = int(30*scale)
    d.ellipse([cx-int(38*scale),cy-int(58*scale),cx-int(38*scale)+2*r3,cy-int(58*scale)+2*r3],fill=(170,220,235))
    fx, fy, fr = x1-int(92*scale), y0+int(72*scale), int(24*scale)
    d.ellipse([fx-fr,fy-fr,fx+fr,fy+fr],fill=(255,176,0),outline=line,width=12)
    return (x0,y0,x1,y1)

def compose():
    g = Image.new("RGBA",(S,S),(0,0,0,0))
    d = ImageDraw.Draw(g)
    m = rainbow_m(290,222)
    g.paste(m,(512-m.width//2,110),m)
    draw_camera_bold(d,512,596,0.90)
    # watermark inside camera, nudged in for thicker border
    d.rectangle([262,652,278,746],fill=(255,176,0))
    d.rounded_rectangle([298,664,404,688],radius=12,fill=(30,90,110))
    d.rounded_rectangle([298,706,370,730],radius=12,fill=(30,90,110))
    return g

glyph = compose()
px = glyph.load(); worst=0; wxy=None
for yy in range(0,S,2):
    for xx in range(0,S,2):
        if px[xx,yy][3]>10:
            r=math.hypot(xx-512,yy-512)
            if r>worst: worst,wxy=r,(xx,yy)
print("max glyph radius:",round(worst,1),"at",wxy,"(limit 512)")

master = Image.new("RGB",(S,S),(255,255,255))
master.paste(glyph,(0,0),glyph)
master.save(f"{P}/icon2/iconB-bold-master.png")

# compare: current shipped vs bold, large + desktop size
cur = Image.open(f"{P}/icon-master.png").convert("RGB")
sheet = Image.new("RGB",(1120,640),(245,245,245))
sheet.paste(cur.resize((520,520),Image.LANCZOS),(20,20))
sheet.paste(master.resize((520,520),Image.LANCZOS),(580,20))
sheet.paste(cur.resize((96,96),Image.LANCZOS),(232,548))
sheet.paste(master.resize((96,96),Image.LANCZOS),(792,548))
sheet.save(f"{P}/icon2/bold-compare.png")
print("preview done")
