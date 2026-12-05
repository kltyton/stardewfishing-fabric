package com.bonker.stardewfishing.server.loot;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.Optional;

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
            var lootTables = registries.lookup(Registries.LOOT_TABLE);
            if (lootTables.isEmpty()) {
                return null;
            }
            Optional<Holder.Reference<LootTable>> junk = lootTables.get().get(BuiltInLootTables.FISHING_JUNK);
            Optional<Holder.Reference<LootTable>> fish = lootTables.get().get(BuiltInLootTables.FISHING_FISH);
            if (junk.isEmpty() || fish.isEmpty()) {
                return null;
            }
            return LootTable.lootTable()
                    .setParamSet(LootContextParamSets.FISHING)
                    .withPool(LootPool.lootPool()
                            .add(NestedLootTable.lootTableReference(junk.get()).setWeight(10).setQuality(-2))
                            .add(NestedLootTable.lootTableReference(fish.get()).setWeight(90)))
                    .setRandomSequence(BuiltInLootTables.FISHING.identifier())
                    .build();
        });
    }
}
