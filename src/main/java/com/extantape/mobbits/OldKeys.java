package com.extantape.mobbits;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The keys this plugin wrote into worlds and items before the rename (D461, 0.14.0). Paper names a plugin's keys after
 * the plugin, so marked Wayhavens, dinnerbells, vittles and speedy eggs from 0.13.x carry the old name, and nobody can
 * rename those by hand the way they rename a folder. Mobbits reads the old key wherever it reads the new one, and
 * rewrites items to the new key when a player joins, so nothing a player earned stops working.
 *
 * <p>This class is the only place the old name may appear in code; {@code WordsTest} fails if it shows up anywhere
 * else. It can go once every live install has run 0.14.x long enough for its items to be rewritten.
 */
public final class OldKeys {
    private OldKeys() {}

    /** The plugin's name before 0.14.0, which Paper used as the namespace of its keys. */
    static final String OLD_NAMESPACE = "mobsquad";

    /** The 0.13.x key with this name, for example {@code mobsquad:dinnerbell}. */
    public static NamespacedKey of(String key) {
        return new NamespacedKey(OLD_NAMESPACE, key);
    }

    /** The chunk key that marked a vault as a Wayhaven in 0.13.x. */
    public static final NamespacedKey WAYHAVEN = of("bunkhouse");

    /** The key on a Mobbit out in the world in 0.13.x. */
    public static final NamespacedKey MOBBIT_OUT = of("critter");

    /** The keys items carried in 0.13.x, by their name there, which is the same name they have now. */
    static final String[] ITEM_KEYS = {"dinnerbell", "vittles", "speedy"};

    /** Whether a container has this key, or the 0.13.x key of the same name. */
    public static boolean has(PersistentDataContainerView pdc, NamespacedKey key, PersistentDataType<?, ?> type) {
        return pdc.has(key, type) || pdc.has(of(key.getKey()), type);
    }

    /** Rewrites one item's 0.13.x keys to this plugin's keys. Returns true if it changed anything. */
    public static boolean upgrade(Plugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (!upgrade(plugin, meta.getPersistentDataContainer())) return false;
        item.setItemMeta(meta);
        return true;
    }

    /** The same for a bare container, so the rule can be unit tested without a server. */
    static boolean upgrade(Plugin plugin, PersistentDataContainer pdc) {
        boolean changed = false;
        for (String k : ITEM_KEYS) {
            NamespacedKey old = of(k);
            if (!pdc.has(old)) continue;
            NamespacedKey now = new NamespacedKey(plugin, k);
            if (pdc.has(old, PersistentDataType.INTEGER)) pdc.set(now, PersistentDataType.INTEGER, pdc.get(old, PersistentDataType.INTEGER));
            else if (pdc.has(old, PersistentDataType.BYTE)) pdc.set(now, PersistentDataType.BYTE, pdc.get(old, PersistentDataType.BYTE));
            else continue; // a type 0.13.x never wrote: leave it alone rather than guess
            pdc.remove(old);
            changed = true;
        }
        return changed;
    }
}
