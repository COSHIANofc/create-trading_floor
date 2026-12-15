# Create: Trading Floor
Adds a simple create-themed way to automate villager trading

## Fabric 1.20.1 / Create 6 compatibility

This branch preserves the owner's `1.20.1` source and translations and updates its
Fabric implementation for **Create Fabric 6.0.8.1**, compiled against the official
`6.0.8.1+build.1744-mc1.20.1` release. It requires Java 17, Fabric Loader 0.17.2 or
newer, and Fabric API 0.92.6+1.20.1 or newer. Create 0.5.1 is not supported by this
build. Replace the older Trading Floor JAR rather than installing both versions.

Build the Fabric production JAR with the project's Gradle 8.11 wrapper:

```sh
./gradlew -Penabled_platforms=fabric :fabric:build
```

The distributable is `fabric/build/libs/trading_floor-1.1.7+fabric-1.20.1.jar`.
The `-dev`, `-dev-shadow`, and `-sources` JARs are not the distributable.
No publishing credentials or `.env` file are needed for this build.
Use `-Pfabric_recipe_viewer=disabled` to omit the optional development recipe viewer.

The mod ID, depot block/item/block-entity IDs, saved trade fields, and original
display-source IDs are retained. Fabric display registration, creative-tab
insertion, Catnip APIs, and block-entity cleanup use the Create 6 APIs. The older
Forge build path is kept separate; Forge runtime compatibility is not certified
by this Fabric port.

See [validation/README.md](validation/README.md) for the isolated smoke checks and
their limits.
