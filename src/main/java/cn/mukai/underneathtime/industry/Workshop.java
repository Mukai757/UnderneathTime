package cn.mukai.underneathtime.industry;

import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.UnderneathTime;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import java.util.*;

public final class Workshop {
    public static final EnumMap<Kind,RegistryObject<EngineBlock>> ENGINES=new EnumMap<>(Kind.class);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,UnderneathTime.ID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,UnderneathTime.ID);
    public static final RegistryObject<BlockEntityType<Engine>> ENGINE=ENTITIES.register("engine",()->
        BlockEntityType.Builder.of(Engine::new,ENGINES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
    public static final RegistryObject<MenuType<EngineMenu>> MENU=MENUS.register("workbench",()->IForgeMenuType.create(EngineMenu::client));
    public static final RegistryObject<Block> CONDUIT=Registry.block("conduit",Conduit::new);
    public static void init(IEventBus bus) {
        for (Kind kind:Kind.values()) ENGINES.put(kind,Registry.block(kind.id,()->new EngineBlock(kind)));
        MENUS.register(bus);
        ENTITIES.register(bus);
    }
}
