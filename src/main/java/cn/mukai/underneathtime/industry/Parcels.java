package cn.mukai.underneathtime.industry;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.UUID;

/** A private, one-stack mailbox per channel. The inventory lives once in the overworld, never on both endpoints. */
final class Parcels extends SavedData {
    private final CompoundTag boxes;
    private Parcels() { this(new CompoundTag()); }
    private Parcels(CompoundTag d) { boxes=d; }
    static Parcels of(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(Parcels::new,Parcels::new,"underneathtime_channels");
    }
    public CompoundTag save(CompoundTag to) {return to.merge(boxes);}
    private String key(UUID owner,int mode) {return owner.toString()+"_"+mode%8;}
    ItemStack peek(UUID owner,int mode) {return ItemStack.of(boxes.getCompound(key(owner,mode)));}
    boolean send(UUID owner,int mode,ItemStack stack) {
        if (stack.isEmpty() || boxes.contains(key(owner,mode))) return false;
        boxes.put(key(owner,mode),stack.save(new CompoundTag()));
        setDirty();
        return true;
    }
    void take(UUID owner,int mode) {
        boxes.remove(key(owner,mode));
        setDirty();
    }
}
