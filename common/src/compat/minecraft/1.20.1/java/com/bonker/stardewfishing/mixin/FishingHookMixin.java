package com.bonker.stardewfishing.mixin;

import com.bonker.stardewfishing.StardewFishing;
import com.bonker.stardewfishing.api.event.StardewMinigameStartedEvent;
import com.bonker.stardewfishing.gameplay.minigame.FishingHookLogic;
import com.bonker.stardewfishing.config.SFConfig;
import com.bonker.stardewfishing.registry.SFSoundEvents;
import com.bonker.stardewfishing.server.fishing.FishingHookState;
import com.bonker.stardewfishing.server.fishing.LockableList;
import com.bonker.stardewfishing.server.loot.LegendaryFishSelector;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = FishingHook.class, priority = 900)
public abstract class FishingHookMixin extends Entity implements FishingHookAccessor, FishingHookState {
    @Unique private final LockableList<ItemStack> stardewFishing$rewards = new LockableList<>();
    @Unique private boolean stardewFishing$treasureChest;
    @Unique private boolean stardewFishing$goldenChest;
    @Unique private StardewMinigameStartedEvent stardewFishing$event;
    @Unique private boolean stardewFishing$rollBiteTime;

    private FishingHookMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "catchingFish", at = @At("HEAD"), cancellable = true)
    private void stardewFishing$beforeCatchingFish(BlockPos pos, CallbackInfo ci) {
        if (!stardewFishing$rewards.isEmpty()) {
            ci.cancel();
            return;
        }
        stardewFishing$rollBiteTime = getNibble() <= 0 && getTimeUntilHooked() <= 0 && getTimeUntilLured() <= 0;
    }

    @Inject(method = "catchingFish", at = @At("TAIL"))
    private void stardewFishing$scaleRolledBiteTime(BlockPos pos, CallbackInfo ci) {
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
    private void stardewFishing$captureRewards(ItemStack rod, CallbackInfoReturnable<Integer> cir,
                                                @Local List<ItemStack> rewards) {
        Player owner = ((FishingHook) (Object) this).getPlayerOwner();
        if (!(owner instanceof ServerPlayer player)) return;
        FishingHook hook = (FishingHook) (Object) this;
        LegendaryFishSelector.replaceFirstFish(rewards, hook, player);
        if (rewards.stream().anyMatch(stack -> stack.is(StardewFishing.STARTS_MINIGAME))) {
            stardewFishing$rewards.addAll(rewards);
            if (FishingHookLogic.startStardewMinigame(player)) cir.setReturnValue(0);
        } else {
            FishingHookLogic.modifyRewards(rewards, 0, 0);
            level().playSound(null, player, SFSoundEvents.PULL_ITEM, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    @Override public LockableList<ItemStack> stardewFishing$getRewards() { return stardewFishing$rewards; }
    @Override public boolean stardewFishing$hasTreasureChest() { return stardewFishing$treasureChest; }
    @Override public void stardewFishing$setTreasureChest(boolean value) { stardewFishing$treasureChest = value; }
    @Override public boolean stardewFishing$hasGoldenChest() { return stardewFishing$goldenChest; }
    @Override public void stardewFishing$setGoldenChest(boolean value) { stardewFishing$goldenChest = value; }
    @Override public @Nullable StardewMinigameStartedEvent stardewFishing$getEvent() { return stardewFishing$event; }
    @Override public void stardewFishing$setEvent(@Nullable StardewMinigameStartedEvent event) { stardewFishing$event = event; }
}
