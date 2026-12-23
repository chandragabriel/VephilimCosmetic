import json, tempfile, unittest
from pathlib import Path
import hmc_rig as rig
import test_bbmodel_import as fixtures

class TestHmcFrames(unittest.TestCase):
    def test_rotation(self):
        for xyz in [(11,21,-23),(-76,90,11),(10,-90,20),(20,115,77)]:
            m=rig.rot(xyz)
            n=rig.rot(list(rig.angles(m).values()))
            for a,b in zip(sum(m,[]),sum(n,[])): self.assertAlmostEqual(a,b,places=5)

    def test_parent_pivot(self):
        bones=[dict(id="p",parent=None,offset=[0,0,0],cubes=[]),
               dict(id="c",parent="p",offset=[4,0,0],cubes=[rig.cube([0]*3,[1]*3,"rim")])]
        cube=next(rig.pose(bones,{"p":[(0,[0,0,90],"linear")]},0))
        self.assertEqual(cube["rotation"]["origin"],[8,10,8])

    def test_convert(self):
        with tempfile.TemporaryDirectory() as tmp:
            out=Path(tmp)
            data=fixtures.ConverterTest().fixture()
            data["animations"][0]["name"]="idle"
            src=out/"wing.bbmodel"
            src.write_text(json.dumps(data))
            rig.import_model(src,out,"wing",[0,-19,-6])
            self.assertEqual(len(list(out.glob("**/items/wing/*.json"))),20)
            self.assertTrue(list(out.rglob("wing.png")))

    def test_models(self):
        with tempfile.TemporaryDirectory() as tmp:
            out=Path(tmp)
            rig.demos(out)
            root=out/"plugins/ItemsAdder/contents/vephilim_rig/resourcepack/vephilim_rig"
            items=list((root/"items").rglob("*.json"))
            self.assertEqual(len(items),88)
            for f in items:
                model=json.loads(f.read_text())["model"]["model"].split(":")[1]
                m=json.loads((root/"models"/(model+".json")).read_text())
                self.assertTrue(m["elements"])
                for cube in m["elements"]:
                    for face in cube["faces"].values():
                        self.assertIn(face["texture"][1:],m["textures"])
