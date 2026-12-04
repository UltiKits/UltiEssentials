# UltiEssentials 6.x SQLite fixture

`UltiEssentials.db` was created by the released [UltiEssentials 2.0.0](https://github.com/UltiKits/UltiEssentials/releases/tag/v2.0.0)
with `com.ultikits:UltiTools-API:6.4.0` from Maven Central, on Paper `1.21.11-132`
(build commit `c5eb079`), using Java 21 and the framework's default SQLite store.

| Artifact | SHA-256 |
|---|---|
| UltiEssentials 2.0.0 | `9090b1b4b4ea16892effd91b9f8d0166fbf156fa2d2a23fd8e3fee8facc14015` |
| UltiTools-API 6.4.0 | `90f87035dd08e8173695d0a8ff578e7d1249e3bacb485a2bd4420dc15b10f775` |
| Paper 1.21.11-132 | `5ffef465eeeb5f2a3c23a24419d97c51afd7dbb4923ff42df9a3f58bba1ccfba` |
| `UltiEssentials.db` (36,864 bytes) | `51f6eefa477e5236a779943fcc97e2371f947c244171fd9bcbbcbd34efc248f6` |

To recreate the sample, compile `LegacyEssentialsSampleWriter` and `LegacyEssentialsRows`
against the published 6.4.0 API and Paper 1.21.11 API using Java 21. Package the two classes
and their nested classes in a Bukkit plugin JAR with `paper/legacy-sample-writer-plugin.yml`
as the root `plugin.yml`. Install the writer and 6.4.0 framework in a blank server's `plugins/`
and put the 2.0.0 module in `plugins/UltiTools/plugins/`. Run `createlegacyessentialssample`
from the server console. The writer inserts one synthetic home, warp, inactive ban and
container lock through the old module's data operators, then checks all 43 stored fields.
Stop Paper cleanly and copy `plugins/UltiTools/sqliteDB/UltiEssentials.db`.

`UltiEssentialsServerIT` installs this unchanged database into a blank 7.1.0 server before
the module loads and re-reads the four rows by primary key. It checks both identifiers and
every stored field against the same values used to generate the fixture.
