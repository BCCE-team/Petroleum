package buildcraft.petroleum;

import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

final class ForgeDistiller {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Petroleum.ID);
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,Petroleum.ID);
    private static final String NAME = "atmospheric_distiller_part";

    private ForgeDistiller() {}

    static void register(IEventBus modBus) {
        var block = BLOCKS.register(NAME, () -> new AtmosphericDistillerBlock(ForgeDistillerProperties.create()));
        var cracker = BLOCKS.register("cracking_unit_part", () -> new AtmosphericDistillerBlock(ForgeDistillerProperties.create(), MachineLayout.CRACKER));
        var polymerizer=BLOCKS.register("polymerization_unit_part", () -> new AtmosphericDistillerBlock(ForgeDistillerProperties.create(), MachineLayout.POLYMERIZER));
        var press=BLOCKS.register("plastic_press_part", () -> new AtmosphericDistillerBlock(ForgeDistillerProperties.create(), MachineLayout.PRESS));
        var purifier=BLOCKS.register("fuel_purifier_part", () -> new AtmosphericDistillerBlock(ForgeDistillerProperties.create(), MachineLayout.PURIFIER));
        var vacuum=BLOCKS.register("vacuum_distiller_part", () -> new AtmosphericDistillerBlock(ForgeDistillerProperties.create(), MachineLayout.VACUUM));
        BLOCKS.register(modBus);
        var menu=MENUS.register("atmospheric_distiller",DistillerMenu::createType);DistillerMenu.bind(menu);
        var crackingMenu=MENUS.register("cracking_unit",CrackingUnitMenu::createType);CrackingUnitMenu.bind(crackingMenu);
        var polymerMenu=MENUS.register("polymerization_unit",PolymerizationUnitMenu::createType);PolymerizationUnitMenu.bind(polymerMenu);
        var pressMenu=MENUS.register("plastic_press",PlasticPressMenu::createType);PlasticPressMenu.bind(pressMenu);
        var purifierMenu=MENUS.register("fuel_purifier",FuelPurifierMenu::createType);FuelPurifierMenu.bind(purifierMenu);
        var vacuumMenu=MENUS.register("vacuum_distiller",VacuumDistillerMenu::createType);VacuumDistillerMenu.bind(vacuumMenu);
        MENUS.register(modBus);
        ForgeDistillerPorts.register(modBus, block, cracker,polymerizer,press,purifier,vacuum);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgeDistiller::rightClickBlock);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (BlockEvent.BreakEvent event) -> {
            if (MultiblockIntegrity.isProtected(event.getState())) event.setCanceled(true);
        });
    }

    private static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        var result = DistillerConstruction.use(event.getLevel(), event.getEntity(), event.getPos(), event.getHand(), event.getFace());
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }
}
