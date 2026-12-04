package com.extantape.mobbits;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

/**
 * The rename (D461, 0.14.0) moved every key from the old namespace to {@code mobbits}. Items a player already has keep
 * working: they're recognised by the old key, and rewritten to the new one when the player joins.
 */
class OldKeysTest {
    private final Plugin plugin = FakeData.plugin("Mobbits");

    @Test
    void theOldKeysAreTheOnes013Wrote() {
        assertEquals("mobsquad:dinnerbell", OldKeys.of("dinnerbell").toString());
        assertEquals("mobbits:dinnerbell", new NamespacedKey(plugin, "dinnerbell").toString(), "and the new ones are named after the plugin");
    }

    @Test
    void anOldBellOrPieStillCountsAndANewOneDoes() {
        NamespacedKey bell = new NamespacedKey(plugin, "dinnerbell");
        Map<NamespacedKey, Object> old = FakeData.map(), now = FakeData.map(), plain = FakeData.map();
        old.put(OldKeys.of("dinnerbell"), (byte) 1);
        now.put(bell, (byte) 1);
        assertTrue(OldKeys.has(FakeData.container(old), bell, PersistentDataType.BYTE));
        assertTrue(OldKeys.has(FakeData.container(now), bell, PersistentDataType.BYTE));
        assertFalse(OldKeys.has(FakeData.container(plain), bell, PersistentDataType.BYTE), "a plain item is never a dinnerbell");
    }

    @Test
    void upgradeMovesEachItemKeyAndKeepsItsValue() {
        Map<NamespacedKey, Object> values = FakeData.map();
        values.put(OldKeys.of("vittles"), (byte) 1);
        values.put(OldKeys.of("speedy"), 2);
        PersistentDataContainer pdc = FakeData.container(values);
        assertTrue(OldKeys.upgrade(plugin, pdc));
        assertEquals(Map.of(new NamespacedKey(plugin, "vittles"), (byte) 1, new NamespacedKey(plugin, "speedy"), 2), values,
            "the old keys are gone and the new ones carry the same values");
        assertFalse(OldKeys.upgrade(plugin, pdc), "running it again changes nothing");
    }

    @Test
    void upgradeLeavesOtherPluginsKeysAndOddValuesAlone() {
        Map<NamespacedKey, Object> values = FakeData.map();
        NamespacedKey theirs = new NamespacedKey("someplugin", "vittles");
        values.put(theirs, (byte) 1);
        values.put(OldKeys.of("dinnerbell"), "not a byte");
        assertFalse(OldKeys.upgrade(plugin, FakeData.container(values)));
        assertEquals(2, values.size());
        assertTrue(values.containsKey(theirs));
        assertTrue(values.containsKey(OldKeys.of("dinnerbell")), "a value 0.13.x never wrote isn't guessed at");
    }
}
