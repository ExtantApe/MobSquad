package com.extantape.mobbits.world;

import static org.junit.jupiter.api.Assertions.*;

import com.extantape.mobbits.FakeData;
import com.extantape.mobbits.OldKeys;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

/** A vault marked before the rename (D461, 0.14.0) stays a Wayhaven, and the first change moves the marks to the new key. */
class WayhavensTest {
    private final Wayhavens wayhavens = new Wayhavens(FakeData.plugin("Mobbits"));
    private final NamespacedKey now = NamespacedKey.fromString("mobbits:wayhaven"), old = OldKeys.WAYHAVEN;

    @Test
    void aVaultMarkedBeforeTheRenameIsStillAWayhavenAndReadingChangesNothing() {
        Map<NamespacedKey, Object> values = FakeData.map();
        values.put(old, new int[] {7, 9});
        PersistentDataContainer pdc = FakeData.container(values);
        assertTrue(wayhavens.is(pdc, 7));
        assertTrue(wayhavens.is(pdc, 9));
        assertFalse(wayhavens.is(pdc, 8), "an unmarked spot isn't one");
        assertEquals(1, values.size(), "reading writes nothing");
        assertTrue(values.containsKey(old));
    }

    @Test
    void markingMovesEveryOldMarkToTheNewKey() {
        Map<NamespacedKey, Object> values = FakeData.map();
        values.put(old, new int[] {7});
        PersistentDataContainer pdc = FakeData.container(values);
        wayhavens.mark(pdc, 8);
        assertFalse(values.containsKey(old), "the old key is gone");
        assertArrayEquals(new int[] {7, 8}, (int[]) values.get(now), "and nothing marked was lost");
    }

    @Test
    void unmarkingTheLastOldMarkLeavesNoKeyBehind() {
        Map<NamespacedKey, Object> values = FakeData.map();
        values.put(old, new int[] {7});
        PersistentDataContainer pdc = FakeData.container(values);
        wayhavens.unmark(pdc, 7);
        assertTrue(values.isEmpty());
        assertFalse(wayhavens.is(pdc, 7));
    }

    @Test
    void marksUnderBothKeysAreReadTogetherOnce() {
        Map<NamespacedKey, Object> values = FakeData.map();
        values.put(old, new int[] {7, 9});
        values.put(now, new int[] {9, 11});
        PersistentDataContainer pdc = FakeData.container(values);
        assertArrayEquals(new int[] {9, 11, 7}, wayhavens.read(pdc));
    }
}
