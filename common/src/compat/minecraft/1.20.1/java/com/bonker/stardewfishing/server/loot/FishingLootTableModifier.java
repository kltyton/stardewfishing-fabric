package com.bonker.stardewfishing.server.loot;

import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableSource;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/**
 * Replaces only the unmodified vanilla {@code minecraft:gameplay/fishing} table so that
 * datapacks and mods overriding fishing loot (such as biome-based fishing overhauls) remain intact.
 */
public final class FishingLootTableModifier {
    private FishingLootTableModifier() {
    }

    public static void register() {
        LootTableEvents.REPLACE.register((resourceManager, lootManager, id, original, source) -> {
            if (source != LootTableSource.VANILLA || !BuiltInLootTables.FISHING.equals(id)) {
                return null;
            }
            return LootTable.lootTable()
                    .setParamSet(LootContextParamSets.FISHING)
                    .withPool(LootPool.lootPool()
                            .setRolls(ConstantValue.exactly(1.0F))
                            .add(LootTableReference.lootTableReference(BuiltInLootTables.FISHING_JUNK).setWeight(10).setQuality(-2))
                            .add(LootTableReference.lootTableReference(BuiltInLootTables.FISHING_FISH).setWeight(90)))
                    .setRandomSequence(BuiltInLootTables.FISHING)
                    .build();
        });
    }
}
