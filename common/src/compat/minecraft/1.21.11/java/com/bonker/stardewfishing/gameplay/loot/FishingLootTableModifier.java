package com.bonker.stardewfishing.gameplay.loot;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.entry.LootTableEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;

/**
 * Replaces only the unmodified vanilla {@code minecraft:gameplay/fishing} table so that
 * datapacks and mods overriding fishing loot remain intact.
 */
public final class FishingLootTableModifier {
    private FishingLootTableModifier() {
    }

    public static void register() {
        LootTableEvents.REPLACE.register((key, original, source, registries) -> {
            if (source != LootTableSource.VANILLA || !LootTables.FISHING_GAMEPLAY.equals(key)) {
                return null;
            }
            return LootTable.builder()
                    .type(LootContextTypes.FISHING)
                    .pool(LootPool.builder()
                            .rolls(ConstantLootNumberProvider.create(1.0F))
                            .with(LootTableEntry.builder(LootTables.FISHING_JUNK_GAMEPLAY).weight(10).quality(-2))
                            .with(LootTableEntry.builder(LootTables.FISHING_FISH_GAMEPLAY).weight(90)))
                    .randomSequenceId(LootTables.FISHING_GAMEPLAY.getValue())
                    .build();
        });
    }
}
