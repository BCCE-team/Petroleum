"""Exact user PNG, all effective menu registrations, and rendered-panel checks."""
import hashlib
import json
import os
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

class FuelPurifierGuiTest(unittest.TestCase):
 def test_original_texture_and_layout(self):
  p=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum/textures/gui/fuel_purifier.png'
  png=p.read_bytes()
  self.assertEqual(hashlib.sha256(png).hexdigest(),'26a891015b64f11caf9c313e014cc0c55fc4a6f5e113a969eaef068c18d2c9b8')
  self.assertEqual(struct.unpack('>II',png[16:24]),(256,256))
  menu=(SHARED/'FuelPurifierMenu.java').read_text()
  for token in ('WIDTH=176,HEIGHT=162,TANK_COUNT=2,COUNT=9','X={53,107},Y={27,13},W={16,16},H={38,38}',
                'FLOW_X=70,FLOW_Y=40,FLOW_W=36,FLOW_H=29','OUTPUT_X=107,OUTPUT_Y=57,OUTPUT_SLOT=0',
                'INVENTORY_FIRST=1,HOTBAR_FIRST=28,SLOT_COUNT=37','80+r*18','138,true',
                'DistillerMenuPlatform.outputSlot(items,OUTPUT_SLOT,OUTPUT_X,OUTPUT_Y)',
                'menuProductStack()','port.extractProduct(amount,true)','MachineLayout.PURIFIER,origin,facing',
                'stillValid(player)','tank.insert(f,BUCKET,false)!=BUCKET','tank.extract(f,BUCKET,true)!=BUCKET',
                'if(id!=0)return false','moveItemStackTo(stack,INVENTORY_FIRST,SLOT_COUNT,true)',
                'stack.getCount()>old.getCount()','if(!ItemStack.matches(stack,expected))return;'):
   self.assertIn(token,menu)
  self.assertNotIn('removed(Player',menu) # Menu never owns/drops sulfur on close.
  lang=json.loads((ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum/lang/en_us.json').read_text())
  for key in ('container.buildcraftpetroleum.fuel_purifier','gui.buildcraftpetroleum.fuel_purifier.output','item.buildcraftpetroleum.sulfur'):
   self.assertTrue(lang[key])

 def variants(self):
  out={}
  for target,row in registry().items():
   path=next(p/PACKAGE/'FuelPurifierScreen.java' for p in reversed(layers(target,row)) if (p/PACKAGE/'FuelPurifierScreen.java').is_file())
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
    self.assertIn('FuelPurifierMenu',source(platform+'Distiller'))
    self.assertIn('register(FuelPurifierMenu.type(),FuelPurifierScreen::new)',source(client))
    self.assertIn('return FuelPurifierMenu.provider',source('DistillerMenu'))
    slot=source('DistillerMenuPlatform').split('static Slot outputSlot(',1)[1]
    self.assertIn('mayPlace(ItemStack stack){return false;}',slot)
    self.assertIn('mayPickup(Player player){return container.stillValid(player);}',slot)
    if row['source.family']=='26.X' and 'Slot.Section.RESULT' in source('DistillerMenuPlatform'):
     self.assertIn('Slot.Section.RESULT',slot)
    screen=source('FuelPurifierScreen')
    for token in ('textures/gui/fuel_purifier.png','topPos+FuelPurifierMenu.Y[i],0,162,16,38',
                  '220,0,cols,FuelPurifierMenu.FLOW_H','textures/"+fraction.stillSprite()+".png',
                  '16-rows,width,rows,16,512','handleInventoryButtonClick','item.buildcraftpetroleum.sulfur',
                  '(imageWidth-font.width(title))/2,4'):
     self.assertIn(token,screen)
    self.assertNotIn('topPos+25',screen)
    self.assertNotIn('176,205',screen)

 def compiler(self):
  if ecj:=os.environ.get('PETROLEUM_TEST_ECJ'):
   if shutil.which('java') and Path(ecj).is_file():return ['java','-jar',ecj],['java']
   self.fail('PETROLEUM_TEST_ECJ does not identify a usable compiler')
  try:
   jdk=find_jdk(17)
   return [str(jdk/'bin/javac')],[str(jdk/'bin/java')]
  except ValueError:
   if not shutil.which('java'):self.skipTest('Java unavailable')
   java=['java'];javac=java+['-m','jdk.compiler/com.sun.tools.javac.Main']
   if subprocess.run(javac+['-version'],capture_output=True).returncode:self.skipTest('Java compiler unavailable')
   return javac,java

 def test_rendered_tanks_arrow_and_panel(self):
  javac,java=self.compiler()
  template=Path(__file__).with_name('FuelPurifierGuiRenderTest.java.in').read_text()
  variants=self.variants()
  self.assertEqual(len(variants),8)
  for path,targets in variants.items():
   with self.subTest(targets=targets),tempfile.TemporaryDirectory() as output:
    src=path.read_text()
    method=src.split('    private void drawPanel(',1)[1].split('    private List<Component> tankTooltip',1)[0]
    graphics=method.split()[0]
    method='    private void drawPanel('+method.replace('buildcraft.lib.client.render.fluid.FluidRenderer','FluidRenderer')
    code=template.replace('// @DRAW_PANEL@',method).replace('// @GRAPHICS@',f'static {graphics} graphics(){{return new {graphics}();}}')
    file=Path(output)/'FuelPurifierGuiRenderTest.java';file.write_text(code)
    subprocess.run(javac+(['-17','-proc:none'] if os.environ.get('PETROLEUM_TEST_ECJ') else ['--release','17'])+['-d',output,str(file)],check=True)
    assets=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
    subprocess.run(java+['-Djava.awt.headless=true','-cp',output,'buildcraft.petroleum.FuelPurifierGuiRenderTest',str(assets)],check=True)
if __name__=='__main__':unittest.main()
