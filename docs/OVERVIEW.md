# NEXI overview

## Confirmed direction

- Expanded name: **Not Exactly Excessive Items**. Working and display name: **NEXI**.
- An EMI-inspired item and recipe viewer, with selected behavior changed, improved or added later.
- NeoForge is the standard platform, matching the user's other mods.
- Minecraft 26.2, NeoForge 26.2.0.63 and Java 25 match the existing workspace.
- EMI is the primary code reference. Its source is available for adaptation; this is not restricted to
  copying ideas or reimplementing every algorithm from scratch.
- Better integration with the other workspace mods is an intended direction. Exact features remain open.
- The user authorized starting the EMI-like baseline and adding starter tasks to Cellar project `p-4c3dcee9`.
- A separate GPT-6.1 Sol / High chat handles discussion of improvements; coding remains in this project.
- The inventory UI follows EMI's transparent grid layout; the user rejected a separate enclosing panel.
- Recipe UI also ports EMI's textures and layout. Shaped/shapeless share Crafting, with shape indicated per recipe.
- Favorites/history default to shared profile storage, with a client-config option for separate world/server lists.

## Current implementation

The Gradle wrapper, NeoForge build, generated metadata and common/client entrypoints are present. The first
browser opens with a rebindable O key from gameplay and shows paged item variants with hover tooltips.
Creative-tab search entries preserve component variants; registry defaults supply items absent from those
tabs. Standard item/block hidden-from-recipe-viewers tags and enabled feature flags are respected.

Game-free query matching supports names and identifiers, mod names/namespaces, tags, tooltip text, phrases,
negation, AND and OR. Item/recipe snapshots now share one client level/reload revision across screen changes;
resource/language/recipe/tag/data-map/book updates and world changes invalidate them together. 308 unit tests cover query semantics, page/hit-index boundaries, sidebar layout,
exclusion-aware paging, recipe grids/history, captured releases and component requirements.

The next local batch adds native Fuel and Composting information categories (V02/V03). Fuel shows separate
furnace/blast/smoker burn durations, standard-smelt equivalents and returned containers without filling fuel.
Composting reads synced NeoForge data maps, explains seven layers, the guaranteed positive first layer and
average inputs before bone meal. Both support stable recipe pins and native tooltips, and are excluded from
transfers, Craftables, persistent recipe defaults and material-tree calculations. Default-stack facts are
explicitly labeled; arbitrary component-sensitive mod variants need adapters. Client tag/data-map/recipe
updates invalidate previews. Build/tests pass; deployment passed process/log guards after the user's install
request, with matching local/profile hashes. One combined live check is in PENDING-TESTS.md.

The next cohesive batch adds server-confirmed craft history, exact favorite drag insertion/reordering/
removal and per-scope sidebar-source persistence. History is a separate 128-entry newest-first journal,
including native completed crafting, exact vanilla stonecutter/smithing takes and furnace output pickups.
Furnace context stays item-only when the exact recipe is unavailable; arbitrary custom stations/world
pickups remain adapters. An optional clientbound capability and a separate common station-history mixin
keep client GUI classes out of dedicated-server linking. Ghost drags begin on NEXI index/saved/recipe
tiles with empty cursor, preserve exact item/recipe identity and never send inventory actions. Escape,
resize, reload or world/menu changes cancel safely. Existing version-one scope files gain optional history
and source fields with atomic saves; malformed/future files stay untouched. F03/F04 are implemented;
F07 remains partial for future hidden/non-item state. See PENDING-TESTS.md for deployment and live checks.

Inventory/container screens get a right sidebar using the same catalog and search semantics. It attaches
native EditBox/Button widgets, pages icons, shows item tooltips and consumes its own input. Its transparent
grid aligns to the upper right, with at most twelve columns, paging above and search at the bottom center.
Search falls back below the grid if native controls occupy the centered position. Native panels, active
slots and visible widgets exclude only their overlapping cells; remaining items compact into free cells.
The sidebar hides when fewer than three columns fit or every cell is obstructed. It relayouts for
recipe-book and native layout changes without moving inventory slots. Focused typing cannot reach container
shortcuts, and press/release capture is retained across a resize.

Client-only mixins treat the visible overlay as inside the container for outside-click tests, including
recipe-book and creative overrides. The creative inventory's cached outside flag is also cleared. Native drags
can then finish their own bookkeeping without discarding the carried stack over the sidebar. Sidebar presses
and their corresponding releases are consumed. Integration with arbitrary mod overlays or another viewer's
item list is not implemented. Hide the other viewer's overlay if one is installed during testing.

R/U over native slots or either index opens recipe/use lookup. Index left/right clicks do the same. A modal
keeps the existing container alive, blocks underlying input, preserves back/category/page state, and supports
ingredient drill-down, paging and native tooltips. Opening is disabled while carrying a stack; captured
releases stay owned even when a Back press closes the modal.

Recipe browsing uses EMI's 176-pixel page, icon tabs, two header rows, compact recipe widgets and bottom
workstation strip. Shaped/shapeless are one Crafting category; shapeless uses EMI's marker. Category heading
opens all recipes in that category; tabs/arrows or Tab/Shift+Tab switch categories. Page rows use actual recipe
heights and ten-pixel gaps. The original inventory stays alive with its visuals hidden, while the item
sidebar and search remain usable. EMI's three GUI atlases are bundled with their upstream notice.

An EMI-style transparent left grid now displays favorites or recent lookups, switched through its heading.
A toggles favorites over native slots and indexes; text fields keep the letter. Occupied recipe ingredient
slots favorite the ingredient alone. Over output slots, empty slots, arrows or surrounding four-pixel padding,
A favorites the recipe's output with stable recipe context. Saved recipes reopen their category/page.
Recent entries deduplicate by item components and recipe context, retain the latest recipes/uses mode,
and are ordered newest first. Saved clicks
replay lookup while right click explicitly opens uses. Native releases remain safe over the left grid too.
Recipe pins display EMI's four-pixel corner marker, output counts and a full framed recipe preview in the
item tooltip. Both tooltip and page share one renderer. Stable ids resolve lazily against current synced
recipes; preview caches clear on native sync, logout and world changes. Missing recipes keep their saved
entry/badge and show an unavailable hint. The user confirmed basic favorites and the corrected
ingredient-versus-recipe favorite priority work; detailed visual/persistence cases remain in TESTING.md.

Client settings expose SHARED (default, chosen by the user) and WORLD_SERVER scopes. Switching scope on the
next item screen preserves each list separately. UTF-8 JSON files use native ItemStack.CODEC with count one,
components and optional recipe id. World/server filenames are hashes of stable path/address identity.
Unresolved mod items remain raw serialized entries; decoded registry objects clear on logout/native sync.
Unreadable/future-format files are not overwritten, and atomic replacement prevents truncating the old file
on failed writes. Capacity is 2048 favorites and 128 recent entries. Craft history/reordering are still pending.

Adapters cover standard 3x3 shaped/shapeless crafting, furnace variants, campfire, stonecutting and smithing.
Native ingredient predicates drive synced usage matching; explicit output component patches retain variant
identity while extra names/damage do not hide plain recipes. Alternatives cycle and outputs show counts.
Furnaces show fuel/time/XP; campfire shows time without per-item fuel/XP. Dynamic displays use native examples.

Common-side OnDatapackSyncEvent requests seven vanilla types through NeoForge's native sync. Client snapshots
clear on logout and open views rebuild on sync revision changes. Remote servers without NEXI may expose
only some types and unlocked book entries; the UI marks this limited. No client-resource reconstruction or
custom packet is used for recipe sync. An optional custom channel now supports server-assisted fill-one
for ordinary static shaped/shapeless recipes in native player/table grids. Component-aware plans handle
overlapping alternatives, preserve an already matching grid and return displaced inputs only when inventory
has space. The server validates menu id/state, actual recipe selection, slot permissions, limited-crafting
rules and exact output. EMI fill buttons explain unavailable actions and return to the original inventory
after sending a request. The native result is taken normally. Remaining transfer/craft handlers, public
integration APIs, brewing, anvil/grindstone, larger grids, unsupported custom displays and native workspace
integrations remain pending. Detailed native fill/network/rendering checks remain pending; 257 game-free tests pass.

Direct crafting now supports ordinary static shaped/shapeless recipes in exact vanilla player/table grids.
Alt+left on + or a saved recipe crafts to inventory, Alt+right to cursor; Shift requests up to 64 crafts,
Ctrl forces one. Four optional keyboard/mouse Controls bindings start unbound; craftMouseGestures disables
Alt actions independently. Each server-owned step validates current recipe/output and complete result/return
space before one native result take. Output and returned containers retain native hooks; later shortage
stops without undoing completed steps. Damaged outputs/returned tools, special/custom recipes and modded
menu direct crafting remain unsupported. Independent optional capability keeps fill-only servers usable.
This build is installed with matching local/deployed hashes; native craft/input/multiplayer checks remain
tracked in PENDING-TESTS.md. The user subsequently reported the guided direct-crafting flows work; broader
component/permissions/multiplayer checks remain open. C06 is complete for the supported grids; C07–C11
retain their wider pending work.

Missing ingredient slots have translucent red overlays only while hovering the lookup + button.
Hovered pinned-recipe previews also show shortages; fuel is excluded from requirements and transfer sources.
Availability allocates exact native component-aware alternatives against shared current counts, including
eligible VStorage local/online network stock. Outputs/cursor stock and shaped holes are excluded. Native
rendering and live stock-change checks remain pending.

Native furnace/blast/smoker filling shares quantity gestures and result-space guards. Only input moves;
fuel is placed exclusively by the user and never limits input fill quantities. Burning, result-taking, XP
and remainders remain native. Selected VStorage terminal/backpack embedded cooking pages use an optional
server bridge that validates the live host/session/link/reach and borrows missing inputs from its router.
Campfire, custom menus/recipes and other workstation handlers remain pending. Returning displaced inputs
to the terminal network first is a separate VanillaStorage Cellar task, `8a48de93`.

Stonecutter and smithing fills now share an internal workstation handler contract in native and selected
VStorage terminal/backpack pages. Stonecutting resolves the stable recipe id against current native choices;
smithing uses optional slot positions, exact inherited base components and selected trim material. Native
previews are recomputed and checked without taking results. R/U/A use the host's embedded viewport hit test.
Focused search/name fields block shortcuts, including VStorage's wrapped backpack search.
These changes are installed after the user's explicit request; `PENDING-TESTS.md` tracks required live checks.
The user reports everything appears to work except automatic workstation selection. The follow-up now
requests VStorage's fresh station list, selects a matching loaded linked native page, waits for its slot
sync and re-resolves the exact recipe/output/quantity before filling. Already matching pages stay selected;
crafting returns to its page first. Navigation cancels on a newer action, stale host/world/cursor, lookup,
reload or timeout. Fuel stays manual; other station inputs do not inflate availability. Seven game-free
selection/handoff regressions pass. This follow-up is installed; its new gameplay checks remain unrun.
Recipe modal history also has Forward: dedicated arrow, mouse Forward and Alt+Right, paired with existing
Back and Alt+Left. Full lookup state survives round trips; fresh lookup discards its old future branch.
Browser All recipes button and unbound GUI shortcut open the full synced catalog. Category header and
right-click tabs browse full categories; Uses includes workstation relationships. Ingredient views retain
native trees with tags, alternative counts, amounts and paired-return tooltip context. New tag fills
prefer largest eligible exact-resource stock across local/network sources; valid plain-fill grids stay
in place. VStorage auto-refill variant switching is a separate Cellar task, `22586101`.

Saved recipe pins support Shift+left click for maximum available whole sets (up to 64/ingredient stack
limits) and Ctrl+left click for exactly one set, with Ctrl precedence. These gestures target physical grids
in vanilla and VStorage hosts; ordinary clicks keep lookup. Default fill buttons retain planner behavior.

Initial VStorage adapter now reserves terminal/backpack pane bounds, resolves virtual-item R/U/A and
connects native fill-one/planner selection without JEI. Existing native VStorage packets and allowed sources
own server movement; no sibling code changed. Backpack withdrawal/deposit interference was reported by the
user and its exclusion fix needs live retest. Search sync, ghost filters and public hooks remain pending.

Neither EMI nor another viewer is a dependency. The user confirmed standalone opening, revised sidebar and
initial recipe lookup work. The EMI UI revision and detailed inventory cases need live testing in `TESTING.md`.

The first read-only tree slice opened from the EMI tree button or an unbound GUI shortcut over an item/pin.
Adjustable output targets drive exact recursive batch totals; shared ingredients round once and surplus
is shown separately. Native static crafting, furnace/blast/smoker and stonecutting routes validate predicates
and exact assembled output. At that stage, cycles, returned containers, unsupported recipes, limits and
overflow were explicit unresolved costs. Fuel was user-managed and stock ranked variants without deduction.
Pan/zoom, branch folding, recipe cycling, raw toggles, item tooltips and R/U drill-down preserve the live
container. Back/Forward restores tree state and camera; reload checks chosen stable ids and logout clears
all snapshots. Inventory-relative progress, synthetic favorites and the remaining supported-item tree
features are delivered in the follow-ups below.
The earlier tree slice is installed; detailed tree checks remain unrun.

Persistent defaults and connected EMI default/tree controls are implemented in the installed 181-test follow-up.
Defaults belong to exact component-bearing outputs, use stable recipe ids, can be unset, and follow the
active favorites scope in separate atomic files. New generic item trees and unchosen dependencies use
them; explicit recipe roots/session choices/raw overrides win. Missing chosen ids stay unresolved rather
than switching silently. The default button, optional keyboard/mouse binding and tree Shift+middle/right
controls keep the current menu/history alive. Ten new tests cover format/restart, unknown data retention,
exact variants, scope separation, capacity and route precedence. Deployment passed after the user closed
Minecraft and the shutdown cooldown elapsed; installed/local hashes match. The user later confirmed guided
default selection/tree use/restart/clear checks work; broader variant/scope/reload checks remain pending.

The user requested larger related deliveries with fewer live-test restarts. The installed 207-test search
batch completes S01/S03–S08 together: bounded field regex, syntax colors/errors, live field inclusion
settings, 36-entry draft-preserving query history, keyboard/mouse focus/clear actions, read-only native
inventory highlights and shared text across browser/index/recipe/tree. Optional searchSavedItems filters
favorites/history without mutating saved data. Detached session state holds no registry/menu references;
native highlights rebuild current visible documents and respect optional embedded pane exclusions.
Regex rejects unsupported constructs and exhausted scans as a whole, including negative terms. Aliases
and fluid/custom ingredient search remain open. Build/tests/deployment pass with matching local/installed
hashes. The user reports search works except its full-width help tooltip; detailed edge checks remain tracked.

The 226-test tree-progress batch fixes search help wrapping on every surface and implements T09/T10/F06.
Full tree costs remain separate from inventory-relative progress: exact owned goal/intermediates reduce
downstream demand before shared batch rounding, without changing selected routes. Accessible stock uses
the current eligible menu/player or optional VStorage abstraction and refreshes every 250 ms on open NEXI
surfaces. Tree tooltips show accessible/used/remaining quantities; green/gold marks show completed/partial
nodes. Crafting mode switches node/material/surplus/problem counts to remaining work and appends temporary
plan pins beside persistent favorites, showing outstanding output/batches and per-recipe input readiness.
Readiness does not reserve inputs or bypass host/server validation. A copies a plan pin into saved favorites
without toggling off an existing equivalent. Stop plan or right-click the favorites/history heading clears
only the temporary plan; completion/disconnect/level replacement also clear it. One plan stays active, and
sync/default edits revalidate it. No journal format/server protocol changes or workshop HUD are included.
Nineteen new tests include 1,000 randomized conservation cases. Native visuals and optional hosts still need
the combined live pass in PENDING-TESTS.md. The user subsequently reported the guided tooltip, torch
remaining-cost/green-pin and completion/preserved-favorite checks work.

The 257-test supported-item tree completion/Craftables batch implements remaining T03/T05/T07/T08 plus
F01/F02. An in-tree chooser handles explicit routes, raw leaves and exact per-slot alternatives; bounded
joint native assembly checks output components. Campfire and native smithing upgrade/trim routes join
the existing static types. Native returns, reusable reserves and fully verified linear tool wear are
modeled separately, with gross inputs retained for other replacement behavior. Internal declared chance
metadata uses bounded exact fractions and explicitly marked estimated budgets; unknown mod probability
data is never guessed. Summaries switch between total, per-batch and per-target-item normalized costs,
including fractions/remainders/wear, with bounded recursive hover previews. Node recipe controls open
the exact route while history keeps the live tree, and Reset fits visible nodes within camera limits.

Craftables is the third left sidebar source. Current native/optional host fill previews select exact
outputs using live eligible stock/menu state, incremental candidate/time slices, atomic unchanged-state
rescans and shared search. Scanning never sends actions or workstation requests. Fill/craft execution
keeps its existing native checks and manual fuel/result taking. Close/logout/sync drops snapshots.
31 new regressions include 2,000 returned/reserve conservation cases. All tree acceptance tasks are
implemented for supported item recipe data; arbitrary custom/fluid/chance providers remain adapter work.
The batch was held while the user played, then installed after their explicit request and shutdown
cooldown. Local/installed hashes match; one consolidated gameplay pass remains in PENDING-TESTS.md.
No workshop HUD/layer checklist is included, and the game was not launched automatically.

## Architecture direction

Use one NeoForge project initially. `nexi.core` stays free of Minecraft imports and contains query matching
and grid paging. `nexi.client` owns catalog/recipe adapters, rendering, input and UI state. `nexi.recipe` owns
common-side native sync requests. A dedicated client entrypoint keeps the common bootstrap independent of
rendering classes.

`nexi.api.client` exposes source API v1, driven by the built-in `VStoragePlugin` consumer. It provides isolated
plugin registration, item/recipe/display adapters and filters, aliases, exclusions/virtual hover/text focus,
item ghost targets, handler stock/transfer previews and runtime navigation. VStorage's native item-drop
zones and search bridge are connected without changing its code. Arbitrary categories/widgets, fluids,
comparison/serialization adapters and binary EMI/JEI bridges remain open. See INTEGRATION-API.md.
`nexi.network` owns an optional versioned fill channel. Browse-only clients do not require server NEXI;
fill requires negotiated server support. The client previews a plan and sends recipe/output guards, while
the server rebuilds the plan using its own inventory and recipe data. No client slot prediction is used.

EMI's 1.21.1 source uses older game APIs and Yarn names. Select reusable code deliberately, adapt game-facing
calls against actual 26.2 sources, and record imports in the source map. Do not make the upstream checkout a
Gradle included build or package both mod identities together.

## Integration research map

These are existing hooks worth investigating, not promised NEXI features or implemented compatibility:

| Mod | Existing reference | Candidate NEXI integration |
| --- | --- | --- |
| Vanilla Storage (`vstorage`) | `vstorage.compat.jei.VSJeiPlugin`, `SearchBridge`, transfer and ghost-filter handlers | Recipe/usage lookup over virtual item grids, optional search sync, crafting transfer, filter dragging and correct exclusion areas |
| Vanilla Pipes (`vpipes`) | `vpipes.compat.jei.VPJeiPlugin`, `VPFilterScreen` | Item/fluid ghost ingredients for pipe filters |
| Aetherial Enchanting (`aetherial`) | `aetherial.compat.jei.AeJeiPlugin` | Preserve rune enchantment components and levels when distinguishing item variants |

Read sibling sources as references. Changes to those mods belong in their own requested work; this scaffold
does not change their JEI integrations or introduce NEXI dependencies into them.

## Proposed implementation order

See [EMI-PORT-CHECKLIST.md](EMI-PORT-CHECKLIST.md) for the full audited port backlog, priorities,
dependencies, acceptance tasks and Cellar mapping. The shorter milestones below describe the initial slices.

1. First slice implemented: item enumeration, component identity, on-open rebuilding and EMI-style search.
2. Sidebar implemented: catalog/search beside native controls, paged icons/tooltips, focused input and guarded
   container clicks. Sidebar appearance confirmed; detailed drag checks and mod-specific exclusions pending.
3. Initial recipe/usage navigation confirmed; EMI UI revision and detailed sync/input checks pending.
4. Basic favorites confirmed; recipe badge/preview fix and detailed persistence checks need testing.
   Initial crafting fill-one implemented; broader crafting assistance and recipe trees remain next.
5. Public integration contracts, then one concrete workspace integration at a time.
6. Evaluate EMI/JEI plugin bridges against current APIs and test the supported mod pack.

This order is a proposal. EMI feature parity, plugin binary compatibility, multi-loader support, performance
targets and a final UI design are not approved requirements. No speculative compatibility promise belongs
in the public API or mod metadata.

## Verification boundary

`gradlew build` checks compilation and packaging. It does not prove a client launches, an overlay renders,
or inventory movement is correct. Those checks need an actual implementation and the user's game client.
Add focused unit tests with real Minecraft-free logic; do not add tests that only repeat scaffold constants.

## Cellar coordination

Project `p-4c3dcee9` is linked to this checkout. The original `better emi` entry tracks the baseline. Six
follow-up entries cover the inventory sidebar, recipe/usage displays, favorites/history, recipe trees and
crafting assistance, workspace integration, and plugin-bridge research. Implementation details and test
results belong on the relevant entry; unfinished baseline work stays open.

## 2026-10-19 full-checklist continuation

The implemented surface now includes typed fluids/custom ingredients and exact saved quantities, complete
native/generated family adapters, reusable widgets and multiple outputs, searchable settings and scoped/global
preferences, configurable sidebar placement/sources/subpanel, explicit server-authorized create/delete, hidden
state/recovery and expanded public APIs. Vanilla Pipes and Aetherial join VStorage as guarded built-in consumers.
A pinned optional JEI runtime bridge is experimental and defaults off; no EMI binary addon shim is provided.

Current task inventory is 142 checked implementation items and 12 native verification gates. Compilation and
Minecraft-free tests are not a live parity claim. Controls, integration limits and remaining combined checks
are documented in CONTROLS.md, COMPATIBILITY.md, VANILLA-26.2-AUDIT.md and PENDING-TESTS.md. Workshop proposals
remain outside this work; no sibling files or jars were changed.