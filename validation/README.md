# Isolated Fabric smoke checks

`src/` contains test-only Fabric entrypoint sources. They are outside the Gradle
production source sets and are **not packaged in Trading Floor**. Do not add the
probe to a normal mod installation: the server probe writes test blocks at
`(0, 80, 0)` and stops the server when finished. Use a fresh disposable world.

The probes were compiled with Java 17 against the named Minecraft 1.20.1/Create
6.0.8.1 APIs and loaded with Fabric Loader 0.17.2 and Fabric API 0.92.6+1.20.1.
Fabric's development remapper loaded the **production remapped Trading Floor JAR**
and the actual production Create JAR, not the Trading Floor source output.
The Create mod metadata and runtime code source are checked/logged explicitly.

## Server probe

Add the compiled `TradingFloorSmoke` testmod to an isolated Fabric server launch,
with its `main` entrypoint and `-Dsmoke.createVersion=<expected Create version>`.
Wait for `TF_SMOKE PASS checks=35`; process exit alone is not a pass.

The checks use a real server world, real depot storage, real Fabric transactions,
and the ordinary `WorkAtPoi.useWorkstation` method with the addon mixin applied.
A controlled 20-wheat-for-one-emerald offer is installed in the villager's actual
offer list. The first fixture invokes the workstation method through a subclass. A second
fixture adds a farmer to a glass enclosure in a ticking chunk at work time, then
waits for normal villager AI to complete a separate trade (bounded to 700 ticks).

Coverage:

- Startup, advancement mixins, registry IDs, and sided storage lookup.
- Single ordinary insertion/extraction with root transaction commit and abort.
- Workstation trading, consumed cost, output count, and filter rejection.
- A separate autonomous farmer work cycle with no direct workstation invocation.
- Both display-source IDs from Create 0.5.1, attached-source lookup, generated
  text, saved Display Link selection, and trade-counter NBT round trips.
- Creative-tab insertion exactly once, immediately after Create's Depot.

This does not certify arbitrary transaction compositions, addon combinations,
every villager offer, actual old-world migration, or an entire automated factory.

## Client probe

The `TradingFloorClientSmoke` client entrypoint waits for a real title screen and
resource reload, verifies the depot item model and transformed Fabric animation
clock, renders the item through `GuiGraphics.renderItem`, saves a framebuffer
capture to `-Dsmoke.screenshot=<path>`, and stops the isolated client. It never
opens a world. A pass requires `TF_CLIENT_SMOKE PASS` and a readable screenshot.

This does not exercise a complete Ponder scene, the JEI recipe screen, block-entity
rendering with a full depot in a client world, multiplayer, or Forge.
