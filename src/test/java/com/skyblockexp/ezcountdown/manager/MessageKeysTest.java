package com.skyblockexp.ezcountdown.manager;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every literal key passed to {@code MessageManager.message()/raw()} must exist in the bundled
 * messages.yml. A missing key does not fail loudly: the player just sees an empty chat line.
 */
public class MessageKeysTest {

    private static final Pattern KEY = Pattern.compile("(?:message|raw)\\(\\s*\"([a-z0-9_.\\-]+)\"");

    @Test
    void everyMessageKeyUsedInCodeIsDefinedInBundledMessages() throws IOException {
        YamlConfiguration messages = YamlConfiguration.loadConfiguration(
                Path.of("src/main/resources/messages.yml").toFile());

        Set<String> missing = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                Matcher m = KEY.matcher(Files.readString(file));
                while (m.find()) {
                    String key = m.group(1);
                    if (key.endsWith(".")) continue; // prefix of a dynamically built key
                    if (!messages.isSet(key)) missing.add(key + "  (" + file.getFileName() + ")");
                }
            }
        }
        assertTrue(missing.isEmpty(), "message keys used in code but missing from messages.yml: " + missing);
    }
}
