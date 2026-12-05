package com.bonker.stardewfishing.registry;

import com.bonker.stardewfishing.StardewFishing;
import com.bonker.stardewfishing.server.loot.OptionalLootItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public class SFLootPoolEntryTypes {
    public static final MapCodec<OptionalLootItem> OPTIONAL = Registry.register(
            BuiltInRegistries.LOOT_POOL_ENTRY_TYPE, StardewFishing.identifier("optional"), OptionalLootItem.MAP_CODEC);

    /** Triggers class initialization so all loot pool entry types register. */
    public static void register() {
    }
}
