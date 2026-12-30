"""Compile the actual eight screen drawing routines with a pixel-accurate graphics fixture."""
import hashlib,json,sys,tempfile,unittest,subprocess,os
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
PACKAGE='src/main/java/buildcraft/petroleum'
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
class VacuumGuiTest(unittest.TestCase):
 def test_every_profile(self):
  self.assertEqual(hashlib.sha256((ASSETS/'textures/gui/vacuum_distiller.png').read_bytes()).hexdigest(),'d0ad06aacd3a5c16dfeefc8197a96b4f92409a7541043c7475169de8766dcc1b')
  for target,row in registry().items():
   def read(name):return next(p/PACKAGE/(name+'.java') for p in reversed(layers(target,row)) if (p/PACKAGE/(name+'.java')).exists()).read_text()
   platform={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
   client='DistillerPreviewEntrypoint' if platform=='Fabric' else platform+'DistillerPreviewBootstrap'
   self.assertIn('register(VacuumDistillerMenu.type(),VacuumDistillerScreen::new)',read(client))
   self.assertIn('VacuumDistillerMenu.bind',read(platform+'Distiller'))
   menu=read('VacuumDistillerMenu')
   for token in ('X={44,98,98},Y={25,56,12},W={16,34,34},H={38,17,17}','79+r*18','137,true','stillValid(player)','tank.insert(f,BUCKET,false)!=BUCKET','tank.extract(f,BUCKET,true)!=BUCKET','if(id!=0)return false'):
    self.assertIn(token,menu)
   self.assertNotIn('CrackingMode',menu)
   self.assertIn('VacuumDistillerProcessing.RESIDUE_ID.equals(id)',read('VacuumDistillerScreen'))
   screen=read('VacuumDistillerScreen')
   self.assertIn('VacuumDistillerProcessing.RESIDUE_ID.equals(DistillerRegistry.name(f))?VacuumDistillerFluidNames.residue()',screen)
   self.assertNotIn('gui.buildcraftpetroleum.vacuum_distiller.residue',screen)
   names=read('VacuumDistillerFluidNames')
   self.assertIn('ChristmasNames.fluidName("buildcraftenergy",path',names)
   self.assertIn('OilIndustry.petroleumFluidDescriptionId(path)',names)
   self.assertIn('VacuumDistillerProcessing.RESIDUE_ID',names)
   textures=read('DistillerFluidTextures')
   self.assertIn('ChristmasFluidSprites.path("blocks/fluids/" + family + "/" + phase + "_still")',textures)
   for name in ('DistillerScreen','CrackingUnitScreen'):
    self.assertIn('DistillerFluidTextures.bcceStill("oil",phase)',read(name))
   self.assertIn('DistillerFluidTextures.bcceStill(family,phase)',screen)
   self.assertNotIn('gui.buildcraftpetroleum.vacuum_distiller.residue',json.loads((ASSETS/'lang/en_us.json').read_text()))
   # Existing downstream BCCE recipe and hot asphalt recipe are still present.
   found=[p for layer in layers(target,row) for p in (layer/'src/main/resources/data/buildcraftpetroleum').glob('recipe*/distiller/bitumen.json')]
   recipe=json.loads(found[-1].read_text());self.assertEqual(recipe['input'],{'fluid':'buildcraftenergy:oil_residue_heat_1','amount_mb':1000})
   self.assertEqual(recipe['outputs']['liquid'],{'fluid':'buildcraftpetroleum:bitumen','amount_mb':750})
 def test_render(self):
  java=['java'];javac=java+['-m','jdk.compiler/com.sun.tools.javac.Main']
  if os.environ.get('BCP_TEST_ECJ'):javac=java+['-jar',os.environ['BCP_TEST_ECJ'],'-21','-proc:none']
  template=Path(__file__).with_name('VacuumDistillerGuiRenderTest.java.in').read_text()
  variants={}
  for target,row in registry().items():
   p=next(p/PACKAGE/'VacuumDistillerScreen.java' for p in reversed(layers(target,row)) if (p/PACKAGE/'VacuumDistillerScreen.java').exists())
   variants.setdefault(p,[]).append(target)
  self.assertEqual(len(variants),8)
  for p,targets in variants.items():
   with self.subTest(targets=targets),tempfile.TemporaryDirectory() as d:
    source=p.read_text()
    helper=source.split(' fluidTexture(String id){',1)[1].split('    private void drawPanel(',1)[0]
    helper='    private static ResourceLocation fluidTexture(String id){'+helper
    method=source.split('    private void drawPanel(',1)[1].split('    private List<Component> tankTooltip',1)[0]
    g=method.split()[0]
    textures=(ROOT/'source-shared'/PACKAGE/'DistillerFluidTextures.java').read_text()
    textures=textures[textures.index('final class DistillerFluidTextures'):].replace('final class DistillerFluidTextures','static final class DistillerFluidTextures',1)
    code=template.replace('// @SEASONAL_HELPER@',textures).replace('// @FLUID_TEXTURE@',helper).replace('// @DRAW_PANEL@','    private void drawPanel('+method.replace('buildcraft.lib.client.render.fluid.FluidRenderer','FluidRenderer')).replace('// @GRAPHICS@',f'static {g} graphics(){{return new {g}();}}').replace('GRAPHICS_TYPE',g)
    f=Path(d)/'VacuumDistillerGuiRenderTest.java';f.write_text(code)
    subprocess.run(javac+['-d',d,str(f)],check=True)
    subprocess.run(java+['-Djava.awt.headless=true','-cp',d,'buildcraft.petroleum.VacuumDistillerGuiRenderTest',str(ASSETS)],check=True)
if __name__=='__main__':unittest.main()
