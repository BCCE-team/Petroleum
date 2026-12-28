"""Construction material selection and preview/persistence across source families."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import registry,layers,ROOT
class PressCopperTest(unittest.TestCase):
    def test_effective_material_routes(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                files={}
                for layer in layers(target,row):
                    for p in (layer/'src/main/java').rglob('*.java'):
                        files[p.name]=p.read_text(encoding='utf-8')
                source=files['DistillerConstruction.java']
                self.assertIn('layout==MachineLayout.PRESS?DistillerCopperBlock.value():Blocks.IRON_BLOCK',source)
                helper=files['DistillerCopperBlock.java']
                if target=='1.19.2-forge':
                    self.assertIn('return Blocks.COPPER_BLOCK;',helper)
                    self.assertNotIn('import net.minecraft.core.registries.BuiltInRegistries;',helper)
                else:
                    self.assertIn('"minecraft:copper_block".equals(BuiltInRegistries.BLOCK.getKey(block).toString())',helper)
                self.assertNotIn('BuiltInRegistries',source)
                self.assertIn('Search plastic=search(level,clicked,MachineLayout.PRESS,facing);',source)
                self.assertNotIn('Blocks.IRON_BLOCK.defaultBlockState();\n            if(!ready',source)
                self.assertIn('if(formation&&copper)markCopper(level,target);',source)
                self.assertIn('pressCopperAssembly()',source)
                self.assertIn('constructionBlock(target.selection().layout())',files['DistillerHoldServer.java'])
                self.assertIn('state.is(DistillerConstruction.constructionBlock(p.layout()))',files['DistillerClientPreview.java'])
                hook=files.get('DistillerGhostRegionMixin.java',files.get('DistillerRenderRegionMixin.java',''))
                self.assertIn('DistillerPreviewOcclusion.hideMaterial(pos,',hook)
                self.assertNotIn('Blocks.IRON_BLOCK',hook)
                self.assertIn('DistillerClientPreview.hides(pos,state)',files['DistillerPreviewOcclusion.java'])
                store=files['DistillerStoragePersistence.java']
                self.assertIn('PressCopperAssembly',store)
                self.assertIn('if(pressCopperAssembly)tag.putInt("PressCopperAssembly",1)',store)
if __name__=='__main__':unittest.main()
