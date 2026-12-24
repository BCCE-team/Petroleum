package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** One all-or-nothing batch per 200 ticks; the energy port owns both MJ and persistent progress. */
final class DistillerProcessing {
    static final int TICKS = 200;
    static final long COST = 800_000_000L; // 800 MJ per bucket of crude oil
    static final int INPUT = 1000 * DistillerStorage.UNIT;

    // Highest/lightest outlet to lowest/heaviest outlet; same order as GUI tanks 1..5.
    private static final String[] PRODUCTS = {"petroleum_gas", "naphtha", "kerosene_fraction", "gas_oil", "mazut"};
    private static final int[] OUTPUT_MB = {100, 250, 150, 250, 250};

    private DistillerProcessing() {}

    static String productId(String fluidId) {
        for (String id : PRODUCTS) {
            if (fluidId.equals(Petroleum.ID + ":" + id)) return id;
        }
        return null;
    }

    static AtmosphericDistillerPortEntity port(Level level, BlockPos origin, Direction facing, int part) {
        BlockPos pos = origin.offset(DistillerConstruction.rotatedOffset(part, facing));
        if (!level.hasChunkAt(pos)) return null;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AtmosphericDistillerBlock)
                || state.getValue(AtmosphericDistillerBlock.PART) != part
                || state.getValue(AtmosphericDistillerBlock.FACING) != facing) return null;
        return level.getBlockEntity(pos) instanceof AtmosphericDistillerPortEntity port && !port.isRemoved() ? port : null;
    }

    static void tick(ServerLevel level, BlockPos pos, BlockState state, AtmosphericDistillerPortEntity controller) {
        if (!controller.available() || controller.getLevel() != level || !(state.getBlock() instanceof AtmosphericDistillerBlock)
                || state.getValue(AtmosphericDistillerBlock.PART) != AtmosphericDistillerBlock.ENERGY_PORT_PART) return;
        Direction facing = state.getValue(AtmosphericDistillerBlock.FACING);
        BlockPos origin = DistillerConstruction.originOf(pos, AtmosphericDistillerBlock.ENERGY_PORT_PART, facing);
        if (port(level, origin, facing, AtmosphericDistillerBlock.ENERGY_PORT_PART) != controller
                || controller.energy() < COST) {
            terminal(level, origin, facing, false);
            return;
        }

        AtmosphericDistillerPortEntity input = port(level, origin, facing, DistillerStorage.TANK_PARTS[0]);
        if (input == null || !input.accepts(input.fluid()) || input.amount() < INPUT) {
            terminal(level, origin, facing, false);
            return;
        }

        AtmosphericDistillerPortEntity[] outputs = new AtmosphericDistillerPortEntity[PRODUCTS.length];
        Fluid[] products = new Fluid[PRODUCTS.length];
        for (int i = 0; i < PRODUCTS.length; i++) {
            outputs[i] = port(level, origin, facing, DistillerStorage.TANK_PARTS[i + 1]);
            products[i] = DistillerRegistry.fluid(Petroleum.ID + ":" + PRODUCTS[i]);
            int quantity = OUTPUT_MB[i] * DistillerStorage.UNIT;
            if (outputs[i] == null || products[i] == null || products[i] == Fluids.EMPTY
                    || !DistillerRegistry.name(products[i]).equals(Petroleum.ID + ":" + PRODUCTS[i])
                    || outputs[i].produce(products[i], quantity, false) != quantity) {
                terminal(level, origin, facing, false);
                return;
            }
        }
        // No partial loading, broken structure or ticking on a stale controller can consume a batch.
        if (!DistillerConstruction.machinePattern(level, origin, facing)) {
            terminal(level, origin, facing, false);
            return;
        }

        if (controller.progress() + 1 < TICKS) {
            controller.advanceProgress();
            terminal(level, origin, facing, true);
            return;
        }

        // All checks completed on the server thread. Change every participant before triggering
        // change notifications (which may notify neighboring blocks): no half-batch is observable.
        input.replaceContents(input.fluid(), input.amount() - INPUT, false);
        for (int i = 0; i < outputs.length; i++) {
            outputs[i].replaceContents(products[i], outputs[i].amount() + OUTPUT_MB[i] * DistillerStorage.UNIT, false);
        }
        controller.finishBatch();
        input.setChanged();
        for (AtmosphericDistillerPortEntity output : outputs) output.setChanged();
        controller.setChanged();
        // Keep the terminal lit during the completion tick; the next tick switches it off if idle.
        terminal(level, origin, facing, true);
    }

    private static void terminal(ServerLevel level, BlockPos origin, Direction facing, boolean lit) {
        BlockPos pos = origin.offset(DistillerConstruction.rotatedOffset(AtmosphericDistillerBlock.TERMINAL_PART, facing));
        // Never load chunks to update a visual. A loaded terminal may be cleared while another chunk is unavailable.
        if (!level.hasChunkAt(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AtmosphericDistillerBlock)
                || state.getValue(AtmosphericDistillerBlock.PART) != AtmosphericDistillerBlock.TERMINAL_PART
                || state.getValue(AtmosphericDistillerBlock.FACING) != facing
                || state.getValue(AtmosphericDistillerBlock.LIT) == lit) return;
        level.setBlock(pos, state.setValue(AtmosphericDistillerBlock.LIT, lit), Block.UPDATE_CLIENTS);
    }
}
