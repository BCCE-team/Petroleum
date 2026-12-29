"""Cross-profile mixin registration and exact fixed-point contamination curve."""
import os,shutil,subprocess,sys,tempfile,unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers,materialize

class EngineContaminationTest(unittest.TestCase):
    def test_all_profiles(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    pth='src/main/java/buildcraft/petroleum/'+name+'.java'
                    return next(p/pth for p in reversed(layers(target,row)) if (p/pth).exists()).read_text()
                mixin=source('mixin/EngineContaminationMixin')
                for fragment in ('method="burn"','engine.tankFuel.getFluidAmount()','petroleum$beforeBurn-engine.tankFuel.getFluidAmount()', 'EngineContamination.output(nominal,petroleum$contamination)','ci.cancel()','buffer.writeInt(petroleum$contamination)','petroleum$setContamination(buffer.readInt())'):
                    self.assertIn(fragment,mixin)
                save=source('mixin/EngineContaminationPersistenceMixin')
                for part in ('ContaminatedEngine.NBT_KEY','petroleum$setContamination','petroleum$getContamination'):
                    self.assertIn(part,save)
                if row['source.platform']=='forge':
                    self.assertIn('m_183515_',save)
                    self.assertIn('m_142466_',save)
                else:
                    self.assertIn('writeData',save)
                    self.assertIn('readData',save)
                scraper=source('EngineScraper')
                self.assertIn('DistillerWrench.scraper(stack)',scraper)
                self.assertIn('dirt.petroleum$setContamination(0)',scraper)
                self.assertIn('!player.getAbilities().instabuild',scraper)
                self.assertIn('stack.hurtAndBreak(1,player',scraper)
                self.assertIn('buildcraftcore:scraper',source('DistillerWrench'))
                self.assertIn('gui.buildcraftpetroleum.engine.efficiency',source('mixin/EngineContaminationLedgerMixin'))
                self.assertIn('EngineFuelLookup.id(fluid.getFluid())',mixin)
        self.assertIn('buildcraftpetroleum.engine.mixins.json',(ROOT/'scripts/materialize_sources.py').read_text())
        self.assertIn('buildcraftpetroleum.engine.mixins.json',(ROOT/'build-logic/loaders/forge.gradle').read_text())

    def test_exact_java_curve(self):
        from java_selection import find_jdk
        if ecj:=os.environ.get('PETROLEUM_TEST_ECJ'):
            javac=['java','-jar',ecj,'-17','-proc:none']
        else:
            try:javac=[str(find_jdk(17)/'bin/javac'),'--release','17']
            except ValueError:
                if not shutil.which('javac'):self.skipTest('JDK or PETROLEUM_TEST_ECJ required')
                javac=['javac','--release','17']
        with tempfile.TemporaryDirectory() as work:
            w=Path(work);p=w/'buildcraft/petroleum';p.mkdir(parents=True)
            (p/'Petroleum.java').write_text('package buildcraft.petroleum; final class Petroleum { static final String ID="buildcraftpetroleum"; }')
            actual=ROOT/'source-shared/src/main/java/buildcraft/petroleum/EngineContamination.java'
            subprocess.run(javac+['-d',work,str(actual),str(p/'Petroleum.java'),str(Path(__file__).with_name('EngineContaminationTest.java'))],check=True)
            subprocess.run(['java','-cp',work,'buildcraft.petroleum.EngineContaminationTest'],check=True)

if __name__=='__main__':unittest.main()
