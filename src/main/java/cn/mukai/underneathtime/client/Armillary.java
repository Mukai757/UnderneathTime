package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.magic.Celestial;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import java.util.LinkedHashSet;
import static java.lang.Math.*;
import static cn.mukai.underneathtime.client.StarBrush.*;

/** The nine positions are a purely visual instrument. Columns, flooring and garden can
 * be built from any material. A centre is discovered on approach and remains visible
 * for a long shot, only while its original chunks are loaded. */
final class Armillary {
    private Armillary(){}
    private static final LinkedHashSet<BlockPos> awake=new LinkedHashSet<>();
    private static final Vec3 X=vec(1,0,0),Y=vec(0,1,0),Z=vec(0,0,1);
    private static final int BRASS=0xd99850,IVORY=0xffecc6;
    static void clear(){awake.clear();}
    static boolean idle(){return awake.isEmpty();}
    static void reset(ClientLevel level,BlockPos cam){
        awake.removeIf(pos->pos.distSqr(cam)>80*80 || !matches(level,pos));
    }
    static void discover(ClientLevel level,BlockPos pos,int base){
        if((base&15)!=15){awake.remove(pos);return;}
        if(awake.size()<8 && !awake.contains(pos) && matches(level,pos))awake.add(pos.immutable());
    }
    private static boolean is(ClientLevel level,BlockPos p,Block b){return level.hasChunkAt(p) && level.getBlockState(p).is(b);}
    private static boolean matches(ClientLevel l,BlockPos p){
        if(!is(l,p,Celestial.ALTAR.get()))return false;
        Block mark=Registry.INLAY.get();
        boolean ns=is(l,p.north(6).below(),mark) && is(l,p.south(6).below(),mark)
                && is(l,p.east(6).above(5),mark) && is(l,p.west(6).above(5),mark);
        if(!ns)return false;
        Block foot=Celestial.PEDESTAL.get();
        return is(l,p.north(2),foot) && is(l,p.south(2),foot) && is(l,p.east(2),foot) && is(l,p.west(2),foot);
    }
    private static final net.minecraft.core.Direction[] AXES={net.minecraft.core.Direction.NORTH,
            net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.WEST};
    static void guide(StarBrush b,ClientLevel l,BlockPos centre,double t){
        if(awake.contains(centre))return;
        Vec3 source=Vec3.atCenterOf(centre).add(0,.96,0);
        double pulse=.77+.14*cos(t*3.6);
        for(var dir:AXES){
            boolean high=dir.getStepX()!=0;
            BlockPos at=centre.relative(dir,6).above(high?5:-1);
            if(!l.hasChunkAt(at))continue;
            boolean in=is(l,at,Registry.INLAY.get());
            Vec3 p=Vec3.atCenterOf(at),q=p.add(0,.532,0);
            int hue=in?GOLD:ICE;
            // Top edge is visible above an ordinary floor. A broken ray indicates the missing position.
            for(int i=-1;i<=1;i+=2){
                b.thread(q.add(-.502,0,i*.502),q.add(.502,0,i*.502),.026,hue,pulse);
                b.thread(q.add(i*.502,0,-.502),q.add(i*.502,0,.502),.026,hue,pulse);
                if(!in) {
                    Vec3 low=p.add(0,-.503,0);
                    b.thread(low.add(-.502,0,i*.502),low.add(.502,0,i*.502),.022,hue,pulse);
                    b.thread(low.add(i*.502,0,-.502),low.add(i*.502,0,.502),.022,hue,pulse);
                    for(int j=-1;j<=1;j+=2)
                        b.thread(q.add(.502*i,0,.502*j),low.add(.502*i,0,.502*j),.022,hue,pulse);
                }
            }
            if(!in){
                for(int i=0;i<16;i++){
                    double r=(i+((t*.88)%1))/16.;
                    Vec3 target=q.add(0,.125,0);
                    if(r>.16 && r<.953)
                        b.thread(source.lerp(target,r),source.lerp(target,r+.026),.017,hue,pulse);
                }
                b.disc(q,.51,-t*.28,DIAL,ICE,pulse);
                Vec3 target=high?p:q.add(0,.38,0);
                b.shaft(high?p.add(0,-.45,0):q,high?q:q.add(0,.83,0),.22,ICE,.66);
                b.gem(target,.124,.248,t*1.19,ICE,.69);
                b.light(target,.27,STAR,WHITE,.96);
                b.light(target,.52,GLOW,ICE,pulse);
            }else b.light(q.add(0,.125,0),.18,STAR,GOLD,.89);
        }
    }
    private static Vec3 point(Vec3 c,Vec3 a,Vec3 b,double angle){
        return c.add(a.scale(cos(angle))).add(b.scale(sin(angle)));
    }
    private static void band(StarBrush pen,Vec3 c,Vec3 x,Vec3 y,double radius,double half,
                             double spin,int n,int tint,boolean ticks,double alpha){
        Vec3 a=x.scale(radius),b=y.scale(radius);
        Vec3 first=point(c,a,b,spin),prev=first;
        for(int i=1;i<=n;i++){
            double angle=spin+TAU*i/n;
            Vec3 q=i==n?first:point(c,a,b,angle);
            double sheen=.58+.29*sin(angle*3)+.13*cos(angle*7);
            pen.thread(prev,q,half*(ticks?1.22:1),ticks?BRASS:tint,.98*alpha);
            pen.thread(prev,q,half*.62,tint,(.5+.49*sheen)*alpha);
            if(ticks) {
                pen.thread(prev,q,half*.16,IVORY,.89*alpha);
                Vec3 u=q.subtract(c).scale(1/radius);
                boolean major=i%(n/8)==0;
                pen.thread(q.subtract(u.scale(major?.23:.105)),q.add(u.scale(major?.18:.026)),
                        major?.024:.013,major?WHITE:GOLD,alpha*.9);
                if(major) {
                    pen.light(q,.33,GLOW,tint,alpha*.77);
                    pen.light(q,.18,STAR,WHITE,alpha*.92);
                }
            }
            prev=q;
        }
    }
    static void draw(StarBrush b,RenderLevelStageEvent e,ClientLevel level,double t) {
        int shown=0;
        for(var p:awake){
            Vec3 c=Vec3.atCenterOf(p).add(0,5,0);
            if(!e.getFrustum().isVisible(new AABB(c,c).inflate(6.4)))continue;
            if(++shown>4)break;
            double d=b.eye.distanceTo(c);
            double focus=RiteBloom.focus(p,level,e.getPartialTick());
            double alpha=min(1,max(0,(79-d)/17))*(1-.85*focus);
            if(alpha<.01)continue;
            boolean rich=d<37 && shown<=2;
            int n=rich?96:48;
            double speed=t*PI/28;
            // Stable gold meridian between the two plinths. Inclined ecliptic and equator
            // precess at different periods. Keep the lower point at the altar on all ticks.
            band(b,c,X,Y,5.47,.077,0,n,GOLD,true,alpha);
            band(b,c,X,Y,5.24,.018,0,n,IVORY,false,.76*alpha);
            Vec3 a=vec(cos(speed),0,sin(speed));
            Vec3 z=vec(-sin(speed),0,cos(speed));
            band(b,c,a,z.scale(.935).add(Y.scale(.355)),4.75,.062,-speed,n,GOLD,true,.93*alpha);
            Vec3 swing=vec(sin(-speed*.72),0,cos(-speed*.72));
            band(b,c,swing,Y,4.31,.031,speed,n,GOLD,false,.95*alpha);
            band(b,c,X,Y.scale(.70).add(Z.scale(-.714)),3.89,.024,speed,n,IVORY,false,.94*alpha);
            if(rich)band(b,c,a,z.scale(.935).add(Y.scale(.355)),4.56,.016,-speed,n,ICE,false,alpha*.71);
            Vec3 zenith=c.add(0,5.47,0);
            b.gem(zenith,.32,.61,t*.37,GOLD,alpha);
            b.light(zenith,.72,GLOW,GOLD,alpha*.66);
            for(int dir:new int[]{-1,1}) {
                Vec3 pin=c.add(5.39*dir,0,0);
                b.light(pin,.54,GLOW,GOLD,.68*alpha);
                b.light(pin,.26,STAR,WHITE,.94*alpha);
                Vec3 tip=c.add(0,dir*2.05,0);
                b.thread(tip,c.add(0,dir*5.17,0),.011,ICE,.65*alpha);
                b.light(tip,.46,STAR,WHITE,.92*alpha);
            }
            Vec3 crystal=c.add(0,2.65*focus+.10*sin(t*1.18),0);
            b.light(crystal,3.18,GLOW,0x549dfa,.56*alpha);
            b.shaft(c.add(0,-3,0),c.add(0,3.2,0),.79,ICE,.47*alpha);
            b.gem(crystal,.83,1.99,t*.41,ICE,alpha);
            b.light(crystal,.79,STAR,WHITE,.85*alpha);
            b.ring(crystal,1.54,PI*.07,0,speed,DIAL,WHITE,.94*alpha);
            if(rich)for(int j=0;j<15;j++){
                double ph=(j*.381966+t*.12)%1,angle=j*2.52+t*.38;
                double r=1.08+.47*cos(ph*TAU);
                Vec3 l=crystal.add(r*cos(angle),-1.91+ph*3.82,r*sin(angle));
                b.light(l,.06+.075*sin(ph*PI),STAR,j%4==0?GOLD:ICE,sin(PI*ph)*alpha);
            }
        }
    }
}
