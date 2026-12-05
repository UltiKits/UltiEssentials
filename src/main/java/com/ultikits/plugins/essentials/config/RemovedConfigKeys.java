package com.ultikits.plugins.essentials.config;

import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;

import java.util.Collections;
import java.util.List;

/**
 * Compatibility entry point for the module's removed-setting check.
 * The only formerly removed key, features.recall.enabled, is live again with #53. There are
 * currently no removed settings to warn about; neither recall nor wild cooldown may be reported
 * as having no effect. Retains the existing method and missing-configuration diagnostic.
 */
public final class RemovedConfigKeys {
    private RemovedConfigKeys() {
    }

    /**
     * Returns no removed-setting warnings for a loaded configuration.
     *
     * @param config the loaded configuration, or null when it could not be resolved
     * @param messages the module catalogue providing the diagnostic's translation
     * @return an empty list, or the existing missing-configuration warning
     */
    public static List<String> warningsFor(EssentialsConfig config, Messages messages) {
        if (config == null) {
            return Collections.singletonList(MessageText.fallback(messages, "essentials.warn.removed_unreadable",
                    Arg.string("module", "UltiEssentials"), Arg.string("path", "config/essentials.yml")));
        }
        return Collections.emptyList();
    }
}
