# NEXI resource data, version 1

Place UTF-8 JSON under `assets/<namespace>/nexi/<name>.json` in a client resource pack. Reload with F3+T.
Files are processed in identifier order; resources with the same identifier merge from lower to higher
pack priority. Use the same file path when overriding another pack. Invalid files/entries are logged with
their resource identifier, pack name and property. `/nexi diagnostics` lists file parsing problems.
Unsupported versions leave earlier valid data intact. This is a NEXI format; EMI JSON formats are not loaded.

```json
{
  "version": 1,
  "aliases": {
    "minecraft:stick": ["shaft", "alias.example.stick"]
  },
  "categories": {
    "crafting": {"order": 100, "visible": true},
    "tag": {"order": 2000, "visible": false}
  },
  "recipe_order": ["minecraft:stick", "minecraft:oak_planks/0"],
  "hide_recipes": ["minecraft:example/0"],
  "show_recipes": ["minecraft:previously_hidden/0"],
  "index_remove": ["minecraft:barrier"],
  "index_add": [{"id": "minecraft:stick", "count": 1}],
  "index_order": ["minecraft:stick", "minecraft:crafting_table"],
  "tag_exclusions": ["example:internal"],
  "defaults": {"minecraft:stick": "minecraft:stick/0"},
  "information": {
    "example:stick_help": {
      "stack": "minecraft:stick",
      "text": "info.example.stick",
      "translate": true
    }
  }
}
```

Every field except `version` is optional. Supported fields:

| Field | Merge and behavior |
| --- | --- |
| `aliases` | Item id → array of text/translation keys. A higher entry replaces that item's array. Translation keys resolve in the active language; missing keys render as their literal text. Aliases join name searches, phrases, regex and negation; explicit `@`, `#`, `$` remain isolated. |
| `categories` | Lowercase `RecipeView.Kind` name → `order` integer / `visible` boolean. Higher entries replace specified properties and retain unspecified ones. Lower orders come first. Current kinds: crafting, smelting, blasting, smoking, campfire, stonecutting, smithing, fuel, composting, brewing, anvil, grindstone, world, information, tag. |
| `recipe_order` | Preferred stable recipe/display ids within each category, followed by remaining ids in lexical order. A native recipe id without `/displayIndex` applies to its displays. |
| `hide_recipes`, `show_recipes` | Exact display ids, or native recipe ids applying to all displays. Filters affect pages and bookmark resolution; raw saved entries remain retained. `show_recipes` removes an earlier exact filter. |
| `index_remove`, `index_add` | Sequential edits, lower packs before higher packs. Within a file, removals precede additions. String removal matches every component variant of that item; object removal matches exact native components, ignoring count. Additions use native `ItemStack.CODEC` and normalize count to one. Unknown items/components are logged and skipped. Enabled-feature and hidden-from-viewer restrictions still apply. |
| `index_order` | Preferred item ids. Unlisted entries retain native/plugin insertion order. Later repeated preferences move to their later position. |
| `tag_exclusions` | Exact item-tag ids omitted from generated membership pages. This does not alter server tags, ingredient predicates, or tag-search membership. |
| `defaults` | Item id → preferred stable display id. Applies to all component variants unless an exact saved user preference exists. Clearing a user preference restores pack fallback. Missing ids remain unresolved; pack defaults never write bookmark files. |
| `information` | Stable entry id → representative `stack`, `text`, optional `translate` (default false). Higher entries replace the same id. Creates `nexi-generated/information/<entry id>` pages, with native item tooltips and recipe pins. Information cannot transfer, craft, become a recipe default, or enter a material tree. |

Native stack objects can contain `components` using the current 26.2 ItemStack codec. NEXI does not
replace server recipes, interpret arbitrary recipe JSON, or send resource-pack additions to a server.
Executable custom displays and handlers require the [client API](INTEGRATION-API.md).

Recipe ids include `/displayIndex` (usually `/0`). Generated hashes identify exact ordered inputs and native
recipe context, with canonical object ordering and numbers. Tags/information use semantic namespaced ids.
Do not replace generated ids with native ids to enable transfer; the server resolves and validates native recipes.

Client config `indexSource` selects CREATIVE (creative variants plus registry fallback) or REGISTRY (defaults).
`recipePageWidth` and `recipePageHeight` change preferred page dimensions live. Pages expand for supported
large grids within the viewport, shrinking slot rendering when needed. Native crafting displays support
up to 16×16 / 256 ingredients; larger displays are reported as unsupported. Workstation strips scroll when
their icons overflow. Native transfer support remains the original validated menu/grid subset.

## Typed ingredients and tag icons (2026-10-19)

Version 1 additionally accepts `tag_icons`, mapping a tag id to a native ItemStack object or item id:

```json
{"version":1,"tag_icons":{"minecraft:logs":"minecraft:oak_log","c:gems":{"id":"minecraft:emerald"}}}
```

Native item components can select a current 26.2 item model. This uses the normal model/registry codec;
NEXI does not revive EMI 1.21.1's custom tag-model registration API. Higher pack layers replace an icon
for the same tag; malformed icons fall back to member cycling and the # marker. Item and fluid tag names
use native `tag.item.<namespace>.<path>` / `tag.fluid.<namespace>.<path>` language keys, then `#namespace:path`.
Tag pages show paged member grids. Fluid quantities stay exact rational millibuckets; tag/list/custom saved
values use the detached IngredientValue wrapper described in INTEGRATION-API.md. Opaque future/unavailable
saved values are retained, not rewritten into fabricated native items.

The resource-pack schema still adds informational pages rather than executable recipes. Native examples,
plugin widgets and typed ghost filters never create server recipe authority from these client files.
