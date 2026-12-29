"""The requested combustion balance and every loader's shared registration path."""
import re
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers

EXPECTED={
    'PETROLEUM_GAS':(5,40000),
    'AI_92':(4,80000),'AI_92_EURO_3':(4,80000),'AI_92_EURO_5':(4,80000),
    'AI_95':(5,75000),'AI_95_EURO_3':(5,75000),'AI_95_EURO_5':(5,75000),
    'AI_98':(8,64000),'AI_98_EURO_3':(8,64000),'AI_98_EURO_5':(8,64000),
    'KEROSENE':(6,48000),'CLEANED_KEROSENE':(6,48000),'DEEP_CLEANED_KEROSENE':(6,48000),
    'DIESEL':(2,120000),'DIESEL_EURO_3':(2,120000),'DIESEL_EURO_5':(2,120000),
    'MAZUT':(1,80000),
}
class FuelProfilesTest(unittest.TestCase):
    def test_exact_profiles_and_loader_initialization(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    pth='src/main/java/buildcraft/petroleum/'+name+'.java'
                    return next(p/pth for p in reversed(layers(target,row)) if (p/pth).exists()).read_text()
                s=source('PetroleumFuelProfiles');result={}
                for power,total,grades in re.findall(r'register\(content,(\d+),([\d_]+),([^;]+)\);',s):
                    power,total=int(power),int(total.replace('_',''))
                    self.assertEqual(total%power,0)
                    for fraction in re.findall(r'PetroleumFraction\.([A-Z_0-9]+)',grades):
                        self.assertNotIn(fraction,result)
                        result[fraction]=(power,total)
                        self.assertIn(fraction+'(',source('PetroleumFraction'))
                self.assertEqual(result,EXPECTED)
                self.assertIn('FuelProfile.clean(FluidSelector.fluid(fluidId)',s)
                self.assertIn('int burnTicks=totalMj/powerMjPerTick',s)
                self.assertIn('MICRO_MJ = 1_000_000L',s)
                self.assertIn('PetroleumFuelProfiles.register();',source('Petroleum'))
                loader={'fabric':'PetroleumFabric','forge':'PetroleumForge','neoforge':'PetroleumNeoForge'}[row['source.platform']]
                self.assertIn('Petroleum.initialize();',source(loader))
if __name__=='__main__':unittest.main()
