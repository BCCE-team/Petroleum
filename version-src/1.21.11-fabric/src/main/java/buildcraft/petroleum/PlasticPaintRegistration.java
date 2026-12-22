package buildcraft.petroleum;

import buildcraft.api.v2.BuildCraftApi;
import buildcraft.api.v2.BuildCraftRegistries;

final class PlasticPaintRegistration {
    private PlasticPaintRegistration() {}

    static void register() {
        BuildCraftApi.registry(BuildCraftRegistries.PAINT_HANDLERS).register(
                FabricBitumenPlatform.id("plastic"), PlasticPainting::paint);
    }
}
