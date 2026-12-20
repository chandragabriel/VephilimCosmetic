import unittest, tempfile, base64, json
from pathlib import Path
from bbmodel_import import convert, sample

class ConverterTest(unittest.TestCase):
    def test_linear(self):
        self.assertEqual(sample([(0,[0,0,0],"linear"),(1,[0,90,0],"linear")],.5),[0,45,0])
    def test_catmull(self):
        self.assertEqual(sample([(0,[0,0,0],"catmullrom"),(1,[0,90,0],"catmullrom")],.5),[0,45,0])
    def fixture(self):
        png="iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII="
        data={"textures":[{"source":"data:image/png;base64,"+png}],"resolution":{"width":16,"height":16},"elements":[{"uuid":"cube","type":"cube","from":[0,0,0],"to":[16,16,0],"faces":{"north":{"texture":0,"uv":[0,0,16,16]}}}],"outliner":[{"uuid":"bone","name":"wing","origin":[0,0,0],"children":["cube"]}],"animations":[{"name":"kepak","length":2,"loop":"loop","animators":{"bone":{"keyframes":[{"channel":"rotation","time":0,"interpolation":"catmullrom","data_points":[{"x":0,"y":0,"z":0}]},{"channel":"rotation","time":2,"interpolation":"catmullrom","data_points":[{"x":0,"y":0,"z":0}]}]}}}]}
        return data
    def test_nested(self):
        data=self.fixture()
        parent=data["outliner"][0]
        parent["origin"]=[0,16,0]
        parent["children"]=[{"uuid":"child","origin":[8,16,0],"name":"tip","children":["cube"]}]
        with tempfile.TemporaryDirectory() as d:
            out=Path(d)
            self.assertEqual(convert(data,out,"nested"),(2,1))
            a,b=json.loads((out/"rig.json").read_text())["bones"]
            self.assertIsNone(a["model"])
            self.assertEqual(b["position"],[.5,0,0])
            self.assertEqual(b["parent"],"bone")
            self.assertTrue((out/"assets/vephilim/items/nested_1.json").is_file())
    def test_reject_duplicate_cube(self):
        data=self.fixture()
        data["outliner"][0]["children"].append("cube")
        with tempfile.TemporaryDirectory() as d:
            with self.assertRaises(ValueError): convert(data,Path(d),"duplicate")
    def test_reject_empty_animations(self):
        data=self.fixture()
        data["animations"]=[]
        with tempfile.TemporaryDirectory() as d:
            with self.assertRaises(ValueError): convert(data,Path(d),"empty")
    def test_fixture(self):
        data=self.fixture()
        with tempfile.TemporaryDirectory() as d:
            out=Path(d)
            self.assertEqual(convert(data,out,"animated_wings"),(1,1))
            rig=json.loads((out/"rig.json").read_text())
            self.assertEqual(len(rig["animations"][0]["tracks"]["bone"]),41)
            self.assertTrue((out/"assets/vephilim/items/animated_wings_0.json").is_file())
if __name__=="__main__": unittest.main()
