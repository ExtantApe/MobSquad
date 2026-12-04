package com.extantape.mobbits.world;

import com.extantape.mobbits.OldKeys;
import java.util.Arrays;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Which vault blocks are Wayhavens, kept in each chunk's own data so it's saved with the world. An admin marks one;
 * a vault out in a trial chamber is never a Wayhaven unless marked.
 *
 * <p>Before 0.14.0 the marks were kept under an older key ({@link OldKeys#WAYHAVEN}). Those are read
 * as well, so a marked vault stays marked, and the first change to a chunk's marks moves them to the new key.
 */
public final class Wayhavens {
    private final NamespacedKey key, old;

    public Wayhavens(Plugin plugin) {
        this.key = new NamespacedKey(plugin, "wayhaven");
        this.old = OldKeys.WAYHAVEN;
    }

    private static int pack(Block b) {
        return ((b.getY() + 4096) << 8) | ((b.getX() & 15) << 4) | (b.getZ() & 15);
    }

    /** The packed spots marked in a chunk, from the new key and the old one together. */
    int[] read(PersistentDataContainer pdc) {
        int[] now = pdc.get(key, PersistentDataType.INTEGER_ARRAY), before = pdc.get(old, PersistentDataType.INTEGER_ARRAY);
        if (before == null) return now == null ? new int[0] : now;
        if (now == null) return before;
        return java.util.stream.IntStream.concat(Arrays.stream(now), Arrays.stream(before)).distinct().toArray();
    }

    /** Saves the marks under the new key and drops the old one. */
    void write(PersistentDataContainer pdc, int[] marks) {
        pdc.remove(old);
        if (marks.length == 0) pdc.remove(key);
        else pdc.set(key, PersistentDataType.INTEGER_ARRAY, marks);
    }

    boolean is(PersistentDataContainer pdc, int p) {
        for (int v : read(pdc)) if (v == p) return true;
        return false;
    }

    void mark(PersistentDataContainer pdc, int p) {
        if (is(pdc, p)) return;
        int[] a = read(pdc);
        int[] n = Arrays.copyOf(a, a.length + 1);
        n[a.length] = p;
        write(pdc, n);
    }

    void unmark(PersistentDataContainer pdc, int p) {
        write(pdc, Arrays.stream(read(pdc)).filter(v -> v != p).toArray());
    }

    public boolean is(Block b) {
        return is(b.getChunk().getPersistentDataContainer(), pack(b));
    }

    public void mark(Block b) {
        mark(b.getChunk().getPersistentDataContainer(), pack(b));
    }

    public void unmark(Block b) {
        unmark(b.getChunk().getPersistentDataContainer(), pack(b));
    }
}
