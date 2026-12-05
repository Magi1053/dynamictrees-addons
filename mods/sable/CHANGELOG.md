# Changelog

## 1.1.12

- Small branches have a 10% chance to drop one stick. Leaves and grown wood no longer drop sticks.
- Preserve normal leaf loot and Fortune effects, replacing supported saplings with Dynamic Trees seeds.
- Restore original species seed drop rates without forced payouts or per-tree caps.
- Fix missing seed drops from fruiting trees such as BWG baobab.
- Fix excess log drops and keep yields consistent across chopping orders, reloads, fallen-tree splits and Create harvesting.

## 1.1.11

- Fallen leaves now pay their normal species loot when hydration, shade or water removes them, matching manual and impact harvesting.
- Preserve leaf ownership and the existing seed quota while paying each removed leaf once.

## 1.1.10

- Wrong-tool branch breaks use Dynamic Trees' normal cut calculation, removing only the portion beyond the cut and preserving the rooted remainder instead of deleting the entire connected tree.

## 1.1.9

- Slow wrong-tool trunk breaks delete the connected tree without loot or a falling physics body. Thin twigs remain punchable for partial sticks and occasional seeds.

## 1.1.8

- Trunk-shell particles use the owning tree's bark texture instead of the missing-texture sprite, including thick baobab trunks.

## 1.1.7

- Thick-limbed trees such as BWG baobabs convert into Sable bodies instead of falling back to native Dynamic Trees felling when a generated trunk shell occupies another branch position.
- Standing-tree chopping time scales with trunk cross-sectional area. One-block trunks keep their existing speed; a full 3×3 trunk takes nine times as long. Axes, trunk shells, saws, and drills share the scaling. Fallen-tree mining is unchanged.

## 1.1.6

- Limit Create saw branch and leaf break effects to eight per cut, reducing particle bursts on large trees.
- Always show the cut-point effect and distribute the remaining effects across the tree.

## 1.1.5

- Create saws collect fruit, pods, and additional addon drops through native storage and overflow callbacks, preserving loot rules and item components.
- Falling Dynamic Trees fruit and pods are harvested through their block loot instead of escaping collection.
- Mechanical saw breaking cracks render on the visible core of trunks wider than one block.

## 1.1.4

- Saw cuts play break particles from the recorded branch and leaf states after Dynamic Trees removes those blocks.
- A moving contraption saw drops a stalled cut when the bearing leaves the block it was cutting.

## 1.1.3

- Moving Create contraption drills fell standing Dynamic Trees into Sable bodies and route cut drops through Create's mounted storage and overflow handling.
- Fixed, contraption, and Aeronautics-mounted saws share grown-volume loot and radius-scaled speed through Create's tree queue and native drop callbacks.
- Saw cuts remove supported leaves as well as branches without creating Sable tree bodies.

## 1.1.2

- Moving Create saws mill Dynamic Trees into contraption storage, with excess drops ejected beside the saw.
- Contraption saw cutting time uses primitive-log hardness and scales with trunk radius, matching stationary saws.
- Saws mounted on Sable sublevels use Create's native drop callback for ejection and Simulated's connected-storage collection.
- Mechanical drills use Create's native drop callback for standing-tree cut drops and fallen-wood harvests, including Simulated's connected storage.

## 1.1.1

- A fallen tree drops at least one of its species' seeds when its leaves break or collide, and commonly more than one.
- Fallen branch ends show log rings instead of bark, and side bark follows the main axis.

## 1.1.0

- Fallen wood pays its grown volume as logs. Sticks and seeds wait until that branch or leaf breaks.
- Chop speed scales with trunk thickness. Create saws mill a cut into drops; drills fell that portion.
- Severed branches fall as separate bodies. Cores stay rigid; thin wood and leaves snap on impact.
- Fallen trunks float, slow in water, and no longer force a crawl or swim pose.
- Jade can show the logs a fallen chop will drop.

## 1.0.0

- Initial release: Dynamic Trees felling becomes a harvestable Sable SubLevel.
- Standing-tree chop uses primitive-log speed; wood yield is placed as individual log blocks matching Dynamic Trees volume loot.
