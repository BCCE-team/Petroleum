package buildcraft.petroleum;

import buildcraft.energy.OilIndustry;
import buildcraft.energy.event.ChristmasNames;
import net.minecraft.network.chat.Component;

/** Reuse BCCE's localized petroleum name and seasonal presentation, not a bucket label. */
final class VacuumDistillerFluidNames {
    private VacuumDistillerFluidNames() {}
    static Component residue() {
        String id=VacuumDistillerProcessing.RESIDUE_ID;
        String path=id.substring(id.indexOf(':')+1);
        return ChristmasNames.fluidName("buildcraftenergy",path,
                ()->Component.translatable(OilIndustry.petroleumFluidDescriptionId(path)));
    }
}
