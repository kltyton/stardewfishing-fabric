package com.bonker.stardewfishing.common;

import com.bonker.stardewfishing.SFConfig;
import com.bonker.stardewfishing.StardewFishing;
import com.bonker.stardewfishing.common.init.SFComponentTypes;
import com.bonker.stardewfishing.common.init.SFItems;
import com.bonker.stardewfishing.common.init.SFSoundEvents;
import com.bonker.stardewfishing.common.item.LureBonuses;
import com.bonker.stardewfishing.common.networking.S2CStartMinigamePacket;
import com.bonker.stardewfishing.proxy.CobblemonProxy;
import com.bonker.stardewfishing.proxy.FishingRealProxy;
import com.bonker.stardewfishing.proxy.HybridAquaticProxy;
import com.bonker.stardewfishing.proxy.ItemUtils;
import com.bonker.stardewfishing.proxy.QualityFoodProxy;
import com.bonker.stardewfishing.server.LockableList;
import com.bonker.stardewfishing.server.data.FishBehaviorReloadListener;
import com.bonker.stardewfishing.server.data.FishingHookAttachment;
import com.bonker.stardewfishing.server.data.MinigameDisabledPlayers;
import com.bonker.stardewfishing.server.event.StardewMinigameEndedEvent;
import com.bonker.stardewfishing.server.event.StardewMinigameEvents;
import com.bonker.stardewfishing.server.event.StardewMinigameModifyRewardsEvent;
import com.bonker.stardewfishing.server.event.StardewMinigameStartedEvent;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class FishingHookLogic {
    public static boolean startStardewMinigame(ServerPlayer player) {
        if (player.fishing == null || !ServerPlayNetworking.canSend(player, S2CStartMinigamePacket.TYPE)
                || MinigameDisabledPlayers.get(player.server).isMinigameDisabled(player)) return false;

        FishingHookAttachment data = FishingHookAttachment.get(player.fishing);

        // A minigame is already in progress
        if (data.getEvent() != null) {
            StardewFishing.LOGGER.warn("{} tried to start a minigame while playing one", player.getScoreboardName());
            return true;
        }

        ItemStack fish = data.getRewards().stream()
                .filter(stack -> stack.is(StardewFishing.STARTS_MINIGAME))
                .findFirst()
                .orElse(ItemStack.EMPTY);
        if (fish.isEmpty()) return false;

        InteractionHand rodHand = ItemUtils.getRodHand(player);
        if (rodHand == null) {
            StardewFishing.LOGGER.warn("{} tried to start a minigame without a fishing rod", player.getScoreboardName());
            return false;
        }

        BlockPos pos = BlockPos.containing(player.fishing.position());
        FluidState fluid = player.level().getBlockState(pos).getFluidState();
        if (fluid.isEmpty()) {
            fluid = player.level().getBlockState(pos.below()).getFluidState();
        }

        ItemStack fishingRod = player.getItemInHand(rodHand);
        StardewMinigameStartedEvent startEvent = new StardewMinigameStartedEvent(player, player.fishing, fishingRod, fish, FishBehaviorReloadListener.getBehavior(fish), fluid.is(FluidTags.LAVA));

        startEvent.setBarSize(startEvent.getBarSize() + LureBonuses.barPixels(ItemUtils.lureLevel(fishingRod)));
        ItemUtils.getAllModifierItems(fishingRod, player.registryAccess()).forEach(stack ->
                StardewFishing.getModifiers(stack)
                        .ifPresent(modifiers -> modifiers.apply(startEvent)));

        data.getRewards().lock();
        data.setEvent(startEvent);
        StardewMinigameEvents.STARTED.invoker().onStarted(startEvent);

        double chestChance = SFConfig.getTreasureChestChance() + startEvent.getTreasureChanceBonus();
        double goldenChance = SFConfig.getGoldenChestChance() + startEvent.getGoldenChanceBonus();
        if (startEvent.isForcedTreasureChest() || player.getRandom().nextFloat() < chestChance) {
            data.setTreasureChest(true);
            if (startEvent.isForcedGoldenChest() || player.getRandom().nextFloat() < goldenChance) {
                data.setGoldenChest(true);
            }
        }

        ServerPlayNetworking.send(player, new S2CStartMinigamePacket(data));
        return true;
    }

    public static void endMinigame(ServerPlayer player, boolean success, double accuracy, boolean gotChest, int qualityBoost, @Nullable ItemStack fishingRod) {
        if (player.fishing == null) {
            return;
        }

        StardewMinigameEndedEvent endEvent = new StardewMinigameEndedEvent(player, player.fishing, fishingRod, success, accuracy, gotChest);
        if (fishingRod != null) {
            StardewMinigameEvents.ENDED.invoker().onEnded(endEvent);
        }

        if (endEvent.wasSuccessful() && !player.level().isClientSide) {
            modifyRewards(player, endEvent.getAccuracy(), qualityBoost);
            giveRewards(player, endEvent.getAccuracy(), endEvent.gotChest(), fishingRod);
        }

        if (player.fishing != null) {
            if (StardewFishing.HYBRID_AQUATIC_INSTALLED) {
                HybridAquaticProxy.returnLure(player.fishing, player);
            }
            player.fishing.discard();
        }
    }

    public static void modifyRewards(ServerPlayer player, double accuracy, int qualityBoost) {
        if (player.fishing == null) return;
        modifyRewards(FishingHookAttachment.get(player.fishing).getRewards(), accuracy, qualityBoost);
    }

    public static void modifyRewards(List<ItemStack> rewards, double accuracy, int qualityBoost) {
        if (StardewFishing.QUALITY_FOOD_INSTALLED) {
            int quality = Mth.clamp(SFConfig.getQuality(accuracy) + qualityBoost, 0, 3);
            for (ItemStack reward : rewards) {
                if (reward.is(StardewFishing.STARTS_MINIGAME)) {
                    QualityFoodProxy.applyQuality(reward, quality);
                }
            }
        }
    }

    public static void giveRewards(ServerPlayer player, double accuracy, boolean gotChest, ItemStack fishingRod) {
        if (player.fishing == null) return;

        FishingHook hook = player.fishing;

        FishingHookAttachment data = FishingHookAttachment.get(hook);
        LockableList<ItemStack> rewards = data.getRewards();
        rewards.unlock();

        if (data.hasTreasureChest() && gotChest) {
            rewards.addAll(getTreasureChestLoot(player.serverLevel(), data.hasGoldenChest()));
        }

        StardewMinigameModifyRewardsEvent modifyRewardsEvent = new StardewMinigameModifyRewardsEvent(player, hook, fishingRod, rewards);
        StardewMinigameEvents.MODIFY_REWARDS.invoker().modify(modifyRewardsEvent);

        if (rewards.isEmpty()) {
            hook.discard();
        }

        ServerLevel level = player.serverLevel();
        InteractionHand hand = ItemUtils.getRodHand(player);
        ItemStack handItem = hand != null ? player.getItemInHand(hand) : ItemStack.EMPTY;
        List<ItemStack> standardRewards = new ArrayList<>();
        for (ItemStack reward : rewards) {
            if (reward.isEmpty()) continue;
            if (ItemUtils.isLegendaryFish(reward)) {
                reward.set(SFComponentTypes.LEGENDARY_CATCH,
                        new com.bonker.stardewfishing.common.items.LegendaryCatch(player));
            }

            int exp = (int) ((player.getRandom().nextInt(6) + 1) * SFConfig.getMultiplier(accuracy, data.getEvent().getExpMultiplier()));
            level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, exp));

            int entitiesCaught = StardewFishing.FISHING_REAL_INSTALLED
                    ? FishingRealProxy.fishUpEntities(reward, hook, player)
                    : 0;
            if (entitiesCaught >= reward.getCount()) {
                continue;
            }

            ItemStack remaining = entitiesCaught == 0 ? reward : reward.copyWithCount(reward.getCount() - entitiesCaught);
            standardRewards.add(remaining);

            if (StardewFishing.COBBLEMON_INSTALLED && remaining.is(SFItems.POKEMON_PLACEHOLDER.get())) {
                CobblemonProxy.spawnPokemon(hook, player, fishingRod);
            } else {
                if (remaining.is(ItemTags.FISHES)) {
                    player.awardStat(Stats.FISH_CAUGHT);
                }

                ItemEntity itementity;
                if (data.getEvent().isLavaFishing()) {
                    itementity = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), remaining) {
                        public boolean displayFireAnimation() {
                            return false;
                        }

                        public void lavaHurt() {
                        }
                    };
                } else {
                    itementity = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), remaining);
                }
                double scale = 0.1;
                double dx = player.getX() - hook.getX();
                double dy = player.getY() - hook.getY();
                double dz = player.getZ() - hook.getZ();
                itementity.setDeltaMovement(dx * scale, dy * scale + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08, dz * scale);
                level.addFreshEntity(itementity);
            }
        }
        if (!standardRewards.isEmpty()) {
            CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, handItem, hook, standardRewards);
        }

        player.level().playSound(null, player, SFSoundEvents.PULL_ITEM.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static List<ItemStack> getTreasureChestLoot(ServerLevel level, boolean isGolden) {
        LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(level.dimension() == Level.NETHER ? StardewFishing.TREASURE_CHEST_NETHER_LOOT : StardewFishing.TREASURE_CHEST_LOOT);
        List<ItemStack> items = new ArrayList<>();

        int rolls;
        if (isGolden) {
            rolls = 2; // 100% for at least 2
            if (level.random.nextFloat() < 0.25F) {
                rolls++; // 1 in 4 chance to get 3

                if (level.random.nextFloat() < 0.5F) {
                    rolls++; // 1 in 8 chance to get 4
                }
            }
        } else {
            rolls = 1;
        }

        for (int i = 0; i < rolls; i++) {
            items.addAll(lootTable.getRandomItems((new LootParams.Builder(level)).create(LootContextParamSets.EMPTY)));
        }

        return items;
    }
}
