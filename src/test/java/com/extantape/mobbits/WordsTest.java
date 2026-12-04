package com.extantape.mobbits;

import static org.junit.jupiter.api.Assertions.*;

import com.extantape.mobbits.store.Store;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * D456 and D457 (2026-12-04): players read Mobbit, Wayhaven and Mobdex. D461 (the same day) renamed the plugin to
 * Mobbits, and the naming rule (D194) leaves no old name behind: no command, permission, placeholder, folder, key or
 * class keeps it. Two places may keep one, each for saved data a server already has: {@code Store.LINE}, the word at the
 * start of a Mobbit's line in the player files, and {@code OldKeys}, which reads keys written before 0.14.0.
 */
class WordsTest {
    private static final Pattern OLD = Pattern.compile("(?i)mob ?squad|mob ?showdown|critter|bunkhouse");
    /** File, and the lines in it that may keep an old word. */
    private static final Map<String, Set<String>> ALLOWED = Map.of(
        "Store.java", Set.of("public static final String LINE = \"critter\";"),
        "OldKeys.java", Set.of("static final String OLD_NAMESPACE = \"mobsquad\";",
            "public static final NamespacedKey WAYHAVEN = of(\"bunkhouse\");", "public static final NamespacedKey MOBBIT_OUT = of(\"critter\");"));

    @Test
    void theWordsAreTheOwnersPicks() {
        assertEquals("Mobbit", Words.MOBBIT);
        assertEquals("Mobbits", Words.MOBBITS);
        assertEquals("Wayhaven", Words.WAYHAVEN);
        assertEquals("Wayhavens", Words.WAYHAVENS);
        assertEquals("Mobdex", Words.MOBDEX);
    }

    @Test
    void noCodeOrResourceKeepsAnOldName() throws Exception {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main"))) {
            for (Path f : files.filter(Files::isRegularFile).toList()) {
                String name = f.getFileName().toString();
                if (OLD.matcher(f.toString()).find()) found.add(f + " (its path)");
                List<String> lines = Files.readAllLines(f);
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i).strip();
                    if (!OLD.matcher(line).find() || ALLOWED.getOrDefault(name, Set.of()).contains(line)) continue;
                    // the comments in the two allowed files explain what they keep, and may name it
                    if (ALLOWED.containsKey(name) && (line.startsWith("*") || line.startsWith("/**") || line.startsWith("//"))) continue;
                    found.add(name + ":" + (i + 1) + " " + line);
                }
            }
        }
        assertEquals(List.of(), found, "no old name outside Store.LINE and OldKeys");
    }

    @Test
    void theTwoOldWordsAreTheOnesSavedDataUses() {
        assertEquals("critter", Store.LINE, "player files written by 0.13.x and earlier still read");
        assertEquals("mobsquad", OldKeys.OLD_NAMESPACE, "keys written by 0.13.x and earlier still read");
        assertEquals("mobsquad:bunkhouse", OldKeys.WAYHAVEN.toString());
        assertEquals("mobsquad:critter", OldKeys.MOBBIT_OUT.toString());
    }
}
