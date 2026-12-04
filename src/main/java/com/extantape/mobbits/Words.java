package com.extantape.mobbits;

/**
 * The words players see for Mobbits' own things (D456, D457, 2026-12-04). Chat, menus, lore and admin replies use
 * these, so a later rename is one edit here plus the BetonQuest package, the README and the docs.
 *
 * <p>Since 0.14.0 (D461) the ids match the words too: the plugin, its command and permissions, the placeholders, the
 * BetonQuest package and {@code mobdex.txt}. The one old word left is the start of a Mobbit's line in the player files,
 * which players never see (see {@code Store.LINE}), and {@code OldKeys} reads keys written before the rename.
 *
 * <p>Each sentence that uses these words writes {@code a} before them. A new word that starts with a vowel sound needs
 * those sentences checked.
 */
public final class Words {
    private Words() {}

    /** A bonded mob. */
    public static final String MOBBIT = "Mobbit";
    public static final String MOBBITS = "Mobbits";

    /** The vault a player opens to send Mobbits out and call them back. */
    public static final String WAYHAVEN = "Wayhaven";
    public static final String WAYHAVENS = "Wayhavens";

    /** The numbered list of every mob in the game. The journal shows each number as No. 1 and so on. */
    public static final String MOBDEX = "Mobdex";
}
