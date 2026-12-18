# UCUCraft Farming agent guide

Paper plugin (Paper 26.4, Java 25) that adds twelve regional crops. They grow on farmland with the temperature UCUCraft Weather gives each spot, and by the Natural Resources home/kindred/foreign rule.

- The look of everything lives elsewhere. Seeds, harvests, dishes and the `crop_<crop>_<stage>` stage models are UCUCraft Items items. `ucucraft-mobs/art/farm.py` draws them and exports into `ucucraft-items/src/main/resources/pack`. Kitchen recipes and food values are in the Items config. Warming and cooling from dishes is Weather's `gear.food`. A new crop needs all of these plus an entry in `config.yml` here. `ConfigTest.itemsDefineEverything` checks seeds, produce and stage models against the sibling Items repo.
- `Growth` and `Crop` hold the arithmetic and are free of server types, so tests run without Paper. `Field` owns the crop entities (an Interaction that holds the state in its PDC, plus an ItemDisplay) and growth, frost and storms. `FarmListener` handles players and protects the farmland. `Climate` reads Weather and Natural Resources, and both are optional.
- Crops are entities saved with their chunk. Growth runs on loaded crops every `growth.update-seconds`. A chunk that loads again catches up, capped at `growth.catch-up-days`.
- Build and test with `sh gradlew build`. Composite builds pick up `../ucucraft-items`, `../ucucraft-weather` and `../ucucraft-natural-resources`. Without them, put their jars in `libs/`.
- Test on a scratch Paper server with its own port and a fresh world, never on the running servers. TEST_PROTOCOL.md lists the in-game checks.

[Plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) · [Workspace map](https://github.com/ucucraft/ucucraft-map/blob/main/WORKSPACE_MAP.md)

- Known bugs and what is still to test live in [TESTING.md](TESTING.md), one GitHub issue per entry. Add an entry when you find a bug or leave something untested, then run `scripts/sync_issues.py` from ucucraft/.github to open its issue.
