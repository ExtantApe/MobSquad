package com.extantape.mobsquad;

/**
 * The words players see for MobSquad's own things (D456, D457, 2026-12-04). Chat, menus, lore and admin replies use
 * these, so a later rename is one edit here plus the BetonQuest package, the README and the docs.
 *
 * <p>Only the words change. Class names, config keys, permission nodes ({@code mobsquad.*}), the admin command
 * {@code /mobsquad bunkhouse}, placeholders such as {@code %mobsquad_critters%}, the player files and
 * {@code critterbook.txt} keep their old names, so live installs and saved data carry on untouched.
 *
 * <p>Each sentence that uses these words writes {@code a} before them. A new word that starts with a vowel sound needs
 * those sentences checked.
 */
public final class Words {
    private Words() {}

    /** A bonded mob. Was {@code critter}. */
    public static final String MOBBIT = "Mobbit";
    public static final String MOBBITS = "Mobbits";

    /** The vault a player opens to send Mobbits out and call them back. Was {@code Bunkhouse}. */
    public static final String WAYHAVEN = "Wayhaven";
    public static final String WAYHAVENS = "Wayhavens";

    /** The numbered list of every mob in the game. Was {@code Critterbook}. The journal shows each number as No. 1 and so on. */
    public static final String MOBDEX = "Mobdex";
}
