package com.bonker.stardewfishing.common.item;

/** Shared rules for Lure on all supported Minecraft versions. */
public final class LureBonuses {
    private LureBonuses() {
    }

    public static int barPixels(int level) {
        return 2 * Math.min(3, Math.max(0, level));
    }

    // Removing Lure must never trap the extra bobber. Unload it first, even if the primary broke.
    public static boolean selectExtra(int level, boolean primaryEmpty, boolean extraEmpty, boolean removing) {
        return removing ? !extraEmpty : level > 0 && !primaryEmpty;
    }
}
