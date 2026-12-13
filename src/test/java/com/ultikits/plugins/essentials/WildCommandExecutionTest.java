package com.ultikits.plugins.essentials;

import com.ultikits.plugins.essentials.utils.CancelTeleports;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.ChunkMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.wild.min-range", value = "100"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.wild.max-range", value = "200")
})
class WildCommandExecutionTest {
    @Autowired
    private UltiEssentials module;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;

    private final List<PlayerMock> players = new ArrayList<>();
    private ServerMock server;
    private DeferredWorld world;
    private TestTime time;

    @BeforeEach
    void prepareWorld(ServerMock server) {
        this.server = server;
        time = new TestTime(server);
        world = new DeferredWorld();
        world.setName("wild_search_" + server.getWorlds().size());
        server.addWorld(world);
    }

    @AfterEach
    void disconnectPlayers() {
        config.setWildEnabled(true);
        config.setWildMinRange(100);
        config.setWildMaxRange(200);
        players.stream().filter(PlayerMock::isOnline).forEach(PlayerMock::disconnect);
    }

    @Test
    void rejectsOutsideCandidatesBeforeLoadingChunks() {
        PlayerMock player = player("Border");
        world.getWorldBorder().setSize(20);

        start(player);

        assertThat(world.loads).isEmpty();
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.wild.no_safe_location"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsBlockCentersBeyondAFractionalBorder(boolean shrinkDuringLoad) throws Exception {
        PlayerMock player = player("Fractional");
        // Force the same candidate block (100, 0) for every angle and retry.
        config.setWildMinRange(0);
        config.setWildMaxRange(1);
        Location origin = new Location(world, 100.125, 64, 0.5);
        player.setLocation(origin);
        var border = world.getWorldBorder();
        border.setCenter(0, 0);
        border.setSize(shrinkDuringLoad ? 6000 : 200.5);

        start(player);
        if (shrinkDuringLoad) {
            assertThat(world.loads).hasSize(1);
            border.setSize(200.5);
            completeOffThread(0);
            time.advanceTicks(1);
        }

        // The east edge at 100.25 includes block X=100 but excludes X=100.5.
        assertThat(world.loads).hasSize(shrinkDuringLoad ? 1 : 0);
        assertThat(player.getLocation()).isEqualTo(origin);
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.wild.no_safe_location"));
    }

    @Test
    void rechecksTheBorderAfterLoadingTheChunk() throws Exception {
        PlayerMock player = player("Shrinking");
        Location origin = player.getLocation();
        start(player);
        world.getWorldBorder().setSize(20);
        completeOffThread(0);
        time.advanceTicks(1);

        assertThat(player.getLocation()).isEqualTo(origin);
        assertThat(world.loads).hasSize(1);
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.wild.no_safe_location"));
    }

    @Test
    void waitsForTheAsyncChunkThenChecksAndTeleportsOnThePrimaryThread() throws Exception {
        PlayerMock player = player("Explorer");
        Location origin = player.getLocation();
        start(player);

        assertThat(world.requestThreads).containsExactly(true);
        assertThat(world.synchronousChunks).isZero();
        assertThat(world.blockReads).isZero();
        assertThat(world.heightReads).isEmpty();
        completeOffThread(0);
        assertThat(world.heightReads).isEmpty();
        assertThat(player.getLocation()).isEqualTo(origin);

        time.advanceTicks(1);

        assertThat(world.heightReads).containsExactly(true);
        assertLanded(player, origin);
    }

    @Test
    void twoSearchesStartingOnTheSameTickTeleportSeriallyOnThePrimaryThread() throws Exception {
        PlayerMock alice = player("Alice");
        PlayerMock bob = player("Bob");
        Location aliceOrigin = alice.getLocation();
        Location bobOrigin = bob.getLocation();
        var teleports = new ArrayList<String>();
        Listener observer = new Listener() {
            @EventHandler
            public void onTeleport(PlayerTeleportEvent event) {
                assertThat(Bukkit.isPrimaryThread()).isTrue();
                teleports.add(event.getPlayer().getName());
            }
        };
        server.getPluginManager().registerEvents(observer, server.getPluginManager().getPlugin("UltiTools"));
        try {
            start(alice);
            start(bob);
            assertThat(world.requestThreads).containsExactly(true, true);
            completeOffThread(0);
            completeOffThread(1);
            assertThat(teleports).isEmpty();

            time.advanceTicks(1);

            assertThat(world.heightReads).containsExactly(true, true);
            assertThat(teleports).containsExactlyInAnyOrder("Alice", "Bob");
            assertLanded(alice, aliceOrigin);
            assertLanded(bob, bobOrigin);
        } finally {
            HandlerList.unregisterAll(observer);
        }
    }

    @Test
    void cooldownRefusesASecondSearchAndThePlayerStaysAtTheFirstLandingPosition() throws Exception {
        PlayerMock player = player("Cooldown");
        Location origin = player.getLocation();
        start(player);
        completeOffThread(0);
        time.advanceTicks(1);
        assertLanded(player, origin);
        Location landing = player.getLocation();

        assertThat(player.performCommand("wild")).isTrue();

        assertThat(player.nextMessage()).matches("§cFrequent operations, please try again in (60|59|58) seconds");
        assertThat(world.loads).hasSize(1);
        assertThat(player.getLocation()).isEqualTo(landing);
    }

    @ParameterizedTest
    @CsvSource({"STONE, AIR, GRASS_BLOCK", "AIR, STONE, GRASS_BLOCK", "AIR, AIR, AIR",
            "AIR, AIR, LAVA", "AIR, AIR, WATER"})
    void tenUnsafeChunksAreLoadedInSequenceBeforeReportingFailure(Material feet, Material head, Material ground)
            throws Exception {
        PlayerMock player = player("Unsafe");
        Location origin = player.getLocation();
        world.unsafe = new UnsafeColumn(feet, head, ground);
        start(player);
        for (int attempt = 0; attempt < 10; attempt++) {
            assertThat(world.loads).hasSize(attempt + 1);
            completeOffThread(attempt);
            time.advanceTicks(1);
        }

        assertThat(world.loads).hasSize(10);
        assertThat(world.heightReads).hasSize(10).containsOnly(true);
        assertThat(player.getLocation()).isEqualTo(origin);
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.wild.no_safe_location"));
    }

    @ParameterizedTest
    @EnumSource(value = Material.class, names = {"MAGMA_BLOCK", "CAMPFIRE", "SOUL_CAMPFIRE", "OAK_FENCE_GATE"})
    void netherSkipsTheRoofAndUnsafeLedges(Material ledge) throws Exception {
        world.ledge = ledge;
        PlayerMock player = player("Explorer");
        world.setEnvironment(World.Environment.NETHER);
        start(player);
        completeOffThread(0);
        time.advanceTicks(1);

        assertThat(player.getLocation().getBlockY()).isEqualTo(71);
        assertThat(world.loads).hasSize(1);
    }

    @Test
    void netherWithoutClearanceRefusesAfterTenAttempts() throws Exception {
        PlayerMock player = player("Explorer");
        Location origin = player.getLocation();
        world.setEnvironment(World.Environment.NETHER);
        world.sealed = true;
        start(player);
        for (int attempt = 0; attempt < 10; attempt++) {
            completeOffThread(attempt);
            time.advanceTicks(1);
            assertThat(player.getLocation()).isEqualTo(origin);
        }

        assertThat(world.loads).hasSize(10);
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.wild.no_safe_location"));
    }

    @Test
    void disabledFeatureDoesNotStartAChunkLoad() {
        PlayerMock explorer = player("Disabled");
        Location origin = explorer.getLocation();
        config.setWildEnabled(false);

        assertThat(explorer.performCommand("wild")).isTrue();

        new MessageAssertions(messages).assertMessage(explorer, messages.key("essentials.error.feature_disabled"));
        assertThat(world.loads).isEmpty();
        assertThat(explorer.getLocation()).isEqualTo(origin);
    }

    @Test
    void anEmptyRangeReportsTheConfigurationErrorWithoutStartingAChunkLoad() {
        PlayerMock explorer = player("InvalidRange");
        Location origin = explorer.getLocation();
        config.setWildMaxRange(config.getWildMinRange());

        assertThat(explorer.performCommand("rtp")).isTrue();

        new MessageAssertions(messages).assertMessage(explorer, messages.key("essentials.wild.misconfigured"));
        assertThat(world.loads).isEmpty();
        assertThat(explorer.getLocation()).isEqualTo(origin);
    }

    @Test
    void helpExplainsWhatWildDoes() {
        PlayerMock explorer = player("WildHelp");

        assertThat(explorer.performCommand("wild help")).isTrue();

        new MessageAssertions(messages).assertMessage(explorer, messages.key("essentials.help.wild"));
    }

    @Test
    void aPlayerLeavingDuringTheLoadIsNeitherTeleportedNorSearchedAgain() throws Exception {
        PlayerMock player = player("Leaving");
        Location origin = player.getLocation();
        start(player);
        assertThat(player.disconnect()).isTrue();

        completeOffThread(0);
        time.advanceTicks(2);

        assertThat(player.getLocation()).isEqualTo(origin);
        assertThat(world.loads).hasSize(1);
        assertThat(world.heightReads).isEmpty();
        assertThat(player.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void moduleShutdownInvalidatesPendingAndQueuedSearches(boolean completeBeforeShutdown) throws Exception {
        PlayerMock player = player("Shutdown");
        Location origin = player.getLocation();
        start(player);
        if (completeBeforeShutdown) {
            completeOffThread(0);
            assertThat(world.heightReads).isEmpty();
        }

        module.onUnregister();
        try {
            if (!completeBeforeShutdown) {
                completeOffThread(0);
            }
            time.advanceTicks(2);

            assertThat(player.getLocation()).isEqualTo(origin);
            assertThat(world.loads).hasSize(1);
            assertThat(world.heightReads).isEmpty();
            assertThat(player.nextComponentMessage()).isNull();
        } finally {
            assertThat(module.reloadWithReport().isPartial()).isFalse();
        }

        PlayerMock fresh = player("AfterReload");
        Location freshOrigin = fresh.getLocation();
        start(fresh);
        completeOffThread(1);
        time.advanceTicks(1);
        assertLanded(fresh, freshOrigin);
    }

    private PlayerMock player(String name) {
        PlayerMock player = server.addPlayer(name);
        players.add(player);
        player.setLocale(Locale.ENGLISH);
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.wild", true);
        assertThat(player.teleport(new Location(world, 0.5, 64, 0.5))).isTrue();
        while (player.nextComponentMessage() != null) {
        }
        world.synchronousChunks = 0;
        world.blockReads = 0;
        return player;
    }

    private void start(PlayerMock player) {
        assertThat(player.performCommand("wild")).isTrue();
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.wild.searching"));
    }

    private void completeOffThread(int index) throws Exception {
        var load = world.loads.get(index);
        Chunk chunk = world.getChunkAt(load.x(), load.z());
        CompletableFuture.runAsync(() -> {
            assertThat(Bukkit.isPrimaryThread()).isFalse();
            assertThat(load.completion().complete(chunk)).isTrue();
        }).get(5, TimeUnit.SECONDS);
    }

    private void assertLanded(PlayerMock player, Location origin) {
        Location location = player.getLocation();
        assertThat(location.getWorld()).isSameAs(world);
        double radius = Math.hypot(location.getX() - origin.getX(), location.getZ() - origin.getZ());
        assertThat(radius).isBetween(97.0, 202.0);
        assertThat(location.getBlockY()).isEqualTo(world.getHighestBlockYAt(location.getBlockX(), location.getBlockZ()) + 1);
        assertThat(location.getX()).isEqualTo(location.getBlockX() + 0.5);
        assertThat(location.getZ()).isEqualTo(location.getBlockZ() + 0.5);
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.wild.success"),
                Arg.number("x", location.getBlockX()), Arg.number("y", location.getBlockY()),
                Arg.number("z", location.getBlockZ()));
    }

    private record Load(int x, int z, CompletableFuture<Chunk> completion) {
    }

    private record UnsafeColumn(Material feet, Material head, Material ground) {
    }

    private static class DeferredWorld extends WorldMock {
        private final List<Boolean> requestThreads = new ArrayList<>();
        private final List<Boolean> heightReads = new ArrayList<>();
        private final List<Load> loads = new ArrayList<>();
        private int synchronousChunks;
        private int blockReads;
        private UnsafeColumn unsafe;
        private boolean sealed;
        private Material ledge = Material.MAGMA_BLOCK;

        // MockBukkit does not implement face support. Campfires and open gates lack a full top face.
        private BlockMock floor(Material type, boolean fullTop) {
            BlockMock block = mock(BlockMock.class);
            BlockData data = mock(BlockData.class);
            when(block.getType()).thenReturn(type);
            when(block.getBlockData()).thenReturn(data);
            when(data.isFaceSturdy(BlockFace.UP, BlockSupport.FULL)).thenReturn(fullTop);
            return block;
        }

        DeferredWorld() {
            super(Material.GRASS_BLOCK, 256, 4);
        }

        @Override
        public int getLogicalHeight() {
            return hasCeiling() ? 128 : super.getLogicalHeight();
        }

        @Override
        public CompletableFuture<Chunk> getChunkAtAsync(int chunkX, int chunkZ, boolean generate, boolean urgent) {
            var completion = new CompletableFuture<Chunk>();
            requestThreads.add(Bukkit.isPrimaryThread());
            loads.add(new Load(chunkX, chunkZ, completion));
            return completion;
        }

        @Override
        public ChunkMock getChunkAt(int chunkX, int chunkZ) {
            synchronousChunks++;
            return super.getChunkAt(chunkX, chunkZ);
        }

        @Override
        public BlockMock getBlockAt(int blockX, int blockY, int blockZ) {
            blockReads++;
            BlockMock block = super.getBlockAt(blockX, blockY, blockZ);
            if (hasCeiling()) {
                if (blockY == 80) {
                    return floor(ledge, ledge == Material.MAGMA_BLOCK);
                }
                if (blockY == 70 && !sealed) {
                    return floor(Material.NETHERRACK, true);
                }
                block.setType(switch (blockY) {
                    case 127 -> Material.BEDROCK;
                    case 100, 98, 90 -> Material.NETHERRACK;
                    case 101, 92 -> Material.LAVA;
                    default -> blockY <= 70 || (sealed && blockY < 80) ? Material.NETHERRACK : Material.AIR;
                });
            }
            return block;
        }

        @Override
        public int getHighestBlockYAt(int blockX, int blockZ) {
            heightReads.add(Bukkit.isPrimaryThread());
            if (hasCeiling()) {
                return 127;
            }
            if (unsafe == null) {
                return super.getHighestBlockYAt(blockX, blockZ);
            }
            int floor = getMaxHeight() - 4;
            super.getBlockAt(blockX, floor, blockZ).setType(unsafe.ground());
            super.getBlockAt(blockX, floor + 1, blockZ).setType(unsafe.feet());
            super.getBlockAt(blockX, floor + 2, blockZ).setType(unsafe.head());
            return floor;
        }
    }

    @Test
    void rejectedWildReportsFailureWithoutRetrying() throws Exception {
        PlayerMock player = player("Rejected");
        start(player);
        try (var ignored = new CancelTeleports()) {
            completeOffThread(0);
            time.advanceTicks(1);
        }
        assertThat(world.loads).hasSize(1);
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.teleport.failed"));
    }
}
