package cn.mukai.underneathtime;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.*;
import net.minecraftforge.registries.*;
import org.jetbrains.annotations.Nullable;
import java.util.stream.Stream;

/** Restricts only the five kinds of time banks. Names and empty tags do not invalidate a bank. */
public final class EmptyVessel extends AbstractIngredient {
    private static final ResourceLocation NAME=UnderneathTime.id("empty_vessel");
    private final ItemStack bank;
    private EmptyVessel(ItemStack item) {
        super(Stream.of(new Ingredient.ItemValue(item)));
        if(item.isEmpty()||Relics.capacity(item)<=0)throw new IllegalArgumentException("Not a time bank");
        bank=item;
    }
    private static final IIngredientSerializer<EmptyVessel> SERIALIZER=new IIngredientSerializer<>() {
        public EmptyVessel parse(FriendlyByteBuf buf){return new EmptyVessel(buf.readItem());}
        public EmptyVessel parse(JsonObject json){return new EmptyVessel(CraftingHelper.getItemStack(json,false));}
        public void write(FriendlyByteBuf buf,EmptyVessel empty){buf.writeItem(empty.bank);}
    };
    static void register(RegisterEvent e) {
        if(e.getRegistryKey().equals(ForgeRegistries.Keys.RECIPE_SERIALIZERS))CraftingHelper.register(NAME,SERIALIZER);
    }
    @Override public boolean test(@Nullable ItemStack s){
        return s!=null && s.is(bank.getItem()) && (!s.hasTag() || s.getTag().getInt("Seconds")==0);
    }
    @Override public boolean isSimple(){return false;}
    @Override public IIngredientSerializer<EmptyVessel> getSerializer(){return SERIALIZER;}
    @Override public JsonObject toJson(){
        var obj=new JsonObject();obj.addProperty("type",NAME.toString());
        obj.addProperty("item",ForgeRegistries.ITEMS.getKey(bank.getItem()).toString());return obj;
    }
}
