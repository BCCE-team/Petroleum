package buildcraft.petroleum;

import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/** Shared access to the fuel purifier's persistent sulfur by-product. */
final class FuelPurifierContent {
    static final String SULFUR_ID = "sulfur";
    private static Supplier<? extends Item> sulfur;
    private FuelPurifierContent() {}
    static void bindSulfur(Supplier<? extends Item> supplier) {
        sulfur = Objects.requireNonNull(supplier);
    }
    static Item sulfur() {
        return Objects.requireNonNull(sulfur, "Sulfur has not been registered").get();
    }
}
