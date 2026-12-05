# Branch-first wood yield regression

Verified November 14, 2026 in an isolated running Minecraft 1.21.1 / NeoForge
21.1.230 GameTest server with Dynamic Trees 1.7.2 and Sable 2.0.5. The addon dev
dependencies remained loaded. No player save or installed modpack jar was changed.

The [world test](../src/gameTest/java/com/skcraft/dtsable/tree/WoodYieldGameTest.java)
restores identical trees and uses survival server game-mode chopping with an
unenchanted netherite axe. Actual spawned item entities are collected and counted,
including automatic collision payouts. Every fixture contains 81 branch blocks.

Five cutting orders gave the same total for each fixture: base-first, tips inward
with two opposite tie orders, larger distal limbs, and limbs with saved-data
round trips and fallen-body metadata recovery between cuts.

- Oak, base radius 8: **12 logs** in every order.
- Birch, base radius 8: **9 logs** in every order.
- Controlled birch with branches capped at radius 6: **14 logs** in every order.
- Mega spruce, base radius 12: **15 logs** in every order.

Each tip-first run makes 81 standing cuts. The initial radius-1 twig must yield
zero logs. Limb runs make 18 standing cuts and harvest all resulting bodies;
base controls create and harvest real Sable bodies after 80 world ticks. Cutting
body junctions exercises splitting. Each standing Jade volume prediction must
equal the cut's collected logs after finishing its detached pieces.

All 20 comparisons passed, including repeated standing-data and body-cache
recoveries. The final GameTest
receipt and Gradle process must both pass; matching counts alone are insufficient.

Reproduction commands and fixture limitations are in the
[test instructions](../src/gameTest/README.md). Raw local evidence is retained in
the repository's ignored `.tmp/wood-yield-game-test-*.log` files and isolated
`mods/sable/run/wood-yield-*/logs/latest.log` files. This verifies server game
logic and actual drops; graphical aiming, rendered Jade widgets, and a full
process restart are outside this test.

The production simplification removes the redundant scan for base thickness in
`FelledTreePlan`. A valid standing snapshot already contains the full network's
grown maximum. Without a snapshot the existing fallback unit is 8; larger radii
cannot change that unit because yield normalization clamps it to 8. Node states,
cut ownership, root persistence, split budgets, and failure handling remain intact.
