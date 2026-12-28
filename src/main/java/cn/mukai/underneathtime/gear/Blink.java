package cn.mukai.underneathtime.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

final class Blink {
    private Blink() {}

    static void attempt(ServerPlayer player, ItemStack held) {
        if (player.isSpectator() || player.isPassenger() || !player.isAlive()
                || player.getCooldowns().isOnCooldown(held.getItem())) return;
        if (Dial.wornOut(held)) {
            player.displayClientMessage(Implements.text("worn"), true);
            return;
        }

        // Stop at the first obstruction. Search only toward the player, never through a wall.
        Vec3 tip = player.pick(20, 1, false).getLocation();
        Vec3 look = player.getLookAngle();
        for (int step = 0; step <= 4; step++) {
            Vec3 near = tip.subtract(look.scale(.05 + step * .5));
            BlockPos start = BlockPos.containing(near);
            for (int down = 0; down <= 3; down++) {
                BlockPos pos = start.below(down);
                if (!safe(player, pos)) continue;
                Vec3 target = Vec3.atBottomCenterOf(pos);
                if (player.position().distanceToSqr(target) < 1) continue;
                var event = ForgeEventFactory.onEnderTeleport(player, target.x, target.y, target.z);
                if (event.isCanceled()) return;
                target = event.getTarget();
                if (!safe(player, BlockPos.containing(target))) return;
                target = Vec3.atBottomCenterOf(BlockPos.containing(target));
                ServerLevel level = player.serverLevel();
                rift(level, player.position());
                player.connection.teleport(target.x, target.y, target.z, player.getYRot(), player.getXRot());
                player.fallDistance = 0;
                rift(level, target);
                player.getCooldowns().addCooldown(held.getItem(), 100);
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                return;
            }
        }
        player.displayClientMessage(Implements.text("no_land"), true);
    }

    private static boolean hazard(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                || state.is(Blocks.END_PORTAL) || state.is(Blocks.NETHER_PORTAL);
    }

    private static boolean safe(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos.above())
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        Vec3 destination = Vec3.atBottomCenterOf(pos);
        if (player.position().distanceToSqr(destination) > 400) return false;
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.isFaceSturdy(level, pos.below(), Direction.UP) || hazard(ground)
                || hazard(level.getBlockState(pos)) || hazard(level.getBlockState(pos.above()))) return false;
        if (level.clip(new ClipContext(player.getEyePosition(), destination.add(0, player.getEyeHeight(), 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) return false;
        return level.noCollision(player, player.getBoundingBox().move(destination.subtract(player.position())));
    }

    private static void rift(ServerLevel level, Vec3 pos) {
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .6f, 1.20f);
        level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + .9, pos.z, 22, .3, .6, .3, .06);
    }
}
