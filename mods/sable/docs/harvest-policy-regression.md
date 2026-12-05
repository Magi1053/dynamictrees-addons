# Harvest policy runtime evidence

The latest verification is the November 16 section restoring original DT seed
tables and BWG baobab seeds below. The current release version is 1.1.12;
1.1.13 and 1.1.14 below are historical local test labels. Earlier guaranteed
and one-in-five stick policies have been replaced by an independent one-in-ten
twig roll.

The November 15, 2026 regression used Minecraft 1.21.1, NeoForge 21.1.230,
Dynamic Trees 1.7.2, JDK 21.0.13 and the real Sable physics runtime. Production
code remained in the independently built DT Sable jar. Separate test adapters
loaded byte-identical class files and resources from each frozen artifact;
native loot tables were never replaced.

## Frozen inputs

- User baseline DT Sable 1.1.12 SHA-256:
  `437225474f819dea0a7a5659b7b97dabfed02ededed5b61f87d091086328e2cd`.
- Final exact-one-stick candidate DT Sable 1.1.12 SHA-256:
  `1b97e8187146a5765b3313ffd99c7b4b4718da9a27f57d80c4deb23962efb062`.
- DTBOP 3.4.0 SHA-256:
  `a4daa50c3bcd78258ce2b4cb56d435c61c8e5ac2a66ff046facc83fe3a485da9`.
- Biomes O' Plenty 21.1.0.14 SHA-256:
  `5f3c8d752c2e0464eca8c9527d8ffe498129fd37a2fe86a266b64c98371763b1`.
- GlitchCore 2.1.0.2 SHA-256:
  `59d2a3fb3d6877e43018fd6a2b199d526074a864276a5f49091409a1cdc62fae`.
- TerraBlender 4.1.0.8 SHA-256:
  `0c49b5ef447a7f09100e9a210888a7347fbda0aa75322063991f6063b25fe3f9`.

The pack workspace retains input receipts, full classpath hashes, adapter source
snapshots and logs under `.tmp/agent-stick-drops/` and
`.tmp/agent-game-test/server/`. These scratch artifacts are not distributed or
committed. All 90 final production classes and all 96 jar entries matched the
frozen candidate in each of the three final runtimes.

## Baseline reproductions

At the former config value 4, branch sticks used a 2% chance. Controlled native
game-mode and impact removals both returned sticks when that roll succeeded,
and neither did when it failed. The reported manual absence was reproduced as
chance behavior rather than a missing manual harvest callback.

64 actual standing radius-1 cuts with foliage absent returned three sticks and
one log. A subsequent required regression against the frozen baseline failed
because a native manual radius-1 cut returned zero sticks. This established
the failing control for the requested guaranteed twig payout.

Native magic-poplar shapes reproduced the seed deficit. The common species'
own JoCodes had 34-58 leaves, mean 46.8125. Native growth samples had 49-61
leaves, mean 57.75. The original 1/64 seed chance therefore averaged only
0.731 and 0.902 seeds per tree, below one seed needed for replanting. Both
normal and large variants had valid `dtbop:magic_poplar_seed` identities.
Broad oak JoCodes applied to magic trees had substantially more foliage and
would have concealed this deficit.

## Completed final checks

All three final runtimes reported `All 1 required tests passed` and both game
process and Gradle exit zero:

- `stick-policy-one-candidate-1`: 576 managed radius-1-3 branch removals across
  manual, impact and Create paths, plus 288 standing axe, Create and bare-hand
  cuts. Each removed branch paid exactly one stick and no log or seed.
  Full grown-wood and stripped-grown-wood controls paid their expected logs.
- The same policy run checked 2048 oak and 2048 Spectrum red leaves through
  each of six routes: manual, impact, hydration, shade, loss of support and
  Create. Leaves supplied no sticks; the loss-of-support fixture's one twig
  supplied exactly 2048 sticks across its 2048 trials. Spectrum pigments
  remained present on every route. An additional 2048 isolated unowned red
  leaves returned 114 seeds and 92 pigments, with no sticks.
- Legacy pending-five seed fixtures recovered quota zero and allowed ordinary
  zero-seed results. Shears and Silk Touch controls returned no seeds;
  Fortune III returned 184 seeds from 2048 leaves, consistent with 10%.
- `stick-magic-one-candidate-1`: the same native common magic-poplar JoCodes
  averaged 2.424 seeds per canopy at both radii. Native grown specimens
  averaged 2.867. Large-variant radius-2, radius-8 and grown samples averaged
  4.703, 7.709 and 8.391 respectively. All groups matched independent 5% leaf
  rolls and exceeded replacement on average. No forced seed quota was used.
- `stick-wood-one-candidate-1`: the existing independent wood-yield regression
  passed all five cutting orders for each of four fixtures. Log totals were
  oak 8, birch 5, radius-6 birch 6 and mega spruce 11. Base-first, opposite
  tip orders, limb cuts and metadata-recovery order agreed. The analytic
  expectation excludes radius-1-3 twigs under the new policy.

Receipts are `policy-one-candidate-1-inputs.json`,
`shape-one-candidate-1-inputs.json` and `wood-one-candidate-1-inputs.json`.
Each corresponding runtime has its own `logs/latest.log`.

## Harness corrections and limits

Two intermediate runs did not establish production failures. One timed out
before delayed test actions, corrected by driving the state machine on each
ordinary tick. Another reported missing sticks because its item collector
discarded items while traversing the live entity lookup. A diagnostic stable
snapshot proved 30 skipped items were still alive and recovered them; the
final collector snapshots before removal. Neither required a production fix.

These checks exercise native server harvesting, loot, registry recovery,
ordinary physics ticks and the Create harvest adapter. They do not exercise
graphical targeting or physical saw contraption travel. The magic statistics
measure repeated independent native leaf rolls over real native-generated
canopies; they are an average-yield check, not a guarantee that every harvested
tree returns a seed. Season and tool rules remain applicable.

Portable rerun instructions are in
[`../src/gameTest/policy/README.md`](../src/gameTest/policy/README.md).

## November 16: chance sticks and ordinary leaf coverage

The user confirmed the dynamic-trees-test instance was running 1.1.12. Its
frozen jar SHA-256 was
`f046fa516cedb47528f4ac4795c74511b8c43d85bed573e0c7ee5534e5572571`.
All 90 compiled production classes in the baseline runtime matched that jar.

Actual server game-mode mining of 2048 ordinary oak leaves produced 48 sticks,
11 apples and 95 saplings. Birch leaves produced 65 sticks and 95 saplings.
Picking the physical item entities into a survival inventory preserved those
exact totals. Dynamic oak and birch leaves produced no sticks in the same
2048-removal controls.

Native-generated oak and birch canopies contained 49 and 52 twig blocks.
Repeated branch cuts paid exactly 49 and 52 sticks under the old guaranteed
rule. Some individual clicks removed 10-16 connected twigs and paid that many
sticks. No duplicate per-node payout was observed. Twenty-four leaf clicks per
canopy used real world-space server rays against the moving Sable bodies;
each removed a leaf without removing a branch or paying a stick.

The first 1.1.13 candidate failed the ordinary-leaf mining control. Its
name-only `Block.getDrops` injection reached the four-argument overload but
missed the six-argument mining overload. Runtime diagnostics verified config
enabled, the leaves tag present and the injected method present. From 2048
rolls per path, the four-argument helper paid no sticks, while six-argument
and direct block-state calls still did. The corrected hook filters the common
`BlockBehaviour.getDrops(BlockState, LootParams.Builder)` return instead.

The final 1.1.13 candidate SHA-256 is
`c16467824a4519564076df7e8f3988ed49ec2a2008820bfeb62547abd29bad8b`.
All 91 production classes matched the compiled focused and policy runtimes;
the complete final policy class/resource snapshot is retained with its receipt.

Three fresh final runs passed their required GameTest and both process exits:

- `stick-leaf-filter-probe-2`: 2048 rolls each for ordinary oak and birch leaves
  through both static helpers and direct block-state loot. All six paths paid
  zero sticks while retaining other native loot.
- `stick-overdrop-candidate-2`: 2048 actual game-mode removals each for dynamic
  and ordinary oak/birch leaves paid no sticks. Ordinary oak retained its
  11 apples and 95 saplings; birch retained 95 saplings. Inventory pickup
  preserved the totals. The same native canopies now paid 8 and 12 sticks
  from 49 and 52 removed twigs. The aimed leaf controls remained stick-free.
- `stick-overdrop-policy-candidate-2`: updated durable acceptance checks passed
  the one-in-five, zero-or-one-stick rule across manual, impact, Create and
  bare-hand cuts. Standing tests returned 53 sticks from 288 twig removals.
  The policy also checks both static and direct loot paths, physical ordinary
  leaf drops and pickup, retained apples/saplings, shears/Silk Touch leaf items,
  legacy seed recovery, Fortune, grown/stripped wood and Spectrum pigments.
  A non-leaf dead-bush control retained 130 sticks from 128 blocks.

New scratch and runtime evidence lives in the dynamic-trees-test pack worktree
under `.tmp/agent-stick-overdrop/` and `.tmp/agent-game-test/server/`.
Receipts are `baseline-inputs-results.json`, `candidate1-inputs-results.json`,
`overload-probe-inputs-results.json` and the three
`final-{probe,focused,policy}-inputs-results.json` files. The failed first
candidate is retained separately; it is not the shipping artifact.

The primitive-leaf, three-entrypoint and chance checks are now part of the
durable policy fixture. Magic seed probabilities and wood accounting were not
changed by this revision. These are native server and inventory checks,
including server ray selection; they do not simulate rendered client clicks.

## November 16: native sapling rolls become DT seeds

DT Sable 1.1.14 preserves ordinary leaves' native non-DT loot-table decisions.
When a resulting BlockItem has a canonical Dynamic Trees sapling replacement,
its output becomes that species' seed with the original count and component
patch. Unmapped items remain native. This does not apply the separate 5%
dynamic-leaf seed roll to ordinary leaves. Wooden sticks remain excluded.

The final candidate SHA-256 is
`e89296ccd914e51631488d6ea12e809cbb00f6e11efe264362467a6e1bebd09d`.
The focused and portable-native runtimes matched all 91 production classes and
runtime resources to that candidate. Jar-generated manifest metadata is recorded
separately from development runtime outputs.

The 1.1.13 physical baseline above returned 95 native oak saplings and 95 native
birch saplings from its respective 2048-leaf batches. The new focused fixture
uses a stronger paired comparison: it resets the native loot table's private
random sequence and the level RNG, evaluates the unmodified native loot table,
then resets them again before evaluating the actual game access path. Its
oracle does not call the production conversion helper.

For each of oak, birch and modded Aether skyroot leaves, it checks both static
`Block.getDrops` overloads, direct block-state loot and actual survival mining.
Base-tool paths run 2048 paired rolls each; Fortune III, shears and Silk Touch
paths run 128 each where the API accepts a tool. Native oak's 96 saplings and
seven apples became exactly 96 oak seeds and seven apples in every base path.
The corresponding 96 Aether saplings became exactly 96 skyroot seeds.

The Aether fixture exposed skyroot sticks that the initial ordinary-leaf filter
had not excluded. The final candidate recognizes the common wooden-rod tag as
well as vanilla sticks; the test oracle explicitly excludes vanilla and Aether
skyroot sticks. Other native loot remains unchanged.

Managed ordinary leaves are checked through manual mining, impact, native leaf
decay and Create. Both oak and skyroot leaves are deliberately placed on an oak
body. Every route preserved exactly 28 native sapling successes from 512 paired
rolls, returning the leaf's matching seed. Skyroot leaves never became oak seeds
and no second 5% roll replaced the native result.

Direct conversion controls preserve a two-count mapped stack and its custom
name, preserve unmapped items and components, and leave already-converted seed
output unchanged on a second pass. The live unmapped-sapling control retained
`betterend:mossy_glowshroom_sapling` rather than guessing a replacement.

The exact-counterpart fixture is durable under `src/gameTest/native/java/` and
the existing init script's `native` profile. Its final scratch and portable runs
are `native-saplings-candidate-2` and `native-saplings-portable-2`. Evidence,
classpath hashes and frozen runtime bytes are retained in the test pack worktree
under `.tmp/agent-native-saplings/`. The ordinary full policy fixture now expects
DT seeds in place of native oak/birch saplings and retains all previous tool,
pigment, twig-chance and inventory controls.

The focused, portable-native and final full-policy run
`native-saplings-policy-2` all reported their required GameTest passed and both
game/Gradle exit zero. Each runtime matched the frozen candidate's 91 production
classes and runtime resources. Full policy ordinary-leaf batches retained their
native 95-drop sapling counts as 95 corresponding DT seeds; standing twig
controls returned 56 sticks from 288 attempts. Receipts are `focused-results.json`,
`portable-results.json`, `policy-results.json` and `results-summary.json`.

## November 16: restore original DT seed tables and BWG baobab seeds

The active contract now uses the original Dynamic Trees loot tables instead of
the blanket 5% dynamic-leaf seed roll. The earlier Magic sustainability target
and 5% results above describe superseded builds. Unpublished candidate labels
1.1.13 and 1.1.14 above are historical test labels; the current unpublished
artifact retains version 1.1.12.

The user-artifact baseline SHA-256 was
`ba8af497e99aee8534553c0f1de5ddfb443959ecde808f17b6215b1ec98b826c`.
Its 346-leaf native oak canopy returned 15-20 seeds across standing manual,
fallen manual, impact, native support decay and Create-adapter harvesting.
The unchanged native oak table sampled 520 seeds in 32768 rolls, about 1/64.
BWG baobab canopies had 778-820 leaves and returned zero seeds on all five
routes. The exact species and season factor were correct: baobab had a seed
and fruit, but its default `shouldDropSeeds()` was false because it bore fruit.

The corrected candidate SHA-256 is
`7a99112514823495974f2ec9ec3913616f532ded40d7aa5a1e91c77bd424bdfa`.
All 92 production classes and five development runtime resources matched the
frozen artifact in both the whole-canopy and policy runs. No retired SeedYield
class or test fixture is present in the shipping jar.

In `sapling-whole-candidate-1`, the native oak table again returned 520 seeds
in 32768 rolls. Baobab now returned 525 in 32768 rolls, retaining the original
roughly 1/64 table chance. For each species, 2048 paired native-table and actual
dynamic-leaf rolls matched exactly after resetting both native random sources.
Explicit `drop_seeds=false` remained seed-free in 2048 draws, and NULL/no-seed
species remained seed-free in 256 draws. The fruit-default exception is confined
to leaf loot; it does not change the species' general fruit or branch policy.

Whole native canopies returned oak seeds 4/3/5/6/2 and baobab seeds
11/15/17/13/15, in the five route order above. Candidate oak had 346 leaves;
baobab had 792-849. Physical item totals survived pickup into survival
inventory without a count change. Native support decay can defer a few leaves;
the fixture logs that deferral and completes the remainder by impact, rather
than claiming every leaf decayed. Create coverage in this fixture invokes the
harvest adapter; it is not a powered stationary-saw test.

The durable policy run `sapling-native-policy-2` passed with both game and
Gradle exit zero. Its 2048 orphan-oak block-loot comparisons matched the native
table exactly, including 26 seeds. Native shears and Silk Touch tables each
returned two seeds in 128 rolls, and Fortune III returned 134 in 2048; actual
managed-leaf mining matched every paired roll. These native results replace
the former forced-zero tool assumptions. Ordinary oak/birch still returned
their native 95 sapling successes as 95 matching DT seeds; oak retained its
11 apples. Both static loot helpers and direct block-state loot remained
stick-free, while the dead-bush control retained its native stick drops.

The active twig rule is now one-in-ten, zero or one stick per removed small
branch. Standing axe, bare-hand and Create-adapter controls paid 33 sticks
from 288 removals. Grown/stripped wood, legacy quota recovery and all six
Spectrum foliage routes passed. Support-loss cases may remove twigs as well
as leaves; their separately attributable twig sticks are permitted.

Evidence lives in the dynamic-trees-test worktree under
`.tmp/agent-sapling-yields/`: `baseline-results.json`,
`whole-candidate-results.json`, `policy-results.json` and
`policy-runtime-parity.json`. Fresh runtime logs are under
`.tmp/agent-game-test/server/sapling-whole-{baseline,candidate}-1/` and
`sapling-native-policy-2/`. The earlier policy-1 failure is retained: it exposed
only the superseded shears/Silk zero-seed expectations, not a native loot
mismatch. Neither this revision nor its tests promise a seed from every tree
or increase sparse Magic canopies above their original native drop rates.

The passing whole-canopy source is preserved under `src/gameTest/yields/java/`
and selected by the existing init script's `yields` profile, with local DTBWG
and DT Plus jar arguments. Its source and shared NBT exactly match the
executed fixture; `durable-yields-copy.json` also records all three executed
fixture class hashes and dependency hashes. The new profile wiring was
reviewed statically without launching a duplicate game after the runtime
slot was handed to the separate powered-saw tester.
