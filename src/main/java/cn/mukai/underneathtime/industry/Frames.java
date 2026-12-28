package cn.mukai.underneathtime.industry;

import cn.mukai.underneathtime.Registry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import java.util.*;
import java.util.function.Supplier;

/** Coordinates in the guide use the north-up map convention. The controller is at (0,0,0). */
public final class Frames {
    public record Cell(int x,int y,int z,Supplier<Block> block) {
        public BlockPos pos(BlockPos p) {return p.offset(x,y,z);}
        public String name(){return block.get().getName().getString();}
    }
    private static final EnumMap<Kind,List<Cell>> PATTERNS=new EnumMap<>(Kind.class);
    public static List<Cell> pattern(Kind k) {
        if (!k.large()) return List.of();
        return PATTERNS.computeIfAbsent(k,kind->{
            List<Cell> list=new ArrayList<>();
            int r=kind==Kind.CLOCK_TOWER || kind==Kind.RIFT_MINER?2:1;
            for (int x=-r;x<=r;x++) for (int z=-r;z<=r;z++) {
                boolean corner=Math.abs(x)==r && Math.abs(z)==r;
                boolean center=x==0 && z==0;
                list.add(new Cell(x,-1,z,corner?Registry.INLAY:center?Registry.CASING:Registry.BRICK));
                if (corner) {
                    int h=switch(kind) {case SPINDLE->2;case DISTILLER->4;case RIFT_MINER->3;default->1;};
                    for(int y=0;y<h;y++) list.add(new Cell(x,y,z,y==h-1?Registry.GLASS:Registry.CASING));
                }
            }
            if (kind==Kind.CLOCK_TOWER) {
                list.add(new Cell(0,1,0,Registry.SEAL));
                for(int v:new int[]{-2,2}) {list.add(new Cell(v,0,0,Registry.CASING));list.add(new Cell(0,0,v,Registry.CASING));}
            }
            if (kind==Kind.RIFT_MINER) list.add(new Cell(0,2,0,()->Blocks.CRYING_OBSIDIAN));
            if (kind==Kind.DISTILLER) list.add(new Cell(0,3,0,Registry.SEAL));
            return List.copyOf(list);
        });
    }
    public static int missing(Level l,BlockPos p,Kind k,boolean highlight) {
        List<Cell> pattern=pattern(k);
        int first=-1;
        for(int i=0;i<pattern.size();i++) {
            Cell c=pattern.get(i);
            BlockPos at=c.pos(p);
            if (!l.hasChunkAt(at) || !l.getBlockState(at).is(c.block.get())) {
                if (first==-1) first=i;
                if (!highlight) break;
                if (l instanceof ServerLevel server) server.sendParticles(ParticleTypes.END_ROD,at.getX()+.5,at.getY()+.5,at.getZ()+.5,6,.2,.25,.2,.008);
            }
        }
        return first;
    }
}
