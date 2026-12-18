# UCUCraft Farming test protocol

On a scratch Paper 26.4 server with UcucraftItems, UcucraftWeather and UcucraftNaturalResources on the Sundered Sea world, and the Items pack loaded by the client. Use `/items give` for seeds and Frost Cloth.

Checked headless on 2026-12-18 (probe plugin, flat world): seeds and dishes from Items, all 12 crops planted, growth by region and temperature, stage models and click height, catch-up after a chunk reload capped at 3 days, `/farm crops`, `/farm reload`, `/farm help`, and removal taking the display with it.

| # | Check | Expected |
|---|---|---|
| 1 | Right-click farmland in Heartland with Corn Seeds | the stage 0 model shows on the farmland, the seed is used |
| 2 | Same with Rice Seeds in Glacier | refused, the action bar names rice's home lands |
| 3 | Barley Seeds in a temperate non-home region | planted, the action bar warns it is slow |
| 4 | Rice planted with no water beside it | the action bar asks for water; its status says "Needs water beside it" |
| 5 | Right-click a growing crop | the action bar shows stage, %, °C and one reason |
| 6 | `/farm grow 3` while looking at it, then right-click | produce and seeds drop, the plant is gone |
| 7 | The same with grapes | produce drops, the vine goes back to stage 3 of 4 |
| 8 | Left-click a growing crop | it is pulled up and its seed drops |
| 9 | Jump on the farmland under a crop; leave it dry for a day | it stays farmland |
| 10 | Break the farmland under a crop | the crop drops its seed, the models are gone |
| 11 | Place a block into a crop's space | refused |
| 12 | Bone meal on a crop at home | particles, it advances about a stage in 1.7 uses |
| 13 | Frost Cloth on a young tomato, then a frost night (`/weather` admin tools) | it is not hurt; an uncovered one loses a stage |
| 14 | A storm over ripe corn | sometimes flattened a stage, particles of grass |
| 15 | Tea in fog | its status reads "Thriving in the mist" |
| 16 | Break grass in Verdhollow 100 times | a few rice, tea or coffee seeds |
| 17 | Leave the area for an in-game week, return | crops caught up at most 3 days of growth |
| 18 | Restart the server | crops are still there and keep growing |
| 19 | A claimed plot owned by someone else | planting, harvesting and pulling are refused |
| 20 | Cook: hot tea, chili stew; eat in snow | Weather's felt temperature rises for the configured minutes |
