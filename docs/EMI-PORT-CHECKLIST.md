# NEXI: full EMI port checklist

Audited 2026-10-18 against the local EMI 1.1.24 / Minecraft 1.21.1 reference at commit
`81f6453c0d0b6df2e503d0bc5f19f1c73fd12173` and current NEXI sources. Target remains Minecraft 26.2,
NeoForge 26.2.0.63 and Java 25. This is a feature and port-work inventory, not a claim of complete EMI parity.

`[x]` means implemented in NEXI. It does not mean every detailed game test passed. `[ ]` means work remains,
including finishing partial features. Each numbered section is one work package; individual boxes are its
acceptance tasks. Keep this document current as work lands. Existing implementation/source provenance is
in [EMI-REFERENCE.md](EMI-REFERENCE.md); detailed live checks are in [TESTING.md](TESTING.md).

Original audit inventory: **15 implemented baseline items, 102 open acceptance tasks across 15 work packages**.
Current boxes below track subsequent implementation. Open tasks include verification/delivery work;
this is not a percentage-complete estimate.

Implementation continuation 2026-10-19: typed item/fluid/tag/list/custom values, exact quantities and saved
migration, widgets/tanks/multiple outputs, remaining native/generated families, full settings/sidebars,
explicit server-authorized create/delete, hidden recovery, public category/ingredient/decorator APIs,
Vanilla Pipes and Aetherial adapters, an opt-in pinned JEI runtime bridge, localization and diagnostics are
implemented. Current inventory: **142 checked implementation items; 12 unchecked verification gates**.
The full checklist is not signed off. Remaining boxes require native game/multiplayer/pack execution,
retained-render profiling or the live JEI subset checks; compilation and pure tests do not close them.
See [controls](CONTROLS.md), [compatibility boundaries](COMPATIBILITY.md), [API](INTEGRATION-API.md),
[resource schemas](RESOURCE-PACKS.md) and current [delivery/live matrix](PENDING-TESTS.md).
Earlier batch/deployment paragraphs below are history; the latest artifact state is in PENDING-TESTS.md.

Earlier installed batch (2026-10-18): V02/V03 fuel and composting information pages, stable generated identities,
native tooltips, saved-pin replay and client tag/data-map invalidation pass 291 tests. Following the user's
install request, deployment passed process/log guards and local/profile hashes match. V22 is partial
for these two generated families. Detailed new and earlier gameplay checks remain pending.

Deployment status (2026-10-18): the 226-test tooltip/progress/crafting-plan batch is installed. The user
reports its guided checks work and wants to play while the remaining tree work and more are built.
The user subsequently requested "install". The 257-test full supported-item tree/Craftables batch is now
installed after process/log guards and shutdown cooldown passed, with verified matching local/installed hashes.
Earlier "held locally" follow-up notes describe development status at the time; their implemented changes
are installed. The user reports existing behavior appears to work except auto-selection. Detailed checks
remain individually tracked in PENDING-TESTS.md. The user subsequently reported the guided direct-crafting
checks work. The defaults follow-up was installed after the user closed Minecraft and the shutdown
cooldown passed. The user subsequently reported the guided default choice/tree/restart/clear flows work.
The user requested larger cohesive batches; search S01/S03–S08 shipped together with one combined live
check list. The user reports that search works apart from its full-width help tooltip. The next 226-test
batch fixes that tooltip and implements T09/T10/F06 together; deployment status is in PENDING-TESTS.md.

Planning this backlog does not implement it or approve workshop proposals. Priorities below are a proposed
execution order. Newer game APIs must be checked when each task is implemented; old EMI calls are references.

Current continuation acceptance notes: the checked ingredient/UI/config/API/workspace items below refer to
implemented source contracts, native-data adapters and automated checks. C07–C10 cover the documented
supported native menus plus explicitly registered handlers; exotic/custom actions still refuse. Anvil,
grindstone and world pages are labeled illustrations. Map expansion never invents server saved-map state.
M05 remains open for live bridge verification despite its compiled opt-in implementation. P06/P08 and
section 15 are actual execution gates, not claims implied by a completed feature checkbox.
## Already implemented

- [x] **D01** Independent NeoForge project, Java 25 build, runtime packaging and guarded test-profile deployment.
- [x] **D02** Creative-tab item variants, registry fallback, enabled features and hidden-from-viewer tags.
- [x] **D03** Component-aware item identity, including distinct creative potion/book/modded variants.
- [x] **D04** Name/id search, `@mod`, `#tag`, `$tooltip`, phrases, negation, AND and OR.
- [x] **D05** Standalone O browser and transparent right inventory index, paging, native tooltips and bottom search.
- [x] **D06** Local widget/slot exclusions, resize relayout and native container outside-click/release protection.
- [x] **D07** R/U and index left/right recipe/usage lookup with ingredient drill-down and bounded Back history.
- [x] **D08** EMI frame, tabs, headers, arrows, recipe slots, cooking visuals and bottom workstation strip.
- [x] **D09** One Crafting category for shaped and shapeless recipes; shapeless marker and shaped-grid positioning.
- [x] **D10** Standard crafting, smelting, blasting, smoking, campfire, stonecutting and smithing display adapters.
- [x] **D11** Native sync requests for those seven types, sync/logout invalidation and limited-server fallback label.
- [x] **D12** Item/recipe favorites, EMI recipe badge, output amount and full recipe hover preview.
- [x] **D13** A on occupied ingredient/fuel slots favorites the item; output/arrow/empty slot/padding favorites recipe.
- [x] **D14** Transparent left favorites/recent-lookups grid and saved recipe category/page restoration.
- [x] **D15** Persistent component-aware favorites/recent lookups, atomic saves, unresolved-entry retention and configurable SHARED/WORLD_SERVER scope.

The user confirmed browser opening, inventory sidebar, initial recipe lookup, favorites and the corrected
ingredient-versus-recipe favorite behavior. The last deployed build passed 226 game-free tests. Detailed
persistence, reload, input and compatibility checks remain separate from those confirmations.

## Work packages and proposed order

| Section | Work package | Priority | Dependency |
| --- | --- | --- | --- |
| 1 | Ingredient model, fluids, tags and index control | P1 | Existing item catalog |
| 2 | Remaining vanilla and generated recipes | P1 | Some families need 1 and 3 |
| 3 | Recipe widgets, navigation and tooltip parity | P1 | Existing recipe UI; buttons connect to 4/5 |
| 4 | Recipe transfer and direct crafting | P1, recommended next | Existing lookups; item handlers before fluid handlers |
| 5 | Recipe tree, defaults and material costs | P1 | 1, stable recipe identity; UI from 3 |
| 6 | Craftables, craft history and remaining favorite behavior | P1/P2 | 4/5 for crafting features |
| 7 | Search behavior and search-field parity | P2 | Existing query compiler; 1 for fluids/tags |
| 8 | Sidebar layout and input polish | P2 | Existing sidebars; 6 for extra page types |
| 9 | Full configuration and shortcut controls | P2 | Expose settings as their features land |
| 10 | Creative/cheat and developer tools | P3 | 4, 9 and validated server actions |
| 11 | Resource-pack data and remaining assets | P2 | 1/2/5/7/12 as appropriate |
| 12 | Public integration API and plugin lifecycle | P1/P2 | Start with real workspace integration needs |
| 13 | Workspace integrations and compatibility bridges | P2/research | 12; bridge support must be proven |
| 14 | Reload lifecycle, indexing and performance | Continuous | Every affected work package |
| 15 | Full port verification and release work | Continuous/final gate | All shipped features |

P1 is the next substantial baseline work, P2 fills out parity, P3 covers less central tools. Section 14/15
checks accompany changes; they are not postponed until every feature exists. Core browsing can remain usable
on a server without NEXI; transfer capabilities depend on the server/menu and must be detected explicitly.

## 1. Ingredient model, fluids, tags and index control

Reference: `api/stack/`, `registry/EmiStackList.java`, `EmiTags.java`, `EmiComparisonDefaults.java`,
`stack/serializer/` and `recipe/EmiTagRecipe.java`.

- [x] **I01** Introduce shared ingredient/stack contracts beyond ItemStack-only views, retaining current component identity.
- [x] **I02** Add fluid registry indexing, still/source deduplication, fluid rendering, tint and native tooltips.
- [x] **I03** Carry fluid quantities and unit formatting through recipes, search, favorites and persistence.
- [x] **I04** Represent tag ingredients and mixed alternative lists explicitly instead of retaining only resolved item examples.
- [x] **I05** Preserve ingredient/output quantities, chance, catalysts, tool damage and returned containers/remainders.
- [x] **I06** Add tag membership/ingredient pages, tag names, compressed tag display and fallback models.
- [x] **I07** Add configurable/default comparison rules and adapters for custom component-bearing ingredient types.
- [x] **I08** Support controlled index ordering/addition/removal, creative versus registry source selection and plugin-disabled entries.
- [x] **I09** Extend serialization for fluids, tags, lists and custom ingredients while retaining unreadable or unavailable saved data.

I04 follow-up (2026-10-18, held locally): native ingredient views retain their original SlotDisplay tree
as well as resolved examples and matching predicates. Tags, lists and component filters remain explicit;
WithRemainder resolves through DisplayContentsFactory.ForRemainders so returns stay paired with each
input alternative. Metadata belongs to the current client snapshot. Serialization and fluid APIs remain open.

## 2. Remaining vanilla and generated recipes

Reference: `VanillaPlugin.java`, `recipe/`, `recipe/special/`, `api/recipe/VanillaEmiRecipeCategories.java`
and NeoForge's platform brewing adapter. Existing seven display adapters are a baseline, not all vanilla behavior.

- [x] **V01** Brewing: potion transformations, water inputs, splash/lingering conversions and mod-registered brewing rules.
- [x] **V02** Fuel category: burn duration, smelting-equivalent amount, alternative fuels and returned containers.
- [x] **V03** Composting category: compostable inputs, chance and resulting progress/output explanation.
- [x] **V04** Anvil material repair recipes for tools, armor, elytra, shields and mod-defined repair ingredients.
- [x] **V05** Anvil item combination, enchantment application/merging and generated examples with relevant constraints.
- [x] **V06** Grindstone item repair, disenchanting and enchanted-book examples, retaining curses and applicable component rules.
- [x] **V07** Special crafting: armor dyeing and shulker-box coloring, including changing component examples.
- [x] **V08** Special crafting: shield decoration and banner duplication with pattern/component preservation.
- [x] **V09** Special crafting: written-book copying, map copying and map expansion examples.
- [x] **V10** Special crafting: firework stars, star fading and rocket construction with meaningful generated outputs.
- [x] **V11** Special crafting: suspicious stew, tipped arrows and crafting-grid item repair.
- [x] **V12** Audit dynamic smithing/trim examples and ingredient-to-output component behavior beyond current native sample display.
- [x] **V13** World interactions: log stripping, copper oxidation scraping and wax removal with tool/remainder semantics.
- [x] **V14** World interactions: hoe tilling, shovel paths and pumpkin carving, including multiple outputs.
- [x] **V15** World interactions: copper waxing and all concrete-powder water conversions.
- [x] **V16** World interactions: cauldron dye washing with the correct consumed fluid quantity.
- [x] **V17** World interactions: water source creation and cobblestone, stone, obsidian and basalt generation with catalysts.
- [x] **V18** World interactions: bucket/bottle filling, dirt-to-mud and tall-flower bone-meal duplication.
- [x] **V19** Information recipe/category pages supplied by plugins or resource-pack additions.
- [x] **V20** Support larger crafting grids and nonstandard recipe displays through explicit adapters instead of silent omission. Native grid limit: 16×16; custom display adapters are source API integrations.
- [x] **V21** Audit actual 26.2 recipe types, special recipes and changed mechanics against this older EMI inventory; adapt changed/added/removed cases.
- [x] **V22** Give synthetic/generated recipes stable identities and distinguish reliable data from client-side illustrative examples.

Fuel/composting batch (2026-10-18, installed after process/log guards and hash verification): native enabled/default registry stacks
provide separate furnace, blast-furnace and smoker fuel rows. Each invokes NeoForge's stack/type-aware
getBurnTime with current level FuelValues, applies the native fast-station integer halving, and shows
seconds/ticks plus standard smelting-equivalent amounts. Actual recipe durations can differ. Fuel uses
include its native station; fuel has no manufactured item output. Paired native crafting remainders appear
in ingredient and saved-pin tooltips. Fuel remains exclusively user-managed; these pages send no transfers.

Composting reads ComposterBlock.getValue, hence synced NeoForge COMPOSTABLES data rather than the deprecated
vanilla map. Positive finite chances show percentage, seven-layer progression, maturation and bone meal;
zero/invalid chances never advertise a productive route. Expected inputs use the native guaranteed first
layer plus six chance-based layers (1 + 6/chance), clearly labeled averages, never guaranteed costs.

Both categories reuse EMI compact layouts, category/workstation navigation, native item tooltips and
recipe favorites/ghost drag. Fuel pins use their input as the representative icon and reopen the exact
Uses page; A over the flame/text/padding pins the fuel page, while A on its ingredient remains item-only.
Compost pins keep their exact input recipe even though every output is bone meal. Generated ids
are namespaced by family/station/item, separate from native recipe ids. Missing entries stay serialized and
can resolve later. Native client/default-stack provenance is explicit; arbitrary component-dependent mod
variants still need adapters. Fill/direct craft/default/tree controls refuse information pages; Craftables
and material-tree routes omit them. Existing bone-meal trees are not silently replaced by compost averages.

Recipe sync, client tag updates and client item-data-map sync invalidate saved previews and open catalogs;
logout drops them. Integrated-server reloads also notify the client through native tag/recipe sync. This
does not complete P01's broader language/resource/plugin lifecycle. Sixteen new game-free tests cover
native halving/rounding/large durations, compost averages/zero/invalid chances, stable nested generated ids,
saved-pin restart retention and 2,000 fuel-equivalence cases; 291 total pass. Gameplay, native callbacks,
rendering, datapack sync, optional hosts and dedicated-server classloading remain live checks.

## 3. Recipe widgets, navigation and tooltip parity

Reference: `screen/RecipeScreen.java`, `RecipeTab.java`, `api/widget/`, `widget/` and `screen/tooltip/`.

- [x] **R01** Add reusable extensible recipe widgets: text, drawable, animated/generated slots, fluid tanks and custom hit regions.
- [x] **R02** Add fill, default-recipe and tree buttons, with enabled/disabled states and explanatory tooltips as their features land.
- [x] **R03** Add full ingredient/tag, returned-container, chance and material-cost tooltip components. Tags, quantities, alternative counts and paired returns implemented; chance/material costs remain.
- [x] **R04** Add inventory-aware missing-ingredient overlays while hovering the recipe lookup + button.
- [x] **R05** Add direct all-recipes entry point and full category/workstation lookup behavior.
- [x] **R06** Add Forward navigation alongside Back, preserving lookup, category and page state.
- [x] **R07** Port category/recipe sorting and user/resource-defined priorities instead of fixed enum order and recipe-id order alone.
- [x] **R08** Finish configurable page width/height, larger custom layouts and workstation positioning/overflow behavior.
- [x] **R09** Add recipe screenshot button, scale setting and saved image feedback using 26.2 rendering APIs.

R04 follow-up (2026-10-18): missing input slots have a translucent red overlay only while hovering the
lookup + button or a pinned recipe's hovered preview. Joint allocation handles overlapping alternatives and exact
native ingredient component predicates; cycling icons do not change shortage identity. Empty shaped cells,
outputs, fuel and workstation icons are not tinted. Native main inventory and known input slots are sources;
cursor, result and unrelated storage slots are excluded. VStorage uses the same accessible local plus online
network stock snapshot for overlays and fill, deduplicating physical slot views. Availability is recomputed
from current stock; no registry/world-dependent missing cache survives reload. Fuel remains exclusively
user-managed and is not an availability requirement. 108 game-free tests
pass; actual tint/retained-render ordering, inventory updates and compatibility still need live verification.

R06 follow-up (2026-10-18, held locally): bounded Back/Forward stacks preserve the complete lookup snapshot,
including item, recipe/uses mode, category and page. New lookup clears the forward branch; category/page
changes made after Back survive another round trip. Forward has its own EMI arrow, mouse button 4 and
Alt+Right; Alt+Left joins existing Back controls. Both navigation bounds exclude sidebar cells and remain
on screen at supported small sizes. Empty Forward does nothing; root Back still closes the modal. Four
new history/layout regressions cover round trips, branch clearing, empty directions and button geometry.

R05 follow-up (2026-10-18, held locally): browser has an All recipes button and an unbound optional GUI
keybind. Header and right-clicked category tabs open all recipes at that category. Uses includes recipes
performed at a workstation alongside its consumed-item uses. All/category navigation retains Back/Forward
without adding an empty MRU entry. Focused search/name fields block the new shortcut. Input tooltip context
adds explicit tags, amount, displayed alternative count and the current alternative's declared returns,
preserving native tooltip hooks/style/images. Live checks remain in PENDING-TESTS.md.

## 4. Recipe transfer and direct crafting

Reference: `registry/EmiRecipeFiller.java`, `api/recipe/handler/`, `handler/`, `api/widget/RecipeFillButtonWidget.java`,
`network/FillRecipeC2SPacket.java` and recipe-result tracking mixins.

- [x] **C01** Build inventory/menu ingredient accounting with counts, alternatives, component matching and overlapping requirements.
- [x] **C02** Fill player 2x2 and crafting-table 3x3 layouts while preserving shape, existing stacks and nonrecipe slots.
- [x] **C03** Add furnace, blast-furnace and smoker input handlers with correct slot/recipe restrictions; fuel is user-only.
- [x] **C04** Add stonecutter recipe selection and filling, and an extensible handler contract for other supported menus.
- [x] **C05** Port fill-one/fill-many actions, quantity limits and available-space checks.
- [x] **C06** Port craft-one/craft-all and supported inventory/cursor destinations with configurable key/mouse gestures.
- [x] **C07** Handle remainders, reusable catalysts, tool damage, stacked ingredients and output overflow correctly.
- [x] **C08** Add missing-input, unsupported-menu, blocked-slot and unavailable-capability feedback before an action.
- [x] **C09** Add miscraft prevention, especially for recipe contexts and similar component variants.
- [x] **C10** Port appropriate client/server transfer paths to 26.2 with capability detection, server validation and stale-menu checks.
- [ ] **C11** Verify actions cannot duplicate/delete items, consume the wrong variant or desynchronize cursor/menu state in multiplayer.

First transfer slice (2026-10-18): ordinary native shaped/shapeless recipes in exact vanilla player/table
menus now have EMI's fill button. Fill-one ensures at least one set and keeps an already valid shifted or
mirrored grid intact; it does not increment an existing set. Component-aware capacitated matching handles
overlapping requirements. Displaced inputs must fit the 36 main inventory slots; equipment, cursor and result
are excluded. Pure plans fail without mutation. An optional server channel re-resolves the recipe and checks
menu id/state, liveness, spectator/validity, slot permissions, actual recipe selection and exact output before
applying server-owned snapshots. Client browsing remains usable without that capability.

C08/C09/C10 are partial: fill-one/many, capacity checks, disabled tooltips and initial miscraft/stale-menu
guards exist, but remaining handlers/actions and broader paths remain. Special/dynamic crafting,
custom menu subclasses and mod inventory handlers are disabled pending explicit support. Build and 76
game-free tests pass, including 2,000 randomized fill conservation cases; native placement, multiplayer and
rendering checks remain in TESTING.md. This is not completion of C11 or the section-15 live checks.

Saved-recipe quantity gestures (2026-10-18): Shift+left click fills the maximum available whole sets, up to
64 and each ingredient's stack limit; Ctrl+left click fills exactly one set, returning excess grid items.
Ctrl wins if both modifiers are held. Vanilla plans aggregate exact resources, then match whole batches so
one physical slot never mixes variants; failed capacity checks retain original slots. VStorage uses its
existing maxTransfer flag and native return policy, choosing alternatives suitable for the largest batch.
Explicit bookmark gestures fill physical grids even in VStorage Craft mode; ordinary fill buttons retain
planner-preview behavior. Ordinary bookmark clicks and item-only pins retain lookup. Both inventory and
recipe-modal clicks own one release only. Optional NEXI fill protocol is version 2; 91 game-free tests pass.
Recipe lookup's + button now uses the same Shift/Ctrl quantities and shows modifier help; plain click
keeps existing fill-one/planner behavior.

Cooking correction (2026-10-18): native furnace/smelting, blast-furnace/blasting and smoker/smoking fills
use the same plus button and saved-pin gestures. Filling moves inputs only. Fuel is exclusively placed by
the user: never selected automatically, inserted, removed or required to fill inputs. Maximum input quantity
does not depend on fuel. This supersedes the earlier automatic-fuel implementation, which could consume
valuable burnable items. Result slots remain outside movement plans; blocked/full results reject fill.

VStorage terminal and backpack selected embedded furnace/blast/smoker pages now have a separate optional
NEXI server bridge. It validates host id/state, empty cursor, live session and block entity, Tool Link and
wireless/network reach, then simulates extractable stock through VStorage's router. Component-aware plans
include permitted host sources and selected station input only. Borrowed network items are returned without
voiding on failed extraction/stale snapshots. Actual recipe/output and slot rules are rechecked; native
burning, containers, progress, result-taking and XP remain native. Other workstation handlers remain pending.
108 game-free tests pass, including 12 input-only cooking regressions and 300 randomized conservation
cases; live furnace, multiplayer, permissions and compatibility checks remain pending. VanillaStorage Cellar
task `8a48de93` tracks returning displaced inputs to the terminal network first on recipe switches.

C04 follow-up (2026-10-18, held locally): internal WorkstationHandler/WorkstationTransfers unify native
and embedded planning, output validation, live station guards and native recomputation. Stonecutter fills
resolve exact recipe identity in the current filtered native choice list; no client/global button index is
trusted. Same quantity gestures work in native and VStorage terminal/backpack pages. Result stays a native
preview; fill does not take it. Native selection failure restores physical snapshots before network rollback.
Smithing upgrade/trim fills also use this contract, preserve optional slot positions, filter inherited base
components/trim material against exact output, and verify the native recipe winner/result. 116 tests pass,
including four stable-selection and four three-input allocation regressions; native hooks/networking remain
unrun. R/U/A now resolve embedded visible slots and respect wrapped backpack search focus. The user's
deployment hold was lifted for installation; see PENDING-TESTS.md for the verified jar and live checks.

Tag-choice follow-up (2026-10-18, held locally): new fills and explicit quantity requests prefer the most
abundant eligible exact variant, combining split local/network counts. Equal counts retain stable order;
residual allocation still protects narrower component/exact ingredients. Plain fill retains an already
valid grid. Output/winner guards remain unchanged. VanillaStorage Cellar task `22586101` separately tracks
switching tag variants during native auto-refill only when recipe and exact output remain the same.
The earlier tree build passed 149 tests; the subsequent installed auto-selection build passed 156. Ten
abundance regressions cover split stock, counts over 64, ties, saturation, locked sources, retained grids,
whole-stack selection and overlapping exact requirements.

Automatic workstation follow-up (2026-10-18, installed): fill gestures request VStorage's current linked
station list when the selected page is wrong, choose a loaded matching type in stable link order, use
native OPEN, then wait for acknowledged page/slot sync before revalidating/filling the exact recipe/output
and requested quantity. Correct current pages stay selected. Crafting from a station selects native
CRAFTING first, including planner mode. Newer fills, menu/world/delegate/cursor changes, lookup/reload,
wrong pages and timeout cancel pending work. Availability excludes another station's physical input and
the hidden crafting grid. No sibling code or server protocol changed; native authorization and input-only
fuel policy remain. Seven new routing/handoff regressions pass; 156 tests total. After the user's install
request and shutdown cooldown, deployment succeeded and the installed hash matches the tested local jar.

Direct crafting follow-up (2026-10-18, installed): C06 now supports exact vanilla player 2x2/table 3x3 menus and
ordinary static shaped/shapeless recipes. Alt+left on + or a saved recipe crafts to inventory; Alt+right
crafts to cursor. Shift requests up to 64 complete crafts, Ctrl forces one. Four independently rebindable
GUI keyboard/mouse shortcuts start unbound; client config can disable Alt gestures. Held-key repeats are
owned once, searches retain input and presses/releases stay captured when the modal closes.

The separate optional craft capability (version 1; fill remains version 2) re-resolves recipe identity,
exact output/components, menu/state, player validity, limited crafting and slot permissions. Each bounded
step plans one fill, validates the native recipe winner, checks complete output and returned-container
space before changing slots, then performs exactly one native result take. Cursor batches stop before a
partial result; inventory output follows native reverse slot order, including its first-empty-slot limit.
Completed crafts remain committed if a later step lacks stock/space; the stop reason is shown. No native
repeating QUICK_MOVE click or client slot prediction is used. Hovering + with Alt shows both destinations'
current readiness. Existing ordinary/Ctrl/Shift fills, workstation selection and manual fuel remain intact.

C07 is partial: ordinary returned containers, stacked inputs and output overflow have preflight coverage;
damaged outputs/returned tools, special/custom recipes and modded-menu direct crafts remain unsupported.
C08/C09/C10 remain partial across the broader backlog; C11 and live checks remain open. Build passes 171
game-free tests, with 15 new capacity/gesture regressions and 1,000 randomized exact-resource conservation
cases. Native result hooks, multiplayer, GUI input and optional-server negotiation still require gameplay
checks in PENDING-TESTS.md; compilation and pure simulations do not verify them.

## 5. Recipe tree, defaults and material costs

Reference: `bom/`, `screen/BoMScreen.java`, `widget/RecipeTreeButtonWidget.java`,
`RecipeDefaultButtonWidget.java` and `screen/tooltip/RecipeCostTooltipComponent.java`.

- [x] **T01** Build dependency trees from an item or selected recipe with adjustable target output/batch count.
- [x] **T02** Add default recipe selection, per-output defaults, unset behavior and persistent user overrides.
- [x] **T03** Add resolution of alternative ingredients/recipes and explicit raw-material leaves.
- [x] **T04** Calculate recursive batch rounding, shared intermediate totals and surplus without double counting.
- [x] **T05** Handle returned materials, catalysts, tool consumption and fractional/chance costs with appropriate presentation.
- [x] **T06** Detect recipe cycles, missing recipes and unsupported calculations without hanging or silently inventing costs.
- [x] **T07** Port tree layout, pan, zoom, branch fold/unfold, item/recipe hover and drill-down interactions.
- [x] **T08** Show total and per-batch cost summaries, remainders and recipe-cost hover previews.
- [x] **T09** Calculate inventory-relative progress and available/missing materials using the supported inventory abstraction.
- [x] **T10** Add EMI's crafting-mode synthetic favorites and outstanding material/recipe counts.
- [x] **T11** Connect tree/default controls and shortcuts to the recipe UI, retaining container/history state across reloads and navigation.

First tree slice (2026-10-18, local deployment hold): EMI's tree button opens a read-only tree for the
selected recipe; an unbound Show recipe tree GUI shortcut also accepts hovered items and recipe pins.
Output targets range from 1 to 1,000,000; batches round recursively after merging shared intermediates.
Materials and surplus are separate from unresolved requirements. Supported exact native routes are static
shaped/shapeless, furnace/blast/smoker and stonecutting recipes. Native predicates, matches and assembly
validate selected ingredient/output components. Cooking fuel is excluded and explicitly user-managed.

Tree supports drag pan, cursor-anchored zoom, branch folds preserving shared visible paths, native item
tooltips, R/U drill-down, per-node recipe cycling and raw-material toggles. Most-stocked exact ingredient
variants are preferred; Refresh re-reads stock without subtracting owned materials from total costs.
Choices and camera survive session Back/Forward; chosen stable recipe ids are revalidated on sync. A
removed chosen recipe becomes unresolved. Logout explicitly releases all tree/history snapshots.
At this first slice, defaults/raw choices were session-only. Returned containers, catalysts, tools, chance/dynamic/custom routes
stop explicitly as unsupported. T03/T07/T08 remain partial; inventory-relative progress and synthetic
favorites are not implemented. 19 new tests cover exact totals, shared rounding, limits, cycles, overflow,
camera transforms and shared-branch folding. Build passes 149 tests; gameplay/rendering checks remain unrun.

EMI's existing tree progress is part of this port. The separate workshop's layer checklist/gathering HUD has
additional behavior and remains a design proposal; implementing T09/T10 does not approve that proposal.

Persistent defaults follow-up (2026-10-18, installed): T02/T11 and the remaining R02 control are
implemented. EMI's default button sits beside each recipe's tree button; left click saves/unsets the
displayed exact output's preference, right click clears it. Stable synced recipes opt in; book-only
identities are disabled with a hint. An optional unbound keyboard/mouse default shortcut works over
recipe cards, pins and tree nodes; Shift clears. Within trees, middle click still cycles only this session;
Shift+middle saves/unsets the selected route and Shift+right clears the persisted preference. Saved output
nodes have a star and recipe-id tooltip. None of these controls moves inventory items.

Saved defaults apply to new item-root trees and unchosen dependency nodes. Explicit recipe-root trees,
session-selected routes and raw toggles take precedence. Removed chosen ids stay unresolved until cleared
or explicitly replaced; no silent route substitution. Defaults revalidate on native recipe sync and tree
Back/Forward retains session choices/camera. Counts are normalized to one; item components remain exact.
Files live separately under config/nexi/bookmarks/recipe-defaults using the active SHARED/WORLD_SERVER
filename. Unknown item/recipe data stays serialized, malformed/future files remain read-only, failed
atomic writes retain in-memory choices and the prior file. Favorites/history files are not migrated.

Build passes 181 tests, including ten format/restart/component/scope/capacity/route-precedence regressions.
Round-trip tests exposed unequal JSON numeric hashes across codec/parser representations; raw preference
matching uses structural equality, while decoded exact resources have a separate lookup index. Deployment
passed after game exit and the cooldown, with matching local/installed hashes. Default controls,
native codec reload, scope changes and rendering remain unrun live checks in PENDING-TESTS.md.

Tree completion follow-up (2026-10-18, local play-session hold): T03/T05/T07/T08 complete the tree feature
set for supported item recipe data. The ≡ node control or Ctrl+left opens an in-tree scrollable chooser
for explicit recipe/raw choices and exact per-slot ingredient alternatives. Automatic joint selection
tries at most 512 native assemblies in stable stock/display order to preserve exact output components;
fixed user choices are never silently substituted. Native campfire and smithing transform/trim routes now
join static crafting/cooking/stonecutting after native matches/assembly validation. Optional smithing holes
stay in place. Explicit defaults/session/raw precedence and sync invalidation remain enforced.

Native static crafting remainders are verified twice and reported separately from gross required inputs;
future returns are never spent before their recipe runs. Unchanged inputs become reusable reserves rather
than costs multiplied by every batch. Linear native tool wear is used only after checking every remaining
tool-life transition (at most 1,024), matching output and repeatable remainders through breakage. Other
replacement tools keep exact per-batch input/returned stacks; unknown custom recipes stay unresolved.
Shared reusable reserves and identical tool-life cohorts aggregate before replacement rounding, including
simultaneous slots and a final breaking use with non-divisible durability. Mixed lifetimes keep separate
conservative tool cohorts. Tool wear, reserves and returned stacks have separate summary sections.

RecipeEffects carries declared input/output probabilities through the internal snapshot adapter; bounded
exact fractions calculate rounded estimated budgets with whole starting inputs. Estimated trees/pins show
≈ and a no-guarantee explanation; uncertain output never creates guaranteed surplus. Native vanilla
recipes provide deterministic metadata. No arbitrary mod probability is guessed, and a future custom/fluid
recipe still needs its own adapter under the ingredient/plugin backlog. This is not universal mod support.

Right-click Materials/Tree cycles totals, normalized cost per root batch and normalized cost per target
item. Fractions do not represent partial physical items. Tree-button hover and selected-node > hover add
bounded cost previews; > also opens the exact recipe, with Back restoring the tree. Reset fits visible
nodes, respecting zoom limits. Choosers close before navigation on Escape/Backspace and revalidate on sync.
Preview caches are bounded, exact-output keyed and discarded/rebuilt on sync/close/logout. Fuel remains
manual and outside every cost/stock calculation. No native menu replacement or new inventory action added.

Build passes 257 tests, including 31 new effects/fractions/variants/incremental-filter/viewport regressions
and 2,000 new randomized returned/reserve conservation cases. The previous guided tooltip/progress tests
are user-reported success. This larger batch is now installed after the user's request; visuals/native tool
callbacks, smithing/campfire and live Craftables need one later consolidated gameplay pass.

## 6. Craftables, craft history and remaining favorite behavior

Inventory-progress/crafting-mode batch (2026-10-18): T09/T10/F06 share one exact-resource progress
calculation over the existing resolved tree. Owned goal/intermediate items reduce downstream demand
before shared inputs are merged, stock is deducted once and remaining batches round. Full totals,
routes, defaults and raw choices remain intact. Stock polls every 250 ms while a NEXI surface is open,
using the existing eligible player/menu or optional VStorage abstraction; cursor, equipment, outputs,
unrelated storage and fuel stay excluded. Unknown availability and unresolved recipes stay explicit.

Tree nodes show accessible/used/remaining amounts and outstanding/ready batches in tooltips, with green
completed and gold partial marks. Crafting toggles remaining node/material/surplus/problem counts and
adds temporary synthetic pins after saved favorites. Pins show remaining/full amounts, outstanding
batches and independent per-recipe input readiness (green all, gold some, blue missing, red unresolved).
Readiness is advisory, not a shared reservation or promise of server/host permission. Existing lookup,
fill/direct-craft gestures and recipe previews use the same current native validation. A on a plan pin
adds a separate persistent favorite and never removes an already saved equivalent.

One tree can be active at a time. Stop plan or right-clicking the favorites/history heading clears only
the temporary plan; exact goal completion, disconnect and level replacement also clear it. Recipes/defaults
revalidate on sync; Back/Forward keeps view choices and camera. No persistent favorite/history format or
server protocol changes. The workshop gathering HUD/layer checklist remains unapproved. T08 still needs
returned-material/per-batch summaries and cost hover previews; T05, broader T03/T07 and F07 stay open.

Build passes 226 tests, with 19 new progress/synthetic-row regressions and 1,000 randomized shared-graph
conservation cases. The same batch wraps native and modal search help to 280 GUI pixels or viewport minus
24, whichever is smaller, with short explicit help lines. Gameplay/rendering and optional-host checks are
one combined pass in PENDING-TESTS.md; unit tests do not verify those paths.

Reference: `runtime/EmiSidebars.java`, `EmiFavorites.java`, `EmiFavorite.java`, `EmiHistory.java`
and `mixin/CraftingResultSlotMixin.java`. Lookup history already exists; it is distinct from craft history.

- [x] **F01** Add Craftables sidebar page driven by actual inventory/menu availability and supported recipe handlers.
- [x] **F02** Refresh craftability after inventory/menu changes and search it using the same ingredient identity rules.
- [x] **F03** Add actual craft history from supported completed crafts, with recipe context and appropriate ordering.
- [x] **F04** Add drag insertion/reordering and removal behavior for persistent favorites, preserving exact recipe identity.
- [x] **F05** Add fluid/tag/list favorites and history after the ingredient model supports them.
- [x] **F06** Display crafting-plan synthetic favorites alongside saved favorites with distinct progress/craftability states.
- [x] **F07** Persist the additional sidebar/history/default/hidden-state data without losing existing SHARED/WORLD_SERVER lists.

History/favorite follow-up (2026-10-18): F03/F04 are implemented in one cohesive batch. A separately
negotiated optional server-to-client capability observes completed native crafts, exact vanilla
stonecutter/smithing takes and furnace output pickups. Crafting retains the actual native result recipe;
furnace pickup is item-only because its exact producing recipe is no longer available at that event.
Unknown station/custom/campfire result paths are not claimed. Craft history is a separate bounded 128-entry
MRU, never lookup history or an unlock listener. Normal item/recipe favorites support thresholded left drag,
filtered identity-anchored insertion/reorder, explicit outside-sidebar removal, canceled-release ownership,
and synthetic-row separation; no carried-stack manipulation or inventory packets.
F07 partially lands optional version-one history/source fields, atomic writes and scope-aware source
selection, retaining old lists and unresolved codecs. Additional hidden/non-item state remains open.
275 game-free tests pass, including 18 new envelope/ordering/gesture regressions and 2,000 pin-conservation
cases. The user subsequently replied "works" to the ten-step history/order/Shift-take, item/recipe drag,
reorder/removal, Escape and restart-persistence guide. Record guided success; optional station/host hooks,
component/scope/reload cases and the broader matrix remain individually pending in PENDING-TESTS.md.

Craftables follow-up (same local batch): left-click the left heading cycles favorites, lookup history and
Craftables. Every exact output is checked through current native/optional host fill previews; book-only,
unsupported/locked or missing-capability entries do not claim readiness. Opening/scanning the page sends
no actions or workstation requests. Up to twelve candidates or a two-millisecond slice are checked per
refresh, with an eight-millisecond access guard; a single native callback is not preemptible. Stock/menu
changes poll every 500 ms, invalidate stale rows and rescan; unchanged-state rescans publish atomically
without flicker. The heading marks a scan with … . Search always filters this source using shared item
identity/query rules. Existing recipe previews/lookup/fill/craft shortcuts work, and execution revalidates
native stock/permissions. Fuel/result taking remain manual. Source snapshots clear on close/logout/reload;
actual craft history, drag ordering, other ingredient types and extra persistence remain open.

## 7. Search behavior and search-field parity

Reference: `search/EmiSearch.java`, `Regex*Query.java`, `AliasQuery.java`, `QueryType.java`
and `screen/widget/EmiSearchWidget.java`.

- [x] **S01** Add EMI-style regular-expression searches for name/mod/tag/tooltip fields, with invalid-pattern feedback and bounded work.
- [x] **S02** Add translated aliases and plugin/resource-provided search synonyms.
- [x] **S03** Expose tooltip/mod/tag inclusion in unprefixed searches; retain explicit prefix behavior.
- [x] **S04** Add colored query syntax, quoted/escaped text and visible malformed-query states.
- [x] **S05** Add search-string history with Up/Down navigation, distinct from item lookup history.
- [x] **S06** Add focus-search and clear-search actions, right-click clear and consistent Enter/Escape focus handling.
- [x] **S07** Port double-click inventory matching highlight without changing item slots or sending inventory actions.
- [x] **S08** Keep search text and sidebar focus behavior consistent across inventories, recipes, tree and configured sidebar sources.
- [x] **S09** Extend search to fluids, tags and custom ingredient types once their names/tooltips are available.

Search batch (2026-10-18, installed): S01/S03–S08 share one query compiler/controller across the browser,
inventory index, recipe modal and tree host. Query text, highlight choice and 36-entry query history are
session-only detached state. Up/Down restores committed searches and the current unsent draft; blur
commits nonblank unique searches. Enter/Escape/Tab finish search before modal/container shortcuts run.
Focus/clear key or mouse bindings start unbound; right click clears; shortcut characters/repeats and
mouse releases stay owned. Queries retain native clipboard, selection and caret behavior.

Name/id, @mod, #tag and $tooltip accept /regex/ with spaces, internal alternation and escaped slashes.
Matching is case-insensitive; explicit prefixes stay isolated. Mod names, tags and tooltip inclusion in
unprefixed terms are separately configurable live, default off. searchSavedItems optionally applies the
same query to favorites/recent lookups, default off so saved recipe pins remain reachable. Search never
deletes saved entries. Field/operator/regex syntax has distinct colors; incomplete phrases remain usable,
while invalid/incomplete regex and work-limit failures show red field feedback plus an explanatory hover.

Regex limits: 256-character query, 128-character pattern, 1,024-character searchable field, 16,384 charged
input accesses per field and 4,000,000 per catalog scan. Counted repeats above 256, group depth above 16,
nested/repeated-zero-width quantifiers, empty group branches, backreferences, lookarounds/inline flags and
quoted regex blocks are deliberately refused. A limit discards the whole source scan rather than keeping
catalog-order-dependent partial results; negative regex cannot turn failure into a match. Plain text has
no regex field-length restriction. These are supported subset limits, not a claim of all Java Pattern syntax.

Double-left-click search toggles matching native-slot tint: matching stacks gold, nonmatches dim. Empty
queries/errors do not tint. Visible active native slots only; optional embedded/virtual pane exclusions are
respected. Native stack names/components/tags/tooltips are read afresh; no slot moves or packets are sent.
Virtual VStorage cells retain native rendering; no integration API for their tinting exists yet.

207 game-free tests pass, including 26 regex/diagnostics/options/history/session regressions. Runtime
highlights, formatting, focused input/rebinding, GUI scales, optional menus and native reload remain live
checks. S02 aliases and S09 non-item ingredient search remain open; no workshop proposal was added.

## 8. Sidebar layout and input polish

Reference: `runtime/EmiSidebars.java`, `screen/EmiScreenManager.java`, `screen/widget/SidebarButtonWidget.java`
and `config/{SidebarPages,SidebarSubpanels,SidebarTheme,SidebarSettings}.java`.

- [x] **U01** Support configured left/right/top/bottom sidebar placement while keeping current transparent defaults.
- [x] **U02** Support independently selectable sidebar pages and simultaneous subpanels for index, favorites, craftables and histories.
- [x] **U03** Add sidebar size, margins, horizontal/vertical alignment and header visibility controls.
- [x] **U04** Port sidebar page icons/navigation and optional vanilla/transparent theme choices.
- [x] **U05** Add overlay visibility toggle, config shortcut button and recipe-tree shortcut visibility states.
- [x] **U06** Port recipe-book-button action choices and configurable status-effect layout/exclusions.
- [x] **U07** Add dragged ingredient previews and visible accepted ghost-drop targets through the integration API.
- [x] **U08** Finish mouse/keyboard conflict handling, hover-help levels and display-mod-name options across all surfaces.

## 9. Full configuration and shortcut controls

Reference: `config/EmiConfig.java`, `ConfigPresets.java`, `screen/Config*Screen.java`, `screen/widget/config/`
and `input/EmiBind.java`. NEXI currently exposes favorite scope plus native key rebinding for O/R/U/A.

- [x] **G01** Expose all shipped general, UI, search, sidebar, recipe, rendering, fluid-unit and developer settings.
- [x] **G02** Add searchable grouped configuration, useful tooltips, reset-to-default and validation of numeric/layout values.
- [x] **G03** Port layout/config presets and explain which settings a preset changes before applying it.
- [x] **G04** Support global versus instance configuration where appropriate, with clear precedence and safe persistence.
- [x] **G05** Add remaining visibility/search/all-recipes/back/forward/tree/default/crafting/hide/copy-id shortcuts.
- [x] **G06** Support modifier/mouse combinations and unbound/conflicting bindings without leaking input into containers.
- [x] **G07** Apply safe setting changes live or at a documented screen boundary, preserving the user-selected favorites scope behavior.

## 10. Creative/cheat and developer tools

Reference: `config/CheatMode.java`, `network/CreateItemC2SPacket.java`, `registry/EmiCommands.java`,
`runtime/EmiHidden.java` and `runtime/dev/`.

- [x] **E01** Port disabled/creative-only/enabled cheat-mode behavior and item creation destinations/amounts with server permission enforcement.
- [x] **E02** Port explicit cursor-stack deletion gesture and feedback within the supported cheat-mode context.
- [x] **E03** Add edit mode to hide one exact variant or all variants of an item, plus recovery/unhide behavior and persistence.
- [x] **E04** Add copy-recipe-id and developer displays for ids, recipe decorators, defaults and exclusion regions.
- [x] **E05** Port recipe/tree command entry points and useful reload/plugin diagnostics under NEXI command names.

## 11. Resource-pack data and remaining assets

Reference: `data/`, `assets/emi/{aliases,category,recipe,tag}/`, tag models and language files.
NEXI already includes EMI's background/widgets/buttons atlases with their applicable notice.

- [x] **D16** Load recipe-category properties, ordering and visibility from layered resource-pack data.
- [x] **D17** Load recipe filters and supported recipe additions with actionable malformed-data reporting. Version 1 additions are informational; executable server recipes are never reconstructed from client JSON.
- [x] **D18** Load index additions/removals/filters with deterministic ordering and component-aware identities.
- [x] **D19** Load aliases, tag exclusions and recipe-default data with pack override/merge behavior.
- [x] **D20** Port remaining needed tree/config/microfont/other GUI assets and tag-model registration to 26.2.
- [x] **D21** Adapt relevant translations, tag names and help text to NEXI, including Polish and missing-translation fallback.
- [x] **D22** Define NEXI data paths/schemas and explicitly document whether any EMI pack formats are supported.

## 12. Public integration API and plugin lifecycle

Reference: `api/`, `registry/EmiPluginContainer.java`, `EmiInitRegistryImpl.java` and `EmiRegistryImpl.java`.
Client source API v1 lives in `nexi.api.client`; contracts and remaining boundaries are in INTEGRATION-API.md.

- [x] **A01** Define plugin discovery/init/register/reload lifecycle, ordering and isolation of failing plugins.
- [x] **A02** Expose category, workstation, recipe addition/removal, deferred registration and decorator hooks.
- [x] **A03** Expose index insertion/removal, ingredient serializers, custom registry adapters and comparison defaults.
- [x] **A04** Expose screen bounds, local exclusions and hovered-stack providers for virtual/non-Slot item grids.
- [x] **A05** Expose ghost ingredient drag/drop hooks with target validation and a clear item-versus-fluid contract. API v1 exposes exact typed ingredient targets in addition to count-one native item targets. Fluids never become bucket items.
- [x] **A06** Expose supported recipe-handler/inventory/transfer hooks with explicit capabilities and error feedback.
- [x] **A07** Expose search text/focus, recipes/uses display, favorite recipe context and tree/default navigation APIs.
- [x] **A08** Expose custom recipe widgets/renderables/tooltips, including fluids and generated ingredients.
- [x] **A09** Add example integration and focused contract tests driven by a real workspace mod.
- [x] **A10** Document and version the public API; publish a separate API artifact only if an actual consumer needs it.

## 13. Workspace integrations and compatibility bridges

Existing Cellar entries: `3cf02a34` for workspace integration and `788cc0ae` for bridge research.
References: sibling mods' existing JEI plugins and EMI's `jemi/` bridge.

- [x] **M01** Vanilla Storage: virtual-slot recipes/uses, exclusions, search bridge and ghost filters through public hooks. Terminal/backpack use the public screen/handler API and native item-drop zones. JEI retains the single-owner search bridge when installed. Native live checks remain pending.
- [x] **M02** Vanilla Storage: supported network-backed recipe filling using its validated inventory/action contracts.
- [x] **M03** Vanilla Pipes: item/fluid ghost filter inputs and correct filter-screen exclusions.
- [x] **M04** Aetherial Enchanting: rune/enchantment component variants, custom recipe displays and required screen hooks.
- [ ] **M05** Audit current 26.2 JEI APIs, select a tested bridge subset, then port category/widget/ingredient/runtime/transfer adapters for that subset.
- [x] **M06** Investigate existing EMI addon compatibility separately from a new NEXI plugin API; document actual supported versions/contracts before promising compatibility.

Sibling changes belong in their own authorized project work. A recipe-viewer API with similar names does
not automatically load EMI or JEI binary plugins. Existing JEI bridge code is an older implementation reference.

VStorage follow-up (2026-10-18): terminal and open backpack terminal fill-one now use the native
RecipeTransferPayload and its authenticated material sources. Craft mode selects the native planner preview;
starting a job remains a VStorage action. Component-aware allocation includes accessible grid/player/backpack
stacks and online network stock, placing shaped holes in physical top-left 3x3 coordinates. Native VStorage
owns extraction, rollback and displaced-input policy. No sibling source or jar changed.

The reported backpack deposit/withdrawal interference came from missing custom-tab exclusions. Both sidebars
now reserve the open pane and child controls, letting virtual cells and empty deposit space keep native
presses/releases. R/U/A also resolve virtual item hover. Only the real current screen may initialize sidebar
state; embedded Tool Link screens cannot replace it. Current profile VStorage matches the local API jar by
SHA-256. Build has 83 game-free tests; actual backpack transfers/planner behavior still need retest.

## 14. Reload lifecycle, indexing and performance

Reference: `runtime/EmiReloadManager.java`, `EmiReloadLog.java`, `EmiProfiler.java`, `registry/EmiRecipes.java`,
`EmiRecipeSorter.java`, `search/EmiSearch.java` and `screen/StackBatcher.java`.

- [x] **P01** Coordinate recipes, tags, language/resources, creative variants, plugin data and saved ingredient resolution in one reload lifecycle.
- [x] **P02** Build direct input/output/category indexes so lookup does not repeatedly scan the full recipe list.
- [x] **P03** Add reusable search indexes and stale-result cancellation; keep registry/game-sensitive work on the required thread.
- [x] **P04** Avoid rebuilding complete item catalogs on every screen change once invalidation is reliable.
- [x] **P05** Cache expensive tooltips, tag compression and generated examples with correct world/language/resource invalidation.
- [ ] **P06** Profile retained rendering with large catalogs and custom item renderers before choosing a 26.2 batching strategy.
- [x] **P07** Surface reload progress/failures and isolate bad item, recipe, resource or plugin entries instead of breaking the whole viewer.
- [ ] **P08** Verify no old registry holders, screen/menu references or worker results survive world changes and disconnects.

2026-10-20 verification evidence: isolated native server bootstrap and seven NEXI server tests passed
(eight total including Minecraft's built-in test). They cover native families and selected real-handler
refusals/conservation, with fake players and no socket transport. History's missing-transport probe was
fixed and rerun; screenshot cancellation and independent saved-sidebar teardown have new offline coverage.
Client attempts exited at onboarding, so GUI, JEI runtime, GPU profiling and actual world-switch checks remain
unverified. The user then prohibited further server runs, including integrated-world verification. The full
acceptance boxes remain pending; evidence and limits are in PENDING-TESTS.md and
verification/native-server-2026-10-20.json.

## 15. Full port verification and release work

These are delivery tasks for a working port; they are not extra copied user features.

- [x] **Q01** Maintain meaningful game-free tests for search, identity, quantities, allocation, tree arithmetic, cycles and persistence migrations.
- [ ] **Q02** Exercise every supported recipe family with real 26.2 data, including component variants and dynamic outputs.
- [ ] **Q03** Test standard, creative, recipe-book and modded inventories at multiple GUI scales/resolutions and with exclusions.
- [ ] **Q04** Test full press/release/drag ownership, focused typing, carried stacks, modal/tree navigation and shortcut rebinding.
- [ ] **Q05** Test favorite/history/default/hidden data across restart, scope changes, missing mods, malformed files and failed writes.
- [ ] **Q06** Test datapack/resource/language reloads, disconnect/rejoin, dimension/world switches and limited remote-server data.
- [ ] **Q07** Test fill/craft/create/delete actions with permission failures, stale menus, missing inputs and full inventory/cursor states.
- [ ] **Q08** Verify dedicated-server classloading, client-only browsing and optional server capabilities for the shipped feature set.
- [ ] **Q09** Test the selected mod pack, including render/tooltip/inventory mods and enabled bridge integrations; document known limits.
- [x] **Q10** Finish user-facing controls/config docs, support matrix and release packaging; retain upstream notices for imported portions.

## Extras outside the core port

EMI includes a chess sidebar/easter eggs (`chess/`, `SidebarType.CHESS`, special search animations). These
are recorded so the audit does not omit them, but are optional extras rather than baseline recipe-viewer tasks.
Fabric/Forge loaders are outside the current NeoForge-first project scope. Old transformation shims, packaging
internals and obsolete rendering/network calls should be replaced where 26.2 requires, rather than copied blindly.

These existing workshop topics remain separate, with their documents' approval status unchanged:

| Proposal | Existing Cellar entry | Status |
| --- | --- | --- |
| Crafting-layer checklist and gathering HUD | `1ba6ae28` | Discussion only; [workshop document](feature-workshop/crafting-layer-checklist.md) |
| Block palette finder | `775b6471` | Discussion only; [workshop document](feature-workshop/block-palettes.md) |
| Enchantment explorer | `64f2c6e8` | Discussion only; [workshop document](feature-workshop/enchantment-explorer.md) |
| Item action wheel | `620e396f` | Discussion only; [workshop document](feature-workshop/quick-action-wheel.md) |
| Equipment comparison | `1babaf5f` | Discussion only; [workshop document](feature-workshop/equipment-comparison.md) |
| Production-rate planner | `f9064418` | Withdrawn/dropped; do not implement |

## Cellar tracking

Umbrella: `d307d517` (better emi). Existing `824bb5b1` tracks the tree/material/crafting work in sections
4 and 5. Integration and bridge entries above remain active. Earlier completed sidebar, recipe and favorite
entries describe the delivered baseline; the unchecked tasks here are the remaining parity work.

Group entries link back to the matching numbered section of this checklist. Keep detailed acceptance boxes
here rather than duplicating every checkbox into Cellar. A completed baseline entry is not proof of full parity.

| Section | Cellar entry |
| --- | --- |
| 1. Ingredients/fluids/tags | `74d2ecaf` |
| 2. Remaining vanilla recipes | `f42c38c3` |
| 3. Recipe UI/widgets/navigation | `4614a701` |
| 4. Transfer/crafting | `824bb5b1` (existing tree/crafting work) |
| 5. Recipe tree/defaults/costs | `824bb5b1` (existing tree/crafting work) |
| 6. Craftables/history/favorites | `38e25f01` |
| 7. Search | `aa6a8aee` |
| 8. Sidebars/input | `6ffe965d` |
| 9. Config/shortcuts | `ed1aa82c` |
| 10. Creative/developer tools | `23995477` |
| 11. Resources/assets/translations | `978ae9e9` |
| 12. Public API/plugins | `e245a058` |
| 13. Integrations/bridges | `3cf02a34`, `788cc0ae` (existing) |
| 14. Reloads/performance | `6b595dbb` |
| 15. Full verification | `c3690847` |
