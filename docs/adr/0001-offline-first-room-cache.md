# Offline-first catalog cache with Room

The app must show the **Catalog** after a restart without a network connection and must preserve **Favorites** across **Refresh** operations. The **Catalog Source** publishes a full snapshot rather than deltas, so the local model is a replaceable snapshot plus user-owned favorite marks. We use one Room database with an `albums` table and a separate `favorites` table; reads join the two, a **Refresh** replaces the snapshot transactionally, and pruning never removes a **Favorited Album**.

## Considered Options

- **Network-only repository**: simplest, but fails the offline requirement and leaves the app empty after a restart without connectivity.
- **DataStore**: appropriate for small preference values, not for a 5000-row relational dataset that needs joins, filtering, and transactional snapshot replacement.
- **Hand-managed JSON or SQLite file cache**: workable, but requires custom concurrency control, query code, schema migration, and reconciliation logic that Room already provides.
- **Room**: relational queries, reactive `Flow` reads, transactions, compile-time query validation, and a mature migration path; chosen despite the KSP/R8 setup cost.

## Consequences

- The database schema is a long-lived contract and needs explicit migrations after version 1.
- **Refresh** reconciliation is deliberately asymmetric: remote rows are replaced, but **Favorites** are user data and survive both snapshot pruning and remote disappearance.
- Room, Hilt, and serialization require release keep rules; the release build must be exercised, not just assembled.
- Room tests run on the JVM through Robolectric, keeping the unit-test suite emulator-free.
- The Room cache is the single source of truth for both features; the network never feeds the UI directly.
