# UCUCraft Farming

Regional crops for the Sundered Sea. Rice and tea in the warm wet south, barley and flax in the cool north, cloudberries on the glacier. Each crop grows on farmland with the weather at its spot. It is fastest in its home lands, slow in kindred climate belts, and will not take root anywhere else. A kitchen of dishes turns the harvest into food that warms you in winter or cools you in summer.

Requires **UcucraftItems** (seeds, harvests, dishes and every model). **UcucraftWeather** (temperature, rain, fog, storms) and **UcucraftNaturalResources** (regions and belts) are optional. Without Weather the biome's temperature stands in. Without Natural Resources every crop is at home everywhere.

## Crops

| Crop | Kind | Home | Best °C | Notes |
|---|---|---|---|---|
| Rice | annual | Verdhollow, Mirewood, Blackmere | 22–32 | needs water beside its farmland |
| Corn | annual | Heartland, Kharadun | 20–30 | tall: storms can flatten it |
| Tomato | annual | Heartland, Lanternport, Emberleaf | 20–29 | |
| Chili | annual | Dunesea, Sunscar, Aurum, Rustreach | 24–34 | |
| Barley | annual | Stormcrown, Kharadun, Breezespire, Silverbirch | 10–20 | hardy to −6 °C |
| Flax | annual | Silverbirch, Westwood, Lanternport | 12–22 | spun into linen shirts |
| Lettuce | annual | Lanternport, Silverbirch, Heartland | 10–20 | quickest, 3 days |
| Grapes | perennial | Aurum, Rustreach, Emberleaf | 18–30 | |
| Tea | perennial | Verdhollow, Emberleaf, Mirewood | 18–28 | grows faster in fog |
| Coffee | perennial | Verdhollow, Emberleaf, Starfall | 22–30 | |
| Cranberries | perennial | Blackmere, Mirewood, Snowpine | 6–16 | needs water beside its farmland |
| Cloudberries | perennial | Glacier, Snowpine, Shiverfjord, Floes | 2–12 | hardy to −20 °C |

## Playing

- **Seeds**: breaking grass, dry grass, dead bushes or ferns sometimes drops a seed of a crop at home there. Kindred crops drop a quarter as often.
- **Planting**: right-click farmland with seeds. Planting is refused where the crop is foreign. Away from home the action bar warns that it will be slow.
- **Growing**: four stages. Speed = temperature curve × land (home 1, kindred 0.25) × water (fully wet farmland or rain on it, else 0.35) × light (sky or block light 9+). Paddy crops without water beside them grow at 0.15. Tea likes fog.
- **Weather**: on a night at or below its frost temperature an exposed young annual loses a stage, and a sprout dies. Ripe plants and perennials only stall. A storm can flatten tall corn by a stage. Each happens at most once a day per plant.
- **Care**: right-click a growing crop to read its line: stage, percent, °C and what holds it back. Bone meal adds a fifth of the growth (scaled away from home). A Frost Cloth keeps frost off for 3 days.
- **Harvest**: right-click a ripe crop. Annuals give their produce and 1–2 seeds back and are gone. Perennials give produce and drop back to their fruiting stage. At home there is a 30% chance of one extra. Left-click pulls a plant up and returns its seed.
- **Field**: farmland under a crop is not trampled and does not dry out to dirt. Breaking the farmland or blowing it up drops the plant's seed.
- **Kitchen** (UcucraftItems recipes): rice bowl, chili stew, garden salad, roasted corn, hot tea, iced tea, coffee and barley bread. Hot tea, coffee and chili warm you; iced tea and salad cool you (UcucraftWeather `gear.food`).

## Commands

| Command | Permission | What it does |
|---|---|---|
| `/farm`, `/farm help` | `ucucraft.farming.use` | the commands |
| `/farm crops` | `ucucraft.farming.use` | every crop, its home lands and best temperature |
| `/farm info` | `ucucraft.farming.use` | the status line of the crop you look at |
| `/farm grow [stages]` | `ucucraft.farming.admin.grow` | ripen the crop you look at by 1–3 stages |
| `/farm reload` | `ucucraft.farming.admin.reload` | reload config.yml and the language |

## Permissions

| Node | Default | |
|---|---|---|
| `ucucraft.farming.use` | everyone | help, crops, info |
| `ucucraft.farming.admin` | op | all admin nodes below |
| `ucucraft.farming.admin.grow` | op | `/farm grow` |
| `ucucraft.farming.admin.reload` | op | `/farm reload` |

Planting, harvesting and pulling crops fire ordinary block place and break checks at the crop's spot, so claims and protection plugins apply.

## Placeholders

None.

## Messages

All player text is in `plugins/UcucraftFarming/lang/en.yml` and `uk.yml` (MiniMessage). Choose one with `language:` in config.yml. Missing keys are added from the bundled file on load. Crop, region and belt names are in the same files. Item names are UcucraftItems' (`item-names.<id>`).

## Configuration

`config.yml` holds the growth rules (`growth.*`), storm, seed, care and harvest settings, and one entry per crop under `crops:`: temperature curve `[min, best from, best to, max]`, `frost`, `days`, `yield`, `seed-back`, `regions`, `belts`, `perennial`, `wet`, `tall`, `fog` and `height`. Set `enabled: false` on a crop to stop new plantings. Crops already planted stay but are not updated until it is enabled again.

## Build

```sh
sh gradlew build
```

The jar is `build/libs/ucucraft-farming-<version>.jar`. Composite builds use the sibling `ucucraft-items`, `ucucraft-weather` and `ucucraft-natural-resources` checkouts, or their jars in `libs/`.
