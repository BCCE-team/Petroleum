"""Exact user PNG, all effective menu registrations, and rendered-panel/scroll checks."""
import hashlib
import json
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from java_selection import find_jdk
PACKAGE='src/main/java/buildcraft/petroleum'
SHARED=ROOT/'source-shared'/PACKAGE

class PlasticPressGuiTest(unittest.TestCase):
 def test_original_texture_and_layout(self):
  p=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum/textures/gui/plastic_press.png'
  png=p.read_bytes()
  self.assertEqual(hashlib.sha256(png).hexdigest(),'c8d39bb2594c0e831d1721b2ea64802f2b51fdd3f819c655ff71fde536ae8e96')
  self.assertEqual(struct.unpack('>II',png[16:24]),(256,256))
  menu=(SHARED/'PlasticPressMenu.java').read_text()
  for token in ('WIDTH=176,HEIGHT=214','TANK_X=8,TANK_Y=52,TANK_W=16,TANK_H=38',
                'DYE_X=8,DYE_Y=22,ADDITIVE_X=8,ADDITIVE_Y=104,OUTPUT_X=153,OUTPUT_Y=60',
                'FLOW_X=132,FLOW_Y=63,FLOW_W=18,FLOW_H=9','132+r*18','190,true',
                'DYE_PART=1, ADDITIVE_PART=3, OUTPUT_PART=9','stack->false','menuProductStack()',
                'MachineLayout.PRESS,origin,facing','stillValid(player)','tank.insert(f,BUCKET,false)!=BUCKET',
                'recipe>=recipeCount()','selectPressRecipe(-1)'):
   self.assertIn(token,menu)
  lang=json.loads((ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum/lang/en_us.json').read_text())
  for key in ('container.buildcraftpetroleum.plastic_press','gui.buildcraftpetroleum.plastic_press.cost',
              'gui.buildcraftpetroleum.plastic_press.dye','gui.buildcraftpetroleum.plastic_press.additive',
              'gui.buildcraftpetroleum.plastic_press.not_colorable'):
   self.assertTrue(lang[key])
  self.assertEqual(lang["gui.buildcraftpetroleum.plastic_press.additive"],"Additional material")
  self.assertEqual(lang["gui.buildcraftpetroleum.plastic_press.liquid_cost"],"Plastic: %s mB")
  self.assertIn("obsidian",lang["gui.buildcraftpetroleum.plastic_press.obsidian_required"].lower())

 def variants(self):
  out={}
  for target,row in registry().items():
   path=next(p/PACKAGE/'PlasticPressScreen.java' for p in reversed(layers(target,row)) if (p/PACKAGE/'PlasticPressScreen.java').is_file())
   out.setdefault(path,[]).append(target)
  return out

 def test_every_effective_loader(self):
  for target,row in registry().items():
   with self.subTest(target=target):
    def source(name):
     for layer in reversed(layers(target,row)):
      p=layer/PACKAGE/(name+'.java')
      if p.is_file():return p.read_text()
     self.fail(f'{target} missing {name}')
    platform={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
    client='DistillerPreviewEntrypoint' if platform=='Fabric' else platform+'DistillerPreviewBootstrap'
    self.assertIn('PlasticPressMenu',source(platform+'Distiller'))
    self.assertIn('register(PlasticPressMenu.type(),PlasticPressScreen::new)',source(client))
    self.assertIn('return PlasticPressMenu.provider',source('DistillerMenu'))
    self.assertIn('boolean mayPlace(ItemStack stack)',source('DistillerMenuPlatform'))
    self.assertIn('PlasticPressGuiLayout.recipeAt',source('PlasticPressScreen'))
    self.assertIn('PlasticPressGuiLayout.dragRow',source('PlasticPressScreen'))
    self.assertIn('PlasticPressGuiLayout.wheelRow',source('PlasticPressScreen'))
    self.assertIn('handleInventoryButtonClick',source('PlasticPressScreen'))
    self.assertNotIn('menu.energy()',source('PlasticPressScreen'))
    screen=source('PlasticPressScreen')
    self.assertIn('(imageWidth-font.width(title))/2,5,',screen)
    self.assertNotIn('scrollable?0xff',screen)
    if row['source.family']=='old':
     self.assertIn('"minecraft","textures/gui/container/stonecutter.png"',screen)
     self.assertIn('scrollable?176:188,0,sw,sh,256,256',screen)
    else:
     self.assertIn('"minecraft","textures/gui/sprites/container/stonecutter/"',screen)
     self.assertIn('scrollable?"scroller.png":"scroller_disabled.png"',screen)


 def compiler(self):
  try:
   jdk=find_jdk(17)
   return [str(jdk/'bin/javac')],[str(jdk/'bin/java')]
  except ValueError:
   if not shutil.which('java'):self.skipTest('Java unavailable')
   java=['java'];javac=java+['-m','jdk.compiler/com.sun.tools.javac.Main']
   if subprocess.run(javac+['-version'],capture_output=True).returncode:self.skipTest('Java compiler unavailable')
   return javac,java

 def test_scroll_and_click_boundaries(self):
  javac,java=self.compiler()
  with tempfile.TemporaryDirectory() as output:
   subprocess.run(javac+['--release','17','-d',output,str(SHARED/'PlasticPressGuiLayout.java'),str(Path(__file__).with_name('PlasticPressGuiLayoutTest.java'))],check=True)
   subprocess.run(java+['-cp',output,'buildcraft.petroleum.PlasticPressGuiLayoutTest'],check=True)

 def test_rendered_tank_recipe_and_progress(self):
  javac,java=self.compiler()
  template=Path(__file__).with_name('PlasticPressGuiRenderTest.java.in').read_text()
  variants=self.variants()
  self.assertEqual(len(variants),8)
  for path,targets in variants.items():
   with self.subTest(targets=targets),tempfile.TemporaryDirectory() as output:
    src=path.read_text()
    helpers='    private void sprite('+src.split('    private void sprite(',1)[1].split('    private void tooltip(',1)[0]
    panel='    private int row()'+src.split('    private int row()',1)[1].split('    private void hoverPanel(',1)[0]
    graphics=src.split('    private void drawPanel(',1)[1].split()[0]
    texture=re.search(r'private static final (?:Identifier|ResourceLocation) TEXTURE=.*?;',src).group(0)
    code=template.replace('// @TEXTURE@',texture).replace('// @DRAW_PANEL@',helpers+panel).replace('// @GRAPHICS@',f'static {graphics} graphics(){{return new {graphics}();}}')
    file=Path(output)/'PlasticPressGuiRenderTest.java';file.write_text(code)
    subprocess.run(javac+['--release','17','-d',output,str(SHARED/'PlasticPressGuiLayout.java'),str(file)],check=True)
    assets=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
    subprocess.run(java+['-Djava.awt.headless=true','-cp',output,'buildcraft.petroleum.PlasticPressGuiRenderTest',str(assets)],check=True)

if __name__=='__main__':unittest.main()
