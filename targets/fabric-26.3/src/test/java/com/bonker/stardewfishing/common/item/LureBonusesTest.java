package com.bonker.stardewfishing.common.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LureBonusesTest {
    @Test
    void capsTheBarAtVanillaLureThree() {
        assertEquals(0, LureBonuses.barPixels(-1));
        assertEquals(0, LureBonuses.barPixels(0));
        assertEquals(2, LureBonuses.barPixels(1));
        assertEquals(4, LureBonuses.barPixels(2));
        assertEquals(6, LureBonuses.barPixels(3));
        assertEquals(6, LureBonuses.barPixels(Integer.MAX_VALUE));
    }

    @Test
    void equipsPrimaryFirstAndOnlyReplacesTheExtraOnEnchantedRods() {
        assertFalse(LureBonuses.selectExtra(0, false, true, false));
        assertFalse(LureBonuses.selectExtra(1, true, true, false));
        assertTrue(LureBonuses.selectExtra(1, false, true, false));
        assertTrue(LureBonuses.selectExtra(3, false, false, false));
        assertFalse(LureBonuses.selectExtra(3, true, false, false));
    }

    @Test
    void extraCanBeRecoveredAfterDisenchantingOrBreakingThePrimary() {
        assertTrue(LureBonuses.selectExtra(0, false, false, true));
        assertTrue(LureBonuses.selectExtra(0, true, false, true));
        assertFalse(LureBonuses.selectExtra(3, false, true, true));
    }
}
