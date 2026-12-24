"""Cross-profile checks for atmospheric fraction registrars and gameplay properties."""
import re
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, materialize

PACKAGE = 'src/main/java/buildcraft/petroleum'
IDS = ('petroleum_gas', 'naphtha', 'kerosene_fraction', 'gas_oil', 'mazut')


class FractionRegistrationTest(unittest.TestCase):
    def test_properties_order(self):
        text = (ROOT / 'source-shared' / PACKAGE / 'PetroleumFraction.java').read_text()
        rows = re.findall(r'^[ ]{4}[A-Z_]+\("([^"]+)", (-?\d+), (\d+), (\d+), (\d+), (\d+), (\d+),', text, re.M)
        self.assertEqual(tuple(row[0] for row in rows), IDS)
        numeric = [list(map(int, row[1:])) for row in rows]
        # Match BCCE 8.0.35 cold fuel_gaseous: density, viscosity, K, tick delay, slope, drop.
        self.assertEqual(numeric[0], [-300, 500, 300, 2, 4, 1])
        self.assertIn('public boolean isGas() { return this == PETROLEUM_GAS; }', text)
        liquids = numeric[1:]
        for col in (0, 1, 2, 3):  # density, viscosity, storage temperature, tick delay
            series = [row[col] for row in liquids]
            self.assertEqual(series, sorted(set(series)))
        self.assertEqual([row[4] for row in liquids], sorted([row[4] for row in liquids], reverse=True))
        self.assertEqual([row[5] for row in liquids], sorted([row[5] for row in liquids]))
        self.assertIn('"blocks/fluids/" + id + "/still"', text)
        self.assertIn('"blocks/fluids/" + id + "/flow"', text)

    def test_registration_on_every_profile(self):
        for target, row in registry().items():
            with tempfile.TemporaryDirectory() as work, self.subTest(target=target):
                effective = materialize(target, Path(work) / 'effective') / PACKAGE
                read = lambda filename: (effective / (filename + '.java')).read_text()
                loader = row['source.platform']
                prefix = {'forge': 'Forge', 'fabric': 'Fabric', 'neoforge': 'Neo'}[loader]
                registrar = read(prefix + 'Fraction')
                self.assertIn('PetroleumFraction.values()', registrar)
                self.assertIn(' + "_bucket"', registrar)
                entry = read({'forge': 'PetroleumForge', 'fabric': 'PetroleumFabric', 'neoforge': 'PetroleumNeoForge'}[loader])
                self.assertIn(prefix + 'Fraction.register(', entry)
                tab = read(prefix + 'PetroleumTab')
                if target == '1.19.2-forge':
                    self.assertIn('ForgePetroleumTab.itemProperties', registrar)
                elif loader == 'forge':
                    self.assertIn('PetroleumFraction.values()', tab)
                else:
                    self.assertIn(prefix + 'Fraction.FRACTIONS.values()', tab)
                # MC 26.4+ combines its source and flowing states under a single registry key.
                modern_single = target.startswith(('26.4-', '26.4.1-'))
                if loader == 'fabric':
                    self.assertIn("FabricFluidProperties.registerViscosity(source, fraction.viscosity)", registrar)
                    self.assertIn("FabricFluidProperties.registerDensity(source, fraction.density)", registrar)
                    flow = read('FabricFractionFluid')
                    self.assertEqual('return phase.source;' in flow and 'registerFlowing(FabricFraction phase) { return phase.source;' in flow, modern_single)
                    self.assertEqual('"flowing_" + phase.id' in flow, not modern_single)
                    self.assertIn('FRACTIONS.values()', read('PetroleumFabricClient'))
                    self.assertIn('FRACTIONS.values()', read('FabricBitumenFog'))
                    self.assertIn('return false;', flow)
                else:
                    self.assertEqual('"flowing_" + id' in registrar, not modern_single)
                    client = read(prefix + 'FractionClient')
                    self.assertIn('fraction.fogEnd', client)
                    self.assertIn('fraction.fogColor', client)
                # Native BCCE gas classes implement the same spread and state updates on each target.
                implementation = read('FabricFractionFluid') if loader == 'fabric' else registrar
                if modern_single:
                    self.assertIn('new BCFluid(properties)' if loader == 'fabric' else 'new BCFluid(Fluid.Properties.of()', implementation)
                else:
                    self.assertIn('new BCFluid.Source(', implementation)
                    self.assertIn('new BCFluid.Flowing(', implementation)
                self.assertNotIn('withChristmasPetroleum', implementation)
                block = read('FabricFractionPlatform') if loader == 'fabric' else (registrar if loader == 'forge' else read('NeoFractionBlock'))
                self.assertIn('new BCLiquidBlock(', block)
                self.assertIn('false, 100, 250', block)
                screen = read('DistillerScreen')
                self.assertIn('gas?bottom-38+offset:bottom-offset-rows', screen)
                if loader == 'fabric':
                    self.assertIn('RisingGasRenderer.render', read('PetroleumFabricClient'))
                elif loader == 'neoforge':
                    renderer = read('NeoFractionModels') if target.startswith('26.') else read('NeoFractionClient')
                    if target != '1.21.1-neoforge':
                        self.assertIn('RisingGasRenderer.render', renderer)
                    else:
                        self.assertIn('!phase.fraction.isGas()', renderer)
                        self.assertIn('new BCFluidType(', read('NeoGasType'))
                self.assertFalse((effective / 'PetroleumGasFlow.java').exists())
                self.assertFalse((effective / 'mixin/GasEntityFluidInteractionMixin.java').exists())
                self.assertTrue((effective / 'FractionMapColor.java').exists())
