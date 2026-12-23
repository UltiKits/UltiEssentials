package com.ultikits.plugins.essentials.docs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The feature inventory and the real-machine checklist name things the way the module does, so a
 * tester following a row can find them.
 */
@DisplayName("FEATURES.md and UAT-CHECKLIST.md name keys and commands as the module does")
class DocumentedNamesTest {

    private static String read(String file) throws Exception {
        return new String(Files.readAllBytes(Paths.get(file)), StandardCharsets.UTF_8);
    }

    @Test
    void sharedUuidPrefixCheckIsAJoinVariant() throws Exception {
        String feature = "ultiessentials.nameprefix.on-join";
        assertThat(read("FEATURES.md")).contains("| " + feature + " |");
        String row = read("UAT-CHECKLIST.md").lines()
                .filter(line -> line.contains(".shared-uuid-prefix |")).findFirst().orElseThrow();
        assertThat(row).startsWith("| " + feature + ".");
    }

    @Test
    void teleportDefaultsAndGrants() throws Exception {
        String readme = read("README.md");
        for (String node : new String[]{"ultiessentials.back", "ultiessentials.spawn.teleport",
                "ultiessentials.lobby.teleport", "ultiessentials.wild"}) {
            String row = readme.lines().filter(line -> line.startsWith("| `" + node + "` |"))
                    .findFirst().orElseThrow();
            assertThat(row).endsWith("| OP |");
            assertThat(readme).contains("lp group default permission set " + node + " true");
        }
    }

    @Test
    @DisplayName("Staff recall documents the UltiMail conflict and the scope of the feature switch (#112)")
    void staffRecallOwnershipIsDocumented() throws Exception {
        String recall = read("README.md").split("### Staff recall", 2)[1].split("\n##", 2)[0];
        assertThat(recall).contains("UltiEssentials 3.0.0", "UltiMail 3.0.0", "UltiTools-API 7.8.0",
                "The first module to register wins and the other recall command fails to register",
                "If UltiMail loads first, `/recall` can act on notifications",
                "`/mail recall`", "`features.recall.enabled`", "does not release `/recall`");
        for (String file : new String[]{"README.md", "FEATURES.md", "UAT-CHECKLIST.md"}) {
            String guidance = read(file).lines().filter(line -> line.contains("`/mail recall`")).findFirst().orElseThrow();
            assertThat(guidance).as(file).contains("without registering `/recall`", "`/inbox recall`", "`/callback`");
        }
        String check = read("UAT-CHECKLIST.md").lines()
                .filter(line -> line.startsWith("| ultiessentials.recall.summon.ultimail |")).findFirst().orElseThrow();
        assertThat(check).contains("loadAfter: [UltiMail]", "startup log", "blocked");
        String chinese = recall.lines().filter(line -> line.startsWith("**UltiMail 兼容性")).findFirst().orElse("");
        assertThat(chinese).contains("UltiMail 3.0.0", "`/mail recall`", "不注册独立的 `/recall`",
                "发送通知", "不会释放 `/recall`");
    }

    @Test
    @DisplayName("The scheduled command list is named by its full key, features.scheduled-commands.commands (#42)")
    void scheduledCommandListIsNamedByItsFullKey() throws Exception {
        Pattern bare = Pattern.compile("(?<![.\\w])`scheduled-commands\\.commands`");
        for (String file : new String[]{"FEATURES.md", "UAT-CHECKLIST.md"}) {
            String text = read(file);
            assertThat(text).as("control: %s names the full key", file).contains("`features.scheduled-commands.commands`");
            Matcher matcher = bare.matcher(text);
            assertThat(matcher.find()).as("%s names the list by a key that does not exist", file).isFalse();
        }
    }

    @Test
    @DisplayName("/ban, /banlist and /scoreboard are documented as deliberate takeovers of the vanilla commands, which stay reachable as minecraft:<name> (#61)")
    void vanillaTakeoversAreDocumented() throws Exception {
        String features = read("FEATURES.md");
        String readme = read("README.md");
        String[][] rows = {
            {"| ultiessentials.ban.ban |", "minecraft:ban"},
            {"| ultiessentials.banlist.list |", "minecraft:banlist"},
            {"| ultiessentials.scoreboard.toggle |", "minecraft:scoreboard"},
        };
        for (String[] row : rows) {
            int start = features.indexOf(row[0]);
            assertThat(start).as("control: the row %s exists", row[0]).isNotNegative();
            String line = features.substring(start, features.indexOf('\n', start));
            assertThat(line).as("%s states the takeover", row[0]).contains("deliberately takes over").contains(row[1]);
            assertThat(readme).as("the README names %s", row[1]).contains(row[1]);
        }
    }
}
