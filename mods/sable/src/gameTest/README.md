# Wood-yield world regression

Run from the repository root with JDK 21:

```powershell
.\gradlew.bat -I mods/sable/src/gameTest/wood-yield.init.gradle -PwoodYieldRunId=wood-check-1 :sable:runWoodYieldTest --no-daemon
```

Use a new `woodYieldRunId` for each run. The isolated game directory is
`mods/sable/run/wood-yield-<id>`; existing player worlds are not used.
Require both Gradle exit zero and `All 1 required tests passed` in the fresh log.
The one registered GameTest runs the complete comparison matrix, logging every
trial and a `PASS` receipt for each fixture.

The test grows oak, birch, and mega spruce from a fixed JoCode. A fourth fixture
caps the birch branches at radius 6 to cover thin-trunk normalization. Every
cutting order restores the same blocks and block-entity data from that fixture.
Random growth is disabled during the comparison and restored afterward.

Five orders are checked: base-first, two tip-first orders with opposite tie
breaking, distal limb cuts, and limb cuts with standing-credit serialization
and fallen-body metadata recovery between cuts. Cuts use survival
`ServerPlayerGameMode.destroyBlock` with an unenchanted netherite axe. The
fixture collects actual spawned `ItemEntity` stacks once per tick, including
physics/collision payouts, and compares their log counts to the base control
and the original tree's measured volume. Each standing Jade volume prediction
must match the cut's eventual items after harvesting its detached bodies.

Base controls wait 80 world ticks before harvesting their Sable bodies. Body
junctions are chopped early to exercise splits. Test-only force-load tickets
keep these playerless bodies loaded and are released during cleanup. Remaining
physical removals drain before shutdown.

This is a running server-world test. It does not verify graphical client aiming,
the rendered Jade tooltip, or axe swing/mining animation timing. The reload
order round-trips actual saved data and rebuilds the metadata cache within the
same running server; it does not restart the process.

The init script includes these sources and the empty structure only for this
run. Rebuild the release without it:

```powershell
.\gradlew.bat :sable:clean :sable:build --no-daemon
```

Verify the release jar contains neither `WoodYieldGameTest` classes nor the
`wood_yield.nbt` structure.
