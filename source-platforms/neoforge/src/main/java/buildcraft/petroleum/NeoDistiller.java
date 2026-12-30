package buildcraft.petroleum;

import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

final class NeoDistiller {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Petroleum.ID);
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(net.minecraft.core.registries.Registries.MENU,Petroleum.ID);
    private NeoDistiller() {}

    static void register(IEventBus modBus) {
        var block = BLOCKS.registerBlock("atmospheric_distiller_part", AtmosphericDistillerBlock::new);
        var cracker=BLOCKS.registerBlock("cracking_unit_part", props -> new AtmosphericDistillerBlock(props,MachineLayout.CRACKER));
        var polymerizer=BLOCKS.registerBlock("polymerization_unit_part", props -> new AtmosphericDistillerBlock(props,MachineLayout.POLYMERIZER));
        var press=BLOCKS.registerBlock("plastic_press_part", props -> new AtmosphericDistillerBlock(props,MachineLayout.PRESS));
        var purifier=BLOCKS.registerBlock("fuel_purifier_part", props -> new AtmosphericDistillerBlock(props,MachineLayout.PURIFIER));
        var vacuum=BLOCKS.registerBlock("vacuum_distiller_part", props -> new AtmosphericDistillerBlock(props,MachineLayout.VACUUM));
        BLOCKS.register(modBus);
        var menu=MENUS.register("atmospheric_distiller",DistillerMenu::createType);DistillerMenu.bind(menu);
        var crackingMenu=MENUS.register("cracking_unit",CrackingUnitMenu::createType);CrackingUnitMenu.bind(crackingMenu);
        var polymerMenu=MENUS.register("polymerization_unit",PolymerizationUnitMenu::createType);PolymerizationUnitMenu.bind(polymerMenu);
        var pressMenu=MENUS.register("plastic_press",PlasticPressMenu::createType);PlasticPressMenu.bind(pressMenu);
        var purifierMenu=MENUS.register("fuel_purifier",FuelPurifierMenu::createType);FuelPurifierMenu.bind(purifierMenu);
        var vacuumMenu=MENUS.register("vacuum_distiller",VacuumDistillerMenu::createType);VacuumDistillerMenu.bind(vacuumMenu);
        MENUS.register(modBus);
        NeoDistillerPorts.register(modBus, block, cracker,polymerizer,press,purifier,vacuum);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NeoDistiller::rightClickBlock);
        NeoMultiblockProtection.register();
    }

    private static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        var result = DistillerConstruction.use(event.getLevel(), event.getEntity(), event.getPos(), event.getHand(), event.getFace());
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }
}
