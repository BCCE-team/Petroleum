"""GUI registration, exact source geometry and transfer constraints."""
import hashlib
import json
import struct
import re, shutil, subprocess, tempfile
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from java_selection import find_jdk
PACKAGE='src/main/java/buildcraft/petroleum'
SHARED=ROOT/'source-shared'/PACKAGE

class PolymerizationGuiTest(unittest.TestCase):
 def test_original_texture_and_layout(self):
  p=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum/textures/gui/polymerization.png'
  png=p.read_bytes()
  self.assertEqual(hashlib.sha256(png).hexdigest(),'6119bc362d6d2472ac1573982346d1e05c388a818a2dbb259974a4665b742a42')
  self.assertEqual(struct.unpack('>II',png[16:24]),(256,256))
  menu=(SHARED/'PolymerizationUnitMenu.java').read_text()
  for token in ('WIDTH=176,HEIGHT=161,TANK_COUNT=2','X={53,107},Y={25,25},W={16,16},H={38,38}',
                'TANK_PARTS={5,9}','FLOW_X=70,FLOW_Y=38,FLOW_W=36,FLOW_H=9','COUNT=9','79+r*18','137,true',
                'if(id!=0)return false','tank.insert(f,BUCKET,false)!=BUCKET','tank.extract(f,BUCKET,true)!=BUCKET',
                'MachineLayout.POLYMERIZER,origin,facing','stillValid(player)'):
   self.assertIn(token,menu)
  layout=(SHARED/'MachineLayout.java').read_text()
  self.assertIn('part==inputPart ? Direction.WEST : part==9 ? Direction.EAST',layout)
  lang=json.loads((ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum/lang/en_us.json').read_text())
  for key in ('container.buildcraftpetroleum.polymerization_unit','gui.buildcraftpetroleum.polymerization_unit.output'):
   self.assertTrue(lang[key])

 def test_every_effective_loader(self):
  for target,row in registry().items():
   with self.subTest(target=target):
    def source(name):
     for layer in reversed(layers(target,row)):
      p=layer/PACKAGE/f'{name}.java'
      if p.is_file():return p.read_text()
     self.fail(f'{target} missing {name}')
    platform={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
    client='DistillerPreviewEntrypoint' if platform=='Fabric' else platform+'DistillerPreviewBootstrap'
    self.assertIn('PolymerizationUnitMenu',source(platform+'Distiller'))
    self.assertIn('register(PolymerizationUnitMenu.type(),PolymerizationUnitScreen::new)',source(client))
    screen=source('PolymerizationUnitScreen')
    for token in ('textures/gui/polymerization.png','topPos+25,0,161,16,38','220,0,cols,PolymerizationUnitMenu.FLOW_H',
                  'if(gas){','FluidRenderer.drawFluidForGui','textures/"+fraction.stillSprite()+".png','16-rows,width,rows,16,512','handleInventoryButtonClick','(imageWidth-font.width(title))/2,3'):
     self.assertIn(token,screen)
    self.assertNotIn('menu.energy()',screen)
    self.assertNotIn('CrackingMode',screen)
    self.assertIn('!port.productStack().isEmpty()',source(platform+'DistillerPorts'))
    self.assertIn('return PolymerizationUnitMenu.provider',source('DistillerMenu'))
 def test_rendered_tank_pixels(self):
  # Run each distinct, unmodified drawPanel body against a recording,
  # alpha-compositing Java canvas. No game or graphics driver required.
  try:
   jdk=find_jdk(17)
   javac=[str(jdk/'bin/javac')];java=[str(jdk/'bin/java')]
  except ValueError:
   if not shutil.which('java'):self.skipTest('Java unavailable')
   java=['java'];javac=java+['-m','jdk.compiler/com.sun.tools.javac.Main']
   if subprocess.run(javac+['-version'],capture_output=True).returncode:self.skipTest('Java compiler unavailable')
  template=Path(__file__).with_name('PolymerizationTankRenderTest.java.in').read_text()
  variants={}
  for target,row in registry().items():
   path=next(p/PACKAGE/'PolymerizationUnitScreen.java' for p in reversed(layers(target,row)) if (p/PACKAGE/'PolymerizationUnitScreen.java').is_file())
   variants.setdefault(path,[]).append(target)
  self.assertEqual(len(variants),8)
  for path,targets in variants.items():
   with self.subTest(targets=targets),tempfile.TemporaryDirectory() as output:
    src=path.read_text()
    method=src.split('    private void drawPanel(',1)[1].split('    private List<Component> tankTooltip',1)[0]
    graphics=method.split()[0]
    # The gas routine is mocked only to record its coordinate order.
    method='    private void drawPanel('+method.replace('buildcraft.lib.client.render.fluid.FluidRenderer','FluidRenderer')
    code=template.replace('// @DRAW_PANEL@',method).replace('// @GRAPHICS@',f'static {graphics} graphics(){{return new {graphics}();}}')
    file=Path(output)/'PolymerizationTankRenderTest.java';file.write_text(code)
    subprocess.run(javac+['--release','17','-d',output,str(file)],check=True)
    assets=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
    subprocess.run(java+['-Djava.awt.headless=true','-cp',output,'buildcraft.petroleum.PolymerizationTankRenderTest',str(assets)],check=True)
if __name__=='__main__':unittest.main()
