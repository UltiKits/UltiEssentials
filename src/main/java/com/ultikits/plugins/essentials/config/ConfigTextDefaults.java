package com.ultikits.plugins.essentials.config;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Recognizes exact 6.x defaults without treating administrator text as a template or persisting the result. */
public final class ConfigTextDefaults {

    private static final List<Map<String, String>> LEGACY_DEFAULTS = List.of(legacy("en"), legacy("zh"));

    private ConfigTextDefaults() {
    }

    public static boolean builtIn(String key, String value) {
        return value == null || LEGACY_DEFAULTS.stream().anyMatch(catalogue -> value.equals(catalogue.get(key)));
    }

    public static Component render(Messages messages, Audience viewer, String key, String value, Arg... args) {
        return builtIn(key, value) ? messages.render(messages.key(key), viewer, args) : MessageText.legacy(value);
    }

    public static List<String> commands(Messages messages, String key, List<String> configured) {
        if (configured != null && !builtIn(key, String.join("\n", configured))) {
            return configured;
        }
        return Arrays.asList(MessageText.fallback(messages, key).split("\n", -1));
    }

    private static Map<String, String> legacy(String language) {
        String resource = "/defaults/legacy-" + language + ".json";
        try (InputStream input = ConfigTextDefaults.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Missing built-in configuration values: " + resource);
            }
            return Map.copyOf(new Gson().fromJson(new InputStreamReader(input, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}));
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read built-in configuration values: " + resource, error);
        }
    }
}
