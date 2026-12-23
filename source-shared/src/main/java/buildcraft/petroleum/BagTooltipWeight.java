package buildcraft.petroleum;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.apache.commons.lang3.math.Fraction;

public interface BagTooltipWeight {
    void petroleum$setLimit(Fraction limit);

    static TooltipComponent display(TooltipComponent snapshot, Fraction limit) {
        if (snapshot instanceof BagTooltipWeight bag) bag.petroleum$setLimit(limit);
        return snapshot;
    }
}
