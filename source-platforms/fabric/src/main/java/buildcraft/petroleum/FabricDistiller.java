package buildcraft.petroleum;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class FabricDistiller {
    private FabricDistiller() {}

    static void register() {
        String name = "atmospheric_distiller_part";
        var props = FabricAsphaltIds.blockProperties(name, BlockBehaviour.Properties.of());
        var block = Registry.register(BuiltInRegistries.BLOCK, FabricBitumenPlatform.id(name), new AtmosphericDistillerBlock(props));
        String crackerName="cracking_unit_part";
        var crackerProps=FabricAsphaltIds.blockProperties(crackerName,BlockBehaviour.Properties.of());
        var cracker=Registry.register(BuiltInRegistries.BLOCK,FabricBitumenPlatform.id(crackerName),
                new AtmosphericDistillerBlock(crackerProps,MachineLayout.CRACKER));
        String polymerName="polymerization_unit_part";
        var polymerProps=FabricAsphaltIds.blockProperties(polymerName,BlockBehaviour.Properties.of());
        var polymerizer=Registry.register(BuiltInRegistries.BLOCK,FabricBitumenPlatform.id(polymerName),new AtmosphericDistillerBlock(polymerProps,MachineLayout.POLYMERIZER));
        String pressName="plastic_press_part";
        var pressProps=FabricAsphaltIds.blockProperties(pressName,BlockBehaviour.Properties.of());
        var press=Registry.register(BuiltInRegistries.BLOCK,FabricBitumenPlatform.id(pressName),new AtmosphericDistillerBlock(pressProps,MachineLayout.PRESS));
        String purifierName="fuel_purifier_part";
        var purifierProps=FabricAsphaltIds.blockProperties(purifierName,BlockBehaviour.Properties.of());
        var purifier=Registry.register(BuiltInRegistries.BLOCK,FabricBitumenPlatform.id(purifierName),new AtmosphericDistillerBlock(purifierProps,MachineLayout.PURIFIER));
        String vacuumName="vacuum_distiller_part";
        var vacuumProps=FabricAsphaltIds.blockProperties(vacuumName,BlockBehaviour.Properties.of());
        var vacuum=Registry.register(BuiltInRegistries.BLOCK,FabricBitumenPlatform.id(vacuumName),new AtmosphericDistillerBlock(vacuumProps,MachineLayout.VACUUM));
        FabricDistillerPorts.register(block,cracker,polymerizer,press,purifier,vacuum);
        var menu=Registry.register(BuiltInRegistries.MENU,FabricBitumenPlatform.id("atmospheric_distiller"),DistillerMenu.createType());
        DistillerMenu.bind(()->menu);
        var crackingMenu=Registry.register(BuiltInRegistries.MENU,FabricBitumenPlatform.id("cracking_unit"),CrackingUnitMenu.createType());
        CrackingUnitMenu.bind(()->crackingMenu);
        var polymerMenu=Registry.register(BuiltInRegistries.MENU,FabricBitumenPlatform.id("polymerization_unit"),PolymerizationUnitMenu.createType());
        PolymerizationUnitMenu.bind(()->polymerMenu);
        var pressMenu=Registry.register(BuiltInRegistries.MENU,FabricBitumenPlatform.id("plastic_press"),PlasticPressMenu.createType());
        PlasticPressMenu.bind(()->pressMenu);
        var purifierMenu=Registry.register(BuiltInRegistries.MENU,FabricBitumenPlatform.id("fuel_purifier"),FuelPurifierMenu.createType());
        FuelPurifierMenu.bind(()->purifierMenu);
        var vacuumMenu=Registry.register(BuiltInRegistries.MENU,FabricBitumenPlatform.id("vacuum_distiller"),VacuumDistillerMenu.createType());
        VacuumDistillerMenu.bind(()->vacuumMenu);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !MultiblockIntegrity.isProtected(state));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                DistillerConstruction.use(level, player, hit.getBlockPos(), hand, hit.getDirection()));
    }
}
