package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.magic.Chronarch;
import cn.mukai.underneathtime.magic.Chronarch.Omen;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import static cn.mukai.underneathtime.client.StarBrush.*;
import static java.lang.Math.*;

/** Concentric glyphs indicate time. The fixed edge ALWAYS indicates the actual hit line.
 * No scan for mobs or blocks. Keep the two strokes of an escape arrow at minimum particles. */
final class OmenPainter {
    private OmenPainter(){}
    private static final Set<Chronarch> tracked=new HashSet<>();
    private static final int RUBY=0xff455b,AZURE=0x35ceff,AMBER=0xffb72e;
    static void onArrival(EntityJoinLevelEvent event){
        if(event.getLevel() instanceof ClientLevel && event.getEntity() instanceof Chronarch e)tracked.add(e);
    }
    static void onLeave(EntityLeaveLevelEvent event){
        if(event.getLevel() instanceof ClientLevel && event.getEntity() instanceof Chronarch e)tracked.remove(e);
    }
    static void reset(){tracked.clear();}
    static boolean idle(){return tracked.isEmpty();}
    static void draw(StarBrush pen,ClientLevel level,float dt,boolean rich) {
        if(tracked.isEmpty())return;
        int drawn=0;
        for(var e:tracked){
            if(e.level()!=level || !e.isAlive() || pen.eye.distanceToSqr(e.position())>64*64)continue;
            Omen o=e.omen();
            if(o==null)continue;
            double elapsed=Mth.clamp(1-(o.end()-level.getGameTime()-dt)/max(1.,o.duration()),0,1);
            Vec3 p=o.centre().add(0,.116,0);
            if(o.pattern()==2)drawRail(pen,o,p,elapsed,rich);
            else drawCircle(pen,o,p,elapsed,rich);
            if(++drawn>=4)break;
        }
    }
    private static Vec3 side(Vec3 d){return vec(-d.z,0,d.x);}
    private static Vec3 radius(double angle){return vec(cos(angle),0,sin(angle));}
    private static void arrow(StarBrush b,Vec3 p,Vec3 d,int color,boolean rich){
        Vec3 v=side(d).scale(.25);
        Vec3 tip=p.add(d.scale(.45)),tail=p.add(d.scale(.09));
        Vec3 a=tail.add(v),c=tail.subtract(v);
        b.thread(p.subtract(d.scale(.37)),tip,.032,color,.99);
        b.thread(a,tip,.045,color,.99);b.thread(c,tip,.045,color,.99);
        b.thread(a,tip,.013,WHITE,.92);b.thread(c,tip,.013,WHITE,.92);
        if(rich) {
            b.light(tip,.25,GLOW,color,.72);
            b.light(tip,.11,STAR,WHITE,.93);
        }
    }
    private static void drawCircle(StarBrush b,Omen o,Vec3 p,double elapsed,boolean rich){
        boolean leave=o.pattern()==0;
        int color=leave?RUBY:AZURE,light=leave?0xffc3b2:0xd6ffff;
        double r=o.radius(),toward=leave?1:-1;
        if(rich) {
            b.disc(p,r*.95,elapsed*.67,MAP,color,.36);
            b.disc(p,r*.83,-elapsed*.34,DIAL,light,.55);
            b.disc(p,.72,elapsed*1.5,STAR,WHITE,.86);
        }
        final int n=rich?96:48;
        Vec3 dir=radius(0),a=p.add(dir.scale(r));
        for(int i=1;i<=n;i++){
            Vec3 next=radius(i*TAU/n),c=p.add(next.scale(r));
            // Coloured bevel on the dangerous side. One continuous high-contrast edge.
            b.face(a,c,c.subtract(next.scale(.28*toward)),a.subtract(dir.scale(.28*toward)),SOLID,color,.31);
            b.thread(a,c,.044,color,.95);
            b.thread(a,c,.012,light,.91);
            if(rich) {
                Vec3 low=a.add(0,.012,0);
                double h=.13+.075*cos(i*TAU/n*8)+.19*elapsed;
                b.face(low,c,c.add(0,h,0),low.add(0,h,0),SOLID,color,.12);
                if(i%2==0) {
                    boolean lit=i<=elapsed*n;
                    b.thread(a.add(dir.scale(-.13)),a.add(dir.scale(.15)),lit?.024:.014,lit?WHITE:color,lit?.97:.65);
                }
            }
            if(i%(n/8)==0){
                Vec3 q=c.add(next.scale(toward*.59));
                arrow(b,q,next.scale(toward),color,rich);
                if(rich){
                    Vec3 top=c.add(0,.32+.23*elapsed,0);
                    b.shaft(c,top,.11,color,.76);
                    b.light(top,.21,STAR,light,.94);
                    b.light(top,.38,GLOW,color,.77);
                }
            }
            a=c;dir=next;
        }
        if(rich){
            Vec3 hand=radius(elapsed*TAU);
            Vec3 star=p.add(hand.scale(r));
            b.thread(p.add(hand.scale(r*.45)),star,.012,light,.77);
            b.light(star,.54,GLOW,color,.9);
            b.light(star,.25,STAR,WHITE,.99);
        }
    }
    private static void drawRail(StarBrush b,Omen o,Vec3 p,double elapsed,boolean rich) {
        Vec3 d=o.axis(),u=side(d);
        double r=Chronarch.TRACK_HALF_WIDTH;
        double length=Chronarch.TRACK_LENGTH;
        Vec3 left=p.add(u.scale(r)),right=p.subtract(u.scale(r)),end=d.scale(length);
        b.face(left,right,right.add(end),left.add(end),SOLID,AMBER,.092);
        b.thread(left,right,.036,AMBER,.92);
        b.thread(left.add(end),right.add(end),.036,AMBER,.92);
        for(int side=-1;side<=1;side+=2){
            Vec3 out=u.scale(side),a=p.add(out.scale(r)),c=a.add(end);
            b.face(a,c,c.subtract(out.scale(.32)),a.subtract(out.scale(.32)),SOLID,AMBER,.29);
            b.thread(a,c,.046,AMBER,.97);
            b.thread(a,c,.014,WHITE,.91);
            for(int i=0;i<10;i++){
                Vec3 point=a.add(d.scale(.9+i*2));
                if(i%2==0)arrow(b,point.add(out.scale(.56)),out,AMBER,rich);
                if(rich) {
                    Vec3 top=point.add(0,.33,0);
                    b.shaft(point,top,.13,AMBER,.84);
                    b.light(top,.18,STAR,WHITE,.87);
                    b.light(point,.32,GLOW,AMBER,.79);
                    b.thread(point,point.subtract(out.scale(.48)),.021,GOLD,.91);
                }
            }
        }
        if(rich){
            b.disc(p,1.55,elapsed*.9,DIAL,AMBER,.77);
            for(int i=1;i<20;i++){
                Vec3 mid=p.add(d.scale(i));
                b.thread(mid.subtract(d.scale(.21)),mid.add(d.scale(.21)),.03,AMBER,.89);
                if(i%4==0)b.disc(mid,.63,0,STAR,GOLD,.68);
            }
            Vec3 bar=end.scale(elapsed);
            b.thread(left.add(bar),right.add(bar),.028,WHITE,.84);
            b.light(p.add(bar),.31,STAR,WHITE,.96);
        }
    }
}
