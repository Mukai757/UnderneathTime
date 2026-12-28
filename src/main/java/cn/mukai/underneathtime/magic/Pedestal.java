package cn.mukai.underneathtime.magic;

import cn.mukai.underneathtime.TimeLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

public final class Pedestal extends BlockEntity {
    private ItemStack offering=ItemStack.EMPTY;
    UUID owner;
    public Pedestal(BlockPos pos,BlockState state) {super(Celestial.PEDESTAL_ENTITY.get(),pos,state);}
    public ItemStack stack(){return offering;}
    public boolean owns(ServerPlayer player) {return owner==null || owner.equals(player.getUUID()) || player.isCreative();}
    public void put(ServerPlayer player,ItemStack s) {
        offering=s;
        owner=s.isEmpty()?null:player.getUUID();
        setChanged();
        if (level!=null) level.sendBlockUpdated(getBlockPos(),getBlockState(),getBlockState(),3);
    }
    @Override protected void saveAdditional(CompoundTag d) {
        super.saveAdditional(d);
        if (!offering.isEmpty()) d.put("offering",offering.save(new CompoundTag()));
        if (owner!=null) d.putUUID("owner",owner);
    }
    @Override public void load(CompoundTag d) {
        super.load(d);
        offering=ItemStack.of(d.getCompound("offering"));
        owner=d.hasUUID("owner")?d.getUUID("owner"):null;
    }
    @Override public CompoundTag getUpdateTag(){
        // Vanilla elides empty tags. A paid/withdrawn offering must explicitly
        // replace the previously synchronised stack, even without an owner.
        var tag=saveWithoutMetadata();
        if(offering.isEmpty())tag.put("offering",new CompoundTag());
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
