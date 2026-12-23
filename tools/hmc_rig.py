"""Bake Blockbench rotation clips to Paper 1.21.11 HMC backpack frames."""
import argparse, json, math, re, tempfile
from pathlib import Path
from bbmodel_import import convert, sample

def rot(deg):
    x,y,z=map(math.radians,deg)
    a,b,c=map(math.cos,(x,y,z))
    d,e,f=map(math.sin,(x,y,z))
    return [[c*b,c*e*d-f*a,c*e*a+f*d],[f*b,f*e*d+c*a,f*e*a-c*d],[-e,b*d,b*a]]

def angles(m):
    y=math.asin(max(-1,min(1,-m[2][0])))
    if abs(math.cos(y))<1e-7:
        x,z=0,math.atan2(-m[0][1],m[1][1])
    else:
        x,z=math.atan2(m[2][1],m[2][2]),math.atan2(m[1][0],m[0][0])
    return dict(zip("xyz",[round(math.degrees(v),5) for v in (x,y,z)]))

def mv(m,v):
    return [sum(a*b for a,b in zip(row,v)) for row in m]

def pose(bones,tracks,t):
    transforms={None:([0,0,0],rot([0]*3))}
    for b in bones:
        origin,parent=transforms[b["parent"]]
        pivot=[a+b for a,b in zip(origin,mv(parent,b["offset"]))]
        local=rot(sample(tracks[b["id"]],t) if b["id"] in tracks else [0]*3)
        rotation=[list(row) for row in zip(*(mv(parent,col) for col in zip(*local)))]
        transforms[b["id"]]=(pivot,rotation)
        for cube in b["cubes"]:
            obj={"faces":cube["faces"]}
            for side in ("from","to"):
                coords=[round(8+(x+y)/2,5) for x,y in zip(cube[side],pivot)]
                if not all(-16<=v<=32 for v in coords): raise ValueError("Geometry outside Java model bounds")
                obj[side]=coords
            obj["rotation"]={"origin":[round(8+x/2,5) for x in pivot],**angles(rotation)}
            yield obj

def dump(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,allow_nan=False,separators=(",",":")),encoding="utf8")

def bake(out,name,bones,clips,textures,translation):
    if not re.fullmatch("[a-z0-9_]{1,48}",name): raise ValueError("Invalid ID")
    if "idle" not in clips: raise ValueError("Name one animation idle")
    base=out/"plugins"
    root=base/"ItemsAdder/contents/vephilim_rig/resourcepack/vephilim_rig"
    dump(root.parent.parent/"configs/rigs.yml",{"info":{"namespace":"vephilim_rig"}})
    manifest={"id":name,"clips":{}}
    for key,(duration,loop,tracks) in clips.items():
        if key not in ("idle","run","jump","fly"): continue
        count=max(1,round(duration*10))
        if count>600: raise ValueError("Animation too long")
        manifest["clips"][key]={"frames":count,"loop":loop}
        for i in range(count):
            t=duration*i/(count if loop else max(1,count-1))
            path=f"{name}/{key}_{i}"
            model={"textures":textures,"elements":list(pose(bones,tracks,t)),
                   "display":{"head":{"translation":translation,"scale":[2,2,2]}}}
            dump(root/"models/item"/(path+".json"),model)
            dump(root/"items"/(path+".json"),{"model":{"type":"minecraft:model","model":"vephilim_rig:item/"+path}})
    dump(base/"VephilimCosmetic/rigs"/(name+".json"),manifest)
    config=base/"HMCCosmetics/cosmetics"/("rig_"+name+".yml")
    config.parent.mkdir(parents=True,exist_ok=True)
    config.write_text(f'{name}:\n  slot: BACKPACK\n  permission: hmccosmetics.{name}\n  item:\n    material: PAPER\n    model-id: "vephilim_rig:{name}/idle_0"\n    name: "<aqua>{name.replace("_"," ").title()}"\n')

def import_model(src,out,name,translation):
    with tempfile.TemporaryDirectory() as tmp:
        temp=Path(tmp)
        convert(json.loads(src.read_text(encoding="utf8")),temp,name)
        rig=json.loads((temp/"rig.json").read_text())
        bones=[]
        for b in rig["bones"]:
            cubes=[]
            if b["model"]:
                path=temp/"assets/vephilim/models/item"/(b["model"].split(":")[1]+".json")
                cubes=json.loads(path.read_text())["elements"]
                for cube in cubes:
                    for k in ("from","to"): cube[k]=[(v-8)*4 for v in cube[k]]
            bones.append(dict(id=b["id"],parent=b["parent"],offset=[16*x for x in b["position"]],cubes=cubes))
        clips={}
        for a in rig["animations"]:
            tracks={id:[(k["time"],k["rotation"],"linear") for k in frames] for id,frames in a["tracks"].items()}
            clips[a["name"]]=(a["duration"],a["loop"],tracks)
        bake(out,name,bones,clips,{"layer":"vephilim_rig:item/"+name},translation)
        dest=out/"plugins/ItemsAdder/contents/vephilim_rig/resourcepack/vephilim_rig/textures/item"/(name+".png")
        dest.parent.mkdir(parents=True,exist_ok=True)
        dest.write_bytes((temp/"assets/vephilim/textures/item"/dest.name).read_bytes())

def cube(lo,hi,tex):
    return {"from":lo,"to":hi,"faces":{s:{"uv":[0,0,16,16],"texture":"#"+tex} for s in "north south east west up down".split()}}

def demos(out):
    # Local item atlas swatches for the demo geometry.
    import struct, zlib
    def chunk(kind,buf):
        return struct.pack(">I",len(buf))+kind+buf+struct.pack(">I",zlib.crc32(kind+buf))
    textures={}
    root=out/"plugins/ItemsAdder/contents/vephilim_rig/resourcepack/vephilim_rig/textures/item"
    root.mkdir(exist_ok=True,parents=True)
    for key,color in {"rim":(32,43,72),"mid":(35,151,164),"tip":(152,235,239)}.items():
        data=bytearray()
        for y in range(16):
            data.append(0)
            for x in range(16):
                delta=12-y*2-(20 if x in (0,15) else 0)
                data.extend(max(0,min(255,v+delta)) for v in color)
        png=bytes.fromhex("89504e470d0a1a0a")+chunk(b"IHDR",struct.pack(">IIBBBBB",16,16,8,2,0,0,0))
        (root/(key+".png")).write_bytes(png+chunk(b"IDAT",zlib.compress(data))+chunk(b"IEND",b""))
        textures[key]="vephilim_rig:item/"+key
    for wing in (True,False):
        bones=[]
        if wing:
            for side in (-1,1):
                def feather(x,y,w,h,tex):
                    a,b=sorted([side*x,side*(x+w)])
                    return cube([a,y,-.55],[b,y+h,.55],tex)
                bones.append(dict(id=str(side),parent=None,offset=[side*1.5,0,0],
                    cubes=[feather(i*2,i,2,2,"rim") for i in range(5)]+
                          [feather(i*2,i-5-i*.7,1.9,5+i*.7,"mid") for i in range(5)]+
                          [feather(i*2,i-6-i*.7,1.9,1,"tip") for i in range(5)]))
                bones.append(dict(id="tip"+str(side),parent=str(side),offset=[side*10,5,0],
                    cubes=[feather(i*2,-2*i-5,1.9,6+i,"tip" if i==3 else "mid") for i in range(4)]))
        else:
            for i in range(6):
                w=1.6-i*.15
                bones.append(dict(id=str(i),parent=str(i-1) if i else None,
                    offset=[0,-2.5,0] if i else [0,-7,0],cubes=[cube([-w,-2.8,-w],[w,.1,w],"tip" if i==5 else "mid" if i%2 else "rim")]))
        clips={}
        for key,duration,amp in [("idle",2,10),("run",.8,24),("jump",.6,42),("fly",1,52)]:
            tracks={}
            for i,b in enumerate(bones):
                keys=[]
                for j in range(9):
                    wave=math.sin(j*math.pi/4-(.55*(i%2) if wing else i*.65))
                    xyz=([0,(1 if i<2 else -1)*(18+amp*wave)*(1 if i%2==0 else .4),0]
                         if wing else [19 if not i else -5,0,wave*amp*.28])
                    keys.append((j*duration/8,xyz,"catmullrom"))
                tracks[b["id"]]=keys
            clips[key]=(duration,key!="jump",tracks)
        bake(out,"vp_aurora_wings" if wing else "vp_tidal_tail",bones,clips,textures,[0,-19,-6])

if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("output",type=Path)
    parser.add_argument("--input",type=Path)
    parser.add_argument("--name")
    parser.add_argument("--offset",nargs=3,type=float,default=[0,-19,-6])
    args=parser.parse_args()
    if args.input:
        if not args.name: parser.error("--name required")
        import_model(args.input,args.output,args.name,args.offset)
    else: demos(args.output)
