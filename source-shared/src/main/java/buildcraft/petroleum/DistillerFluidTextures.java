package buildcraft.petroleum;

import buildcraft.energy.client.ChristmasFluidSprites;

/** Use BCCE's live seasonal sprite selection while retaining the clipped GUI tiling. */
final class DistillerFluidTextures {
    private DistillerFluidTextures() {}

    static String bcceStill(String family, String phase) {
        return "textures/" + ChristmasFluidSprites.path("blocks/fluids/" + family + "/" + phase + "_still") + ".png";
    }
}
