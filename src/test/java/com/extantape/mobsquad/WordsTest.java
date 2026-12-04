package com.extantape.mobsquad;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * D456 and D457 (2026-12-04): players read Mobbit, Wayhaven and Mobdex. The old words stay only in ids (class names,
 * the {@code bunkhouse} command, the {@code critter} argument and data lines, {@code %mobsquad_critters%},
 * {@code critterbook.txt}), so live installs and saved files carry on.
 */
class WordsTest {
    private static final Pattern OLD = Pattern.compile("(?<![<_\\w/])[Cc]ritters?\\b(?![>_])|\\bBunkhouses?\\b|Critterbook");
    private static final Pattern LITERAL = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    /** Literals that are ids or data keys, never shown as words. */
    private static final Set<String> IDS = Set.of("critter", "critter ", "critters", "bunkhouse");

    @Test
    void theWordsAreTheOwnersPicks() {
        assertEquals("Mobbit", Words.MOBBIT);
        assertEquals("Mobbits", Words.MOBBITS);
        assertEquals("Wayhaven", Words.WAYHAVEN);
        assertEquals("Wayhavens", Words.WAYHAVENS);
        assertEquals("Mobdex", Words.MOBDEX);
    }

    @Test
    void noJavaStringShowsAnOldWord() throws Exception {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                List<String> lines = Files.readAllLines(f);
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i).strip();
                    if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) continue;
                    Matcher m = LITERAL.matcher(line);
                    while (m.find()) {
                        String s = m.group(1);
                        if (IDS.contains(s) || s.contains("critterbook")) continue;
                        if (OLD.matcher(s).find()) found.add(f.getFileName() + ":" + (i + 1) + " \"" + s + "\"");
                    }
                }
            }
        }
        assertEquals(List.of(), found, "player text uses Words, not the old names");
    }

    @Test
    void noResourceAPlayerOrAdminReadsShowsAnOldWord() throws Exception {
        List<String> found = new ArrayList<>();
        for (String r : List.of("quests/mobsquad/package.yml", "quest-books.yml", "paper-plugin.yml", "config.yml", "coats.yml",
                "auraskills/skills.yml", "auraskills/sources/wranglin.yml", "critterbook.txt")) {
            List<String> lines = Files.readAllLines(Path.of("src/main/resources", r));
            for (int i = 0; i < lines.size(); i++) if (OLD.matcher(lines.get(i)).find()) found.add(r + ":" + (i + 1) + " " + lines.get(i).strip());
        }
        assertEquals(List.of(), found);
    }
}
