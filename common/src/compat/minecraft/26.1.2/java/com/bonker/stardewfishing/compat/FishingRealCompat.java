package com.bonker.stardewfishing.compat;

import koala.fishingreal.FishingReal;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;

public final class FishingRealCompat {
    private FishingRealCompat() {
    }

    public static int fishUpEntities(ItemStack reward, FishingHook hook, ServerPlayer player) {
        for (int caught = 0; caught < reward.getCount(); caught++) {
            Entity converted = FishingReal.convertItemStack(reward, player, hook.position());
            if (converted == null) return caught;
            FishingReal.fishUpEntity(converted, hook, reward.copyWithCount(1), player);
        }
        return reward.getCount();
    }
}
