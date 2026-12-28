package buildcraft.petroleum;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=Petroleum.ID,value=Dist.CLIENT)
public final class NeoPlasticPressRendererRegistration {
    private NeoPlasticPressRendererRegistration(){}
    @SubscribeEvent public static void register(RegisterEvent event){
        if(!event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER))return;
        BlockEntityRendererProvider<AtmosphericDistillerPortEntity,PlasticPressRenderer.State> provider=PlasticPressRenderer::new;
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(AtmosphericDistillerPortEntity.registeredType()),provider);
    }
}
