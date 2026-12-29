"""Cross-profile checks for atmospheric fraction registrars and gameplay properties."""
import re
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, materialize

PACKAGE = 'src/main/java/buildcraft/petroleum'
IDS = ('petroleum_gas', 'naphtha', 'kerosene_fraction', 'gas_oil', 'mazut', 'polymer_feedstock', 'ai_92', 'ai_95', 'ai_98', 'vacuum_gas_oil', 'liquid_plastic') + ('ai_92_euro_3', 'ai_92_euro_5', 'ai_95_euro_3', 'ai_95_euro_5', 'ai_98_euro_3', 'ai_98_euro_5', 'diesel', 'diesel_euro_3', 'diesel_euro_5', 'kerosene', 'cleaned_kerosene', 'deep_cleaned_kerosene')


class FractionRegistrationTest(unittest.TestCase):
    def test_properties_order(self):
        text = (ROOT / 'source-shared' / PACKAGE / 'PetroleumFraction.java').read_text()
        rows = re.findall(r'^[ ]{4}[A-Z_0-9]+\("([^"]+)", (-?\d+), (\d+), (\d+), (\d+), (\d+), (\d+),', text, re.M)
        self.assertEqual(tuple(row[0] for row in rows), IDS)
        numeric = [list(map(int, row[1:])) for row in rows]
        # Match BCCE 8.0.35 cold fuel_gaseous: density, viscosity, K, tick delay, slope, drop.
        self.assertEqual(numeric[0], [-300, 500, 300, 2, 4, 1])
        self.assertIn('public boolean isGas() { return this == PETROLEUM_GAS; }', text)
        liquids = numeric[1:5]
        for col in (0, 1, 3):  # density, viscosity, tick delay
            series = [row[col] for row in liquids]
            self.assertEqual(series, sorted(set(series)))
        self.assertEqual([row[4] for row in liquids], sorted([row[4] for row in liquids], reverse=True))
        self.assertEqual([row[5] for row in liquids], sorted([row[5] for row in liquids]))
        by_id = dict(zip(IDS, numeric))
        # Finished products are cooled; boiling points are not storage temperatures.
        self.assertTrue(all(row[2] == 300 for row in numeric))
        self.assertEqual(by_id['ai_92'], by_id['ai_95'])
        self.assertEqual(by_id['ai_95'], by_id['ai_98'])
        # Water/BC crude and bitumen are anchors for the game viscosity scale.
        self.assertLess(by_id['ai_92'][1], 1000)
        self.assertLess(by_id['naphtha'][1], by_id['kerosene_fraction'][1])
        self.assertLess(by_id['polymer_feedstock'][1], 1000)
        self.assertLess(by_id['kerosene_fraction'][1], 2000)
        self.assertGreater(by_id['gas_oil'][1], 2000)
        self.assertGreater(by_id['vacuum_gas_oil'][0], by_id['gas_oil'][0])
        self.assertGreater(by_id['vacuum_gas_oil'][1], by_id['gas_oil'][1])
        self.assertLess(by_id['vacuum_gas_oil'][1], by_id['mazut'][1])
        self.assertGreater(by_id['vacuum_gas_oil'][3], by_id['gas_oil'][3])
        self.assertLess(by_id['vacuum_gas_oil'][3], by_id['mazut'][3])
        self.assertLess(by_id['mazut'][1], 12000)
        self.assertLess(by_id['mazut'][3], 60)
        self.assertGreater(by_id['mazut'][0], 1000)
        # All liquid entries retain non-negative properties.
        for row in numeric[1:]:
            self.assertTrue(all(value > 0 for value in row))
        # Gasoline grades differ only by identity, colour, recipes and eventual energy ratings.
        profiles = re.findall(r'^    AI_\d+(?:_EURO_[35])?\("[^"]+", (.*?), 0x[0-9A-F]+, (.*?)\)[,;]', text, re.M)
        self.assertEqual(len(profiles), 9)
        self.assertEqual(len(set(profiles)), 1)
        for name in ('diesel', 'diesel_euro_3', 'diesel_euro_5'):
            self.assertEqual(by_id[name], by_id['gas_oil'])
        for name in ('kerosene', 'cleaned_kerosene', 'deep_cleaned_kerosene'):
            self.assertEqual(by_id[name], by_id['kerosene_fraction'])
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
                sulfur = read(prefix + 'PurifierItems')
                self.assertIn(prefix + 'PurifierItems.register(', entry)
                self.assertIn('FuelPurifierContent.SULFUR_ID', sulfur)
                self.assertIn('FuelPurifierContent.bindSulfur(', sulfur)
                self.assertIn('static final String SULFUR_ID = "sulfur";', read('FuelPurifierContent'))
                self.assertIn('static Item sulfur()', read('FuelPurifierContent'))
                if target == '1.19.2-forge':
                    self.assertIn('ForgePetroleumTab.itemProperties', sulfur)
                else:
                    self.assertIn('output.accept(FuelPurifierContent.sulfur());', tab)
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
                self.assertIn('FractionMotion.contact(level, entity, fraction)', block)
                self.assertNotIn('entity.makeStuckInBlock(', block)
                motion = read('FractionMotion')
                self.assertNotIn('entity.makeStuckInBlock(', motion)
                self.assertIn('entity.resetFallDistance()', motion)
                if modern_single:
                    self.assertNotIn('setDeltaMovement', motion)
                    self.assertIn('.drag(', implementation)
                else:
                    self.assertIn('entity.setDeltaMovement(entity.getDeltaMovement().multiply(', motion)
                    self.assertIn('entity.tickCount', motion)
                    self.assertIn('Math.min(previousH, fraction.contactDrag.x)', motion)
                    self.assertIn('computeIfAbsent(level,', motion)
                screen = read('DistillerScreen')
                self.assertIn('FluidRenderer.drawFluidForGui(fluid,x,bottom-38+h,x+16,bottom-38,', screen)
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
