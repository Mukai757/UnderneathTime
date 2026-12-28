package cn.mukai.underneathtime.preview;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.client.Ink;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.*;

/** Test-only: render the complete catalogue through Forge's actual GUI model path. */
final class Cabinet extends Screen {
    private final List<ItemStack> samples=new ArrayList<>();
    Cabinet() {
        super(Component.literal("群星图录"));
        java.util.stream.Stream.concat(Registry.ITEMS.getEntries().stream(),
            cn.mukai.underneathtime.gear.Gear.ITEMS.getEntries().stream()).sorted(Comparator.comparingInt(e->{
            String id=e.getId().getPath();
            return id.equals("liber")?0:e.get() instanceof BlockItem?4:id.startsWith("module_")?3:id.startsWith("gear_")?2:1;
        })).forEach(e->samples.add(e.get().getDefaultInstance()));
    }
    @Override public void render(GuiGraphics g,int mx,int my,float tick) {
        Ink.vault(g,width,height);
        int cols=17,side=Math.min((width-24)/cols,(height-48)/((samples.size()+cols-1)/cols));
        int x=(width-side*cols)/2,y=36;
        Ink.panel(g,x-5,y-5,side*cols+10,side*((samples.size()+cols-1)/cols)+10);
        Ink.seal(g,x,7,17,8);
        g.drawString(font,"第十三刻   /   群星图录",x+24,12,0xffffe1ae);
        String n=samples.size()+"  件藏品";
        g.drawString(font,n,width-x-font.width(n),12,0xffccecff);
        for(int i=0;i<samples.size();i++){
            int xx=x+side*(i%cols),yy=y+side*(i/cols);
            g.fill(xx+1,yy+1,xx+side,yy+side,0x78090823);
            g.pose().pushPose();g.pose().translate(xx+1,yy+1,0);
            float scale=(side-2)/16f;
            g.pose().scale(scale,scale,1);
            g.renderItem(samples.get(i),0,0);
            g.pose().popPose();
        }
    }
}
