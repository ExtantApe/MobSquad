package com.extantape.mobbits;

import com.extantape.mobbits.coax.Coaxing;
import com.extantape.mobbits.world.Vittles;
import com.extantape.mobbits.model.Mobbit;
import com.extantape.mobbits.model.Levels;
import com.extantape.mobbits.model.Species;
import com.extantape.mobbits.model.Wrangler;
import com.extantape.mobbits.store.Store;
import com.extantape.mobbits.world.WayhavenMenu;
import com.extantape.mobbits.world.WayhavenSpot;
import com.extantape.mobbits.world.Wayhavens;
import com.extantape.mobbits.world.Dinnerbell;
import com.extantape.mobbits.world.Posse;
import com.extantape.mobbits.world.Safety;
import com.extantape.mobbits.world.Specials;
import com.extantape.mobbits.world.Journal;
import com.extantape.mobbits.world.CoatMenu;
import com.extantape.mobbits.world.SpiritCoats;
import com.extantape.mobbits.model.CoatData;
import com.extantape.mobbits.model.Growth;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class MobbitsPlugin extends JavaPlugin {
    private Squads squads;
    private Wayhavens wayhavens;
    private Dinnerbell dinnerbell;
    private final com.extantape.mobbits.quest.QuestBooks books = com.extantape.mobbits.quest.QuestBooks.load(MobbitsPlugin.class);
    private Coaxing coaxing;
    private Vittles vittles;
    private Journal journal;
    private SpiritCoats coats;

    /** Where the BetonQuest chapters are in the jar and, once copied out, in Mobbits' folder. */
    static final String QUEST_PACKAGE = "quests/mobbits/package.yml";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        // The quest chapters for BetonQuest, put here for an admin to copy into BetonQuest's QuestPackages folder.
        // Never overwritten, so an admin's edits (the Ranger's NPC number) stay.
        if (!new java.io.File(getDataFolder(), QUEST_PACKAGE).exists()) saveResource(QUEST_PACKAGE, false);
        squads = new Squads(new Store(getDataFolder().toPath().resolve("players")), getLogger(), Settings.read(getConfig(), getLogger()));
        if (getServer().getPluginManager().getPlugin("AuraSkills") != null) {
            try {
                squads.skill(com.extantape.mobbits.hook.AuraSkillsWranglin.register(this));
                getLogger().info("Wranglin' is an AuraSkills skill.");
            } catch (RuntimeException | LinkageError e) {
                getLogger().log(java.util.logging.Level.WARNING, "Couldn't register Wranglin' with AuraSkills, so Mobbits keeps its own level.", e);
            }
        }
        Posse posse = new Posse(this, o -> {});
        squads.posse(posse);
        getServer().getServicesManager().register(com.extantape.mobbits.api.MobbitsApi.class,
                new com.extantape.mobbits.api.Api(squads), this, org.bukkit.plugin.ServicePriority.Normal);
        wayhavens = new Wayhavens(this);
        dinnerbell = new Dinnerbell(this, squads);
        Coaxing coaxing = new Coaxing(squads);
        this.coaxing = coaxing;
        vittles = new Vittles(this, squads);
        vittles.register();
        Specials specials = new Specials(this, squads);
        posse.specials(specials);
        SpiritCoats coats = new SpiritCoats(squads, posse);
        this.coats = coats;
        posse.coats(coats);
        squads.coatData(loadCoats());
        coats.data(squads.coatData());
        var pm = getServer().getPluginManager();
        pm.registerEvents(specials, this);
        pm.registerEvents(coats, this);
        pm.registerEvents(new Safety(squads), this);
        CoatMenu coatMenu = new CoatMenu(squads);
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                if (com.extantape.mobbits.hook.Placeholders.register(this, squads, dinnerbell::is)) getLogger().info("Quest placeholders (%mobbits_...%) are registered with PlaceholderAPI.");
                pm.registerEvents(new com.extantape.mobbits.quest.ConversationChat(this, squads, (pl, text) -> me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(pl, text)), this);
            } catch (Throwable e) {
                getLogger().log(java.util.logging.Level.WARNING, "Couldn't register placeholders with PlaceholderAPI. Quests can still use the /mobbits unlock and page commands.", e);
            }
        }
        Journal journal = new Journal(this, squads);
        squads.pageOpener((p, s) -> journal.open(p, s, "got"));
        this.journal = journal;
        pm.registerEvents(journal, this);
        pm.registerEvents(new WayhavenMenu(squads, wayhavens, journal, coatMenu), this);
        pm.registerEvents(coatMenu, this);
        pm.registerEvents(dinnerbell, this);
        pm.registerEvents(coaxing, this);
        pm.registerEvents(vittles, this);
        pm.registerEvents(new Listener() {
            @EventHandler
            public void onJoin(org.bukkit.event.player.PlayerJoinEvent e) {
                e.getPlayer().discoverRecipe(vittles.key());
                // Dinnerbells, vittles and speedy eggs from before the rename get this plugin's keys (OldKeys).
                for (org.bukkit.inventory.Inventory inv : List.of(e.getPlayer().getInventory(), e.getPlayer().getEnderChest()))
                    for (int i = 0; i < inv.getSize(); i++) {
                        org.bukkit.inventory.ItemStack it = inv.getItem(i);
                        if (OldKeys.upgrade(MobbitsPlugin.this, it)) inv.setItem(i, it);
                    }
                if (squads.skill() != null) // a few seconds on, once AuraSkills has loaded the player
                    getServer().getScheduler().runTaskLater(MobbitsPlugin.this, () -> { if (e.getPlayer().isOnline()) squads.showWranglin(e.getPlayer()); }, 60L);
            }

            /** A mobbit left behind by a crash is never saved, but if one turns up, it goes. */
            @EventHandler
            public void onLoad(EntitiesLoadEvent e) {
                for (Entity en : e.getEntities()) if (posse.isMobbit(en) && posse.of(en) == null) en.remove();
            }
        }, this);
        getServer().getScheduler().runTaskTimer(this, posse, Posse.FOLLOW_TICKS, Posse.FOLLOW_TICKS);
        getServer().getScheduler().runTaskTimer(this, coaxing, Coaxing.PERIOD, Coaxing.PERIOD);
        getServer().getScheduler().runTaskTimer(this, specials, Specials.PERIOD, Specials.PERIOD);
        getServer().getScheduler().runTaskTimer(this, coats, SpiritCoats.PERIOD, SpiritCoats.PERIOD);
        getServer().getScheduler().runTaskTimer(this, journal, Journal.PERIOD, Journal.PERIOD);
        getServer().getScheduler().runTaskTimer(this, squads::saveAll, 20L * 300, 20L * 300);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, e -> e.registrar().register(
            Commands.literal("mobbits")
                .requires(src -> src.getSender().hasPermission("mobbits.use"))
                .executes(this::help)
                .then(Commands.literal("list").executes(this::list))
                .then(Commands.literal("hints").executes(this::hints))
                .then(Commands.literal("journal").executes(this::journal))
                .then(Commands.literal("dinnerbell").executes(this::giveBell)
                    // Quest hook (0.11.0): a quest hands a player the bell from the console, so nobody has to type this.
                    .then(Commands.argument("player", ArgumentTypes.player()).requires(src -> src.getSender().hasPermission("mobbits.admin"))
                        .executes(this::giveBellTo)))
                .then(Commands.literal("book").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> {
                            for (String id : books.all().keySet()) if (id.startsWith(b.getRemainingLowerCase())) b.suggest(id);
                            return b.buildFuture();
                        }).executes(this::giveBook))))
                .then(Commands.literal("wayhaven").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.literal("add").executes(c -> wayhaven(c, true)).then(atSpot(WayhavenDo.ADD)))
                    .then(Commands.literal("remove").executes(c -> wayhaven(c, false)).then(atSpot(WayhavenDo.REMOVE)))
                    .then(Commands.literal("check").then(atSpot(WayhavenDo.CHECK))))
                .then(Commands.literal("give").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("mobbit", StringArgumentType.word()).suggests((c, b) -> {
                            for (Species s : Species.values()) if (s.id().startsWith(b.getRemainingLowerCase())) b.suggest(s.id());
                            return b.buildFuture();
                        }).executes(this::give))))
                .then(Commands.literal("vittles").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .executes(c -> giveVittles(c, 1))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64)).executes(c -> giveVittles(c, c.getArgument("amount", Integer.class))))))
                .then(Commands.literal("xp").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1_000_000)).executes(this::xp))))
                .then(Commands.literal("level").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("mobbit", StringArgumentType.word()).suggests((c, b) -> {
                            for (Species s : Species.values()) if (s.id().startsWith(b.getRemainingLowerCase())) b.suggest(s.id());
                            return b.buildFuture();
                        }).then(Commands.argument("level", IntegerArgumentType.integer(1, Growth.MAX)).executes(this::level)))))
                .then(Commands.literal("sidekick").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("mobbit", StringArgumentType.word()).suggests((c, b) -> {
                            b.suggest("none");
                            for (Species s : Species.values()) if (s.id().startsWith(b.getRemainingLowerCase())) b.suggest(s.id());
                            return b.buildFuture();
                        }).executes(this::sidekick))))
                // The Season 1 finale (0.13.0): the quest turns on watching for a fresh coax and a send from a Wayhaven.
                .then(Commands.literal("roundup").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.literal("start").executes(c -> roundup(c, true)))
                        .then(Commands.literal("stop").executes(c -> roundup(c, false)))))
                // Quest hooks (0.9.0): BetonQuest's command event, or any other quest plugin, runs these from the console.
                .then(Commands.literal("unlock").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("tier", StringArgumentType.word()).suggests(this::suggestTiers).executes(c -> unlock(c, true)))))
                .then(Commands.literal("lock").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("tier", StringArgumentType.word()).suggests(this::suggestTiers).executes(c -> unlock(c, false)))))
                .then(Commands.literal("page").requires(src -> src.getSender().hasPermission("mobbits.admin"))
                    .then(Commands.argument("player", ArgumentTypes.player())
                        .then(Commands.argument("mobbit", StringArgumentType.word()).suggests((c, b) -> {
                            for (Species s : Species.values()) if (s.id().startsWith(b.getRemainingLowerCase())) b.suggest(s.id());
                            return b.buildFuture();
                        }).executes(this::page))))
                .then(Commands.literal("reload").requires(src -> src.getSender().hasPermission("mobbits.admin")).executes(this::reload))
                .build(),
            "Your " + Words.MOBBITS + ", the dinnerbell, and admin tools for " + Words.WAYHAVENS + "."));
    }

    @Override
    public void onDisable() {
        if (coaxing != null) coaxing.stop();
        if (squads == null) return;
        if (squads.posse() != null) squads.posse().backEveryone();
        if (coats != null) coats.removeTeams();
        squads.saveAll();
    }

    /**
     * The coats: the ones in the jar, with anything valid in plugins/Mobbits/coats.yml laid over them. The file is
     * copied there the first time so an admin can edit it, and a bad entry in it is skipped with a warning.
     */
    private CoatData loadCoats() {
        var validator = SpiritCoats.validator();
        CoatData data = CoatData.EMPTY;
        try (java.io.InputStream in = getResource("coats.yml")) {
            if (in != null) data = CoatData.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8), validator, getLogger(), data);
        } catch (java.io.IOException e) {
            getLogger().log(java.util.logging.Level.WARNING, "Couldn't read the built-in coats.yml.", e);
        }
        java.io.File file = new java.io.File(getDataFolder(), "coats.yml");
        if (!file.exists()) saveResource("coats.yml", false);
        try {
            data = CoatData.parse(java.nio.file.Files.readString(file.toPath()), validator, getLogger(), data);
        } catch (java.io.IOException e) {
            getLogger().log(java.util.logging.Level.WARNING, "Couldn't read plugins/Mobbits/coats.yml, so the built-in coats are used.", e);
        }
        return data;
    }

    private static void say(CommandContext<CommandSourceStack> c, String text, NamedTextColor color) {
        c.getSource().getSender().sendMessage(Component.text(text, color));
    }

    private int help(CommandContext<CommandSourceStack> c) {
        say(c, "Mobbits: coax a mob and it waits in your " + Words.WAYHAVEN + ". Right-click a " + Words.WAYHAVEN + " to send " + Words.MOBBITS + " out and call them back.", NamedTextColor.GOLD);
        say(c, "/mobbits list shows your " + Words.MOBBITS + ". /mobbits dinnerbell gives you a bell that calls them all home.", NamedTextColor.GRAY);
        say(c, "/mobbits hints tells you how to coax each " + Words.MOBBIT + ". Vittles perk up a tuckered-out " + Words.MOBBIT + " on the spot.", NamedTextColor.GRAY);
        say(c, "/mobbits journal opens La Ménagerie, with a page for every " + Words.MOBBIT + " you've met.", NamedTextColor.GRAY);
        return Command.SINGLE_SUCCESS;
    }

    private int list(CommandContext<CommandSourceStack> c) {
        if (!(c.getSource().getExecutor() instanceof Player p)) {
            say(c, "Only a player has " + Words.MOBBITS + ".", NamedTextColor.YELLOW);
            return 0;
        }
        Wrangler w = squads.get(p);
        if (w == null) {
            say(c, "Your " + Words.WAYHAVEN + " list can't be read right now. Ask an admin to check the server log.", NamedTextColor.RED);
            return 0;
        }
        int level = squads.wranglinLevel(p);
        say(c, "Wranglin' level " + level + ", up to " + Levels.posse(level) + " out at once. " + w.mobbits.size()
            + (w.mobbits.size() == 1 ? " " + Words.MOBBIT + ":" : " " + Words.MOBBITS + (w.mobbits.isEmpty() ? "." : ":")), NamedTextColor.GOLD);
        long now = System.currentTimeMillis();
        for (Mobbit cr : w.mobbits) {
            String state = squads.posse().isOut(cr.id()) ? "out" : cr.resting(now) ? "resting" : "ready";
            say(c, "  " + cr.name() + " (" + cr.species().title().toLowerCase(Locale.ROOT) + ", level " + cr.level() + "), " + state, NamedTextColor.GRAY);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int hints(CommandContext<CommandSourceStack> c) {
        int level = c.getSource().getExecutor() instanceof Player p ? squads.wranglinLevel(p) : 100;
        say(c, "How to coax them (Wranglin' level " + level + "):", NamedTextColor.GOLD);
        for (Species s : Species.values()) {
            boolean open = c.getSource().getExecutor() instanceof Player hp ? squads.tierOpen(hp, s.tier) : true;
            say(c, "  " + s.title() + " (" + s.tier.title + "): " + (open ? s.hint : squads.tierWhen(s.tier) + "."),
                open ? NamedTextColor.WHITE : NamedTextColor.GRAY);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int journal(CommandContext<CommandSourceStack> c) {
        if (!(c.getSource().getExecutor() instanceof Player p)) {
            say(c, "Only a player has a journal.", NamedTextColor.YELLOW);
            return 0;
        }
        journal.show(p);
        return Command.SINGLE_SUCCESS;
    }

    private int giveBell(CommandContext<CommandSourceStack> c) {
        if (!(c.getSource().getExecutor() instanceof Player p)) {
            say(c, "Only a player can carry a dinnerbell.", NamedTextColor.YELLOW);
            return 0;
        }
        for (var slot : p.getInventory().getContents()) if (dinnerbell.is(slot)) {
            say(c, "You already have a dinnerbell.", NamedTextColor.YELLOW);
            return 0;
        }
        for (var left : p.getInventory().addItem(dinnerbell.make()).values()) p.getWorld().dropItem(p.getLocation(), left);
        say(c, "Here's your dinnerbell. Right-click it to call your " + Words.MOBBITS + " home.", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    /** /mobbits dinnerbell <player>: a quest (or an admin) gives a player a dinnerbell, unless they have one. */
    private int giveBellTo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        for (var slot : p.getInventory().getContents()) if (dinnerbell.is(slot)) {
            say(c, p.getName() + " already has a dinnerbell.", NamedTextColor.YELLOW);
            return 0;
        }
        for (var left : p.getInventory().addItem(dinnerbell.make()).values()) p.getWorld().dropItem(p.getLocation(), left);
        p.sendMessage(Component.text("Ranger Juniper gave you a dinnerbell. Right-click it to call your " + Words.MOBBITS + " home.", NamedTextColor.GREEN));
        say(c, "[Mobbits] gave " + p.getName() + " a dinnerbell.", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    /** /mobbits book <player> <id>: hands over one of the Ranger's books (see QuestBooks). */
    private int giveBook(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        String id = c.getArgument("id", String.class);
        var book = books.make(id);
        if (book == null) {
            say(c, "No such book. The Ranger's books are: " + String.join(", ", books.all().keySet()) + ".", NamedTextColor.YELLOW);
            return 0;
        }
        for (var left : p.getInventory().addItem(book).values()) p.getWorld().dropItem(p.getLocation(), left);
        p.sendMessage(Component.text("Ranger Juniper gave you a book: " + books.all().get(id).title() + ".", NamedTextColor.GREEN));
        say(c, "[Mobbits] gave " + p.getName() + " the book " + id + ".", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    private int wayhaven(CommandContext<CommandSourceStack> c, boolean add) {
        if (!(c.getSource().getExecutor() instanceof Player p)) {
            say(c, "Run this as a player looking at a vault.", NamedTextColor.YELLOW);
            return 0;
        }
        Block b = p.getTargetBlockExact(6);
        if (b == null || b.getType() != Material.VAULT) {
            say(c, "Look at a vault block within 6 blocks first.", NamedTextColor.YELLOW);
            return 0;
        }
        if (add == wayhavens.is(b)) {
            say(c, add ? "That vault is already a " + Words.WAYHAVEN + "." : "That vault isn't a " + Words.WAYHAVEN + ".", NamedTextColor.YELLOW);
            return 0;
        }
        if (add) wayhavens.mark(b);
        else wayhavens.unmark(b);
        say(c, add ? "That vault is a " + Words.WAYHAVEN + " now. Players right-click it to see their own " + Words.MOBBITS + "." : "That vault is a plain vault again.", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    private enum WayhavenDo { ADD, REMOVE, CHECK }

    /** The {@code <x> <y> <z> [world]} form, which the console can use. */
    private com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> atSpot(WayhavenDo what) {
        return Commands.argument("position", ArgumentTypes.blockPosition())
            .executes(c -> wayhavenAt(c, what, null))
            .then(Commands.argument("world", StringArgumentType.greedyString()).suggests((c, b) -> {
                for (var w : getServer().getWorlds()) if (w.getName().toLowerCase(Locale.ROOT).startsWith(b.getRemainingLowerCase())) b.suggest(w.getName());
                return b.buildFuture();
            }).executes(c -> wayhavenAt(c, what, c.getArgument("world", String.class))));
    }

    /** With no world named, it's the world the command was run in; for the plain console, that's the main world. */
    private int wayhavenAt(CommandContext<CommandSourceStack> c, WayhavenDo what, String worldName) throws CommandSyntaxException {
        var world = worldName == null ? c.getSource().getLocation().getWorld()
            : WayhavenSpot.world(worldName, getServer()::getWorld, getServer()::getWorld);
        if (world == null) {
            say(c, "There's no world called " + worldName + " loaded.", NamedTextColor.YELLOW);
            return 0;
        }
        var at = c.getArgument("position", io.papermc.paper.command.brigadier.argument.resolvers.BlockPositionResolver.class).resolve(c.getSource());
        int x = at.blockX(), y = at.blockY(), z = at.blockZ();
        var found = WayhavenSpot.find(world, x, y, z);
        if (found.vault() == null) {
            say(c, found.problem(), NamedTextColor.YELLOW);
            return 0;
        }
        String vault = "The vault at " + WayhavenSpot.where(world, x, y, z);
        boolean is = wayhavens.is(found.vault());
        if (what == WayhavenDo.CHECK) {
            say(c, vault + (is ? " is a " + Words.WAYHAVEN + "." : " isn't a " + Words.WAYHAVEN + "."), is ? NamedTextColor.GREEN : NamedTextColor.YELLOW);
            return is ? Command.SINGLE_SUCCESS : 0;
        }
        boolean add = what == WayhavenDo.ADD;
        if (add == is) {
            say(c, vault + (add ? " is already a " + Words.WAYHAVEN + "." : " isn't a " + Words.WAYHAVEN + "."), NamedTextColor.YELLOW);
            return 0;
        }
        if (add) wayhavens.mark(found.vault());
        else wayhavens.unmark(found.vault());
        say(c, vault + (add ? " is a " + Words.WAYHAVEN + " now." : " is a plain vault again."), NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    /** /mobbits roundup <player> start|stop: the Season 1 finale begins or ends for a player. */
    private int roundup(CommandContext<CommandSourceStack> c, boolean start) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        Wrangler w = squads.get(p);
        if (w == null) {
            say(c, p.getName() + "'s " + Words.WAYHAVEN + " list can't be read right now; see the server log.", NamedTextColor.RED);
            return 0;
        }
        boolean changed = start ? w.roundup.start() : w.roundup.stop();
        if (changed) squads.save(w);
        say(c, "[Mobbits] " + p.getName() + "'s Round-up is " + (start ? "on" : "off") + (changed ? "." : " (no change)."), NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    private int give(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Species s = Species.byId(c.getArgument("mobbit", String.class));
        if (s == null) {
            say(c, "No such " + Words.MOBBIT + ". Press Tab for the list.", NamedTextColor.YELLOW);
            return 0;
        }
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        if (squads.get(p) == null) {
            say(c, p.getName() + "'s " + Words.WAYHAVEN + " list can't be read right now; see the server log.", NamedTextColor.RED);
            return 0;
        }
        squads.add(p, Mobbit.fresh(s));
        say(c, "[Mobbits] gave " + p.getName() + " a " + s.title().toLowerCase(Locale.ROOT) + ".", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    private int giveVittles(CommandContext<CommandSourceStack> c, int amount) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        for (var left : p.getInventory().addItem(vittles.make(amount)).values()) p.getWorld().dropItem(p.getLocation(), left);
        say(c, "[Mobbits] gave " + p.getName() + " " + amount + " vittles.", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    private int xp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        Wrangler w = squads.get(p);
        if (w == null) {
            say(c, p.getName() + "'s " + Words.WAYHAVEN + " list can't be read right now; see the server log.", NamedTextColor.RED);
            return 0;
        }
        w.wranglinXp = c.getArgument("amount", Integer.class);
        squads.save(w);
        squads.showWranglin(p);
        say(c, "[Mobbits] " + p.getName() + " has " + w.wranglinXp + " Wranglin' experience, level " + Levels.level(w.wranglinXp) + ".", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    /** Sets every mobbit of one kind that a player has to a level, for testing and for fixing mistakes. */
    private int level(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Species s = Species.byId(c.getArgument("mobbit", String.class));
        if (s == null) {
            say(c, "No such " + Words.MOBBIT + ". Press Tab for the list.", NamedTextColor.YELLOW);
            return 0;
        }
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        Wrangler w = squads.get(p);
        if (w == null) {
            say(c, p.getName() + "'s " + Words.WAYHAVEN + " list can't be read right now; see the server log.", NamedTextColor.RED);
            return 0;
        }
        int level = c.getArgument("level", Integer.class), n = 0;
        for (Mobbit cr : List.copyOf(w.mobbits)) {
            if (cr.species() != s) continue;
            Mobbit set = cr.withXp(Growth.xpFor(level));
            w.replace(set);
            squads.posse().update(set);
            n++;
        }
        squads.save(w);
        String kind = s.title().toLowerCase(Locale.ROOT);
        say(c, n == 0 ? p.getName() + " has no " + kind + "." : "[Mobbits] set " + n + " of " + p.getName() + "'s " + kind + (n == 1 ? "" : "s") + " to level " + level + ".",
            n == 0 ? NamedTextColor.YELLOW : NamedTextColor.GREEN);
        return n == 0 ? 0 : Command.SINGLE_SUCCESS;
    }

    /** Makes a player's first mobbit of a kind their sidekick, or clears it with "none". */
    private int sidekick(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        Wrangler w = squads.get(p);
        if (w == null) {
            say(c, p.getName() + "'s " + Words.WAYHAVEN + " list can't be read right now; see the server log.", NamedTextColor.RED);
            return 0;
        }
        String kind = c.getArgument("mobbit", String.class);
        if (kind.equals("none")) {
            squads.setSidekick(p, null);
            say(c, "[Mobbits] " + p.getName() + " has no sidekick now.", NamedTextColor.GREEN);
            return Command.SINGLE_SUCCESS;
        }
        Species s = Species.byId(kind);
        Mobbit pick = s == null ? null : w.mobbits.stream().filter(cr -> cr.species() == s).findFirst().orElse(null);
        if (pick == null) {
            say(c, p.getName() + " has no " + kind.replace('_', ' ') + ".", NamedTextColor.YELLOW);
            return 0;
        }
        squads.setSidekick(p, pick);
        say(c, "[Mobbits] " + pick.name() + " is " + p.getName() + "'s sidekick now.", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    private java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestTiers(
            CommandContext<CommandSourceStack> c, com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        for (com.extantape.mobbits.model.Tier t : com.extantape.mobbits.model.Tier.values()) {
            String id = t.name().toLowerCase(Locale.ROOT);
            if (t != com.extantape.mobbits.model.Tier.YARD && id.startsWith(b.getRemainingLowerCase())) b.suggest(id);
        }
        return b.buildFuture();
    }

    /** /mobbits unlock|lock <player> <tier>: a quest opens a tier for a player (or an admin takes it back). */
    private int unlock(CommandContext<CommandSourceStack> c, boolean open) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        Wrangler w = squads.get(p);
        if (w == null) {
            say(c, p.getName() + "'s " + Words.WAYHAVEN + " list can't be read right now; see the server log.", NamedTextColor.RED);
            return 0;
        }
        String name = c.getArgument("tier", String.class);
        com.extantape.mobbits.model.Tier t;
        try {
            t = com.extantape.mobbits.model.Tier.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            t = null;
        }
        if (t == null || t == com.extantape.mobbits.model.Tier.YARD) {
            say(c, "\"" + name + "\" isn't a tier a quest can open. Use holler, yonder or backcountry.", NamedTextColor.YELLOW);
            return 0;
        }
        boolean changed = open ? w.questTiers.add(t) : w.questTiers.remove(t);
        if (changed) squads.save(w);
        var mode = squads.settings().tierUnlock();
        String note = mode == com.extantape.mobbits.model.Unlocks.Mode.LEVEL ? " (quests.tier-unlock is level, so only Wranglin' level counts right now)" : "";
        say(c, "[Mobbits] " + p.getName() + (open ? " has the " : " no longer has the ") + t.title + " tier from a quest"
            + (changed ? "" : " (no change)") + "." + note, NamedTextColor.GREEN);
        if (open && changed && mode != com.extantape.mobbits.model.Unlocks.Mode.LEVEL)
            p.sendMessage(Component.text("The " + t.title + " tier is open! You can coax " + t.title + " " + Words.MOBBITS + " now. La Ménagerie, your " + Words.MOBBIT + " journal, says how.", NamedTextColor.GOLD));
        return Command.SINGLE_SUCCESS;
    }

    /** /mobbits page <player> <mobbit>: a quest chapter introduces a mobbit and opens its journal page. */
    private int page(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Player p = c.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(c.getSource()).getFirst();
        Wrangler w = squads.get(p);
        Species s = Species.byId(c.getArgument("mobbit", String.class));
        if (w == null) {
            say(c, p.getName() + "'s " + Words.WAYHAVEN + " list can't be read right now; see the server log.", NamedTextColor.RED);
            return 0;
        }
        if (s == null) {
            say(c, "\"" + c.getArgument("mobbit", String.class) + "\" isn't a " + Words.MOBBIT + ".", NamedTextColor.YELLOW);
            return 0;
        }
        boolean had = w.pages.contains(s);
        journal.open(p, s, "quest");
        say(c, "[Mobbits] " + p.getName() + (had ? " already had" : " has") + " the " + s.title().toLowerCase(Locale.ROOT) + "'s page.", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandContext<CommandSourceStack> c) {
        reloadConfig();
        squads.settings(Settings.read(getConfig(), getLogger()));
        squads.coatData(loadCoats());
        coats.data(squads.coatData());
        say(c, "Mobbits reloaded.", NamedTextColor.GREEN);
        return Command.SINGLE_SUCCESS;
    }
}
