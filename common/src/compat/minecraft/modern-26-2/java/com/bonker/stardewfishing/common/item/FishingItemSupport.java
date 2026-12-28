package com.bonker.stardewfishing.common.item;

import com.bonker.stardewfishing.StardewFishing;
import com.bonker.stardewfishing.registry.SFComponentTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class FishingItemSupport {
    private FishingItemSupport() {
    }

    public static int lureLevel(ItemStack rod) {
        var enchantments = rod.getEnchantments();
        for (var enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.LURE)) return enchantments.getLevel(enchantment);
        }
        return 0;
    }

    public static ItemStack getBobber(ItemStack fishingRod, HolderLookup.Provider registryAccess) {
        return fishingRod.has(SFComponentTypes.BOBBER) ?
                Objects.requireNonNull(fishingRod.get(SFComponentTypes.BOBBER)).item() :
                ItemStack.EMPTY;
    }

    public static ItemStack getExtraBobber(ItemStack fishingRod, HolderLookup.Provider registryAccess) {
        Bobber bobber = fishingRod.get(SFComponentTypes.EXTRA_BOBBER);
        return bobber == null ? ItemStack.EMPTY : bobber.item();
    }

    public static boolean isFishingRod(ItemStack stack) {
        return stack.is(StardewFishing.MODIFIABLE_RODS);
    }

    public static boolean isBobber(ItemStack stack) {
        return stack.is(StardewFishing.BOBBERS);
    }

    public static void setBobber(ItemStack fishingRod, ItemStack bobber, HolderLookup.Provider registryAccess) {
        setBobber(fishingRod, bobber, registryAccess, false);
    }

    public static void setBobber(ItemStack fishingRod, ItemStack bobber, HolderLookup.Provider registryAccess, boolean extra) {
        var type = extra ? SFComponentTypes.EXTRA_BOBBER : SFComponentTypes.BOBBER;
        if (bobber.isEmpty()) {
            fishingRod.remove(type);
        } else {
            fishingRod.set(type, new Bobber(bobber.copyWithCount(1)));
        }
    }

    public static void damageAttachedBobber(ItemStack fishingRod, ServerPlayer player) {
        tryDamageBobber(getBobber(fishingRod, player.registryAccess()).copy(), player)
                .ifPresent(item -> setBobber(fishingRod, item, player.registryAccess()));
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
        bobber.hurtAndBreak(1, player.level(), player, item -> {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS);
            Vec3 particlePos = player.getEyePosition().add(player.getLookAngle());
            player.level().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(bobberCache)), particlePos.x(), particlePos.y(), particlePos.z(), 8, 0.1, 0.1, 0.1, 0.1);
            player.sendSystemMessage(Component.translatable("stardew_fishing.bobber_broke", bobberCache.getHoverName()), true);
        });
        return Optional.of(bobber);
    }

    public static FishingHook spawnHook(ServerPlayer player, ItemStack fishingRod, Vec3 pos) {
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

    public static List<ItemStack> getAllModifierItems(ItemStack fishingRod, HolderLookup.Provider registryAccess) {
        List<ItemStack> modifiers = new ArrayList<>();
        modifiers.add(fishingRod);
        ItemStack bobber = getBobber(fishingRod, registryAccess);
        if (!bobber.isEmpty()) modifiers.add(bobber);
        if (lureLevel(fishingRod) > 0) {
            ItemStack extra = getExtraBobber(fishingRod, registryAccess);
            if (!extra.isEmpty()) modifiers.add(extra);
        }
        return modifiers;
    }

    public static int getLuck(FishingHook hook) {
        return hook.luck;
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
        if (isFishingRod(player.getItemInHand(InteractionHand.MAIN_HAND))) return InteractionHand.MAIN_HAND;
        if (isFishingRod(player.getItemInHand(InteractionHand.OFF_HAND))) return InteractionHand.OFF_HAND;
        return null;
    }
}
