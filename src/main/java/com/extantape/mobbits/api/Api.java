package com.extantape.mobbits.api;

import com.extantape.mobbits.Squads;
import com.extantape.mobbits.model.Mobbit;
import com.extantape.mobbits.model.Growth;
import com.extantape.mobbits.model.Species;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Mobbits' own answer to {@link MobbitsApi}. */
public final class Api implements MobbitsApi {
    /** The skeleton's arrow, before growth; kept equal to Fights' arrow. */
    static final double ARROW = 2.0;
    private final Squads squads;

    public Api(Squads squads) {
        this.squads = squads;
    }

    @Override
    public List<MobbitInfo> mobbits(Player player) {
        if (player == null || !player.isOnline()) return List.of();
        long now = System.currentTimeMillis();
        List<MobbitInfo> list = new ArrayList<>();
        for (Mobbit c : squads.get(player).mobbits) list.add(info(c, now, squads.coatData()));
        return List.copyOf(list);
    }

    static MobbitInfo info(Mobbit c, long now, com.extantape.mobbits.model.CoatData coats) {
        int coat = com.extantape.mobbits.model.Coats.worn(c);
        return new MobbitInfo(c.id(), c.species().id(), c.species().entity, c.name(), c.level(), c.resting(now), fights(c.species()),
            coat, coat == 0 ? "" : coats.name(coat));
    }

    static boolean fights(Species s) {
        return s != Species.ALLAY;
    }

    @Override
    public boolean hasMobbitOut(Player player) {
        return player != null && !squads.posse().of(player.getUniqueId()).isEmpty();
    }

    @Override
    public void sendHome(Player player) {
        if (player != null) squads.posse().backAll(player.getUniqueId());
    }

    @Override
    public boolean enabledIn(World world) {
        return world != null && squads.settings().enabledIn(world.getName());
    }

    @Override
    public void keepOff(String worldName) {
        if (worldName != null && !worldName.isBlank()) squads.keepOff(worldName);
    }

    @Override
    public MobbitStats stats(String species, int level) {
        return statsFor(Species.byId(species), level);
    }

    static MobbitStats statsFor(Species s, int level) {
        if (s == null) return new MobbitStats(1, 0, 1);
        double base = !fights(s) ? 0 : s == Species.SKELETON ? ARROW : s.attack;
        return new MobbitStats(Growth.health(level), base * Growth.attack(level), Growth.speed(level));
    }
}
