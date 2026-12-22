package buildcraft.petroleum;

import buildcraft.api.v2.BuildCraftApi;
import buildcraft.api.v2.BuildCraftRegistries;
import net.minecraft.resources.ResourceLocation;

final class PlasticPaintRegistration {
    private PlasticPaintRegistration() {}

    static void register() {
        BuildCraftApi.registry(BuildCraftRegistries.PAINT_HANDLERS).register(
                ResourceLocation.tryParse(Petroleum.ID + ":plastic"), PlasticPainting::paint);
    }
}
