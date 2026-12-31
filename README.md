# CatsArmy 1.0.0 (integration prototype)

Target: Paper 1.21.11, Java 21. Requires VexBot 3.4.12.

## Build

Run `mvn package` with JDK 21 and Maven 3.9+. The resulting plugin is `target/CatsArmy-1.0.0.jar`.

A GitHub Actions workflow is included. Push this project to a GitHub repository and run the `Build CatsArmy` workflow; download the `CatsArmy` artifact.

## Install

1. Install VexBot 3.4.12 in the server `plugins` folder.
2. Put `CatsArmy-1.0.0.jar` in the same folder.
3. Start Paper 1.21.11 with Java 21.
4. Use `/cats` to summon/dismiss, `/cats kit` for the starter kit.

## Current implementation scope

This is an initial integration prototype, not the complete requested feature set. It calls VexBot's internal `BotManager` reflectively to spawn named bots, set their follow target, set attack targets, and remove them. `/cats kit` currently gives the owner a basic kit with a five-minute cooldown. Damage events trigger army retaliation/assist.

Not yet implemented: loot collection, ore-mining flight/navigation, elytra retreat after two totems, potion routines, armor cosmetics, web placement, shield-breaking coordination, TAB formatting, and mode-specific PvP assignment. Those require additional VexBot behavior hooks and in-game validation. VexBot's internal BotManager is not a stable public API, so test against the exact VexBot build before production use.
