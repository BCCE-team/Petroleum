"""Ensure every loader source profile wires the native press recipe, storage and transfer APIs.
The behavioral Java fixture is run alongside the polymerization fixture."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers

PACKAGE='src/main/java/buildcraft/petroleum'
class PlasticPressProcessingTest(unittest.TestCase):
    def test_every_profile(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    return next(p/PACKAGE/(name+'.java') for p in reversed(layers(target,row))
                                if (p/PACKAGE/(name+'.java')).is_file()).read_text()
                layout=source('MachineLayout')
                self.assertIn('PRESS',layout)
                storage=source('DistillerStorage')
                self.assertIn('PetroleumFraction.LIQUID_PLASTIC',storage)
                self.assertIn('final ItemStack insertProduct',storage)
                self.assertIn('final boolean itemPortAccepts',storage)
                self.assertIn('final ItemStack pressRenderStack',storage)
                self.assertIn('PlasticPressSync.send(this)',storage)
                self.assertIn('chunkMap.getPlayers(chunk,false)',source('PlasticPressSync'))
                self.assertNotIn('sendBlockUpdated',source('PlasticPressSync'))
                self.assertIn('BundleStorage.sameItem',storage)
                persistence=source('DistillerStoragePersistence')
                self.assertIn('"PressRecipe"',persistence)
                self.assertIn('"PressPreview"',persistence)
                self.assertIn('ClientboundBlockEntityDataPacket.create(this)',persistence)
                port=('Fabric' if target.endswith('-fabric') else 'Neo' if target.endswith('-neoforge') else 'Forge')
                native=source(port+'DistillerPorts')
                self.assertIn('AtmosphericDistillerBlock.isItemInput',native)
                self.assertIn('AtmosphericDistillerBlock.isItemOutput',native)
                self.assertIn('MachineLayout.of(port.getBlockState())==MachineLayout.PRESS||!port.productStack().isEmpty()',native)
                proc=source('PlasticPressProcessing')
                self.assertIn('PlasticPressRecipes.plasticCostMb(recipe)*DistillerStorage.UNIT',proc)
                self.assertIn('PlasticPressRecipes.obsidianCost',proc)
                self.assertIn('DistillerConstruction.machinePattern',proc)
                self.assertIn('controller.finishPressBatch(COST)',proc)
                self.assertIn('input.amount()<batch',proc)
                self.assertIn('input.amount()-batch',proc)
                self.assertIn('plastic_press.liquid_cost",PlasticPressRecipes.plasticCostMb(recipe)',source('PlasticPressScreen'))
                self.assertIn('!PlasticPressRecipes.hasAdditive(recipe,items.getItem(ADDITIVE_SLOT))',source('PlasticPressMenu'))
                self.assertIn('plastic_press.obsidian_cost",PlasticPressRecipes.obsidianCost(recipe)',source('PlasticPressScreen'))
                if port=='Fabric':
                    adapter=source('PolymerizerNativeOutput')
                    self.assertIn('port.insertProduct(offered,false)',adapter)
                    self.assertIn('updateSnapshots(tx);',adapter)
                    self.assertIn('readSnapshot',adapter)
                elif 'ResourceHandler' in native:
                    self.assertIn('port.insertProduct(stack,false)',native)
                    self.assertIn('revertToSnapshot',native)
                else:
                    adapter=source('PolymerizerOutput')
                    self.assertIn('port.insertProduct(stack,!simulate)',adapter)
                    self.assertIn('port.itemPortAccepts(stack)',adapter)
if __name__=='__main__':unittest.main()
