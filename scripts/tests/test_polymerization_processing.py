"""Cross-profile wiring for the liquid-plastic recipe, plus a JVM test of the actual
shared machine, storage and processing classes against an isolated world fixture."""
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, layers
from java_selection import find_jdk

PACKAGE='src/main/java/buildcraft/petroleum'
SHARED=ROOT/'source-shared'/PACKAGE

class PolymerizationProcessingTest(unittest.TestCase):
    def test_all_profiles(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    for layer in reversed(layers(target,row)):
                        p=layer/PACKAGE/(name+'.java')
                        if p.is_file():return p.read_text()
                    self.fail(f'{target}: missing {name}')
                self.assertIn('PolymerizationProcessing.tick(server,pos,actual,controller)',source('AtmosphericDistillerBlock'))
                self.assertNotIn('|| layout==MachineLayout.POLYMERIZER) return null',source('AtmosphericDistillerBlock'))
                self.assertIn('LIQUID_PLASTIC("liquid_plastic"',source('PetroleumFraction'))
                self.assertIn('case LIQUID_PLASTIC',source('FractionMapColor'))
                self.assertIn('PetroleumFraction.LIQUID_PLASTIC',source('CrackingUnitProcessing'))
                self.assertIn('PetroleumFraction.POLYMER_FEEDSTOCK',source('DistillerStorage'))
                self.assertIn('progress()*1000/DistillerProcessing.TICKS',source('PolymerizationUnitMenu'))
                self.assertIn('output.produce(plastic,OUTPUT_BATCH,false)!=OUTPUT_BATCH',source('PolymerizationProcessing'))
                self.assertIn('INPUT_BATCH=1000*DistillerStorage.UNIT, OUTPUT_BATCH=2000*DistillerStorage.UNIT',source('PolymerizationProcessing'))
                self.assertIn('"BatchProgress"',source('DistillerStoragePersistence'))

    def test_processing_actual_java(self):
        # The fixture does not emulate Minecraft's networking or renderers.
        # It executes the production storage and processing classes directly.
        try:
            jdk=find_jdk(17)
            javac=[str(jdk/'bin/javac')]
            java=[str(jdk/'bin/java')]
        except ValueError:
            if not shutil.which('java'):
                self.skipTest('Java compiler unavailable')
            java=['java']
            javac=java+['-m','jdk.compiler/com.sun.tools.javac.Main']
            if subprocess.run(javac+['-version'],capture_output=True).returncode:
                self.skipTest('Java compiler unavailable')
        with tempfile.TemporaryDirectory() as work:
            work=Path(work)
            fixture=Path(__file__).parent/'polymer_fixture'
            production=[SHARED/(n+'.java') for n in ('DistillerStorage','MachineLayout','PetroleumFraction','CrackingMode','CrackingUnitProcessing','DistillerProcessing','PolymerizationProcessing','PlasticPressRecipes','PlasticPressProcessing','PlasticPressDyes')]
            subprocess.run(javac+['--release','17','-d',str(work)]+[str(p) for p in (*production,*fixture.rglob('*.java'))],check=True)
            subprocess.run(java+['-cp',str(work),'buildcraft.petroleum.PolymerizationProcessingTest'],check=True)
            subprocess.run(java+['-cp',str(work),'buildcraft.petroleum.CrackingBalanceTest'],check=True)
            subprocess.run(java+['-cp',str(work),'buildcraft.petroleum.PlasticPressProcessingTest'],check=True)

if __name__=='__main__':unittest.main()
