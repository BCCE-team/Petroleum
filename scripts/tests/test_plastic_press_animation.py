"""Exact Blockbench keyframes, moving group geometry and all client registrations."""
import json
import struct
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from java_selection import find_jdk
from materialize_sources import ROOT,registry,layers

PACKAGE=Path("src/main/java/buildcraft/petroleum")
SHARED=ROOT/"source-shared"/PACKAGE

class PlasticPressAnimationTest(unittest.TestCase):
    def test_exact_keyframes(self):
        jdk=None
        for major in (17,21,25):
            try:
                jdk=find_jdk(major)
                break
            except ValueError:
                continue
        if jdk is None:
            self.skipTest("JDK 17+ not found")
        with tempfile.TemporaryDirectory() as output:
            subprocess.run([jdk/"bin/javac","--release","17","-d",output,SHARED/"PlasticPressAnimation.java",
                            Path(__file__).with_name("PlasticPressAnimationTest.java")],check=True)
            subprocess.run([jdk/"bin/java","-cp",output,"buildcraft.petroleum.PlasticPressAnimationTest"],check=True)
        model=json.loads((ROOT/"scripts/data/plastic_press.bbmodel").read_text())
        animation=model["animations"][0]
        self.assertEqual(animation["length"],5)
        tracks={g["name"]:g["keyframes"] for g in animation["animators"].values()}
        for name,axis,times,positions in [
            ("06 Moving press head","y",[0,.5,1.2,2.15,2.7,5],[0,0,-9,-9,0,0]),
            ("10 Telescopic ram","y",[0,.5,1.2,2.15,2.7,5],[0,0,-9,-9,0,0]),
            ("07 Mold shuttle","x",[0,2.7,3.35,3.95,4.65,5],[0,0,20,20,0,0]),
        ]:
            self.assertEqual([k["time"] for k in tracks[name]],times)
            self.assertEqual([int(k["data_points"][0][axis]) for k in tracks[name]],positions)
            self.assertTrue(all(k["interpolation"]=="linear" for k in tracks[name]))
        self.assertEqual(len(tracks),3)

    def test_meshes_remain_inside_machine_at_all_keyframes(self):
        meshes=ROOT/"source-shared/src/main/resources/assets/buildcraftpetroleum/preview"
        for name,motions in [
            ("head",[(0,0),(0,-9/16)]),("ram",[(0,0),(0,-9/16)]),
            ("shuttle",[(0,0),(20/16,0)])
        ]:
            blob=(meshes/f"plastic_press_{name}.mesh").read_bytes()
            self.assertGreater(len(blob),0)
            self.assertEqual(len(blob)%80,0)
            for x,y,z,u,v in struct.iter_unpack(">5f",blob):
                self.assertTrue(0<=u<=1 and 0<=v<=1)
                for dx,dy in motions:
                    for rotation in range(4):
                        px=x+dx;py=y+dy;pz=z
                        if rotation==1:px,pz=4-pz,px
                        elif rotation==2:px,pz=5-px,4-pz
                        elif rotation==3:px,pz=pz,5-px
                        w,d=(5,4) if rotation%2==0 else (4,5)
                        self.assertTrue(0<=px<=w and 0<=py<=3 and 0<=pz<=d)

    def test_all_profiles_register_a_renderer(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    for layer in reversed(layers(target,row)):
                        p=layer/PACKAGE/f"{name}.java"
                        if p.is_file():return p.read_text()
                    self.fail(f"{target} missing {name}")
                loader={"fabric":"Fabric","forge":"Forge","neoforge":"Neo"}[row["source.platform"]]
                self.assertIn("AtmosphericDistillerPortEntity.registeredType()",source(loader+"PlasticPressRendererRegistration"))
                self.assertIn("PlasticPressRenderer::new",source(loader+"PlasticPressRendererRegistration"))
                renderer=source("PlasticPressRenderer")
                for token in ("PlasticPressRenderFrame.capture", "frame.geometry(", "frame.itemLocalX()", "shouldRender"):
                    self.assertIn(token,renderer)
                self.assertTrue("renderStatic(" in renderer or "state.product.submit(" in renderer)
                # No fixed sample output; use actual server-synced ItemStack.
                self.assertNotIn("Items.",renderer)
        self.assertIn("FabricPlasticPressRendererRegistration",
                      (ROOT/"source-platforms/fabric/src/main/resources/fabric.mod.json").read_text())

if __name__=="__main__":
    unittest.main()
