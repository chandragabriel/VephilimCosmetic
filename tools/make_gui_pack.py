"""Original Vephilim pixel sprites, inventory panels and ItemsAdder resources."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from zipfile import ZipFile, ZIP_DEFLATED
import json, random, re

out = Path("build")
root = out / "pack/contents/vephilim_gui"
assets = root / "resourcepack/assets/vephilim_gui"
icons = assets / "textures/item"
panels = assets / "textures/gui"
for folder in (icons, panels, assets / "font", root / "configs"):
    folder.mkdir(parents=True, exist_ok=True)
names = "hat face wings backpack hand balloon aura pet trail emote spray all owned presets close back next previous search favorites filter clear blank home preview save".split()
ink, ivory, gold, copper, dusk, plum, lilac, cyan, coral = "#120e22 #fff3be #ffc259 #ad613a #463269 #9555cc #daa0ff #53f2df #ff647c".split()
sprites = {}

def sprite(name):
    im = Image.new("RGBA",(16,16))
    d = ImageDraw.Draw(im)
    def p(color,*xy): d.polygon(xy,color)
    def l(color,*xy,w=1): d.line(xy,color,w)
    def r(c,*xy): d.rectangle(xy,c)
    def o(c,*xy): d.ellipse(xy,c)
    def spark(x,y,c):
        l(c,x-1,y,x+1,y);l(c,x,y-2,x,y+2);d.point((x,y),ivory)
    if name=="hat":
        p(plum,1,11,4,8,6,3,12,1,9,5,11,9,14,11,9,13,3,12)
        p(lilac,4,8,6,3,12,1,7,4);l(dusk,2,11,9,12,13,11)
        l(gold,4,8,10,9,w=2);spark(8,8,ivory)
    elif name=="face":
        p(gold,1,4,6,6,8,5,10,6,14,4,13,10,9,12,7,10,4,12,2,10)
        for x in (3,9):
            r(dusk,x,7,x+3,9);r(cyan,x+1,8,x+2,8)
        spark(7,5,lilac)
    elif name=="wings":
        for a,b in [(0,1),(15,-1)]:
            p(lilac,a+b,2,a+6*b,5,a+7*b,12,a+4*b,10,a+5*b,12,a+2*b,9,a+3*b,9,a+b,6,a+2*b,7)
            l(ivory,a+b,2,a+6*b,5,a+7*b,8)
            l(plum,a+2*b,6,a+6*b,9,a+6*b,11)
        p(gold,7,7,9,10,7,13,6,10);d.point((7,10),ivory)
    elif name in ("backpack","all","save"):
        if name=="backpack":
            r(gold,5,1,10,4);r(ink,6,2,9,4)
        r(copper,2,4,13,13);r(plum,3,4,12,12);r(lilac,3,4,12,6)
        r(dusk,2,7,13,8);r(gold,6,7,9,9);r(ivory,7,7,8,7)
        if name=="backpack":
            r(gold,4,3,4,11);r(gold,11,3,11,11);r(ink,5,10,10,10)
        if name=="save":
            r(cyan,2,2,13,13);r(dusk,5,2,11,5);r(ivory,4,8,11,13);r(plum,6,10,9,10)
    elif name=="hand":
        p(cyan,3,11,10,2,14,1,13,5,5,12);l(ivory,4,10,13,1)
        l(copper,2,13,6,9,w=2);l(gold,2,8,7,13,w=2);spark(5,10,ivory)
    elif name=="balloon":
        l(ivory,7,9,9,12,6,14);o(plum,3,1,12,10);o(coral,3,1,11,8)
        l(ivory,5,5,5,4,7,2);r(gold,6,10,9,10)
    elif name=="aura":
        d.ellipse((1,6,14,12),outline=plum,width=2);d.arc((1,6,14,12),0,180,cyan)
        spark(7,6,gold);spark(12,3,lilac);spark(3,4,ivory)
    elif name=="pet":
        for x,y in [(1,5),(4,2),(8,2),(12,5)]:o(gold,x,y,x+2,y+3)
        p(copper,3,12,7,7,9,7,12,12,11,14,7,13,4,14)
        o(gold,4,8,11,12);l(ivory,5,11,7,9)
    elif name=="trail":
        for i,c in enumerate((plum,lilac,cyan)):l(c,1,10+i*2,6,9+i,12,4)
        spark(11,4,ivory);spark(4,6,gold)
    elif name=="emote":
        o(copper,1,1,14,14);o(gold,1,1,13,12);r(ink,4,5,5,7);r(ink,10,5,11,7)
        l(ink,4,9,6,11,9,11,11,9,w=2);l(ivory,3,4,5,2,9,2)
    elif name=="spray":
        r(dusk,3,5,10,14);r(lilac,4,5,9,13);r(gold,3,6,10,7);r(ivory,5,2,8,4)
        spark(6,10,plum);spark(12,3,cyan)
    elif name=="owned":
        o(cyan,1,1,14,14);o(dusk,2,2,13,13);l(ivory,4,7,7,10,12,5,w=2)
    elif name=="presets":
        for x in (1,8):
            r(gold,x,3,x+6,12);r(ivory,x,2,x+5,11)
            for y in (4,6,8):l(copper,x+1,y,x+4,y)
        l(plum,7,3,7,13);r(coral,10,8,11,13)
    elif name in ("close","clear"):
        for y in (3,12):l(coral if name=="close" else lilac,3,y,12,15-y,w=3)
        l(ivory,3,2,6,5)
    elif name in ("next","previous","back"):
        p(gold,1,6,8,6,8,2,14,8,8,14,8,10,1,10);l(ivory,1,6,8,6,8,3,13,8)
        l(copper,1,10,8,10,8,13,13,8)
        if name!="next":im=im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    elif name=="search":
        l(gold,9,9,13,13,w=3);o(cyan,1,1,10,10);o(dusk,3,3,8,8);l(ivory,3,5,5,3)
    elif name=="favorites":
        p(gold,7,1,10,5,14,6,11,9,12,14,7,11,3,14,4,9,1,6,6,5)
        p(ivory,7,1,7,8,1,6,6,5);p(copper,7,8,12,14,7,11,3,14)
    elif name=="filter":
        for x,y in ((3,5),(7,10),(12,6)):
            l(lilac,x,2,x,13);r(gold,x-1,y-1,x+1,y+1);l(ivory,x-1,y-1,x+1,y-1)
    elif name=="home":
        r(lilac,3,7,12,13);r(dusk,6,9,9,13);l(gold,1,8,7,2,14,8,w=2)
    elif name=="preview":
        p(ivory,1,7,5,3,10,3,14,7,10,11,5,11);o(cyan,4,4,10,10);o(ink,6,5,9,9);r(ivory,6,5,7,6)
    elif name!="blank":raise ValueError(name)
    from PIL import ImageFilter
    outline=Image.new("RGBA",im.size,ink)
    outline.putalpha(im.getchannel("A").filter(ImageFilter.MaxFilter(3)))
    outline.alpha_composite(im)
    return outline

yaml = "info:\n  namespace: vephilim_gui\nitems:\n"
for name in names:
    sprites[name]=sprite(name)
    sprites[name].save(icons/(name+".png"))
    yaml+=f'''  {name}:
    display_name: "{name.title()}"
    resource:
      material: PAPER
      generate: true
      textures:
        - item/{name}
'''
(root/"configs/icons.yml").write_text(yaml,encoding="utf-8")
# Read the same shipped inline maps as HmcMenu. Don't silently bake stale coordinates.
menu=Path("src/main/resources/menus/main.yml").read_text()
def slots_for(view):
    raw=re.search(r"^  "+view+r": \{([^}]+)\}",menu,re.M).group(1)
    mapping={k.strip():int(v) for k,v in (pair.split(":") for pair in raw.split(","))}
    assert len(mapping)==len(set(mapping.values()))
    return mapping

providers=[{"type":"space","advances":{"\ue7a0":-8,"\ue7a4":-169}}]
previews=[]
for index,(name,rows,title) in enumerate([
    ("main",5,"VEPHILIM"),("catalog",6,"KATALOG"),("presets",3,"PRESET")]):
    buttons=slots_for(name)
    slots=list(buttons.values())
    assert all(0<=i<rows*9 for i in slots)
    if name=="catalog":
        assert set(slots)==set(range(45,54))
        slots=list(range(45))+slots
    # End exactly at the generic chest upper slice. The next pixel belongs to the player inventory.
    h=rows*18+17
    bg=Image.new("RGBA",(176,h),ink)
    d=ImageDraw.Draw(bg)
    rng=random.Random(rows)
    for y in range(2,h-2):
        t=abs(y-h/2)/h
        d.line((2,y,173,y),(23+int(40*t),16+int(18*t),42+int(57*t)))
    for _ in range(115):
        x,y=rng.randrange(4,172),rng.randrange(4,h-4)
        d.point((x,y),rng.choice([dusk,"#654478","#503866"]))
    d.rectangle((1,1,174,h-2),outline="#8f644a")
    d.line((5,15,170,15),"#704873")
    for x0,s in [(2,1),(173,-1)]:
        for y0,t in [(2,1),(h-3,-1)]:
            d.line((x0+s*12,y0,x0,y0,x0,y0+t*10),gold)
            d.line((x0+s*8,y0,x0,y0+t*8),copper)
            d.point((x0+s*3,y0+t*3),ivory)
        for x in (x0+s*17,x0+s*31):
            d.polygon((x,5,x+2,8,x,11,x-2,8),gold)
            d.point((x,8),ivory)
        d.line((x0+s*19,8,x0+s*29,8),copper)
    if index==0:
        for x0,s in ((9,1),(166,-1)):
            for i in range(3):
                x=x0+s*i*5;y=39+i*6
                d.polygon((x,y,x+s*12,y+8,x+s*17,y+21-i*3,x+s*4,y+10),dusk)
                d.line((x,y,x+s*12,y+8,x+s*17,y+21-i*3),"#bb88e2")
            x=x0+s*14
            d.polygon((x,29,x+3,34,x,39,x-3,34),plum)
            d.line((x,30,x,36),ivory)
    f=ImageFont.load_default(size=9)
    d.text((88,8),title,font=f,fill=ivory,anchor="mm")
    for slot in slots:
        x,y=7+18*(slot%9),17+18*(slot//9)
        nav=slot>=9*(rows-1)
        d.rounded_rectangle((x,y,x+17,y+17),radius=3,fill=ink,outline="#b17851" if nav else "#614677")
        d.rounded_rectangle((x+2,y+2,x+15,y+15),radius=2,fill="#412b44" if nav else "#31224c")
        d.line((x+3,y+1,x+14,y+1),gold if nav else "#9869b5")
    assert h=={"main":107,"catalog":125,"presets":71}[name]
    assert bg.getchannel("A").getextrema()==(255,255)
    for slot in slots:
        x,y=8+18*(slot%9),18+18*(slot//9)
        assert 0<=x and x+16<176 and y+16<h
        assert bg.getpixel((x-1,y+7))!=bg.getpixel((x+7,y+7))
    bg.save(panels/(name+".png"))
    providers.append(dict(type="bitmap",file=f"vephilim_gui:gui/{name}.png",ascent=13,height=h,chars=[chr(0xe7a1+index)]))

    keys=(["blank"]*45 if index==1 else [])+["save" if k.startswith("set") else k for k in buttons]
    for slot,key in zip(slots,keys):
        bg.alpha_composite(sprites[key],(8+18*(slot%9),18+18*(slot//9)))
    previews.append(bg)
(assets/"font/menu.json").write_text(json.dumps(dict(providers=providers),indent=2),encoding="utf-8")
preview=Image.new("RGBA",(3*176+16,125),ink)
y=0
for p in previews:
    preview.alpha_composite(p,(y,(125-p.height)//2))
    y+=184
preview.resize((preview.width*2,preview.height*2),Image.Resampling.NEAREST).save(out/"VephilimCosmetic-RC11-preview.png")
for key in names:
    assert sprites[key].size==(16,16)
    assert key=="blank" or sprites[key].getbbox()
for provider in providers[1:]:
    img=Image.open(assets/"textures"/provider["file"].split(":")[1])
    assert img.size==(176,provider["height"])
    img.verify()
archive=out/"VephilimCosmetic-RC11-ItemsAdder.zip"
with ZipFile(archive,"w",ZIP_DEFLATED) as z:
    for path in sorted(root.rglob("*")):
        if path.is_file():z.write(path,path.relative_to(out/"pack"))
with ZipFile(archive) as z:
    assert z.testzip() is None and len(z.namelist())==len(names)+5
print(f"Verified {archive} ({len(names)} icons, 3 backgrounds)")
