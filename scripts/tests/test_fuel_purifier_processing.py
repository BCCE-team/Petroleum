"""Cross-profile server wiring for the fuel purifier.
Behavioral JVM fixture runs with test_polymerization_processing.py.
"""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import registry,layers

PACKAGE='src/main/java/buildcraft/petroleum'
class FuelPurifierProcessingWiringTest(unittest.TestCase):
    def test_all_profiles(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    return next(p/PACKAGE/(name+'.java') for p in reversed(layers(target,row))
                                if (p/PACKAGE/(name+'.java')).is_file()).read_text()
                prefix={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
                registration=source(prefix+'Distiller')
                for fragment in ('"fuel_purifier_part"','MachineLayout.PURIFIER','FuelPurifierMenu.createType' if prefix=='Fabric' else 'FuelPurifierMenu::createType','FuelPurifierMenu.bind'):
                    self.assertIn(fragment,registration)
                self.assertIn('purifier',source(prefix+'DistillerPorts'))
                self.assertIn('FuelPurifierProcessing.tick',source('AtmosphericDistillerBlock'))
                self.assertIn('FuelPurifierShapes.shape',source('AtmosphericDistillerBlock'))
                self.assertIn('FuelPurifierMenu.provider',source('DistillerMenu'))
                storage=source('DistillerStorage')
                self.assertIn('FuelPurifierProcessing.acceptsFeed',storage)
                self.assertIn('purifierProductPort()',storage)
                self.assertIn('stack.is(FuelPurifierContent.sulfur())',storage)
                self.assertIn('batchFeedController()?crackingBatch',storage)
                persistence=source('DistillerStoragePersistence')
                self.assertIn('"CrackingBatch"',persistence)
                self.assertIn('"PolymerProduct"',persistence)
                construction=source('DistillerConstruction')
                self.assertLess(construction.index('Search polymer=search'),construction.index('Search clean=search'))
                self.assertIn('if(polymer.ambiguous()) return null;',construction)
                self.assertIn('MachineLayout.PURIFIER,clean.origin()',construction)
                self.assertIn('!port.productStack().isEmpty()',construction)
                self.assertIn('extends ProtectedMultiblockBlock',source('AtmosphericDistillerBlock'))
if __name__=='__main__':unittest.main()
