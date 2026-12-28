package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.UnderneathTime;
import cn.mukai.underneathtime.magic.Celestial;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import java.util.LinkedHashMap;
import static cn.mukai.underneathtime.client.StarBrush.*;
import static java.lang.Math.*;

/**
 * A successful paid rite casts a short-lived image, never an item entity.
 * Curves use the same points as the constellations overhead. In a production
 * line the most recent result replaces the preceding one on that altar.
 */
final class RiteBloom {
    private RiteBloom(){}
    private static final int LIFE=84, MAX=8;
    private static final LinkedHashMap<BlockPos,Image> live=new LinkedHashMap<>();
    private static final class Studio {
        static final MultiBufferSource.BufferSource items=MultiBufferSource.immediate(new BufferBuilder(65536));
    }
    private record Image(BlockPos pos,long start,int sign,ItemStack stack) {
        int tint(){return sign==0?GOLD:sign==1?ICE:VIOLET;}
        Vec3 origin(){return Vec3.atBottomCenterOf(pos);}
        Vec3 product(double u){
            return origin().add(0,1.53+1.06*ease(u,.10,.39)+.055*sin(4*PI*u)+.49*ease(u,.78,.98),0);
        }
        double size(double u){return ease(u,.145,.34)*(1-ease(u,.78,.94));}
        double fraction(ClientLevel l,float dt){return (l.getGameTime()-start+dt)/LIFE;}
    }
    static void clear(){live.clear();}
    static boolean idle(){return live.isEmpty();}
    static double focus(BlockPos pos,ClientLevel l,float dt) {
        Image im=live.get(pos);
        if(im==null)return 0;
        double u=im.fraction(l,dt);
        return ease(u,0,.21)*(1-ease(u,.75,1));
    }
    static void receive(Celestial.Projection event){
        var mc=Minecraft.getInstance();
        if(event.level!=mc.level || mc.player==null ||
            mc.options.particles().get()==ParticleStatus.MINIMAL ||
            event.centre.distToCenterSqr(mc.gameRenderer.getMainCamera().getPosition())>40*40)return;
        var rite=event.rite;
        live.remove(event.centre);
        if(live.size()>=MAX)live.remove(live.keySet().iterator().next());
        live.put(event.centre,new Image(event.centre,event.level.getGameTime(),rite.aspect(),
                new ItemStack(UnderneathTime.item(rite.product()))));
    }
    static void tick(ClientLevel l){
        if(live.isEmpty())return;
        long time=l.getGameTime();
        live.values().removeIf(im->time<im.start || time-im.start>=LIFE ||
                !l.hasChunkAt(im.pos) || !l.getBlockState(im.pos).is(Celestial.ALTAR.get()));
    }
    private static double ease(double u,double a,double b) {
        double f=max(0,min(1,(u-a)/(b-a)));
        return f*f*(3-2*f);
    }
    static void models(RenderLevelStageEvent event,Minecraft mc,ClientLevel level) {
        if(live.isEmpty() || mc.options.particles().get()==ParticleStatus.MINIMAL)return;
        var ps=event.getPoseStack();
        var camera=event.getCamera();
        Vec3 eye=camera.getPosition();
        try {
            for(var im:live.values()){
                double u=im.fraction(level,event.getPartialTick()),scale=im.size(u);
                if(scale<.012 || eye.distanceToSqr(im.origin())>40*40)continue;
                Vec3 c=im.product(u).subtract(eye);
                if(c.lengthSqr()<.19)continue;
                ps.pushPose();
                try {
                    ps.translate(c.x,c.y,c.z);
                    ps.mulPose(camera.rotation());
                    ps.mulPose(Axis.YP.rotationDegrees(180F+(float)(sin(TAU*u)*16)));
                    float size=(float)(1.26*scale);
                    ps.scale(size,size,size);
                    mc.getItemRenderer().renderStatic(im.stack,ItemDisplayContext.FIXED,LightTexture.FULL_BRIGHT,
                            OverlayTexture.NO_OVERLAY,ps,Studio.items,level,0);
                } finally {ps.popPose();}
            }
        } finally {Studio.items.endBatch();}
    }
    private static Vec3 path(Vec3 center,int i,double f) {
        double angle=i*PI/2+.72*f;
        double r=2*(1-f);
        return center.add(r*cos(angle),1.17+1.02*sin(PI*f)+.56*f,r*sin(angle));
    }
    private static void collect(StarBrush b,Vec3 p,int color,double u){
        double progress=ease(u,0,.31);
        double fade=1-ease(u,.2,.44);
        if(fade<=0)return;
        for(int i=0;i<4;i++){
            Vec3 last=path(p,i,0);
            b.disc(last.add(0,-.215,0),.49+progress*.16,u*PI*2,DIAL,color,fade);
            for(int j=1;j<=18;j++){
                double f=j/18.;
                Vec3 at=path(p,i,f);
                double a=fade*max(.18,1-abs(progress-f)*2.4);
                b.thread(last,at,.014,color,a);
                b.thread(last,at,.005,WHITE,a);
                last=at;
            }
            Vec3 point=path(p,i,progress);
            b.light(point,.39,GLOW,color,.94*fade);
            b.light(point,.16,STAR,WHITE,fade);
        }
    }
    static void draw(StarBrush b,ClientLevel level,float dt,boolean detailed){
        if(!detailed || live.isEmpty())return;
        for(var im:live.values()){
            double u=im.fraction(level,dt);
            if(u<0 || u>=1 || b.eye.distanceToSqr(im.origin())>40*40)continue;
            Vec3 p=im.origin(),center=im.product(u),ground=p.add(0,.958,0);
            int color=im.tint();
            double a=ease(u,0,.12)*(1-ease(u,.64,1)),s=im.size(u);
            collect(b,p,color,u);
            double wave=ease(u,.05,.55);
            b.disc(ground,1.97+.47*wave,-1.4*u,DIAL,color,a);
            b.disc(ground.add(0,.018,0),1.29+.74*wave,1.9*u,MAP,WHITE,.62*a);
            b.disc(ground.add(0,.046,0),.63+3.22*wave,0,CIRCLE,color,a*(1-wave));
            Vec3 crown=p.add(0,2+6*ease(u,.19,.93),0);
            b.shaft(p.add(0,1,0),crown,.42,color,.54*a);
            b.shaft(p.add(0,1,0),crown,.06,WHITE,.6*a);
            if(s>.005) {
                b.light(center,1.04*s,GLOW,color,.5*s);
                b.ring(center,.91*s,PI*.15,u*3.25,5*u,DIAL,color,s);
                b.ring(center,1.04*s,-PI*.18,u*2.25,-4*u,CIRCLE,WHITE,s*.79);
                for(int i=0;i<7;i++){
                    double angle=TAU*i/7+2.8*u;
                    Vec3 star=center.add(cos(angle)*s,.31*s*sin(angle*2),sin(angle)*s);
                    b.light(star,i%2==0?.13:.078,STAR,i%2==0?color:WHITE,s);
                }
            }
            // The tableau opens overhead and ascends as the icon dissolves.
            double intro=ease(u,.19,.57);
            double sky=ease(u,.19,.32)*(1-ease(u,.76,1));
            if(sky>.001) {
                Vec3 at=p.add(0,3.63+.49*intro+1.14*ease(u,.74,1),0);
                Vec3 right=b.right.scale(.05+.049*intro);
                int[][] points=Observatory.GLYPHS[im.sign];
                Vec3 last=null;
                for(int j=0;j<points.length;j++){
                    int[] q=points[j];
                    Vec3 star=at.add(right.scale(q[0])).add(0,q[1]*.086,0);
                    double f=ease(intro*points.length,j-.65,j+.88)*sky;
                    if(f<=0)break;
                    if(last!=null)b.thread(last,star,.018,color,f*.96);
                    b.light(star,.32,GLOW,color,f*.77);
                    b.light(star,j%3==0?.25:.17,STAR,WHITE,f);
                    last=star;
                }
            }
        }
    }
}
