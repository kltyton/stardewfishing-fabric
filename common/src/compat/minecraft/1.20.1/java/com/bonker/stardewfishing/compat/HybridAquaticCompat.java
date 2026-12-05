package com.bonker.stardewfishing.compat;

import dev.hybridlabs.aquatic.access.CustomFishingBobberEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Returns Hybrid Aquatic lures attached to a {@link FishingHook} when the Stardew minigame
 * finishes and discards the bobber outside vanilla {@code FishingHook.retrieve}.
 */
public final class HybridAquaticCompat {
    private HybridAquaticCompat() {
    }

    public static void returnLure(FishingHook hook, ServerPlayer player) {
        if (!(hook instanceof CustomFishingBobberEntityData bobberData)) {
            return;
        }
        ItemStack lure = bobberData.getLureItem();
        if (lure == null || lure.isEmpty()) {
            return;
        }
        bobberData.setLureItem(ItemStack.EMPTY);

        if (player == null || player.isRemoved() || !player.isAlive()) {
            dropLure(hook, hook.position(), lure);
            return;
        }

        if (player.getOffhandItem().isEmpty()) {
            player.setItemSlot(EquipmentSlot.OFFHAND, lure);
            if (player.getOffhandItem() == lure) {
                return;
            }
        }
        if (player.getInventory().add(lure)) {
            return;
        }
        dropLure(hook, player.position(), lure);
    }

    private static void dropLure(FishingHook hook, Vec3 pos, ItemStack lure) {
        ItemEntity entity = new ItemEntity(hook.level(), pos.x, pos.y, pos.z, lure);
        entity.setDeltaMovement(Vec3.ZERO);
        hook.level().addFreshEntity(entity);
    }
}
