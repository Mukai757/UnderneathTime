package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.industry.Workshop;
import cn.mukai.underneathtime.magic.Celestial;
import cn.mukai.underneathtime.magic.Eclipses;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import static cn.mukai.underneathtime.UnderneathTime.*;

@Mod.EventBusSubscriber(modid=ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class ClientBridge {
    public static CompoundTag state=new CompoundTag();
    public static final KeyMapping BOOK=new KeyMapping("key.underneathtime.journal",GLFW.GLFW_KEY_APOSTROPHE,"tab.underneathtime");
    public static final KeyMapping BOOST=new KeyMapping("key.underneathtime.boost",GLFW.GLFW_KEY_UNKNOWN,"tab.underneathtime");
    @SubscribeEvent public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(()->{
            MenuScreens.register(Workshop.MENU.get(),EngineScreen::new);
            ItemBlockRenderTypes.setRenderLayer(Registry.PLASMA.get(),RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(Registry.FLOWING.get(),RenderType.translucent());
        });
        MinecraftForge.EVENT_BUS.addListener(ClientBridge::tick);
        MinecraftForge.EVENT_BUS.addListener(OmenPainter::onArrival);
        MinecraftForge.EVENT_BUS.addListener(OmenPainter::onLeave);
        MinecraftForge.EVENT_BUS.addListener(RiteBloom::receive);
        MinecraftForge.EVENT_BUS.addListener(Observatory::track);
        MinecraftForge.EVENT_BUS.addListener(Observatory::draw);
        MinecraftForge.EVENT_BUS.addListener(ClientBridge::exit);
        MinecraftForge.EVENT_BUS.addListener(ClientBridge::tooltip);
    }
    @SubscribeEvent public static void registerKeys(RegisterKeyMappingsEvent e) {e.register(BOOK);e.register(BOOST);}
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(KeeperRenderer.LAYER,KeeperRenderer::mesh);
        e.registerLayerDefinition(Mantle.LAYER,Mantle::mesh);
    }
    @SubscribeEvent public static void mantles(EntityRenderersEvent.AddLayers e) {Mantle.addLayers(e);}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Eclipses.ARCHON.get(),KeeperRenderer::new);
        e.registerBlockEntityRenderer(Celestial.PEDESTAL_ENTITY.get(),ctx->(be,frac,pose,buffers,light,overlay)->{
            if (be.stack().isEmpty() || be.getLevel()==null) return;
            float t=(be.getLevel().getGameTime()+frac)%720;
            pose.pushPose();
            pose.translate(.5,1.17+.055*Math.sin(t*.1),.5);
            pose.mulPose(Axis.YP.rotationDegrees(t*2.5F));
            pose.scale(.64f,.64f,.64f);
            ctx.getItemRenderer().renderStatic(be.stack(),ItemDisplayContext.FIXED,0xf000f0,OverlayTexture.NO_OVERLAY,pose,buffers,be.getLevel(),0);
            pose.popPose();
        });
    }
    @SubscribeEvent public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("clock",(gui,g,partial,width,height)->hud(g,width,height));
    }
    private static void hud(GuiGraphics g,int width,int height) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.player==null || mc.options.hideGui || mc.options.renderDebug || mc.screen instanceof Journal || mc.screen instanceof EngineScreen) return;
        var d=state;
        if (d.getInt("role")==0 || d.getInt("hud")==3) return;
        long seconds=d.getLong("balance");
        int col=seconds<300?Ink.RED:Ink.MINT;
        String time=TimeLedger.display(seconds);
        int safe=d.getInt("protection");
        int term=d.getInt("pass");
        String tag=d.getBoolean("adrift")?"回响 "+d.getInt("driftLeft")+"s":safe>0?"保护 "+TimeLedger.words(safe):
            term>0?"免票 "+term+"s":d.getBoolean("eternal")?"永恒":d.getInt("still")>0?"凝滞":"";
        int mode=d.getInt("hud");
        int w=mc.font.width(time)+37+(tag.isEmpty()?0:mc.font.width(tag)+11);
        int x=mode==1?(width-w)/2:mode==2?width-w-7:7;
        int y=mode==1?height-71:7;
        g.fillGradient(x+5,y,x+w,y+18,0xde152449,0xe0060e26);
        g.fill(x+11,y,x+w,y+1,0xe0b0986f);
        g.fill(x+11,y+17,x+w,y+18,0xe0b0986f);
        g.fill(x+w-1,y,x+w,y+18,0xe0b0986f);
        Ink.light(g,x+9,y+9,18,col,.53f,false);
        Ink.rotate(g,Ink.RITE,x+9,y+9,26,Ink.now()*6);
        Ink.seal(g,x+3,y+3,12,d.getBoolean("adrift")?7:seconds<300?1:18);
        Ink.gem(g,x+w-1,y+8,Ink.COPPER);
        g.drawString(mc.font,time,x+25,y+5,col,false);
        if (!tag.isEmpty()) g.drawString(mc.font,tag,x+w-8-mc.font.width(tag),y+5,Ink.GOLD,false);
    }
    public static void tick(TickEvent.ClientTickEvent e) {
        var mc=Minecraft.getInstance();
        if (e.phase!=TickEvent.Phase.END || mc.player==null || mc.screen!=null) return;
        while (BOOK.consumeClick()) Relay.request(Relay.OPEN,0);
        while (BOOST.consumeClick()) Relay.request(Relay.BOOST,0);
    }
    public static void exit(ClientPlayerNetworkEvent.LoggingOut e){state=new CompoundTag();Observatory.clear();OmenPainter.reset();}
    public static void receive(CompoundTag d,int tab) {
        if (d==null) return;
        state=d;
        Minecraft mc=Minecraft.getInstance();
        if (tab==-2 && mc.screen instanceof Journal) mc.setScreen(null);
        if (tab>=0 && mc.player!=null) mc.setScreen(new Journal(tab));
    }
    public static void tooltip(ItemTooltipEvent e) {
        if (e.getItemStack().isEmpty()) return;
        var key=ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem());
        if (key==null || !key.getNamespace().equals(ID)) return;
        String tip="tip."+ID+"."+key.getPath();
        if (net.minecraft.client.resources.language.I18n.exists(tip))
            for (String line:net.minecraft.client.resources.language.I18n.get(tip).split("[|]"))
                e.getToolTip().add(Component.literal("§7"+line));
    }
}
