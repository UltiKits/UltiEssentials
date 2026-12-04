package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.MessageKey;
import com.ultikits.ultitools.text.Text;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Command to manage server whitelist.
 */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(alias = {"wl"}, permission = "ultiessentials.whitelist.manage", description = "essentials.command.whitelist.description")
public class WhitelistCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    public WhitelistCommand(EssentialsConfig config) {
        this.config = config;
    }

    /**
     * The platform's own player-name length limit. {@code @CmdParam("player") OfflinePlayer}
     * would run the platform's offline-player resolution inside the framework's parameter
     * conversion, before either handler body below ever executes -- which is why {@code add}/
     * {@code remove} declare a raw {@code String} instead and resolve it here, after checking it.
     */
    private static final int MAX_PLAYER_NAME_LENGTH = 16;

    @CmdMapping(format = "add <player>")
    public void add(@CmdSender CommandSender sender, @CmdParam("player") String playerName) {
        if (!config.isWhitelistEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        String trimmedName = playerName == null ? null : playerName.trim();
        MessageKey rejection = rejectInvalidPlayerName(trimmedName);
        if (rejection != null) {
            messages.send(sender, rejection);
            return;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(trimmedName);

        if (target == null) {
            messages.send(sender, messages.key("essentials.whitelist.player_not_found"));
            return;
        }

        target.setWhitelisted(true);
        messages.send(sender, messages.key("essentials.whitelist.added"), Arg.string("player", target.getName()));
    }

    @CmdMapping(format = "remove <player>")
    public void remove(@CmdSender CommandSender sender, @CmdParam("player") String playerName) {
        if (!config.isWhitelistEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        // Deliberately not guarded by rejectInvalidPlayerName's length check, and deliberately not
        // resolved via Bukkit.getOfflinePlayer either: that resolver is the platform call
        // UltiEssentials#17 measured throwing IllegalArgumentException for a name over 16
        // characters on a real Paper server. add()'s guard exists to keep such a name away from it
        // before *creating* a whitelist entry -- but a prior fix here removed remove()'s guard on
        // the premise that "remove has no resolution step to protect," while leaving this method
        // still calling that same resolver unconditionally, which reopened the identical crash for
        // remove(). Matching against Bukkit.getWhitelistedPlayers()'s existing entries instead lets
        // an administrator clear a malformed/legacy whitelist.json entry (manual edit, historical
        // offline-mode account, file corruption) of any length or blankness, without ever asking
        // the platform to resolve a name it could crash on.
        OfflinePlayer target = Bukkit.getWhitelistedPlayers().stream()
                .filter(whitelisted -> playerName.equalsIgnoreCase(whitelisted.getName()))
                .findFirst()
                .orElse(null);

        if (target == null) {
            messages.send(sender, messages.key("essentials.whitelist.player_not_found"));
            return;
        }

        target.setWhitelisted(false);
        messages.send(sender, messages.key("essentials.whitelist.removed"), Arg.string("player", target.getName()));
    }

    /**
     * Checks a whitelist name before it reaches the platform's offline-player resolution.
     * Deliberately checked ahead of resolution rather than by intercepting a failure from it
     * afterward: reacting to whichever exception type a platform release happens to throw would
     * bind this module's correctness to that platform detail, and the check itself is two
     * conditions.
     * <p>
     * Expects an already-trimmed argument -- callers must trim incidental leading/trailing
     * whitespace before both this check and the resolution call that follows it, so the two
     * agree on which string they are validating and resolving.
     *
     * @param playerName the argument, already trimmed
     * @return an i18n-ready refusal message if the name is empty, blank, or longer than the
     *         platform allows; {@code null} if the name is fine to resolve
     */
    private MessageKey rejectInvalidPlayerName(String playerName) {
        if (playerName == null || playerName.isEmpty()) {
            return messages.key("essentials.whitelist.name_empty");
        }
        if (playerName.length() > MAX_PLAYER_NAME_LENGTH) {
            return messages.key("essentials.whitelist.name_too_long");
        }
        return null;
    }

    @CmdMapping(format = "list")
    public void list(@CmdSender CommandSender sender) {
        if (!config.isWhitelistEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        Set<OfflinePlayer> whitelisted = Bukkit.getWhitelistedPlayers();
        if (whitelisted.isEmpty()) {
            messages.send(sender, messages.key("essentials.whitelist.empty"));
            return;
        }

        String names = whitelisted.stream()
                .map(OfflinePlayer::getName)
                .collect(Collectors.joining(", "));

        messages.send(sender, messages.key("essentials.whitelist.list"), Arg.number("count", whitelisted.size()), Arg.string("players", String.valueOf(names)));
    }

    @CmdMapping(format = "on")
    public void enable(@CmdSender CommandSender sender) {
        if (!config.isWhitelistEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        Bukkit.setWhitelist(true);
        messages.send(sender, messages.key("essentials.whitelist.enabled"));
    }

    @CmdMapping(format = "off")
    public void disable(@CmdSender CommandSender sender) {
        if (!config.isWhitelistEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        Bukkit.setWhitelist(false);
        messages.send(sender, messages.key("essentials.whitelist.disabled"));
    }

    @CmdMapping(format = "status")
    public void status(@CmdSender CommandSender sender) {
        if (!config.isWhitelistEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        boolean enabled = Bukkit.hasWhitelist();
        int count = Bukkit.getWhitelistedPlayers().size();

        Text state = Text.of(messages.key(enabled ? "essentials.whitelist.state_on" : "essentials.whitelist.state_off"));
        messages.send(sender, messages.key("essentials.whitelist.status"), Arg.text("status", state), Arg.number("count", count));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.whitelist.header"));
        messages.send(sender, messages.key("essentials.help.whitelist.add"));
        messages.send(sender, messages.key("essentials.help.whitelist.remove"));
        messages.send(sender, messages.key("essentials.help.whitelist.list"));
        messages.send(sender, messages.key("essentials.help.whitelist.toggle"));
        messages.send(sender, messages.key("essentials.help.whitelist.status"));
    }
}
