package tienmodpack.miniautoturret;

import com.atsuishio.superbwarfare.item.container.ContainerBlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import tienmodpack.miniautoturret.config.MiniAutoTurretConfig;
import tienmodpack.miniautoturret.entity.TurretM60Entity;

@Mod(MiniAutoTurretMod.MODID)
public class MiniAutoTurretMod {

    public static final String MODID = "mini_auto_turret";

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<TurretM60Entity>> TURRET_M60 =
            ENTITY_TYPES.register("turret_m60",
                    () -> EntityType.Builder
                            .of(TurretM60Entity::new, MobCategory.MISC)
                            .sized(0.8F, 0.8F)
                            .build("turret_m60"));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_TABS.register("main",
                    () -> CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.mini_auto_turret.main"))
                            .withTabsBefore(CreativeModeTabs.COMBAT)
                            .icon(() -> ContainerBlockItem.createInstance(TURRET_M60.get()))
                            .displayItems((parameters, output) -> {
                                output.accept(ContainerBlockItem.createInstance(TURRET_M60.get()));
                            })
                            .build());

    public MiniAutoTurretMod(IEventBus modBus, ModContainer container) {
        ENTITY_TYPES.register(modBus);
        CREATIVE_TABS.register(modBus);
        MiniAutoTurretConfig.register(modBus, container);
    }
}
