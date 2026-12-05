package com.bonker.stardewfishing.mixin;

import com.bonker.stardewfishing.config.SFConfig;
import com.bonker.stardewfishing.StardewFishing;
import com.bonker.stardewfishing.gameplay.minigame.FishingHookLogic;
import com.bonker.stardewfishing.registry.SFSoundEvents;
import com.bonker.stardewfishing.server.fishing.FishingHookAttachment;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = FishingHook.class, priority = 900)
public abstract class FishingHookMixin extends Entity implements FishingHookAccessor {
    @Unique
    private boolean stardewFishing$rollBiteTime;

    private FishingHookMixin(EntityType<? extends Projectile> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Inject(method = "catchingFish", at = @At(value = "HEAD"), cancellable = true)
    private void cancel_catchingFish(BlockPos pPos, CallbackInfo ci) {
        if (!FishingHookAttachment.get((FishingHook) (Object) this).getRewards().isEmpty()) {
            ci.cancel();
            return;
        }

        stardewFishing$rollBiteTime = getNibble() <= 0 && getTimeUntilHooked() <= 0 && getTimeUntilLured() <= 0;
    }

    @Inject(method = "catchingFish", at = @At(value = "TAIL"))
    private void stardewFishing$scaleRolledBiteTime(BlockPos pPos, CallbackInfo ci) {
        if (stardewFishing$rollBiteTime) {
            stardewFishing$rollBiteTime = false;
            setTimeUntilLured(Math.max(10, (int) (getTimeUntilLured() * SFConfig.getBiteTimeMultiplier())));
        }
    }

    @Inject(method = "retrieve",
            at = @At(value = "INVOKE_ASSIGN",
                    shift = At.Shift.AFTER,
                    target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"),
            cancellable = true)
    public void retrieve(ItemStack pStack, CallbackInfoReturnable<Integer> cir, @Local List<ItemStack> items) {
        FishingHook hook = (FishingHook) (Object) this;
        ServerPlayer player = (ServerPlayer) hook.getPlayerOwner();
        if (player == null) return;

        if (items.stream().anyMatch(stack -> stack.is(StardewFishing.STARTS_MINIGAME))) {
            FishingHookAttachment.get(hook).getRewards().addAll(items);
            if (FishingHookLogic.startStardewMinigame(player)) {
                cir.setReturnValue(0);
            }
        } else {
            FishingHookLogic.modifyRewards(items, 0, 0);
            player.level().playSound(null, player, SFSoundEvents.PULL_ITEM, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
