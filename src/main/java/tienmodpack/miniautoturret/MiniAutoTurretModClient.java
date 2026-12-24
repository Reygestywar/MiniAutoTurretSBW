package tienmodpack.miniautoturret;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.EntityRenderersEvent;

import tienmodpack.miniautoturret.entity.TurretM60Renderer;

@Mod.EventBusSubscriber(modid = MiniAutoTurretMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class MiniAutoTurretModClient {

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MiniAutoTurretMod.TURRET_M60.get(), TurretM60Renderer::new);
    }
}
