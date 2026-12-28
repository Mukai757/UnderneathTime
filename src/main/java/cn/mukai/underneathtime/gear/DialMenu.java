package cn.mukai.underneathtime.gear;

import cn.mukai.underneathtime.Story;
import cn.mukai.underneathtime.TimeLedger;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;
import java.util.Locale;

/**
 * Server-authoritative operations over the actual selected stack. There is no temporary
 * container holding modules. The client can only send a bounded action number, never NBT.
 */
final class DialMenu extends AbstractContainerMenu {
    static final int INV_X = 12;
    static final int INV_Y = 128;
    static final int TAKE = 36;
    static final int POWER = 60;
    static final int MINUTE = 61;
    static final int TEN = 62;
    static final int HOUR = 63;
    static final int EMPTY = 64;
    static final int SWAP = 70;

    enum Reply {
        READY, INSERTED, REMOVED, MOVED, UPGRADED, FILLED, RETURNED, SWITCHED, REPAIRED,
        INCOMPATIBLE, DUPLICATE, FULL, NEED_SPACE, NO_CHARGE, RESERVE, WORN, INVALID,
        WRONG_STAGE, PRISTINE, NO_ROOM, DAMAGED_DATA, NOT_ACTIVE;

        String key() { return "reply." + name().toLowerCase(Locale.ROOT); }
        boolean ok() { return ordinal() < INCOMPATIBLE.ordinal(); }
    }

    private final Inventory inventory;
    private final ItemStack original;
    final int heldIndex;
    private final DataSlot reply = DataSlot.standalone();

    private DialMenu(int id, Inventory inventory, int heldIndex) {
        super(Gear.MENU.get(), id);
        this.inventory = inventory;
        this.heldIndex = Math.min(8, Math.max(0, heldIndex));
        this.original = inventory.getItem(this.heldIndex);
        // Match menu and inventory indices exactly. The hotbar is rendered below the main grid.
        for (int i = 0; i < 36; i++) {
            int y = i < 9 ? INV_Y + 58 : INV_Y + (i / 9 - 1) * 18;
            addSlot(new Slot(inventory, i, INV_X + (i % 9) * 18, y) {
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addDataSlot(reply);
    }

    static DialMenu fromNetwork(int id, Inventory inv, FriendlyByteBuf buffer) {
        return new DialMenu(id, inv, buffer.readUnsignedByte());
    }

    static void open(ServerPlayer owner) {
        int held = owner.getInventory().selected;
        if (held < 0 || held > 8 || !Gear.isGear(owner.getMainHandItem())) return;
        NetworkHooks.openScreen(owner, new SimpleMenuProvider(
                (id, inv, player) -> new DialMenu(id, inv, held), Implements.text("title")),
                buf -> buf.writeByte(held));
    }

    ItemStack current() { return inventory.getItem(heldIndex); }

    int serial() { return reply.get(); }

    Reply feedback() {
        int key = Math.floorMod(serial(), 32);
        return key < Reply.values().length ? Reply.values()[key] : Reply.INVALID;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == inventory.player && player.isAlive() && !player.isSpectator()
                && inventory.selected == heldIndex && Gear.isGear(current())
                && current().getCount() == 1 && (player.level().isClientSide || current() == original);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public void clicked(int slot, int button, ClickType type, Player player) {}
    @Override public boolean canDragTo(Slot slot) { return false; }
    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return false; }

    @Override
    public boolean clickMenuButton(Player player, int action) {
        if (!(player instanceof ServerPlayer server) || server.containerMenu != this
                || !stillValid(player) || !getCarried().isEmpty() || action < 0 || action > 125) return false;
        Reply value = route(server, action);
        reply.set(((serial() / 32 + 1) % 1000) * 32 + value.ordinal());
        if (value.ok()) {
            inventory.setChanged();
            server.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .45f, 1.35f);
        }
        broadcastChanges();
        if (value == Reply.INSERTED) Story.signal(server, "socket");
        return value.ok();
    }

    private Reply route(ServerPlayer player, int action) {
        if (action == POWER) {
            if (Dial.wornOut(original)) return Reply.WORN;
            if (Dial.charge(original) < 1) return Reply.NO_CHARGE;
            Dial.toggle(original);
            return Reply.SWITCHED;
        }
        if (action == EMPTY) {
            int seconds = Dial.charge(original);
            if (seconds == 0) return Reply.NO_CHARGE;
            if (!TimeLedger.isActive(player)) return Reply.NOT_ACTIVE;
            if (TimeLedger.balance(player) > TimeLedger.LIMIT - seconds) return Reply.NO_ROOM;
            Dial.setCharge(original, 0);
            TimeLedger.credit(player, seconds);
            return Reply.RETURNED;
        }
        if (action >= MINUTE && action <= HOUR) {
            if (!TimeLedger.isActive(player)) return Reply.NOT_ACTIVE;
            int stored = Dial.charge(original);
            int amount = Math.min(Circuit.CAP - stored, action == MINUTE ? 60 : action == TEN ? 600 : 3600);
            if (amount <= 0) return Reply.NO_ROOM;
            if (TimeLedger.balance(player) < amount + 60L || !TimeLedger.spend(player, amount)) return Reply.RESERVE;
            Dial.setCharge(original, stored + amount);
            return Reply.FILLED;
        }

        ListTag tags = Dial.entries(original);
        List<Rune> sockets = Dial.sequence(original);
        if (tags.size() > Circuit.MAX || sockets.size() != tags.size()) return Reply.DAMAGED_DATA;
        if (action < TAKE) return insert(action, sockets);
        if (action >= TAKE && action < TAKE + sockets.size()) {
            return extract(action - TAKE, tags);
        }
        if (action >= SWAP) {
            int first = (action - SWAP) / 8;
            int second = (action - SWAP) % 8;
            if (first < second && second < sockets.size()) {
                Dial.swap(original, first, second);
                return Reply.MOVED;
            }
        }
        return Reply.INVALID;
    }

    private Reply insert(int index, List<Rune> sockets) {
        ItemStack material = inventory.getItem(index);
        if (index == heldIndex || material.isEmpty()) return Reply.INVALID;
        if (material.is(Gear.SOCKET.get())) {
            if (!original.isDamaged()) return Reply.PRISTINE;
            original.setDamageValue(Math.max(0, original.getDamageValue() - 512));
            material.shrink(1);
            return Reply.REPAIRED;
        }
        if (material.is(Gear.EXTENSION.get()) || material.is(Gear.ASCENSION.get())) {
            if (Dial.depth(original) != (material.is(Gear.EXTENSION.get()) ? 0 : 1)) return Reply.WRONG_STAGE;
            Dial.upgrade(original);
            material.shrink(1);
            return Reply.UPGRADED;
        }
        Rune rune = Dial.module(material);
        if (rune == null || !rune.accepts(Dial.mount(original))) return Reply.INCOMPATIBLE;
        if (sockets.contains(rune)) return Reply.DUPLICATE;
        boolean amplified = sockets.contains(Rune.AMPLIFY) || rune == Rune.AMPLIFY;
        if (sockets.size() + 1 > Circuit.capacity(Dial.depth(original), amplified)) return Reply.FULL;
        Dial.install(original, material);
        return Reply.INSERTED;
    }

    private Reply extract(int socket, ListTag tags) {
        ItemStack item = ItemStack.of(tags.getCompound(socket));
        if (item.getCount() != 1 || Dial.module(item) == null) return Reply.DAMAGED_DATA;
        int target = -1;
        boolean merging = false;
        for (int i = 0; i < 36; i++) {
            ItemStack slot = inventory.getItem(i);
            if (slot.isEmpty() && target == -1) target = i;
            else if (!slot.isEmpty() && ItemStack.isSameItemSameTags(item, slot)
                    && slot.getCount() < Math.min(slot.getMaxStackSize(), inventory.getMaxStackSize())) {
                target = i;
                merging = true;
                break;
            }
        }
        if (target < 0) return Reply.NEED_SPACE;
        // Both mutations happen within a single main-thread button handler.
        Dial.remove(original, socket);
        if (merging) inventory.getItem(target).grow(1);
        else inventory.setItem(target, item);
        return Reply.REMOVED;
    }
}
