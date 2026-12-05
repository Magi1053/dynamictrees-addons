# Native harvest policy regressions

Use JDK 21 from the repository root. These optional profiles compile the real
addon source with exactly one test fixture. They never add tests to a normal
build. The game directory must be an absolute, fresh disposable path. The
profile build directory is its sibling, `<game-directory-name>-build`, so these
profiles do not contaminate the normal `mods/sable/build` release output.

```powershell
$gameDirectory = '<absolute fresh disposable directory>'
.\gradlew.bat -I mods/sable/src/gameTest/harvest-policy.init.gradle `
    '-PtreePolicyScenario=policy' "-PtreePolicyGameDir=$gameDirectory" `
    :sable:runTreePolicyTest --no-daemon
```

Require both process exit zero and `All 1 required tests passed` in the fresh
`logs/latest.log`. Use a new game directory for each run. Never use an existing
player world. Only one game-test JVM should run at a time.

The policy fixture checks actual item entities from survival server game-mode
mining, the Create harvest adapter, and native Dynamic Trees leaf-removal paths:

- Each removed radius 1-3 branch independently has a one-in-ten chance of one
  stick, with no logs or seeds. A cut may remove several connected twigs.
- Standing axe, Create, and bare-hand cuts remove their selected block. A
  canceled bare-hand game-mode return is allowed only when removal and loot
  actually happened.
- Grown wood yields logs; stripping grown radius 4 to visible radius 3 retains
  its stripped-log entitlement.
- Manual, impact, hydration, shade, unsupported, and Create foliage removal
  preserves independent seed rolls and Spectrum pigments without leaf sticks.
- Unowned isolated Spectrum leaves retain seeds and pigments.
- Primitive oak and birch leaves drop no sticks while translating native sapling
  rolls into matching DT seeds, keeping apples and shears/Silk Touch leaf items.
  Physical drops survive pickup into inventory.
  A dead-bush control keeps ordinary non-leaf stick drops.
- Both static `Block.getDrops` overloads and direct `BlockState.getDrops` calls
  independently reject leaf sticks; testing only one overload misses mining.
- Dynamic-leaf shears, Silk Touch and Fortune output matches the original DT
  loot table exactly, including native tool behavior.
- Saved legacy pending-seed quotas recover as zero and cannot force a payout.
- Dynamic-leaf output matches the original DT loot table for the same native
  RNG state, including tools and orphan-oak species resolution. There is no
  blanket seed chance or guaranteed replacement yield.

The item collector takes a stable snapshot before discarding entities. Removing
items while iterating the live entity lookup can skip another live item and
produce a false missing-drop result.

## Native magic-poplar shapes

The `magic` profile adds Biomes O' Plenty test dependencies only for this run.
Supply absolute paths to the matching NeoForge 1.21.1 jars:

```powershell
.\gradlew.bat -I mods/sable/src/gameTest/harvest-policy.init.gradle `
    '-PtreePolicyScenario=magic' "-PtreePolicyGameDir=$gameDirectory" `
    '-PtreePolicyDtbopJar=<absolute dtbop jar>' `
    '-PtreePolicyBopJar=<absolute Biomes O Plenty jar>' `
    '-PtreePolicyGlitchCoreJar=<absolute GlitchCore jar>' `
    :sable:runTreePolicyTest --no-daemon
```

Verified dependency versions are DTBOP 3.4.0, Biomes O' Plenty 21.1.0.14,
and GlitchCore 2.1.0.2. TerraBlender is already provided by the Sable development
runtime. Exact file hashes and measured results are in
[`../../../docs/harvest-policy-regression.md`](../../../docs/harvest-policy-regression.md).

This fixture samples each magic species' own registered JoCodes at radii 2 and 8
with 32 fixed seeds, plus eight native sapling transitions with 1200 native
growth pulses. Fertility is maintained during these shape samples. It measures
native leaf loot repeatedly against the actual resulting canopy and checks its
original 1/64 seed chance. Sparse canopies can average fewer than one seed;
there is no extra boost or forced quota. It also checks one real game-mode twig
cut. It does not guarantee a seed from every tree.

The profiles are separate from the existing wood-yield fixture. Run that fixture
independently; its cutting-order comparison remains an additional conservation
check. These server tests do not simulate graphical client aiming or Create
contraption travel.

## Exact native sapling substitution

Use a fresh game directory with the `native` profile:

```powershell
.\gradlew.bat -I mods/sable/src/gameTest/harvest-policy.init.gradle `
    '-PtreePolicyScenario=native' "-PtreePolicyGameDir=$gameDirectory" `
    :sable:runTreePolicyTest --no-daemon
```

This uses the existing Aether development dependency and requires no additional
jar arguments. Oak, birch and Aether skyroot leaves are tested away from trees.
Each native loot-table roll is replayed with the same random-sequence and level
seeds through both static helpers, direct block-state loot and survival mining.
The expected result preserves the native rolls, counts, Fortune, tools and
extras, substitutes registered sapling items, and excludes vanilla/skyroot sticks.

The fixture also checks two-item stacks and component patches, unmapped items,
idempotence, and ordinary leaves owned by an oak body through manual, impact,
native decay and Create paths. A skyroot leaf on that oak body must still return
the native skyroot seed roll without replacing it with an oak-body seed roll.

## Whole-canopy native yields

The `yields` profile generates oak and BWG baobab from their own native tree
generation data. Supply matching local jars; the BWG, CorgiLib, Oh The Trees
You'll Grow and TerraBlender dependencies already come from the development
runtime:

```powershell
.\gradlew.bat -I mods/sable/src/gameTest/harvest-policy.init.gradle `
    '-PtreePolicyScenario=yields' "-PtreePolicyGameDir=$gameDirectory" `
    '-PtreePolicyDtbwgJar=<absolute DTBWG jar>' `
    '-PtreePolicyDtplusJar=<absolute Dynamic Trees Plus jar>' `
    :sable:runTreePolicyTest --no-daemon
```

Verified versions are DTBWG 1.1.0-BETA02 and Dynamic Trees Plus 1.3.2 for
Minecraft 1.21.1. Each species runs standing manual, fallen manual, impact,
native support decay and Create-adapter harvesting. It records whole-canopy
leaves, branches, species, seed/fruit flags, native item totals and survival
inventory pickup. Native decay deferrals are logged and completed by impact.
The Create route calls the harvest adapter; it does not test a placed powered
mechanical saw.

The fixture compares 2048 paired dynamic-leaf draws to the original DT table,
samples 32768 native draws, and checks explicit seed-disable and NULL/no-seed
guards. Baobab's implicit fruit-default seed veto is relaxed only for leaf
loot. Original native chances remain authoritative; no fixed seeds-per-tree
target or replacement guarantee is imposed. The durable source and NBT are
byte-for-byte copies of the passing `sapling-whole-candidate-1` fixture;
`durable-yields-copy.json` records that copy and the executed class hashes.
