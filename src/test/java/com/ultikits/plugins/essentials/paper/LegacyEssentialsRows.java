package com.ultikits.plugins.essentials.paper;

import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.abstracts.data.BaseDataEntity;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

final class LegacyEssentialsRows {
    private static final String PLAYER = "bb530cba-9f0d-438c-a256-dd6760dfb151";
    private static final String STAFF = "d6ef5a8f-20cc-4fd5-9f68-51814b478afa";
    private static final long CREATED = 1_700_000_000_123L;

    private static final List<Row> ROWS = List.of(
            new Row("HomeData", "8a304a7f-a2c9-4acd-a578-12ab1eb39c01", Map.ofEntries(
                    Map.entry("getPlayerUuid", PLAYER), Map.entry("getName", "海边的家"),
                    Map.entry("getWorld", "world"), Map.entry("getX", -125.25),
                    Map.entry("getY", 71.5), Map.entry("getZ", 44.625),
                    Map.entry("getYaw", -17.25F), Map.entry("getPitch", 12.75F),
                    Map.entry("getCreatedAt", CREATED))),
            new Row("WarpData", "8a304a7f-a2c9-4acd-a578-12ab1eb39c02", Map.ofEntries(
                    Map.entry("getName", "Old_Warp"), Map.entry("getWorld", "world_nether"),
                    Map.entry("getX", 12.25), Map.entry("getY", 83.5), Map.entry("getZ", -901.125),
                    Map.entry("getYaw", 147.5F), Map.entry("getPitch", -26.25F),
                    Map.entry("getPermission", "example.warp.legacy"), Map.entry("getCreatedBy", STAFF),
                    Map.entry("getCreatedAt", CREATED + 1))),
            new Row("BanData", "8a304a7f-a2c9-4acd-a578-12ab1eb39c03", Map.ofEntries(
                    Map.entry("getPlayerUuid", PLAYER), Map.entry("getPlayerName", "LegacyPlayer"),
                    Map.entry("getReason", "旧记录: moderation note"), Map.entry("getBannedBy", STAFF),
                    Map.entry("getBannedByName", "FixtureStaff"), Map.entry("getBanTime", CREATED + 2),
                    Map.entry("getExpireTime", CREATED + 90_000), Map.entry("isActive", false),
                    Map.entry("getIpAddress", "192.0.2.30"))),
            new Row("ChestLockData", "8a304a7f-a2c9-4acd-a578-12ab1eb39c04", Map.of(
                    "getWorld", "world", "getX", -19, "getY", 65, "getZ", 42,
                    "getOwnerUuid", PLAYER, "getOwnerName", "LegacyPlayer", "getCreatedAt", CREATED + 3)));

    private LegacyEssentialsRows() {
    }

    static int write(UltiToolsPlugin module) throws ReflectiveOperationException {
        for (Row row : ROWS) {
            write(module, row.entityClass(module), row);
        }
        return ROWS.size();
    }

    private static <T extends BaseDataEntity<String>> void write(UltiToolsPlugin module, Class<T> type, Row row)
            throws ReflectiveOperationException {
        var store = module.getDataOperator(type);
        check(type.getSimpleName() + " is empty before writing", true, store.getAll().isEmpty());
        T entity = type.getConstructor().newInstance();
        entity.setId(row.id());
        for (var field : row.values().entrySet()) {
            String getter = field.getKey();
            String setter = "set" + getter.substring(getter.startsWith("is") ? 2 : 3);
            type.getMethod(setter, type.getMethod(getter).getReturnType()).invoke(entity, field.getValue());
        }
        store.insert(entity);
    }

    static int verify(UltiToolsPlugin module) throws ReflectiveOperationException {
        int fields = 0;
        for (Row row : ROWS) {
            Class<? extends BaseDataEntity<String>> type = row.entityClass(module);
            var store = module.getDataOperator(type);
            check(row.type() + " row count", 1, store.getAll().size());
            var stored = store.getById(row.id());
            if (stored == null) {
                throw new AssertionError(row.type() + " could not be loaded by its stored primary key " + row.id());
            }
            check(row.type() + ".id", row.id(), type.getMethod("getPersistedId").invoke(stored));
            check(row.type() + ".uuid", UUID.fromString(row.id()), type.getMethod("getUuid").invoke(stored));
            fields += 2;
            for (var field : row.values().entrySet()) {
                check(row.type() + "." + field.getKey(), field.getValue(), type.getMethod(field.getKey()).invoke(stored));
                fields++;
            }
        }
        return fields;
    }

    private static void check(String property, Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(property + ": expected " + expected + ", got " + actual);
        }
    }

    private record Row(String type, String id, Map<String, Object> values) {
        @SuppressWarnings("unchecked")
        Class<? extends BaseDataEntity<String>> entityClass(UltiToolsPlugin module) throws ClassNotFoundException {
            return (Class<? extends BaseDataEntity<String>>) module.getClass().getClassLoader()
                    .loadClass("com.ultikits.plugins.essentials.entity." + type).asSubclass(BaseDataEntity.class);
        }
    }
}
