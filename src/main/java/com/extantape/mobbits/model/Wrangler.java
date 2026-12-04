package com.extantape.mobbits.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One player's Mobbits: their own Wranglin' experience and the mobbits in their Wayhaven. */
public final class Wrangler {
    public final UUID player;
    public long wranglinXp;
    public final List<Mobbit> mobbits = new ArrayList<>();
    /** The La Ménagerie pages this player has opened. */
    /** This player's sidekick, if they have one, and the last day (epoch day) they rolled for one. */
    public UUID sidekick;
    public long sidekickRoll;
    public final java.util.Set<Species> pages = java.util.EnumSet.noneOf(Species.class);
    /** Tiers a quest has unlocked for this player (0.9.0). Used when quests.tier-unlock is either or quest. */
    public final java.util.Set<Tier> questTiers = java.util.EnumSet.noneOf(Tier.class);

    /** The Season 1 finale's progress (0.13.0). */
    public final Roundup roundup = new Roundup();

    public Wrangler(UUID player) {
        this.player = player;
    }

    public Mobbit find(UUID id) {
        for (Mobbit c : mobbits) if (c.id().equals(id)) return c;
        return null;
    }

    public void replace(Mobbit c) {
        for (int i = 0; i < mobbits.size(); i++) if (mobbits.get(i).id().equals(c.id())) mobbits.set(i, c);
    }
}
