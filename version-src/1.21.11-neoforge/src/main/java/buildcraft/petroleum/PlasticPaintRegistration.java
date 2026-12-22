package buildcraft.petroleum;

import buildcraft.api.v2.BuildCraftApi;
import buildcraft.api.v2.BuildCraftRegistries;
import net.minecraft.resources.Identifier;

final class PlasticPaintRegistration {
    private PlasticPaintRegistration() {}

    static void register() {
        BuildCraftApi.registry(BuildCraftRegistries.PAINT_HANDLERS).register(
                Identifier.fromNamespaceAndPath(Petroleum.ID, "plastic"), PlasticPainting::paint);
    }
}
