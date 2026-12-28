package com.bonker.stardewfishing.proxy;

import com.bonker.stardewfishing.StardewFishing;
import com.bonker.stardewfishing.common.init.SFComponentTypes;
import com.bonker.stardewfishing.common.item.LureBonuses;
import com.bonker.stardewfishing.common.items.LegendaryCatch;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.text.DateFormat;
import java.util.*;

public class ItemUtils {
    public static int lureLevel(ItemStack rod) {
        var enchantments = rod.getEnchantments();
        for (var enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.LURE)) return enchantments.getLevel(enchantment);
        }
        return 0;
    }

    public static ItemStack getBobber(ItemStack fishingRod, HolderLookup.Provider registryAccess) {
        if (StardewFishing.TIDE_INSTALLED && TideProxy.isTideRod(fishingRod)) {
            return TideProxy.getBobber(fishingRod, registryAccess);
        } else {
            return fishingRod.has(SFComponentTypes.BOBBER) ?
                    ItemStack.parseOptional(registryAccess, Objects.requireNonNull(fishingRod.get(SFComponentTypes.BOBBER))) :
                    ItemStack.EMPTY;
        }
    }

    public static ItemStack getExtraBobber(ItemStack fishingRod, HolderLookup.Provider registryAccess) {
        CompoundTag bobber = fishingRod.get(SFComponentTypes.EXTRA_BOBBER);
        return bobber == null ? ItemStack.EMPTY : ItemStack.parseOptional(registryAccess, bobber);
    }

    public static boolean isFishingRod(ItemStack stack) {
        if (StardewFishing.TIDE_INSTALLED && TideProxy.isTideRod(stack)) {
            return true;
        } else {
            return stack.is(StardewFishing.MODIFIABLE_RODS);
        }
    }

    public static boolean isBobber(ItemStack stack) {
        if (StardewFishing.TIDE_INSTALLED && TideProxy.isTideBobber(stack)) {
            return true;
        } else {
            return stack.is(StardewFishing.BOBBERS);
        }
    }

    public static void setBobber(ItemStack fishingRod, ItemStack bobber, HolderLookup.Provider registryAccess) {
        setBobber(fishingRod, bobber, registryAccess, false);
    }

    public static void setBobber(ItemStack fishingRod, ItemStack bobber, HolderLookup.Provider registryAccess, boolean extra) {
        if (!extra && StardewFishing.TIDE_INSTALLED && TideProxy.isTideRod(fishingRod)) {
            TideProxy.setBobber(fishingRod, bobber, registryAccess);
            return;
        }
        var type = extra ? SFComponentTypes.EXTRA_BOBBER : SFComponentTypes.BOBBER;
        if (bobber.isEmpty()) {
            fishingRod.remove(type);
        } else {
            fishingRod.set(type, (CompoundTag) bobber.copyWithCount(1).save(registryAccess, new CompoundTag()));
        }
    }

    public static void damageAttachedBobber(ItemStack fishingRod, ServerPlayer player) {
        if (StardewFishing.TIDE_INSTALLED && TideProxy.isTideRod(fishingRod)) {
            TideProxy.damageEquippedBobber(fishingRod, player);
        } else {
            tryDamageBobber(getBobber(fishingRod, player.registryAccess()).copy(), player)
                    .ifPresent(item -> setBobber(fishingRod, item, player.registryAccess()));
        }
        if (lureLevel(fishingRod) > 0) {
            tryDamageBobber(getExtraBobber(fishingRod, player.registryAccess()).copy(), player)
                    .ifPresent(item -> setBobber(fishingRod, item, player.registryAccess(), true));
        }
    }

    public static Optional<ItemStack> tryDamageBobber(ItemStack bobber, ServerPlayer player) {
        if (!bobber.isDamageableItem()) {
            return Optional.empty();
        }

        ItemStack bobberCache = bobber.copy();
        bobber.hurtAndBreak(1, player.serverLevel(), player, item -> {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS);
            Vec3 particlePos = player.getEyePosition().add(player.getLookAngle());
            player.serverLevel().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, bobberCache), particlePos.x(), particlePos.y(), particlePos.z(), 8, 0.1, 0.1, 0.1, 0.1);
            player.displayClientMessage(Component.translatable("stardew_fishing.bobber_broke", bobberCache.getHoverName()), true);
        });
        return Optional.of(bobber);
    }

    public static FishingHook spawnHook(ServerPlayer player, ItemStack fishingRod, Vec3 pos) {
        if (StardewFishing.TIDE_INSTALLED && TideProxy.isTideRod(fishingRod)) {
            return TideProxy.spawnHook(player, fishingRod, pos);
        } else {
            FishingHook hook = new FishingHook(player, player.level(), 0, 0) {
                @Override
                public void tick() {
                    baseTick();
                }
            };
            hook.setPos(pos);
            player.level().addFreshEntity(hook);
            return hook;
        }
    }

    public static List<ItemStack> getAllModifierItems(ItemStack fishingRod, HolderLookup.Provider registryAccess) {
        List<ItemStack> modifiers;
        if (StardewFishing.TIDE_INSTALLED && TideProxy.isTideRod(fishingRod)) {
            modifiers = TideProxy.getAllModifierItems(fishingRod, registryAccess);
        } else {
            modifiers = new ArrayList<>();
            modifiers.add(fishingRod);
            ItemStack bobber = getBobber(fishingRod, registryAccess);
            if (!bobber.isEmpty()) modifiers.add(bobber);
        }
        if (lureLevel(fishingRod) > 0) {
            ItemStack extra = getExtraBobber(fishingRod, registryAccess);
            if (!extra.isEmpty()) modifiers.add(extra);
        }
        return modifiers;
    }

    public static int getLuck(FishingHook hook) {
        if (StardewFishing.TIDE_INSTALLED && TideProxy.isTideHookEntity(hook)) {
            return TideProxy.getLuck(hook);
        } else {
            return hook.luck;
        }
    }

    public static boolean isLegendaryFish(ItemStack stack) {
        return stack.is(StardewFishing.LEGENDARY_FISH);
    }

    public static void addCatchTooltip(ItemStack stack, List<Component> tooltip) {
        if (!stack.has(SFComponentTypes.LEGENDARY_CATCH)) {
            return;
        }
        LegendaryCatch data = Objects.requireNonNull(stack.get(SFComponentTypes.LEGENDARY_CATCH));
        String time = DateFormat.getDateTimeInstance().format(new Date(data.time()));

        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.stardew_fishing.legendary_data", data.player(), time)
                .withStyle(StardewFishing.LIGHTER_COLOR));
    }

    public static InteractionHand getRodHand(Player player) {
        boolean mainHand = isFishingRod(player.getItemInHand(InteractionHand.MAIN_HAND));
        if (mainHand) return InteractionHand.MAIN_HAND;

        boolean offHand = isFishingRod(player.getItemInHand(InteractionHand.OFF_HAND));
        if (offHand) return InteractionHand.OFF_HAND;

        return null;
    }
}
