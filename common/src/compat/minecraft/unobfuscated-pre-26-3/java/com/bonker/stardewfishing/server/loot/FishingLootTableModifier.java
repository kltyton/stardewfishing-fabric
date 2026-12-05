package com.bonker.stardewfishing.server.loot;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/**
 * Replaces only the unmodified vanilla {@code minecraft:gameplay/fishing} table so that
 * datapacks and mods overriding fishing loot (such as Matcha Flavoured) remain intact.
 */
public final class FishingLootTableModifier {
    private FishingLootTableModifier() {
    }

    public static void register() {
        LootTableEvents.REPLACE.register((key, original, source, registries) -> {
            if (source != LootTableSource.VANILLA || !BuiltInLootTables.FISHING.equals(key)) {
                return null;
            }
            return LootTable.lootTable()
                    .setParamSet(LootContextParamSets.FISHING)
                    .withPool(LootPool.lootPool()
                            .setRolls(ConstantValue.exactly(1.0F))
                            .add(NestedLootTable.lootTableReference(BuiltInLootTables.FISHING_JUNK).setWeight(10).setQuality(-2))
                            .add(NestedLootTable.lootTableReference(BuiltInLootTables.FISHING_FISH).setWeight(90)))
                    .setRandomSequence(BuiltInLootTables.FISHING.identifier())
                    .build();
        });
    }
}
