package cn.mukai.underneathtime.heritage;

import cn.mukai.underneathtime.Market;
import cn.mukai.underneathtime.Story;
import cn.mukai.underneathtime.TimeLedger;
import cn.mukai.underneathtime.Transit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;

import static cn.mukai.underneathtime.TimeLedger.*;

/** Old-style right-click counters. One player, one pending quote. All changes are server-thread only. */
final class LegacyMarket {
    private static final int SIGN_CAP = 7200;
    private static final int REGEN = 5;
    private static final Map<ServerPlayer, Quote> QUOTES = new WeakHashMap<>();

    private record Quote(int city, BlockPos position, long expires, long lastPress, String text) {}

    private LegacyMarket() {}

    private static int allowance(CompoundTag data) {
        long elapsed = Math.max(0, data.getLong("played") - data.getLong("utSignAt"));
        long restored = Math.min(elapsed, SIGN_CAP) * REGEN;
        return (int) Math.min(SIGN_CAP, SIGN_CAP - data.getInt("utSignUsed") + restored);
    }

    static int remaining(CompoundTag data) {
        return Math.max(0, Math.min(allowance(data), Market.quota(data)));
    }

    private static boolean confirmed(ServerPlayer p, BlockPos position, String description) {
        int city = Heritage.city(p.level());
        long now = p.serverLevel().getGameTime();
        Quote previous = QUOTES.get(p);
        if (previous != null && previous.city == city && previous.position.equals(position)
                && now <= previous.expires && previous.text.equals(description)) {
            // A continuously held use key sends an event every four ticks. Require an actual pause.
            if (now - previous.lastPress < 5) {
                QUOTES.put(p, new Quote(city, position, previous.expires, now, description));
                return false;
            }
            QUOTES.remove(p);
            return true;
        }
        QUOTES.put(p, new Quote(city, position, now + 120, now, description));
        tell(p, description + " §7· 松开后，六秒内再次右键确认。");
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .6F, 1.35F);
        return false;
    }

    static void portal(ServerPlayer p, BlockPos pos) {
        if (!isActive(p)) {
            tell(p, "请先在时之书里签约。");
            return;
        }
        String reason = Transit.lock(data(p), 2);
        if (!reason.isBlank()) {
            tell(p, "白陶城航线尚未开通。§e" + reason);
            return;
        }
        long cost = Transit.price(p, 2);
        if (confirmed(p, pos, "§b旧渡口 → 白陶城 §f· " + (cost == 0 ? "本次免票" : "票价 " + words(cost))))
            Transit.travel(p, 2);
    }

    static void trade(ServerPlayer p, TownPlan.Notice sign) {
        if (!isActive(p) || !playing(p)) {
            tell(p, "只有已签约且仍有时间的生存玩家可以交易。");
            return;
        }
        String[] parts = sign.action();
        var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(parts[1])).orElse(null);
        if (item == null) {
            tell(p, "这批货暂时缺货。本次没有扣款。");
            return;
        }
        int count = Integer.parseInt(parts[2]);
        int seconds = Integer.parseInt(parts[3]);
        boolean buy = parts[0].equals("buy");
        ItemStack reference = new ItemStack(item);
        if (reference.isEmpty() || count < 1 || seconds < 1) return;

        var bag = p.getInventory().items;
        int room = 0;
        int available = 0;
        for (ItemStack stack : bag) {
            if (stack.isEmpty()) {
                room += reference.getMaxStackSize();
            } else if (ItemStack.isSameItemSameTags(stack, reference)) {
                room += Math.max(0, reference.getMaxStackSize() - stack.getCount());
                if (!stack.hasTag()) available += stack.getCount();
            }
        }
        var account = data(p);
        if (buy && room < count) {
            tell(p, "背包放不下整批货。请先腾出空间。");
            return;
        }
        if (buy && balance(p) <= seconds) {
            tell(p, "需要 " + words(seconds) + "，并留一秒。你还有 " + words(balance(p)) + "。");
            return;
        }
        if (!buy) {
            if (available < count) {
                tell(p, "交货还差 " + (count - available) + " 件。只回收背包中未改名、无额外数据的物资。");
                return;
            }
            if (remaining(account) < seconds) {
                tell(p, "木牌回收余额 " + words(remaining(account)) + "。每在线一秒补五秒，受总回收额度限制。");
                return;
            }
            if (balance(p) > TimeLedger.LIMIT - seconds) {
                tell(p, "当前余额太高，请先存入银行。");
                return;
            }
        }
        String receipt = sign.label() + " §7· §f" + words(seconds);
        if (!confirmed(p, sign.pos(), (buy ? "§6买入 " : "§a卖出 ") + receipt)) return;

        // The amount, space, balance and quote have all been rechecked on this click.
        int left = count;
        if (buy) {
            if (!spend(p, seconds)) return;
            for (ItemStack slot : bag) {
                if (left == 0) break;
                if (!ItemStack.isSameItemSameTags(slot, reference)) continue;
                int n = Math.min(left, Math.max(0, reference.getMaxStackSize() - slot.getCount()));
                slot.grow(n);
                left -= n;
            }
            for (int i = 0; i < bag.size() && left > 0; i++) {
                if (!bag.get(i).isEmpty()) continue;
                int n = Math.min(left, reference.getMaxStackSize());
                bag.set(i, reference.copyWithCount(n));
                left -= n;
            }
        } else {
            for (ItemStack slot : bag) {
                if (left == 0) break;
                if (slot.hasTag() || !ItemStack.isSameItemSameTags(slot, reference)) continue;
                int n = Math.min(left, slot.getCount());
                slot.shrink(n);
                left -= n;
            }
            account.putInt("utSignUsed", SIGN_CAP - allowance(account) + seconds);
            account.putLong("utSignAt", account.getLong("played"));
            account.putInt("quotaUsed", account.getInt("quotaUsed") + seconds);
            credit(p, seconds);
        }

        p.getInventory().setChanged();
        p.inventoryMenu.broadcastChanges();
        Story.signal(p, "trade");
        Story.signal(p, buy ? "buy" : "sell");
        tell(p, (buy ? "§6已买入 " : "§a已售出 ") + receipt + " §7· 余时 " + words(balance(p)));
        BlockPos at = sign.pos();
        p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + .85,
                at.getZ() + .5, 12, .28, .24, .28, .01);
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, .6F, buy ? .9F : 1.2F);
    }
}
