# Item browser, sidebar and recipe verification

## Automated

Run from `C:/mc/Nexi`:

```powershell
.\gradlew.bat --offline build
```

Current build passes compilation, packaging and 291 Minecraft-free JUnit tests. The latest fuel/composting
batch adds 16 arithmetic, generated-identity and saved-pin retention regressions, including 2,000 randomized
fuel-equivalence checks. Current delivery status and its combined manual checklist are in PENDING-TESTS.md.
The prior automated inventory below describes earlier batches rather than an exhaustive current count:
six baseline query tests,
four paging tests, seven sidebar-layout tests, ten exclusion-mapping tests, five recipe-grid tests,
six lookup-history tests, three captured-release tests, four component-requirement tests and eight recipe-page
layout tests, six item-journal tests, three scope tests and three atomic-file tests. These cover prefix isolation,
quoted operators/escapes, incomplete input, AND/OR and
negation, locale-independent matching, tooltip-line separation, partial pages, filter/resize clamping, exact
page boundaries and invalid/large dimensions. Sidebar tests cover minimum/wide viewports, cramped layouts,
half-open hit bounds, header/footer exclusion and partial last pages. Exclusion regressions cover corner
buttons, compacted paging without missing items, native slots, blocked search positions, separate grid/search
hit regions, fully obstructed grids and touching bounds.
Recipe regressions cover shaped gaps/centering, duplicate slots, back-state restoration, bounded history,
release ownership after modal closure, required components/removals and extra names/damage.
Page regressions cover compact/mixed-height packing, complete ordered paging, empty results, resize clamping,
workstation clearance and selected-tab hit bounds. A local atlas/layout fixture was inspected; it is not a game capture.
Library regressions cover favorite order/toggling/capacity, variant and recipe identity, MRU deduplication and
mode replacement, stable safe scope filenames, immutable snapshots, UTF-8 replacement, failed-write cleanup
and left-sidebar/search hit-region separation. Six ingredient-allocation tests and ten crafting-fill tests
cover count accounting, overlapping alternatives, exact component predicates, immutable failure snapshots,
matching-stack preservation, full-inventory rejection, freed-space reuse, locked sources/destinations and
2,000 deterministic randomized conservation cases. Six network-fill tests cover physical narrow/shaped/
shapeless grids, component alternatives, shortages and invalid dimensions. Detached-pane exclusions cover
virtual cells, empty deposit space and restoring NEXI cells on close. Eight more regressions cover shortcut
precedence, exact-one reduction, whole-stack fills, stack limits, alternative selection and 250 randomized
maximum-fill conservation cases. Twelve input-only cooking regressions cover manual fuel policy,
burnable inputs, exact variants, input retention, locked and virtual sources,
displaced-input rejection and 300 randomized conservation cases. Native codec/config/UI remains a game test.
Five missing-input regressions cover display-slot holes, shared counts, component variants, overlapping
alternatives, fresh-stock updates, input/fuel overlap and filtering 10,000 unrelated network rows.
Four native-choice identity regressions cover equal outputs, changed filtered ordering, component predicates
and unavailable recipe identities. Four three-input allocation regressions cover optional smithing holes,
nonstackable exact bases, overlapping virtual stock and full-inventory displaced-base rejection. These do
not execute native stonecutter/smithing assembly or result-taking hooks.
Ten abundance regressions cover split local/network sources, equal whole-batch budgets, counts above 64,
exact variants, stable ties, saturation, locked stock and retention of valid ordinary grids. Residual
allocation still protects narrow ingredients. Structured display/tooltips and workstation lookup remain
native gameplay checks.

Twelve material-plan regressions cover recursive rounding, shared intermediates at different depths,
component-distinct resources, cycles, independent branches, raw/unsupported nodes, resolver isolation,
node/depth bounds and arithmetic overflow. Three camera tests cover anchored zoom, inverse hit transforms,
screen-space panning, reset, clamping and invalid events. Four branch-fold tests keep shared ingredients
reachable through unfolded parents and leave all material totals unchanged. Native recipe resolution,
tree rendering, history/reload and optional-host behavior still require gameplay checks below.

Seven station-routing tests cover keeping the selected matching station, deterministic exact-type choice,
unloaded/unlinked exclusion, acknowledged target/home sync, a settling tick before fill, one-shot dispatch,
changed host/page/type cancellation and deadline refusal. Native list replies, optional backpack behavior,
exact output/quantity preservation and server authorization remain live checks in PENDING-TESTS.

Fifteen new direct-crafting tests cover whole-result capacity before input consumption, partial-output
refusal, native reverse insertion order and first-empty-slot behavior, shared remainder space, stacked
inputs, in-grid reusable returns, shaped holes, cursor component/capacity limits, locked destinations,
malformed snapshots and immutable failures. They include 1,000 randomized exact-resource conservation
cases. Gesture tests keep ordinary fills separate, select inventory/cursor explicitly, honor the config
switch and give Ctrl precedence over Shift. These tests do not execute native result-taking or packets.

Ten new defaults regressions cover exact component identities, atomic file round trips, unresolved
output/recipe retention, version/malformed/duplicate/over-capacity refusal, mutable input/snapshot
isolation, property-order equality, updates/unsets after numeric codec/parser round trips, independent
scope files and explicit/session/saved route precedence. Missing chosen ids remain unresolved until
cleared or explicitly replaced. Gson 2.14.0 matches Minecraft's resolved library and is test-only here;
no game startup is required for file tests. Native ItemStack codec/lifecycle/UI remains a live check.

Twenty-six combined-search regressions cover regex fields/negation/AND/OR, escaped slashes and operators,
Unicode classes, malformed/partial input, syntax spans, independent field options, empty queries,
query/pattern/field-size limits, hostile backtracking and zero-width/repeat guards, whole-source scan
exhaustion without partial results, recovery, 36-entry unique history/draft restoration, shared query
state and live option recompilation. The tests use detached strings; native formatting, clipboard/caret,
mouse/key focus/release, inventory tints and optional-menu geometry remain gameplay checks.

The 207-test build is installed and its hash verified. The user reported prior installed behavior appears
to work except automatic station selection; detailed rows were not confirmed individually. The new build
adds direct vanilla crafting. The user reported the guided inventory/cursor, quantity, overflow and cake
return flows work; broader matrix checks and automatic-selection cases remain pending. The new defaults
build was installed after the user closed Minecraft and the cooldown passed. The user subsequently
reported the guided default choice/tree/restart/clear flows work. Search S01/S03–S08 now ships as one
larger batch; see the single combined gameplay pass and verified hashes in PENDING-TESTS.md.
See [PENDING-TESTS.md](PENDING-TESTS.md).

The game adapters and rendering compile against the workspace's pinned 26.2 API. The user confirmed that the
deployed standalone item browser opens. That report does not separately confirm search, paging or tooltips.
The first inventory sidebar failed to appear in standard inventory; the user confirmed its revised layout
works. Initial recipe lookup also works according to the user. The EMI UI revision and detailed inventory
cases still need live testing. Neither viewer requires or bundles the EMI/JEI mod or sibling mods.

## Manual checks pending

The user-approved profile is
`C:/Users/MSI/AppData/Roaming/ModrinthApp/profiles/NeoForge 26.2`. Close Minecraft, then run
`.\gradlew.bat deployJar` from the project root. It builds, runs checks and copies only the runtime jar to
that profile's `mods` folder. Future additions follow the same deployment flow and a request to test them.

Use the workspace's existing 26.2 mod versions when adding optional mods to a test profile. This jar is an
early viewer with optional server-assisted filling and direct vanilla player/table crafting.

## Direct crafting checks (pending)

Use Alt+left on + or a saved recipe for inventory, Alt+right for cursor. Shift requests up to 64 complete
crafts; Ctrl forces one. Four separate Controls bindings start unbound; craftMouseGestures disables only
the Alt gestures. The user reports the guided basic flows work; the wider cases below remain individually
pending unless recorded otherwise in PENDING-TESTS.md.

| Check | Expected behavior |
| --- | --- |
| Player 2x2/table 3x3, shaped/shapeless, recipe + and saved pin | One exact native craft per step, correct variant/count, normal recipe awards/hooks; fill-only clicks unchanged |
| Inventory/cursor, Shift and Ctrl+Shift, multi-output sticks/planks | Correct destination, at most 64 complete crafts, Ctrl one; cursor stops before partial output; completed steps remain committed |
| Full inventory, output stack with 1–3 spaces for four planks, cursor near limit | Reject before changing slots if first complete output cannot fit; later failure stops batch without drops or partial result |
| Cake/milk buckets, stacked mod inputs with returned bottles, reusable nondamaged inputs | Native returns in correct physical cells; shared space checked after output insertion; no dropped/voided containers |
| Component variants and two recipes accepting same grid | Exact selected native recipe and output rechecked per step; wrong variant/winner rejected |
| Focused NEXI/terminal/backpack/native fields, held keys and mouse rebindings | Search retains text; one action per press; click/release cannot move unrelated native slots after modal dismisses |
| Disable Alt setting, then use independent optional bindings | Alt stops direct crafts; optional keyboard/mouse actions remain available over recipe/pin; ordinary fill behavior retained |
| Hover + with Alt and insufficient space in only one destination | Separate inventory/cursor status shown; button available if either destination can accept first complete craft |
| VStorage/backpack, furnace/stonecutter/smithing, special/custom recipes, damaged output/returned tool | Direct crafting refuses clearly; ordinary filling/planner/workstation selection and manual fuel remain unchanged |
| Server without NEXI or old fill-only NEXI | Missing craft capability hint; browsing/filling capabilities stay independent |
| Multiplayer stale menu/state, death/spectator, limited crafting lock, inventory changes | Server rejects invalid requests, syncs authoritative cursor/menu; no duplication/deletion/wrong recipe |
| Dedicated server and client without VStorage/Core | New payload and common crafting code load without client/optional classes |

## Browser and existing feature checks (pending unless noted)

| Check | Expected behavior |
| --- | --- |
| Enter a world and press O | Browser opens, mouse is available, search gets focus, game remains unpaused |
| Rebind Open item browser in Controls | New key works; typing in another screen does not open the browser later |
| Search `iron -sword`, `@minecraft`, `#ingots`, `$sharpness` | Correct field filtering; multiple terms combine with AND |
| Search `"iron ingot"` and `iron \| gold` | Phrase and OR behavior agree with syntax |
| Scroll over grid or use arrows, then narrow search | Pages stay in range; old tiles disappear and empty results show a message |
| Resize or change GUI scale | Search stays intact; grid and page bounds fit the new size |
| Hover enchanted books, potions and available rune variants | Native tooltip appears and different component variants remain separate |
| Use an item/block in the standard hidden-from-recipe-viewers tags | Hidden entry is absent |
| Change language/resources/datapack, then reopen browser | Search documents and variant snapshot rebuild |
| Leave one server and join another | A newly opened browser uses the new world's registries and tags |
| Press Escape or Done | Returns to gameplay without moving or granting items |

## New sidebar checks

If another item viewer is installed, hide its overlay while testing NEXI; viewer-to-viewer exclusion
coordination is not implemented yet. Test with a disposable stack when checking native click/drag behavior.

| Check | Expected behavior |
| --- | --- |
| Open standard player inventory and an ordinary chest | Transparent item grid appears at upper right, paging above and search at bottom center; native slots keep their positions |
| Keep corner controls from other mods visible | Only overlapping cells disappear; remaining items stay visible and reachable across pages |
| Click sidebar search and type `iron -sword` or a word containing your inventory key | Results filter; inventory stays open; hotbar keys and shortcuts do not fire |
| Use Ctrl+A/C/V, arrows, Home/End and selection in search | Native text editing works |
| Escape/Enter while search is focused | Releases focus; a later Escape closes inventory normally |
| Scroll sidebar and click page arrows | Changes only sidebar page; empty tiles do not select native slots |
| Hover a sidebar item | Native tooltip appears; the cursor's carried stack remains above the overlay |
| Carry a stack, click sidebar grid/search/page arrows, then release elsewhere | Stack stays carried; no grants, moves or outside-drop actions |
| Begin a native slot drag and release over the sidebar | Native drag cleanup completes; carried items are not dropped into the world |
| Resize between sidebar mouse press and release | Release remains captured; it cannot become a native outside click |
| Toggle vanilla recipe book, including narrow mode, or change GUI scale | Grid avoids native controls; available search and page controls remain rendered and usable |
| Repeat carried-stack and drag-release checks in creative inventory | Creative outside-click cache cannot discard items over the overlay |
| Narrow screen until less than three columns fit | Sidebar hides; native inventory remains usable |

## Recipe checks pending

| Check | Expected behavior |
| --- | --- |
| R over iron ingot in inventory; left click it in either index | Crafting/smelting/blasting recipes appear, including undiscovered recipes in singleplayer |
| U or index right click iron ingot; click ingredients, then Escape/Back | Uses and nested lookup work; back restores category/page; final back returns to same inventory/search |
| Inspect pickaxe, sticks and shapeless recipes | Shaped gaps/centering and input counts remain correct; alternatives cycle and outputs show counts |
| Inspect smelting/blasting/smoking/campfire and coal uses | Furnace views show fuel/time/XP; campfire shows time and is absent from fuel uses |
| Inspect stonecutting, smithing and component variants | Inputs/station/output appear; native dynamic examples remain distinct; named/damaged tools retain base recipes |
| Type R/U in search; rebind lookup keys; use arrows/scroll/Tab in recipe view | Search keeps letters; rebound controls work; pages/categories change without native slot actions |
| Mouse Back closes view, then release over inventory; repeat after resize | Release stays captured; underlying stack does not move; carrying a stack prevents opening |
| Hover ingredients/outputs with tooltip mods and resource packs | Full native tooltip appears above view; underlying-slot tooltips stay hidden |
| Run /reload with changed recipes while view is open | Native sync rebuilds results; stale recipes disappear |
| Join server without NEXI, then switch worlds | Limited sync is labeled; only available recipes appear; old world's recipe references clear |
| Open Crafting with shaped and shapeless matches | Both share one icon tab and page sequence; shapeless rows show EMI's marker |
| Compare recipe view to EMI | EMI frame, tabs, header arrows, compact grids/output slots, cooking flame and bottom workstation strip are present |
| Click category heading, switch tabs including overflow, then Back | All recipes in category appear; tab groups stay reachable; lookup state restores |
| Search and page the right index while recipes are open | Index stays bright and usable; letters stay in search and no hidden native slots receive input |
| Open recipes from standalone O browser, then return | Same EMI recipe layout and right sidebar appear; returning restores standalone grid without duplicate controls |

## Crafting fill checks pending

Only ordinary shaped/shapeless native recipes in the exact vanilla player 2x2 and table 3x3 menus are
enabled. Click EMI's small fill button to the right of a recipe row. Enabled hover explains fill-one;
disabled hover explains the missing requirement. A sent request returns to the same container and the
server reports success/rejection in the action bar. Filling does not take the result. Shift+click on the
recipe lookup + button fills maximum available sets; Ctrl+click fills exactly one. Plain click retains
existing matching grids and the host's planner behavior.
Saved recipe pins have separate gestures: Shift+left click fills maximum available sets (up to 64 and item
stack limits); Ctrl+left click sets one per occupied ingredient slot. Ctrl wins if both modifiers are held.
Excess items return through the host's normal transfer policy. These gestures fill the physical grid even
when VStorage Craft mode is active; ordinary fill buttons can still select its planner preview.

| Check | Expected behavior |
| --- | --- |
| Open player inventory, look up sticks/planks/torches, click fill | Native 2x2 grid receives one set; same inventory stays open; result can be taken normally |
| Open table, look up pickaxe/chest and a shapeless recipe | Correct 3x3 shape/holes or shapeless cells appear; native result count matches selected recipe |
| Try a 3x3 recipe from player inventory | Button disabled with larger-grid hint; no inventory change |
| Start with valid shifted/mirrored shape and full input stacks | Fill keeps current grid and counts; it does not increment or re-center an already valid arrangement |
| Use a recipe with broad/exact overlapping ingredients and few materials | Allocation preserves scarce exact inputs; ingredients are counted once |
| Test component-specific shaped/shapeless mod recipes, named/damaged items and two potion/book variants | Native predicates decide inputs; exact components survive movement; incompatible variants are not substituted |
| Leave unrelated items in grid, then fill with nearly/full inventory | Displaced items merge only with identical components; space freed by consumed inventory stacks is usable; overflow rejects whole plan |
| Missing ingredients, locked slots or carried stack after recipe view opens | Disabled/rejected with feedback; no partial fill, drops or cursor change |
| Fill from chest, creative inventory, standalone browser or unsupported custom menu | Unsupported menu hint; no native slot actions |
| Fill campfire, stonecutting, smithing or dynamic special crafting | Unsupported recipe hint; no changes |
| Click fill and release/drag over native result/slots, including after resize | Captured press/release cannot take result or move underlying slots |
| Join server without NEXI or with older NEXI lacking channel | Browsing still works; fill disabled with server-capability hint |
| Multiplayer: change inventory or close/reopen menu before request executes | Stale id/state or invalid menu rejected; no client prediction/desync |
| Multiplayer: spectator/dead player or limited_crafting with recipe locked | Request rejected; no item changes |
| Conflicting datapack recipes sharing input grid, including same output with different remainders | A selected recipe that loses native selection is rejected before mutation |
| Take filled recipe result with buckets, reusable tools and full destination inventory | Vanilla result-taking retains remainder/damage hooks; no duplicate, missing or changed-variant items |
| Dedicated server with NEXI; repeat join/reload/disconnect | Common networking loads without client classes; current server recipe is re-resolved for each fill |
| Shift+left click recipe favorite in vanilla inventory/table, VStorage terminal and backpack terminal | Maximum whole sets fill without opening recipe lookup or taking output; limited stock and nonstackable ingredients cap quantity |
| Shift+click + in recipe lookup; repeat Ctrl+click and plain click | Same maximum/exact-one quantities as saved pins; plain click retains previous behavior; release stays captured |
| Ctrl+left click recipe favorite, including after maximum fill | Exactly one per required slot; excess returns through host policy; vanilla rejects safely if excess cannot fit |
| Ctrl+Shift+click pin, right click, ordinary click and modified item-only pin click | Ctrl wins; right/ordinary/item-only clicks retain lookup |
| Repeat saved-pin quantity clicks while recipe modal is open, then use native inventory slots | Modal closes on sent fill; release is captured once; next ordinary native click/release is not swallowed |

These are unrun live checks. Game-free conservation tests do not verify native hooks, networking,
server classloading or rendering.

## Missing ingredient overlay checks pending

Missing ingredients have translucent red overlays only while hovering the lookup + button.
All shortage rows below assume the pointer is over + unless explicitly testing hover exit.

| Check | Expected behavior |
| --- | --- |
| Look up pickaxe/chest with no materials, then acquire some | Only missing occupied inputs turn red; count shortages update as materials arrive |
| Have two iron for three input slots; mix broad/exact alternatives | Shared stock counted once; one required slot remains red; a fully satisfiable alternative assignment has no red slots |
| Hover recipe favorite in inventory, VStorage terminal and backpack | Preview highlights only missing occupied inputs in red, using current stock |
| Hover +, then move to ingredients, output, blank space or another recipe | Red appears only for hovered + recipe and disappears immediately on exit |
| Check potion/book/component-specific inputs | Wrong variants stay red even when item type matches; correct components clear red |
| Put matching items in cursor, output, unrelated chest, locked slot or offline network stock | Those are not available input stock; red shortage remains |
| Move materials among native main inventory/input slots or online VStorage stock | Available eligible stock clears red; duplicated physical slot views do not invent counts |
| Empty shaped gaps, recipe output and workstation icons | No missing-input tint |
| Cycle alternative display icons, resize, reload, disconnect/rejoin | Correct slot geometry and native predicate identity remain; no old-world shortage state |
| Hover + with render/tooltip mods | Item remains visible through red overlay; button tooltip works above it |
| Cooking fuel slot empty, occupied or burning | Fuel stays untinted and never counts as transferable input stock |

These rendering and gameplay checks remain unrun.

## Furnace transfer checks pending

Only exact native FurnaceMenu, BlastFurnaceMenu and SmokerMenu are supported. Cooking recipes use their
matching native type/class, component predicates and result. The same plus button and saved recipe gestures
fill one, exact-one or maximum inputs only. Fuel is placed by the user only. Result-taking, XP and
fuel/container consumption remain native. Selected embedded VStorage terminal/backpack cooking pages use
the same native classes with host/session/network guards.

| Check | Expected behavior |
| --- | --- |
| Fill iron smelting in furnace, iron blasting in blast furnace, food smoking in smoker | Matching input placed; fuel slot and unrelated burnable inventory stay untouched |
| Repeat through saved recipe Ctrl/Shift clicks and lookup + / Shift+ / Ctrl+ | One/default/max quantities agree with supported crafting controls |
| Shift-fill 64 ordinary inputs with eight coal, two coal, then no fuel | Same input quantity each time; no fuel moves |
| Shift-fill log smelting with only 64 logs and empty fuel | All 64 logs fill input; none go to fuel; furnace waits for user fuel |
| Already valid 32 inputs with one fuel; ordinary fill | Existing working stacks stay intact; no forced removal/recount |
| Ctrl-fill after maximum, with space/full inventory | One input remains and excess returns; failed return leaves all stacks unchanged |
| Named/component-specific input; valuable burnable items in inventory and fuel slot | Native Ingredient.test chooses exact input; unrelated items and fuel slot remain unchanged |
| Empty bucket, lava bucket and already burning wet-sponge setup | Fuel-slot contents stay untouched; native remainder/water-bucket behavior still applies |
| Already burning with no spare fuel | Inputs may fill using existing heat; remaining heat is not estimated, so further fuel can be needed later |
| Wrong cooking category/menu, campfire, custom menu subclass, carried stack, locked slots | Disabled/rejected with feedback; no unrelated movement |
| Full/incompatible result stack | Fill rejects; result never extracted, overwritten or used as ingredient stock |
| Multiplayer stale menu/inventory, permission or recipe reload | Server re-resolves current recipe/menu and rechecks slots, output and native winner before any mutation |
| Compare limited_crafting behavior | Crafting keeps its native unlock gate; ordinary furnace processing is not incorrectly gated by the crafting-only rule |
| Repeat furnace/blast/smoker through selected VStorage terminal and backpack workstation pages, stock only in network | Selected station input fills; parent menu stays open; no fuel placement or client prediction |
| Disconnect Tool Link/network, leave wireless range, replace station block, switch page or close backpack before server handles request | Request rejects safely; partial network borrowing rolls back without voiding |
| Network missing inputs, full inventory with displaced input, locked backpack slots or full output | No partial physical plan; precise failure feedback; fuel untouched |

These gameplay checks remain unrun. Input filling succeeds without fuel; burning begins only when native
state has user-provided fuel or existing heat. Network-first return on recipe switching is tracked separately
in VanillaStorage Cellar task `8a48de93`; existing return policy remains in place.

## VStorage regression checks pending

User reported fill working in player inventory but missing in VStorage, and deposit/withdrawal interference
in backpack terminal. This does not establish a vanilla table failure. NEXI now uses explicit optional native
VStorage contracts; original vanilla-only transfer did not cover these hosts.

| Check | Expected behavior |
| --- | --- |
| Open backpack terminal with favorites and items in virtual list | NEXI avoids whole pane/rails; left/right clicks withdraw normally |
| Carry stack, click occupied and empty virtual grid space | Native VStorage deposits; no NEXI recipe/favorite or outside-drop action |
| Shift-click native player/backpack slots; open/close/resize terminal tab | Native transfers work; exclusions track pane and freed NEXI cells return on close |
| R/U/A over virtual item in either terminal | Correct resource/components selected; ordinary clicks retain native meaning |
| Fill recipe from standalone VStorage crafting terminal and backpack terminal | One physical set from online network plus permitted grid/player/backpack stock; original host stays open |
| Narrow shaped, 2x2 and shapeless recipes with overlapping inputs | Physical grid keeps holes/row breaks; scarce exact ingredients counted once |
| Missing materials, disconnected network, closed/unsupported host | Disabled hint or native server refusal; no client slot prediction |
| Enable native Craft mode, select recipe and click fill | Native planner previews selected output/recipe; job still needs native confirmation |
| Switch embedded Tool Link pages, then transfer items and use sidebars | Local-origin child never takes global sidebar ownership |
| Run without VStorage; run VStorage without Sophisticated | Vanilla viewer still loads; absent optional types stay behind mod guards |

Native VStorage owns transfer rollback/return policy. NEXI's vanilla-menu stale-state and inventory-space
guards are not claims about that separate handler. Full inventories, permissions, offline stock and
multiplayer still need live verification. These gameplay checks are unrun after this fix.

## Favorites/history checks pending

The user confirmed basic favorites and corrected ingredient-versus-recipe shortcut priority work. Detailed
preview/badge, persistence, reload and input cases below still need their own live verification.

| Check | Expected behavior |
| --- | --- |
| Hover item in inventory/index and press A; press again or rebind key | Favorite appears/removes in left grid; holding key does not repeatedly toggle; search fields keep letters |
| Favorite component variants and two recipes producing same item | Variants/recipe bookmarks stay distinct; recipe pins show EMI's corner badge and output amount |
| Hover both recipe pins in inventory and with recipe modal open | Each tooltip displays its exact full recipe grid, ingredients and output; no raw recipe-id line or duplicate tooltip |
| Favorite shaped/shapeless crafting, stonecutting, smithing and cooking outputs | Preview matches each recipe page, including shapeless marker, alternative ingredients and output counts |
| Reload recipes or enter another world where bookmarked recipe is absent | Preview refreshes from current sync; missing recipe retains pin/badge and shows unavailable hint, without stale preview |
| Press A over occupied recipe ingredient or fuel hover area, including when ingredient equals output item | Adds/removes that ingredient as an item-only favorite, without recipe badge or preview |
| Press A over empty slot, arrow, output and four-pixel padding, then click favorite | Each position toggles the same recipe/output bookmark; matching category/page opens |
| Press A in gap between recipes, page header, workstation strip and focused search | Gap/header do not favorite recipes, workstation keeps ordinary item favorite behavior, and search retains A for typing |
| R/U over recipe ingredient after whole-recipe favorite change | Recipes/uses still target the hovered ingredient |
| Left click unavailable saved recipe | Lookup falls back to current item recipes |
| Perform R/U lookups, click left heading, then replay history | Latest unique lookup is first; left click restores its last mode; right click explicitly opens uses |
| Close/restart game and reopen inventory | Favorites and recent lookups persist with item components and order |
| Default SHARED: switch worlds/servers | Same serialized list is available; items missing from current registry hide without being erased |
| Change favoritesScope to WORLD_SERVER using Mods config, reopen inventory and change worlds | Separate lists appear; switching back to SHARED restores existing shared entries |
| Toggle recipe book, resize, use corner controls and drag/release over left sidebar | Local exclusions and paging remain correct; native controls still work and no carried stack drops |
| Test malformed/unknown-version saved file in disposable profile | File is retained and no empty list overwrites it; load failure is reported |
