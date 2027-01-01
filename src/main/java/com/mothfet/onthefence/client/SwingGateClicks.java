package com.mothfet.onthefence.client;

import com.mothfet.onthefence.block.SwingGateBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;

public class SwingGateClicks {

    public static void onUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) return;

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gameMode == null) return;

        BlockHitResult gateHit = null;
        if (minecraft.hitResult instanceof BlockHitResult blockHit && isGate(player, blockHit)) {
            gateHit = blockHit;
        } else if (minecraft.hitResult instanceof EntityHitResult entityHit) {
            HitResult behind = player.pick(player.getBlockReach(), minecraft.getFrameTime(), false);
            if (behind instanceof BlockHitResult blockHit && isGate(player, blockHit)
                    && entityHit.getEntity().getBoundingBox().intersects(new AABB(blockHit.getBlockPos()))) {
                gateHit = blockHit;
            }
        }
        if (gateHit == null) return;

        BlockPos pos = gateHit.getBlockPos();
        Vec3 point = gateHit.getLocation();
        Vec3 inside = new Vec3(
                Mth.clamp(point.x, pos.getX(), pos.getX() + 1),
                Mth.clamp(point.y, pos.getY(), pos.getY() + 1),
                Mth.clamp(point.z, pos.getZ(), pos.getZ() + 1));
        BlockHitResult click = new BlockHitResult(inside, gateHit.getDirection(), pos, gateHit.isInside());

        for (InteractionHand hand : InteractionHand.values()) {
            InteractionResult result = minecraft.gameMode.useItemOn(player, hand, click);
            if (result.consumesAction()) {
                if (result.shouldSwing()) player.swing(hand);
                break;
            }
        }
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    private static boolean isGate(LocalPlayer player, BlockHitResult hit) {
        return hit.getType() == HitResult.Type.BLOCK
                && player.level().getBlockState(hit.getBlockPos()).getBlock() instanceof SwingGateBlock;
    }
}