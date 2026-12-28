"""Layout and registration constraints for the GUI of the 6x3x8 cracking unit."""
import json
import re
import struct
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, layers

PACKAGE="src/main/java/buildcraft/petroleum/"
SHARED=ROOT/"source-shared"/PACKAGE

class CrackingGuiTest(unittest.TestCase):
    def test_layout_and_mode_catalogs(self):
        menu=(SHARED/"CrackingUnitMenu.java").read_text()
        self.assertIn("WIDTH=176,HEIGHT=161,TANK_COUNT=3",menu)
        self.assertIn("X={44,98,98},Y={25,56,12},W={16,34,34},H={38,17,17}",menu)
        self.assertIn("79+r*18",menu)
        self.assertIn("137,true",menu)
        self.assertIn("COUNT=16",menu)
        self.assertIn("FLOW_X=61,FLOW_Y=11,FLOW_W=36,FLOW_H=63",menu)
        self.assertIn("MODE_X=107,MODE_Y=34,MODE_SIZE=16,MODE_BUTTON_BASE=3",menu)
        self.assertIn("CrackingMode.validId(modeId)",menu)
        self.assertIn("controller.selectCrackingMode",menu)
        self.assertIn("controller.crackingMode().id",menu)
        processing=(SHARED/"CrackingUnitProcessing.java").read_text()
        self.assertIn("TANK_PARTS={3,11,15}",processing)
        self.assertIn("FUEL_RECIPES=List.of(",processing)
        self.assertIn("POLYMER_RECIPES=List.of(",processing)
        self.assertIn("recipe(controller.crackingMode(),input.fluid())",processing)
        self.assertIn("if(r==null){controller.resetProgress();return false;}",processing)
        self.assertLess(processing.index("if(r==null)"),processing.index("controller.advanceProgress()"))
        for token in ("a.produce(one,first,false)","b.produce(two,second,false)","machinePattern"):
            self.assertLess(processing.index(token),processing.index("input.replaceContents"))
        self.assertIn("if(id!=0)return false",menu)
        self.assertIn("DistillerProcessing.productFromBucket",menu)
        self.assertIn("MachineLayout.CRACKER,origin,facing",menu)
        data=(ROOT/"source-shared/src/main/resources/assets/buildcraftpetroleum/textures/gui/cracking.png").read_bytes()
        self.assertEqual(struct.unpack(">II",data[16:24]),(256,256))
        lang=json.loads((ROOT/"source-shared/src/main/resources/assets/buildcraftpetroleum/lang/en_us.json").read_text())
        for key in ("container.buildcraftpetroleum.cracking_unit","gui.buildcraftpetroleum.cracking_unit.primary","gui.buildcraftpetroleum.cracking_unit.secondary"):
            self.assertTrue(lang[key])

    def test_exact_mode_recipes(self):
        processing=(SHARED/"CrackingUnitProcessing.java").read_text()
        expected={
            "FUEL_RECIPES": [
                ("NAPHTHA","AI_92",800,"PETROLEUM_GAS",200),
                ("AI_92","AI_95",1000,None,0),
                ("AI_95","AI_98",1000,None,0),
                ("VACUUM_GAS_OIL","NAPHTHA",600,"GAS_OIL",400),
                ("GAS_OIL","NAPHTHA",700,"PETROLEUM_GAS",300),
            ],
            "POLYMER_RECIPES": [
                ("PETROLEUM_GAS","POLYMER_FEEDSTOCK",1000,None,0),
                ("NAPHTHA","POLYMER_FEEDSTOCK",2000,None,0),
            ],
        }
        for key, recipes in expected.items():
            text=processing.split(key+"=List.of(",1)[1].split(");",1)[0]
            rows=re.findall(r"new Recipe\(PetroleumFraction\.([A-Z_0-9]+),PetroleumFraction\.([A-Z_0-9]+),(\d+),(?:PetroleumFraction\.([A-Z_0-9]+)|null),(\d+)\)",text)
            actual=[(feed,primary,int(a),secondary or None,int(b)) for feed,primary,a,secondary,b in rows]
            self.assertEqual(actual,recipes)
            if key=="FUEL_RECIPES":self.assertTrue(all(a+b==1000 for _,_,a,_,b in actual))
            self.assertEqual(len({r[0] for r in actual}),len(actual))
        self.assertIn("second>0&&(two==Fluids.EMPTY||b.produce(two,second,false)!=second)",processing)
        self.assertIn("if(second>0)b.replaceContents",processing)
        self.assertIn("controller.prepareCrackingBatch(r.feed().id)",processing)
        storage=(SHARED/"DistillerStorage.java").read_text()
        self.assertIn('progress=0;crackingBatch="";',storage)
        self.assertIn("crackingBatch=crackingController()&&PetroleumFraction.byId(feed)!=null?feed",storage)
        self.assertIn("if(crackingController()&&crackingBatch.isEmpty())progress=0",storage)
        # The new products are recognized for tank rendering and bucket transfer,
        # but the atmospheric distillation recipe stays exactly as before.
        distillation=(SHARED/"DistillerProcessing.java").read_text()
        self.assertIn("PetroleumFraction.byFluidId(fluidId)",distillation)
        self.assertIn("PetroleumFraction.values()",distillation)
        mode=(SHARED/"CrackingMode.java").read_text()
        self.assertIn('FUEL(0,16,"fuel")',mode)
        self.assertIn('POLYMER_FEEDSTOCK(1,0,"polymer_feedstock")',mode)
        lang=json.loads((ROOT/"source-shared/src/main/resources/assets/buildcraftpetroleum/lang/en_us.json").read_text())
        for key in ("fuel","polymer_feedstock","switch"):
            self.assertTrue(lang["gui.buildcraftpetroleum.cracking_unit.mode."+key])

    def test_every_target_registers_gui_and_real_ports(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def effective(name):
                    for layer in reversed(layers(target,row)):
                        p=layer/(PACKAGE+name+".java")
                        if p.is_file():return p.read_text()
                    self.fail(f"{target} has no {name}")
                loader=row["source.platform"]
                platform={"forge":"Forge","fabric":"Fabric","neoforge":"Neo"}[loader]
                client="DistillerPreviewEntrypoint" if loader=="fabric" else platform+"DistillerPreviewBootstrap"
                screen=effective("CrackingUnitScreen")
                self.assertIn("CrackingUnitMenu.createType",effective(platform+"Distiller").replace("CrackingUnitMenu::createType","CrackingUnitMenu.createType"))
                self.assertIn('register(CrackingUnitMenu.type(),CrackingUnitScreen::new)',effective(client))
                self.assertIn("textures/gui/cracking.png",screen)
                self.assertIn("leftPos+44,topPos+25,0,161,16,38",screen)
                self.assertIn("leftPos+98,topPos+12,17,161,34,17",screen)
                self.assertIn("leftPos+98,topPos+56,17,161,34,17",screen)
                self.assertIn("220,0,cols,CrackingUnitMenu.FLOW_H",screen)
                self.assertIn("dx+=16",screen)
                self.assertIn("handleInventoryButtonClick",screen)
                self.assertIn("menu.mode().textureX,hovered?240:224",screen)
                self.assertIn("CrackingUnitMenu.MODE_BUTTON_BASE+menu.mode().other().id",screen)
                self.assertIn("CrackingMode",effective("DistillerStorage"))
                self.assertEqual(effective("DistillerStoragePersistence").count('"CrackingMode"'),2)
                self.assertEqual(effective("DistillerStoragePersistence").count('"CrackingBatch"'),2)
                self.assertNotIn("menu.energy()",screen)
                self.assertIn("CrackingUnitMenu.provider",effective("DistillerMenu"))
                self.assertIn("CrackingUnitProcessing.tick",effective("AtmosphericDistillerBlock"))
                self.assertIn("layout.energyPart",effective("DistillerStorage"))

if __name__=="__main__":unittest.main()
