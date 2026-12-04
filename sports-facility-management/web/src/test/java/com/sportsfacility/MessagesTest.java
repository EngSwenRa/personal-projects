package com.sportsfacility;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.sportsfacility.service.BookingError;

class MessagesTest {
    private static Properties load(String language) throws IOException {
        Properties p = new Properties();
        try (Reader reader = new InputStreamReader(
                MessagesTest.class.getResourceAsStream("/i18n/messages_" + language + ".properties"),
                StandardCharsets.UTF_8)) {
            p.load(reader);
        }
        return p;
    }

    private static Set<String> placeholders(String value) {
        Set<String> found = new LinkedHashSet<>();
        Matcher m = Pattern.compile("\\{\\d}").matcher(value);
        while (m.find()) {
            found.add(m.group());
        }
        return found;
    }

    @Test
    void arabicAndEnglishHaveIdenticalKeysAndArguments() throws IOException {
        Properties ar = load("ar");
        Properties en = load("en");
        assertThat(ar.stringPropertyNames()).containsExactlyInAnyOrderElementsOf(en.stringPropertyNames());
        for (String key : ar.stringPropertyNames()) {
            assertThat(ar.getProperty(key)).as(key).isNotBlank();
            assertThat(en.getProperty(key)).as(key).isNotBlank();
            assertThat(placeholders(ar.getProperty(key))).as(key).isEqualTo(placeholders(en.getProperty(key)));
        }
    }

    @Test
    void everyKeyUsedByTemplatesExists() throws IOException {
        Properties en = load("en");
        Pattern literal = Pattern.compile("#\\{([A-Za-z0-9_.\\-]+)[}(]");
        try (var files = Files.walk(Path.of("src/main/resources/templates"))) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Matcher m = literal.matcher(Files.readString(file));
                while (m.find()) {
                    assertThat(en.stringPropertyNames()).as(file.toString()).contains(m.group(1));
                }
            }
        }
        for (BookingError error : BookingError.values()) {
            assertThat(en.stringPropertyNames()).contains(error.messageKey());
        }
    }
}
