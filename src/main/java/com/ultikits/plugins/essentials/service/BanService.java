package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.Service;
import com.ultikits.ultitools.interfaces.DataOperator;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import org.jetbrains.annotations.Nullable;
import com.ultikits.ultitools.annotations.PostConstruct;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

/**
 * Service for managing player bans.
 * <p>
 * 管理玩家封禁的服务。
 * <p>
 * Note: Login ban checks are handled by {@link com.ultikits.plugins.essentials.listener.BanListener}
 *
 * @author wisdomme
 * @version 1.1.0
 */
@Slf4j
@Service
public class BanService {

    static final Pattern IPV4_LITERAL = Pattern.compile(
            "(?:25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])"
                    + "(?:\\.(?:25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])){3}");

    @Autowired
    private UltiToolsPlugin plugin;

    @Autowired
    private Messages messages;

    @Autowired
    private EssentialsConfig config;

    private DataOperator<BanData> banOperator;

    /**
     * Initializes the service with the data operator.
     * Automatically called by the IoC container after construction.
     */
    @PostConstruct
    public void init() {
        this.banOperator = plugin.getDataOperator(BanData.class);
    }
    
    /**
     * Bans a player permanently.
     *
     * @param targetUuid  the UUID of the player to ban
     * @param targetName  the name of the player
     * @param reason      the ban reason
     * @param operatorUuid UUID of the operator (null for console)
     * @param operatorName name of the operator
     * @return result of the ban operation
     */
    public BanResult banPlayer(UUID targetUuid, String targetName, String reason, 
                               @Nullable UUID operatorUuid, String operatorName) {
        return banPlayer(targetUuid, targetName, reason, operatorUuid, operatorName, -1, null);
    }
    
    /**
     * Bans a player temporarily.
     *
     * @param targetUuid  the UUID of the player to ban
     * @param targetName  the name of the player
     * @param reason      the ban reason
     * @param operatorUuid UUID of the operator (null for console)
     * @param operatorName name of the operator
     * @param duration    ban duration in milliseconds (-1 for permanent)
     * @param ipAddress   IP address to ban (optional)
     * @return result of the ban operation
     */
    public BanResult banPlayer(UUID targetUuid, String targetName, String reason,
                               @Nullable UUID operatorUuid, String operatorName,
                               long duration, @Nullable String ipAddress) {
        if (!config.isBanEnabled()) {
            return BanResult.DISABLED;
        }
        
        // Check if already banned
        BanData existingBan = getActiveBan(targetUuid);
        if (existingBan != null) {
            return BanResult.ALREADY_BANNED;
        }
        
        long now = System.currentTimeMillis();
        long expireTime;
        try {
            expireTime = expirationTime(now, duration);
        } catch (ArithmeticException overflow) {
            return BanResult.INVALID_DURATION;
        }
        
        BanData ban = BanData.builder()
            .uuid(UUID.randomUUID())
            .playerUuid(targetUuid.toString())
            .playerName(targetName)
            .reason(reason != null ? reason : MessageText.fallback(messages, "essentials.ban.no_reason"))
            .bannedBy(operatorUuid != null ? operatorUuid.toString() : null)
            .bannedByName(operatorName)
            .banTime(now)
            .expireTime(expireTime)
            .active(true)
            .ipAddress(ipAddress)
            .build();
        
        banOperator.insert(ban);
        
        // Kick the player if online
        Player target = Bukkit.getPlayer(targetUuid);
        if (target != null) {
            target.kick(formatKickMessage(ban, target));
        }
        
        return BanResult.SUCCESS;
    }
    
    static long expirationTime(long now, long duration) {
        return duration == -1 ? -1 : Math.addExact(now, duration);
    }

    /**
     * Validates a numeric address without hostname resolution and returns the same canonical text
     * used by the login event. Hostnames, ports, CIDR and scope identifiers are not accepted.
     *
     * @param address IPv4 or IPv6 literal
     * @return canonical address, or null for invalid input
     */
    @Nullable
    public static String normalizeIpAddress(String address) {
        if (address == null || address.isEmpty()) {
            return null;
        }
        if (address.indexOf(':') >= 0) {
            if (!address.matches("[0-9a-fA-F:.]+")) {
                return null;
            }
        } else {
            if (!IPV4_LITERAL.matcher(address).matches()) {
                return null;
            }
        }
        try {
            // IPv4 octets are bounded above; IPv6 input contains ':' and cannot be a hostname.
            return java.net.InetAddress.getByName(address).getHostAddress();
        } catch (java.net.UnknownHostException e) {
            return null;
        }
    }

    /**
     * Creates a permanent IP-only ban. No player UUID is invented or banned. The insert is
     * confirmed before kicking all connected players sharing the address or reporting success.
     *
     * @param address numeric address to ban
     * @param reason reason, or null for the localized default
     * @param operatorUuid issuer UUID, or null for console
     * @param operatorName issuer display name
     * @return creation outcome
     */
    public IpBanResult banIp(String address, @Nullable String reason, @Nullable UUID operatorUuid,
                             String operatorName) {
        String ip = normalizeIpAddress(address);
        if (ip == null) {
            return IpBanResult.INVALID_ADDRESS;
        }
        if (!config.isBanEnabled()) {
            return IpBanResult.DISABLED;
        }
        if (getActiveIpBan(ip) != null) {
            return IpBanResult.ALREADY_BANNED;
        }
        BanData ban = BanData.builder().uuid(UUID.randomUUID()).playerName(ip)
                .reason(reason != null ? reason : MessageText.fallback(messages, "essentials.ban.no_reason"))
                .bannedBy(operatorUuid != null ? operatorUuid.toString() : null)
                .bannedByName(operatorName).banTime(System.currentTimeMillis()).expireTime(-1)
                .active(true).ipAddress(ip).build();
        banOperator.insert(ban);
        if (getActiveIpBan(ip) == null) {
            return IpBanResult.FAILED;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            java.net.InetSocketAddress socket = player.getAddress();
            if (socket != null && socket.getAddress() != null
                    && ip.equals(socket.getAddress().getHostAddress())) {
                player.kick(formatKickMessage(ban, player));
            }
        }
        return IpBanResult.SUCCESS;
    }

    /**
     * Deactivates every active record for this address and confirms that none remains. Legacy
     * records carrying both a player UUID and an IP are deactivated as a whole, as on name unban.
     * This remains available with ban enforcement disabled and never changes the vanilla list.
     *
     * @param address numeric IP literal
     * @return verified deactivation outcome
     * @throws IllegalArgumentException if the address is not a numeric IP literal
     */
    public UnbanResult unbanIp(String address) {
        String ip = normalizeIpAddress(address);
        if (ip == null) {
            throw new IllegalArgumentException("A numeric IP address is required");
        }
        return deactivateActiveBans("ip_address", ip, "IP '" + ip + "'");
    }

    /** Checks the independent vanilla IP list without changing it. */
    @SuppressWarnings("deprecation")
    public boolean isIpBannedInServerBanList(String address) {
        return Bukkit.getBanList(BanList.Type.IP).isBanned(address);
    }

    /** IP creation outcomes, separate from the existing player-ban API. */
    public enum IpBanResult {
        SUCCESS, ALREADY_BANNED, DISABLED, INVALID_ADDRESS, FAILED
    }

    /**
     * Unbans a player by name, reporting success only once no active ban record remains for that
     * name.
     * <p>
     * The confirmation is a re-query, not the update call returning: {@code update(T)} returns
     * {@code void} and the framework discards the affected-row count, so an update that matched no
     * row is indistinguishable from one that cleared the flag. That is what let {@code /unban}
     * report an unban -- and broadcast it to everyone online -- while the record's {@code active}
     * column stayed set and the target was still rejected at login by this module's own ban message
     * (UltiKits/UltiEssentials#35).
     *
     * @param playerName the name of the player
     * @return what happened: the ban was lifted, there was none, or one survived
     */
    public UnbanResult unbanPlayerByName(String playerName) {
        String subject = "player name '" + playerName + "'";
        if (normalizeIpAddress(playerName) != null) {
            // Preserve the existing exact address path for IP-only records.
            return deactivateActiveBans("player_name", playerName, subject);
        }
        // Compare in Java so storage collation cannot hide a case variant or a second identity.
        List<BanData> matches = activeBansMatching("active", true).stream()
            .filter(ban -> ban.getPlayerUuid() != null && playerName.equalsIgnoreCase(ban.getPlayerName()))
            .toList();
        if (matches.isEmpty()) {
            return UnbanResult.NOT_BANNED;
        }
        String uuid = matches.getFirst().getPlayerUuid();
        if (matches.stream().anyMatch(ban -> !uuid.equals(ban.getPlayerUuid()))) {
            return UnbanResult.AMBIGUOUS;
        }
        return deactivateActiveBans(matches, "player_uuid", uuid, subject);
    }
    
    /**
     * Checks whether a player is currently banned in the server's own ban list, independent of
     * this plugin's own ban records.
     * <p>
     * {@link #banPlayer} never writes to the server's own ban list -- a ban created through this
     * plugin's own commands lives only in {@link #banOperator}. That means a name for which
     * {@link #unbanPlayerByName} returns {@code false} is not necessarily unbanned everywhere: it
     * may still be banned through the server's own list (for example, a vanilla {@code /ban}).
     * Callers use this method to tell "not banned by this plugin" apart from "not banned
     * anywhere" when reporting an unban outcome, rather than reporting the two as the same thing.
     *
     * @param playerName the player name to check
     * @return true if the server's own ban list currently bans this name
     */
    // BanList.Type.NAME and isBanned(String) are deprecated, but the non-deprecated
    // isBanned(PlayerProfile) route is worse for this exact use case, not merely differently
    // spelled: disassembling CraftProfileBanList (paper-1.21.4) shows isBanned(PlayerProfile)
    // keys the lookup by profile.getId() (UserBanList.getKeyForUser), and
    // Bukkit.createProfile(name) substitutes the all-zero NIL_UUID for any name that is not the
    // currently-connected player -- so it would silently return false for every offline banned
    // player, which is what /unban checks against. isBanned(String) instead resolves via the
    // server's GameProfileCache and null-checks before ever reaching that keyed lookup. Separately
    // verified that BanList.Type.NAME and .PROFILE both construct the identical
    // CraftProfileBanList backed by vanilla's UserBanList, so this is not a disused/separate ban
    // list either way -- kept deliberately, not out of inertia.
    @SuppressWarnings("deprecation")
    public boolean isBannedInServerBanList(String playerName) {
        return Bukkit.getBanList(BanList.Type.NAME).isBanned(playerName);
    }

    /**
     * Deactivates every active ban record matching one column value, then confirms by re-query that
     * none is left active before reporting success.
     * <p>
     * The unban paths once held three copies of this body, so a fix applied to one of them would
     * have left the others reporting success on an unchanged store. Both the name command and
     * the IP command reuse this confirmation (UltiKits/UltiEssentials#63). A failed update on a single
     * record is logged and the remaining records are still attempted: the re-query, not the
     * individual call, decides the outcome.
     *
     * @param column  the {@code @Column} name to match on
     * @param value   the value to match
     * @param subject how to name the unban's subject in a diagnostic
     * @return what happened: the ban was lifted, there was none, or one survived
     */
    private UnbanResult deactivateActiveBans(String column, String value, String subject) {
        return deactivateActiveBans(activeBansMatching(column, value), column, value, subject);
    }

    private UnbanResult deactivateActiveBans(List<BanData> activeBans, String column, String value, String subject) {
        if (activeBans.isEmpty()) {
            return UnbanResult.NOT_BANNED;
        }

        for (BanData ban : activeBans) {
            ban.setActive(false);
            try {
                banOperator.update(ban);
            } catch (IllegalAccessException e) {
                log.error(MessageText.fallback(messages, "essentials.log.ban_update_failed"), e);
            }
        }

        List<BanData> stillActive = activeBansMatching(column, value);
        if (!stillActive.isEmpty()) {
            log.error(MessageText.fallback(messages, "essentials.log.unban_still_active", Arg.string("subject", String.valueOf(subject)), Arg.number("remaining", stillActive.size()), Arg.number("attempted", activeBans.size())));
            return UnbanResult.FAILED;
        }
        return UnbanResult.REMOVED;
    }

    private List<BanData> activeBansMatching(String column, Object value) {
        return banOperator.query()
            .where(column).eq(value)
            .list()
            .stream()
            .filter(b -> b.isActive() && !b.hasExpired())
            .collect(Collectors.toList());
    }
    
    /**
     * Gets the active ban for a player.
     */
    @Nullable
    public BanData getActiveBan(UUID playerUuid) {
        List<BanData> bans = banOperator.query()
            .where("player_uuid").eq(playerUuid.toString())
            .list();

        return bans.stream()
            .filter(b -> b.isActive() && !b.hasExpired())
            .findFirst()
            .orElse(null);
    }
    
    /**
     * Gets active IP ban.
     */
    @Nullable
    public BanData getActiveIpBan(String ipAddress) {
        if (ipAddress == null || ipAddress.isEmpty()) {
            return null;
        }

        List<BanData> bans = banOperator.query()
            .where("ip_address").eq(ipAddress)
            .list();

        return bans.stream()
            .filter(b -> b.isActive() && !b.hasExpired())
            .findFirst()
            .orElse(null);
    }
    
    /**
     * Gets all active bans.
     */
    public List<BanData> getActiveBans() {
        return banOperator.getAll().stream()
            .filter(b -> b.isActive() && !b.hasExpired())
            .collect(Collectors.toList());
    }
    
    /**
     * Gets ban history for a player.
     */
    public List<BanData> getBanHistory(UUID playerUuid) {
        return banOperator.query()
            .where("player_uuid").eq(playerUuid.toString())
            .list();
    }
    
    public Component formatKickMessage(BanData ban, Audience recipient) {
        Component duration = ban.isPermanent()
                ? messages.render(messages.key("essentials.ban.kick.permanent"), recipient)
                : messages.render(messages.key("essentials.ban.kick.remaining"), recipient,
                        Arg.component("duration", formatDuration(ban.getRemainingTime(), recipient)));
        return Component.text()
                .append(messages.render(messages.key("essentials.ban.kick.title"), recipient))
                .append(Component.newline(), Component.newline())
                .append(messages.render(messages.key("essentials.ban.kick.reason"), recipient,
                        Arg.string("reason", String.valueOf(ban.getReason()))))
                .append(Component.newline())
                .append(messages.render(messages.key("essentials.ban.kick.operator"), recipient,
                        Arg.string("operator", String.valueOf(ban.getBannedByName()))))
                .append(Component.newline(), duration, Component.newline(), Component.newline())
                .append(messages.render(messages.key("essentials.ban.kick.appeal"), recipient))
                .build();
    }
    
    /**
     * Formats a duration in the recipient's language.
     */
    public Component formatDuration(long millis, Audience recipient) {
        if (millis <= 0) {
            return messages.render(messages.key("essentials.duration.expired"), recipient);
        }
        
        long days = TimeUnit.MILLISECONDS.toDays(millis);
        long hours = TimeUnit.MILLISECONDS.toHours(millis) % 24;
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;
        long seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60;
        
        List<Component> parts = new ArrayList<>(4);
        appendDuration(parts, recipient, "days", days, days > 0);
        appendDuration(parts, recipient, "hours", hours, hours > 0);
        appendDuration(parts, recipient, "minutes", minutes, minutes > 0);
        appendDuration(parts, recipient, "seconds", seconds, seconds > 0 || parts.isEmpty());
        return Component.join(net.kyori.adventure.text.JoinConfiguration.separator(Component.space()), parts);
    }

    private void appendDuration(List<Component> parts, Audience recipient, String unit, long value, boolean include) {
        if (include) {
            parts.add(messages.render(messages.key("essentials.duration." + unit), recipient, Arg.number(unit, value)));
        }
    }
    
    /**
     * Parses duration string like "1d", "2h", "30m", "1d12h30m".
     * 
     * @param durationStr duration string
     * @return duration in milliseconds, or -1 if invalid
     */
    public static long parseDuration(String durationStr) {
        if (durationStr == null || durationStr.isEmpty()) {
            return -1;
        }
        
        long total = 0;
        StringBuilder number = new StringBuilder();
        
        for (char c : durationStr.toLowerCase().toCharArray()) {
            if (Character.isDigit(c)) {
                number.append(c);
            } else {
                if (number.length() == 0) {
                    return -1;
                }
                long value;
                try {
                    value = Long.parseLong(number.toString());
                } catch (NumberFormatException overflow) {
                    return -1;
                }
                number.setLength(0);

                long unitMillis = switch (c) {
                    case 'd' -> TimeUnit.DAYS.toMillis(1);
                    case 'h' -> TimeUnit.HOURS.toMillis(1);
                    case 'm' -> TimeUnit.MINUTES.toMillis(1);
                    case 's' -> TimeUnit.SECONDS.toMillis(1);
                    case 'w' -> TimeUnit.DAYS.toMillis(7);
                    default -> 0;
                };
                if (unitMillis == 0 || value > (Long.MAX_VALUE - total) / unitMillis) {
                    return -1;
                }
                total += value * unitMillis;
            }
        }
        
        return number.isEmpty() && total > 0 ? total : -1;
    }
    
    public enum BanResult {
        SUCCESS,
        ALREADY_BANNED,
        DISABLED,
        INVALID_DURATION
    }

    /**
     * What an unban did, so the caller can tell a name that was never banned from one whose ban
     * record is still in force.
     * <p>
     * Reporting "not banned" for a ban that survived
     * tells the operator to stop looking while {@code /banlist} still lists the player and the
     * player is still rejected at login -- the same harm the false success had.
     */
    public enum UnbanResult {
        REMOVED,
        NOT_BANNED,
        FAILED,
        AMBIGUOUS
    }
}
