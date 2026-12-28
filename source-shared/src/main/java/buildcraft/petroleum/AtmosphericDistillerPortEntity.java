package buildcraft.petroleum;

import buildcraft.api.v2.BuildCraftServices;
import buildcraft.api.v2.OperationMode;
import buildcraft.api.v2.energy.MjAmount;
import buildcraft.api.v2.energy.MjDemandPort;
import buildcraft.api.v2.energy.MjPort;
import buildcraft.api.v2.energy.MjPortDescriptor;
import buildcraft.api.v2.energy.MjPortProvider;
import buildcraft.api.v2.energy.MjPortRole;
import buildcraft.api.v2.energy.MjTransferResult;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Exists only at the seven ports. Each fluid port owns a persistent tank; the energy port owns the MJ buffer. */
public class AtmosphericDistillerPortEntity extends DistillerStorage implements MjPortProvider {
    private static Supplier<? extends BlockEntityType<AtmosphericDistillerPortEntity>> type;

    public static void setType(Supplier<? extends BlockEntityType<AtmosphericDistillerPortEntity>> supplier) {
        type = Objects.requireNonNull(supplier);
    }

    static BlockEntityType<AtmosphericDistillerPortEntity> registeredType() {
        return Objects.requireNonNull(type, "Atmospheric distiller port type has not been registered").get();
    }

    public static AtmosphericDistillerPortEntity create(BlockPos pos, BlockState state) {
        return Objects.requireNonNull(type, "Atmospheric distiller port type has not been registered").get().create(pos, state);
    }

    private final MjDemandPort ENERGY_INPUT = new MjDemandPort() {
        @Override public MjTransferResult insert(MjAmount offered, OperationMode mode) { return MjTransferResult.of(offered,MjAmount.ofMicro(receive(offered.microMj(),!mode.isSimulation()))); }
        @Override public MjTransferResult extract(MjAmount requested, OperationMode mode) { return MjTransferResult.none(requested); }
        @Override public MjAmount stored() { return MjAmount.ofMicro(energy()); }
        @Override public MjAmount capacity() { return MjAmount.ofMicro(energyCapacity()); }
        @Override public MjAmount requested() { return MjAmount.ofMicro(energyCapacity()-energy()); }
        @Override public boolean canInsert() { return true; }
        @Override public boolean canExtract() { return false; }
    };

    private static final MjPortDescriptor ENERGY_DESCRIPTOR = new MjPortDescriptor(
            BuildCraftServices.ENERGY.id().withPath("mj"), Set.of(MjPortRole.CONSUMER, MjPortRole.CONNECTOR, MjPortRole.READABLE),
            MjAmount.ofMicro(MJ_CAPACITY), MjAmount.ofMicro(MJ_CAPACITY));

    @Override public Optional<MjPort> mjPort(Direction side) {
        return !isRemoved() && AtmosphericDistillerBlock.isEnergyPort(getBlockState(), side)
                ? Optional.of(ENERGY_INPUT) : Optional.empty();
    }

    @Override public Optional<MjPortDescriptor> mjPortDescriptor(Direction side) {
        return mjPort(side).map(port -> ENERGY_DESCRIPTOR);
    }

    public AtmosphericDistillerPortEntity(BlockPos pos, BlockState state) {
        super(Objects.requireNonNull(type, "Atmospheric distiller port type has not been registered").get(), pos, state);
    }
}
