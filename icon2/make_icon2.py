from PIL import Image, ImageDraw, ImageFont, ImageFilter
import os, subprocess

S = 1024
OUT = os.path.expanduser("~/workspace/my-watermark-photo/icon2")
bold = subprocess.run(["fc-match","-f","%{file}","DejaVu Sans:bold"],capture_output=True,text=True).stdout.strip()
if not bold or not os.path.exists(bold):
    bold = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

RAINBOW = [(255,140,0),(240,60,50),(250,200,30),(90,190,60),(30,170,160),(50,110,220),(140,80,200)]

def m_mask(w, h):
    """Letter M mask sized w x h."""
    font = ImageFont.truetype(bold, int(h*1.35))
    tmp = Image.new("L", (w*2, h*2), 0)
    d = ImageDraw.Draw(tmp)
    bbox = d.textbbox((0,0), "M", font=font)
    tw, th = bbox[2]-bbox[0], bbox[3]-bbox[1]
    d.text(((w*2-tw)/2-bbox[0], (h*2-th)/2-bbox[1]), "M", font=font, fill=255)
    m = tmp.crop(tmp.getbbox())
    return m.resize((w,h), Image.LANCZOS)

def rainbow_m(w, h, outline=(20,30,40), glow=True):
    mask = m_mask(w,h)
    # bars
    bars = Image.new("RGBA",(w,h),(0,0,0,0))
    bd = ImageDraw.Draw(bars)
    n = len(RAINBOW); gap = max(3, h//40)
    bh = h/n
    for i,c in enumerate(RAINBOW):
        y0 = int(i*bh)+ (gap//2 if i>0 else 0)
        y1 = int((i+1)*bh)- (gap//2 if i<n-1 else 0)
        bd.rectangle([0,y0,w,y1], fill=c+(255,))
    bars.putalpha(mask)
    # outline layer: mask dilated via blur+threshold
    out = Image.new("RGBA",(w+40,h+40),(0,0,0,0))
    if glow:
        glowm = Image.new("RGBA",(w+40,h+40),(0,0,0,0))
        gm = Image.new("L",(w+40,h+40),0)
        gm.paste(mask,(20,20))
        gm = gm.filter(ImageFilter.GaussianBlur(14))
        glowm.paste((255,255,255,200),(0,0),gm)
        out.alpha_composite(glowm)
    om = Image.new("L",(w+40,h+40),0)
    om.paste(mask,(20,20))
    om = om.filter(ImageFilter.MaxFilter(9))
    outline_img = Image.new("RGBA",(w+40,h+40),outline+(255,))
    out.paste(outline_img,(0,0),om)
    out.alpha_composite(bars,(20,20))
    return out

def draw_camera(d, cx, cy, scale=1.0, body=(245,248,250), line=(10,20,24)):
    bw, bh = int(664*scale), int(430*scale)
    x0,y0,x1,y1 = cx-bw//2, cy-bh//2, cx+bw//2, cy+bh//2
    lw = max(8,int(16*scale))
    d.rounded_rectangle([x0,y0,x1,y1],radius=int(70*scale),fill=body,outline=line,width=lw)
    # top bump
    tw2, th2 = int(224*scale), int(90*scale)
    d.rounded_rectangle([cx-tw2//2,y0-th2+int(24*scale),cx+tw2//2,y0+int(24*scale)],radius=int(36*scale),fill=body,outline=line,width=lw)
    d.rectangle([cx-tw2//2+lw,y0-int(8*scale),cx+tw2//2-lw,y0+int(30*scale)],fill=body)
    # lens
    r = int(150*scale)
    d.ellipse([cx-r,cy-r+int(10*scale),cx+r,cy+r+int(10*scale)],fill=(16,42,54),outline=line,width=max(6,int(14*scale)))
    r2 = int(92*scale)
    d.ellipse([cx-r2,cy-r2+int(10*scale),cx+r2,cy+r2+int(10*scale)],fill=(44,122,148))
    r3 = int(30*scale)
    d.ellipse([cx-int(38*scale),cy-int(58*scale),cx-int(38*scale)+2*r3,cy-int(58*scale)+2*r3],fill=(170,220,235))
    # flash dot
    fx, fy, fr = x1-int(92*scale), y0+int(72*scale), int(24*scale)
    d.ellipse([fx-fr,fy-fr,fx+fr,fy+fr],fill=(255,176,0),outline=line,width=max(5,int(8*scale)))
    return (x0,y0,x1,y1)

def teal_bg():
    im = Image.new("RGB",(S,S))
    d = ImageDraw.Draw(im)
    top=(13,52,66); bot=(20,92,110)
    for y in range(S):
        t=y/S
        d.line([(0,y),(S,y)],fill=tuple(int(top[i]+(bot[i]-top[i])*t) for i in range(3)))
    return im

def watermark_lines(d, x, y, scale=1.0, color=(255,255,255)):
    d.rectangle([x,y,x+int(26*scale),y+int(134*scale)],fill=(255,176,0))
    d.rounded_rectangle([x+int(52*scale),y+int(14*scale),x+int(380*scale),y+int(46*scale)],radius=int(16*scale),fill=color)
    d.rounded_rectangle([x+int(52*scale),y+int(72*scale),x+int(290*scale),y+int(104*scale)],radius=int(16*scale),fill=color)

# Variant A: teal bg, rainbow M above camera, watermark lines bottom-left
imA = teal_bg(); dA = ImageDraw.Draw(imA)
mA = rainbow_m(300, 230)
imA.paste(mA, (512-mA.width//2, 92), mA)
draw_camera(dA, 512, 600, 0.92)
watermark_lines(dA, 150, 852, 0.72)
imA.save(f"{OUT}/iconA.png")

# Variant B: white rounded bg like MyPictures, camera teal-outline, rainbow M above
imB = Image.new("RGBA",(S,S),(0,0,0,0))
dB = ImageDraw.Draw(imB)
dB.rounded_rectangle([8,8,S-8,S-8],radius=210,fill=(255,255,255,255))
mB = rainbow_m(300, 230)
imB.paste(mB, (512-mB.width//2, 96), mB)
draw_camera(dB, 512, 606, 0.92)
watermark_lines(dB, 150, 856, 0.72, color=(30,90,110))
imB.save(f"{OUT}/iconB.png")

# Variant C: teal bg, camera, bold gold M above
imC = teal_bg(); dC = ImageDraw.Draw(imC)
font = ImageFont.truetype(bold, 300)
bbox = dC.textbbox((0,0),"M",font=font)
tw, th = bbox[2]-bbox[0], bbox[3]-bbox[1]
dC.text(((S-tw)/2-bbox[0], 78-bbox[1]), "M", font=font, fill=(255,176,0), stroke_width=6, stroke_fill=(10,20,24))
draw_camera(dC, 512, 612, 0.92)
watermark_lines(dC, 150, 852, 0.72)
imC.save(f"{OUT}/iconC.png")

# Compare sheet: large + desktop size
sheet = Image.new("RGB",(1560,640),(245,245,245))
ds = ImageDraw.Draw(sheet)
label_font = ImageFont.truetype(bold, 44)
for i,(name,im) in enumerate([("A",imA),("B",imB),("C",imC)]):
    x = 30 + i*510
    big = im.convert("RGB").resize((480,480), Image.LANCZOS)
    sheet.paste(big,(x,20))
    small = im.convert("RGB").resize((96,96), Image.LANCZOS)
    sheet.paste(small,(x+192,520))
    ds.text((x+10,516), name, font=label_font, fill=(20,20,20))
sheet.save(f"{OUT}/icon-compare.png")
print("done")
