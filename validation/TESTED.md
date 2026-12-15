# Verification of the Create 6 Fabric port

Source base: owner branch `1.20.1`, `183ac337ddfba5614dbc1bd1894f2cf35df435ed`.
Reference: upstream Fabric branch `310a7fe386f0fa3c7986e18d63139ad855f96844`.
The owner branch was preserved rather than replaced by the upstream Fabric branch.

## Build

Java: Temurin 17.0.21.1. Gradle: project wrapper 8.11.
Architectury plugin resolved its existing snapshot to 3.4.164; Loom 1.9.420.

```sh
./gradlew -Penabled_platforms=fabric -Pfabric_recipe_viewer=disabled :fabric:build
```

Passed (exit 0), including common/Fabric compilation, production transformation,
shadow/remap JAR, and access-widener validation. Gradle `test` has no sources;
the runtime probes below are separate real-game smoke checks, not JUnit tests.

Official dependency: Create Fabric `6.0.8.1+build.1744-mc1.20.1`, Modrinth version
[HAqwA6X1](https://modrinth.com/mod/create-fabric/version/HAqwA6X1), 32,189,889 bytes.
SHA-512 matched the official version metadata:
`6edaddb93bc87bf8204376d3ceddd3e3dfec1d716556a5925802f2ade59ce5a660ded50088fa94188842ff83fc29445363dfa5d423e425b1574092833b6fa896`.

## Runtime

Minecraft 1.20.1, Fabric Loader 0.17.2, Fabric API 0.92.6+1.20.1, Java 17.
Fabric's development remapper loaded the actual production remapped addon JAR
and actual production Create JAR. Isolated loopback-only server and newly created
flat worlds; no existing/user worlds, external game server, or player account.

- Official Create build 1744: **35 checks passed**, clean exit 0.
- Owner beta Create JAR from commit `1200d510ab8881be6f768874298706d9961196d7`:
  **the same 35 checks passed**, clean exit 0.
- The separate autonomous farmer case completed through normal AI at tick 301
  with official Create and tick 302 with the owner beta.
- Actual graphical Minecraft client (Xorg dummy display, Mesa software OpenGL):
  startup, resource reload, actual depot item model/GUI rendering and Fabric
  animation-clock adapter passed; a framebuffer screenshot was captured.
  Audio was muted; no client world was opened. No performance result is claimed.

The initial fixture used vanilla `AbstractVillager.overrideOffers`, which is a
server no-op. It was corrected to populate the actual offer list before the
passing runs; that fixture error did not justify a gameplay modification.

## Compatibility preservation

The old Create 0.5.1f `AllDisplayBehaviours.assignDataBehaviour` bytecode and
existing language keys establish these saved source IDs, now retained:

- `trading_floor:trading_depot_source_trade_completed_count`
- `trading_floor:trading_depot_source_trade_product_sum`

Block/item/block-entity and mechanical-arm type IDs remain `trading_floor` IDs.
Trade fields retain their existing names and shape. Normal depot and Display
Link NBT round trips were verified. No actual old user save was opened.

## Not verified

Forge compilation/runtime, multiplayer particle receipt, a complete Ponder scene,
the JEI recipe UI, all villager offers/addon combinations, full client-world
block-entity animation, and actual old-world migration are not certified here.
Forge dependency/mapping paths are preserved; its pinned Catnip 0.8.44 still has
`utility.AnimationTickHolder`, whereas the target Fabric Ponder bundle uses
`animation.AnimationTickHolder`, so those calls remain platform-specific.

Runtime probes are excluded from the production JAR.
