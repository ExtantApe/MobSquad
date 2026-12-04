package com.extantape.mobbits.api;

import java.util.List;
import java.util.UUID;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Mobbits for other plugins, such as MobbitMoshpit. Get it from Bukkit's services manager:
 * {@code Bukkit.getServicesManager().load(MobbitsApi.class)}. Call it on the main thread.
 * Nothing here lets another plugin change a player's mobbits: it can read them and send them home.
 */
public interface MobbitsApi {
    /** Bumped when a method is added or changes; check it before relying on anything newer. */
    int VERSION = 3; // 2: the info has the spirit coat. 3: the 0.14.0 rename (D461): MobbitsApi, MobbitInfo, MobbitStats, mobbits() and hasMobbitOut()

    default int version() {
        return VERSION;
    }

    /** A player's Wayhaven, in their own order. Empty for a player who isn't online. */
    List<MobbitInfo> mobbits(Player player);

    /** Whether the player has a mobbit out with them right now, sidekick included. */
    boolean hasMobbitOut(Player player);

    /** Sends every mobbit the player has out back to their Wayhaven, sidekick included. */
    void sendHome(Player player);

    /** Whether Mobbits is on in this world. */
    boolean enabledIn(World world);

    /**
     * Keeps Mobbits off in a world until the server stops, as if it were listed under disabled-worlds, without
     * touching config.yml. For a plugin's own private world, such as MobbitMoshpit's arena.
     */
    void keepOff(String worldName);

    /** How strong a mobbit of this species is at this level, for a plugin that stages its own fights. */
    MobbitStats stats(String species, int level);
}
