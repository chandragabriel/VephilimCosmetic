"""Offline converter for Blockbench 4.5 flat or nested cuboid rigs."""
import argparse, base64, json, math, re
from pathlib import Path

def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2), encoding="utf-8")

def sample(keys, t):
    if t <= keys[0][0]: return keys[0][1]
    if t >= keys[-1][0]: return keys[-1][1]
    for i in range(len(keys)-1):
        a,b=keys[i],keys[i+1]
        if t <= b[0]:
            u=(t-a[0])/(b[0]-a[0])
            p0=keys[max(0,i-1)][1]; p3=keys[min(len(keys)-1,i+2)][1]
            if a[2]=="linear": return [x+(y-x)*u for x,y in zip(a[1],b[1])]
            if a[2]!="catmullrom": raise ValueError("Unsupported interpolation")
            return [.5*(2*x+(-w+y)*u+(2*w-5*x+4*y-z)*u*u+(-w+3*x-3*y+z)*u**3) for w,x,y,z in zip(p0,a[1],b[1],p3)]

def hierarchy(nodes, parent=None, origin=(0,0,0)):
    for node in nodes:
        if not isinstance(node,dict):
            raise ValueError("Group all root cubes in bones")
        pivot=node["origin"]
        if len(pivot)!=3 or not all(map(math.isfinite,pivot)):
            raise ValueError("Invalid bone origin")
        offset=[(v-o)/16 for v,o in zip(pivot,origin)]
        if any(abs(v)>64 for v in offset): raise ValueError("Bone offset too large")
        yield node,parent,offset
        groups=[n for n in node["children"] if not isinstance(n,str)]
        yield from hierarchy(groups,node["uuid"],pivot)

def convert(data, out, name):
    if not re.fullmatch(r"[a-z0-9_]{1,48}",name): raise ValueError("Invalid name")
    if len(data["textures"])!=1: raise ValueError("One embedded texture required")
    tex=data["textures"][0]
    prefix="data:image/png;base64,"
    if not tex["source"].startswith(prefix): raise ValueError("Embedded PNG required")
    png=base64.b64decode(tex["source"][len(prefix):],validate=True)
    if not png.startswith(b"\x89PNG\r\n\x1a\n"): raise ValueError("Invalid PNG")
    width,height=data["resolution"]["width"],data["resolution"]["height"]
    elements={e["uuid"]:e for e in data["elements"]}
    if len(elements)!=len(data["elements"]): raise ValueError("Duplicate element")
    if not (width>0 and height>0): raise ValueError("Invalid texture resolution")
    bones=[]; models={}; used=set(); referenced=set()
    for index,(bone,parent,offset) in enumerate(hierarchy(data["outliner"])):
        if index>=64: raise ValueError("Too many bones")
        if any(bone.get("rotation",[0,0,0])): raise ValueError("Rotated bind bone not supported")
        pivot=bone["origin"]; bid=bone["uuid"]; model=f"{name}_{index}"
        if bid in used: raise ValueError("Duplicate bone")
        used.add(bid)
        cubes=[]
        for eid in bone["children"]:
            if isinstance(eid,dict): continue
            if eid not in elements or eid in referenced: raise ValueError("Unknown or duplicate cube")
            referenced.add(eid)
            e=elements[eid]
            if len(e["from"])!=3 or len(e["to"])!=3: raise ValueError("Invalid cuboid")
            if e["type"]!="cube" or any(e.get("rotation",[0,0,0])): raise ValueError("Only unrotated cubes supported")
            # Compress geometry into legal Java model bounds, restore size with display scale.
            lo=[8+(v-p)/4 for v,p in zip(e["from"],pivot)]
            hi=[8+(v-p)/4 for v,p in zip(e["to"],pivot)]
            if any(not math.isfinite(v) or v < -16 or v > 32 for v in lo+hi): raise ValueError("Cube outside model bounds")
            faces={}
            for side,face in e["faces"].items():
                if face["texture"] is None: continue
                if face["texture"]!=0: raise ValueError("Unsupported texture index")
                uv=[v*16/(width if i%2==0 else height) for i,v in enumerate(face["uv"])]
                faces[side]={"uv":uv,"texture":"#layer"}
                if face.get("rotation"): faces[side]["rotation"]=face["rotation"]
            cubes.append({"from":lo,"to":hi,"faces":faces})
        if cubes: models[model]={"ambientocclusion":False,"textures":{"layer":f"vephilim:item/{name}"},"elements":cubes,"display":{"fixed":{"scale":[1,1,1]}}}
        bones.append({"id":bid,"name":bone["name"],"parent":parent,"position":offset,"model":f"vephilim:{model}" if cubes else None,"geometryScale":4})
    if not bones or len(bones)>64: raise ValueError("Invalid bone count")
    if not models: raise ValueError("No visible bones")
    if not data["animations"]: raise ValueError("Animation required")
    clips=[]
    for anim in data["animations"]:
        duration=float(anim["length"])
        if not 0<duration<=60: raise ValueError("Invalid duration")
        tracks={}
        for bid,track in anim["animators"].items():
            if bid not in used: raise ValueError("Unknown bone")
            keys=[]
            for k in track["keyframes"]:
                if k["channel"]!="rotation" or len(k["data_points"])!=1: raise ValueError("Only numeric rotation channels supported")
                point=k["data_points"][0]
                values=[float(point[c]) for c in "xyz"]
                if not all(abs(v)<=36000 for v in values): raise ValueError("Invalid rotation")
                keys.append((float(k["time"]),values,k["interpolation"]))
            keys.sort()
            if not keys or any(not 0<=k[0]<=duration for k in keys) or len({k[0] for k in keys})!=len(keys): raise ValueError("Invalid keyframes")
            times=sorted(set([i/20 for i in range(math.ceil(duration*20))]+[duration]+[k[0] for k in keys]))
            tracks[bid]=[{"time":t,"rotation":sample(keys,t)} for t in times]
        clips.append({"name":anim["name"],"duration":duration,"loop":anim["loop"]=="loop","tracks":tracks})
    rig=json.dumps({"schema":1,"bones":bones,"animations":clips},allow_nan=False,separators=(",",":"))
    if len(rig.encode("utf-8"))>4_000_000: raise ValueError("Rig exceeds 4 MB")
    root=out/"assets"/"vephilim"
    texture=root/"textures"/"item"/(name+".png")
    texture.parent.mkdir(parents=True,exist_ok=True);texture.write_bytes(png)
    for model,obj in models.items():
        write(root/"models"/"item"/(model+".json"),obj)
        write(root/"items"/(model+".json"),{"model":{"type":"minecraft:model","model":f"vephilim:item/{model}"}})
    (out/"rig.json").write_text(rig,encoding="utf-8")
    return len(bones),len(clips)

if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("input",type=Path);p.add_argument("output",type=Path);p.add_argument("--name",required=True)
    a=p.parse_args()
    print(convert(json.loads(a.input.read_text(encoding="utf-8")),a.output,a.name))
