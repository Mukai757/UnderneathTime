package cn.mukai.underneathtime.gear;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Gear.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DialClient {
    private DialClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Gear.MENU.get(), DialScreen::new);
            var active = ResourceLocation.fromNamespaceAndPath(Gear.ID, "gear_active");
            for (var entry : Gear.ITEMS.getEntries()) {
                if (entry.get() instanceof Implements.Hardware) {
                    ItemProperties.register(entry.get(), active,
                            (stack, level, living, seed) -> Dial.powered(stack) ? 1 : 0);
                }
            }
        });
    }
}
