# Testing and known bugs

This file feeds the repo's GitHub issues. Each `###` entry under **Known bugs** becomes a Bug issue, and each one under **To test** a Testing issue. After adding entries, run `python3 scripts/sync_issues.py <path to this checkout>` from [ucucraft/.github](https://github.com/ucucraft/.github). It opens the missing issues and writes their numbers after the headings. When an issue is closed, remove its entry.

## Known bugs

No known bugs.

## To test

### Crop checks with a real client and the Items pack · #1

**Kind:** Needs testing · **Environment:** scratch Paper 26.4 server with UcucraftItems, UcucraftWeather and UcucraftNaturalResources on the Sundered Sea world, the Items pack loaded

The 2026-12-18 run was headless on a flat world. Run [TEST_PROTOCOL.md](TEST_PROTOCOL.md) rows 1 to 12 in a real client:

- [ ] Stage models look right and line up with the farmland; clicking hits the crop
- [ ] Action bar messages for planting refused, slow growth, missing water and crop status
- [ ] Harvest, grape regrowth, pulling up, trampling and breaking the farmland
- [ ] Bone meal rate at home

### Weather effects on crops · #2

**Kind:** Needs testing · **Environment:** as above, with `/climate` admin tools

- [ ] Frost Cloth protects a young tomato through a frost night; an uncovered one loses a stage
- [ ] A storm sometimes flattens ripe corn
- [ ] Tea in fog reads "Thriving in the mist"
- [ ] Hot tea and chili stew raise felt temperature in snow for the configured minutes

### Long-term growth, restarts and claims · #3

**Kind:** Needs testing

- [ ] Leave for an in-game week: crops catch up at most 3 days
- [ ] Restart: crops are still there and keep growing
- [ ] Planting, harvesting and pulling are refused on someone else's claimed land
- [ ] Wild seeds from grass in Verdhollow drop at about the configured rate
- [ ] Many crops in loaded chunks (a few hundred) don't cost noticeable tick time
