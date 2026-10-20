# NEXI

NEXI is the working name of **Not Exactly Excessive Items**, an EMI-inspired item and recipe viewer.
The user approved starting an EMI-like baseline using the local EMI reference clone. The first slice is a
standalone catalog, inventory sidebar with EMI-style search, and read-only vanilla recipe navigation. Native
integrations remain pending. Improvements are discussed in a separate user-facing chat while this project
handles coding; proposals do not become requirements until the user chooses them.

Cellar project: `p-4c3dcee9` (nexi), linked to `C:/mc/Nexi`. Call `cellar_orient` with that directory before
working with its entries. The existing `better emi` entry tracks the baseline; more focused follow-up tasks
are already on the project. Check existing entries before creating duplicates.

`docs/EMI-PORT-CHECKLIST.md` is the full remaining port inventory, audited against the pinned EMI source.
Use its numbered work packages and linked Cellar entries; update acceptance boxes as features land. It
separates the delivered baseline, remaining parity work, optional extras and unapproved workshop proposals.

Read `C:/mc/CLAUDE.md`, `docs/OVERVIEW.md`, and the shared
`../VanillaStorage/docs/API-NOTES-26.2.md` before working on Minecraft APIs. Read
`docs/EMI-REFERENCE.md` before adapting EMI code. The user's explicit request to clone EMI overrides the
workspace's usual preference for fetching individual third-party source files.

## Current full-checklist continuation (2026-10-19)

This newer implementation state supersedes the earlier 77-open development summary below. The checklist
now records 142 implemented items and 12 native verification gates. Typed item/fluid/tag/list/custom values,
exact fractional fluid persistence/rendering/search, metadata/widgets/tanks/multiple outputs, native special
and world examples, full menu-preserving settings, four-side/source/subpanel controls, explicit server cheat
actions, scoped hidden recovery, public category/decorator/ingredient APIs, Vanilla Pipes/Aetherial adapters,
opt-in JEI runtime bridge, profiles/localization/diagnostics and bytecode isolation checks are implemented.
CONTROLS.md, COMPATIBILITY.md and VANILLA-26.2-AUDIT.md describe current boundaries. Earlier API notes that
say item-only or built-in categories are historical; INTEGRATION-API.md is current. JEI bridge defaults off.

Do not mark C11, M05, P06/P08 or Q02–Q09 complete from compilation/pure tests. They require native game,
remote/permission/pack checks or GUI profiling. Never auto-launch the game or replace its running profile jar.
Latest build/artifact/deployment state and the combined user-run matrix are in docs/PENDING-TESTS.md.

2026-10-20 verification authorization was explicitly withdrawn: the user said "can you not run server".
Do not launch further dedicated servers or integrated singleplayer worlds for verification. The isolated
server suite already exited; isolated client attempts exited at onboarding without entering a world.
Continue with offline checks unless the user explicitly changes this restriction. Existing verification
tasks are opt-in tools, not authorization to run them. Normal build/test/deploy tasks launch no game/server.
## Target and identity

- Minecraft 26.2; NeoForge 26.2.0.63; Java 25.
- Gradle 9.2.1; ModDevGradle 2.0.144; configuration cache disabled, matching the workspace.
- Mod id and base Java package: `nexi`; author: Michu.
- Display name: NEXI. The expanded name is Not Exactly Excessive Items.
- NeoForge is the initial platform. Do not add Fabric/Forge projects without a concrete need.

## Package map

- `nexi.Nexi`: common bootstrap and identifier helper; must never reference client classes.
- `nexi.client`: client entrypoint and rebindable browser shortcut; `catalog.ItemCatalog` builds component-aware
  snapshots, `screen.ItemBrowserScreen` displays standalone results, and `overlay.InventorySidebar` attaches
  native search/paging widgets beside containers without moving native slots. Follow EMI's transparent
  upper-right grid, paging above and bottom-center search; the user rejected an enclosing panel.
- `nexi.mixin.client`: includes the visible sidebar in the container's outside-click boundary so releases of
  native drags cannot discard a carried stack over the sidebar. Cover base, recipe-book and creative overrides;
  creative also caches the outside-click decision. Keep this config client-only and `JAVA_25`.
- `nexi.core.search`: Minecraft-free search documents, bounded regex/query compiler, syntax diagnostics,
  shared detached SearchSession and 36-entry SearchHistory. RegexLimits rejects unsupported/zero-width
  constructs; BoundedRegex charges per-field and whole-source budgets, discarding partial scans on failure.
- `nexi.client.search`: SearchController/SearchBox share session text/history/highlight across browser,
  sidebar/modal/tree with native formatting, safe focus/clear and release ownership. Register controller
  before recipe shortcuts. SearchHighlights only reads active visible native slots; never mutate/send.
  Native tooltip/tag data is fresh; optional embedded/virtual bounds stay excluded. Config field/source
  switches apply live, default off. Shared item documents survive screen changes only within the current
  client level/reload revision; native slot documents are still read fresh.
- `nexi.core.grid`: Minecraft-free paging, layout and exclusion-aware cell mapping shared by drawing and hit
  testing. Reserve individual cells around visible widgets; never hide the entire grid because a corner
  button extends to the viewport edge.
- `nexi.core.recipe`: shaped-grid mapping, bounded lookup history, release ownership, required-component matching,
  capacitated ingredient allocation and pure fill-one inventory planning. Failed plans return original snapshots.
- `nexi.core.library`: ordered favorites, bounded recent items, atomic UTF-8 writes and hashed scope identities.
- `nexi.client.library`: client config, raw serialized entries and registry-aware ItemStack codec adapters.
  User chose SHARED by default, configurable to WORLD_SERVER. Preserve both scope files when switching;
  changes apply on next item screen. Keep unresolved mod entries serialized and unreadable files untouched.
  SavedRecipeDefaults follows that active scope in separate recipe-defaults files, retains raw count-one
  output codecs plus stable ids, and clears its decoded exact-resource index on sync/logout. Defaults
  never rewrite favorites/history files. Structural JSON equality avoids numeric codec/parser hash drift.
- `nexi.client.overlay.SavedSidebar`: EMI-style transparent left favorites/history grid. Reuses local exclusions
  and outside-click protection; its presses/releases must remain owned when recipe navigation opens/closes.
- `nexi.client.compat`: optional VStorage terminal/backpack exclusions, virtual item hover and native
  fill/planner bridge. VStorage/Core APIs are compile-only; guard their classes by installed mods. No JEI
  dependency. VStorage's native server protocol owns material moves. Preserve complete custom-pane bounds
  on both sidebars; native Slot/AbstractWidget bounds alone miss its virtual network list.
- `nexi.recipe.RecipeSync`: common-side native NeoForge recipe sync requests for join and datapack reload.
  `CraftingTransfer` shares client/server plan validation for exact vanilla player/table menus and static
  shaped/shapeless recipes. ItemResource keeps component identity; predicates use native Ingredient.test.
  `WorkstationHandler`/`WorkstationTransfers` provide internal dispatch for furnace, stonecutter and smithing
  previews/native selection, exact output and embedded-session checks. This is not a stable plugin API.
  `FurnaceTransfer` handles exact vanilla furnace/blast/smoker input slots. Fuel is exclusively user-managed:
  never extract it, insert it, select fuel automatically or require it to fill inputs. Result slots stay outside plans.
  Optional `compat.vstorage.StationTransfer` validates embedded terminal/backpack station sessions and
  borrows missing inputs through VStorage's router; `FillStationRecipePayload` negotiates this separately.
  `StonecutterTransfer` resolves stable recipe ids in current native choice order; `SmithingTransfer` filters
  inherited base components and trim material against exact assembled output before allocation.
- `nexi.client.recipe`: snapshots and recipe modal. Keep the existing container screen: replacing it calls
  removed() and disposes of its menu. R/U or index left/right clicks open recipes/uses; nested lookup has back
  history and category/page state. Native input predicates and explicit output component patches retain
  variant semantics. Clear snapshots on logout and rebuild views on native sync revision changes.
  The user explicitly requires EMI's UI, including recipe views: reuse its textures/layout rather than
  inventing custom panels. Shaped and shapeless share Kind.CRAFTING; shape is per-recipe grid metadata only.
  Native visuals are suppressed through Render.Pre, with recipe UI and sidebar extracted explicitly.
  Preserve sidebar search/input during recipe browsing and release ownership when returning to inventory.
- `nexi.api.client`: client source API v1, with service/direct discovery, isolated revision registrations,
  recipe/index filters and display adapters, aliases, screen/hover/text hooks, item ghost targets and
  handler stock/transfer previews. `VStoragePlugin` consumes these public hooks. See INTEGRATION-API.md.
- `nexi.compat`: future optional integrations, including Vanilla Storage, Vanilla Pipes and Aetherial Enchanting.
- `nexi.network`: optional version-2 quantity-fill channel. Server re-resolves recipe, validates menu id/state,
  live nonspectator/valid menu, empty cursor, limited crafting, native recipe winner, slot permissions and
  exact output before applying its own snapshots. No result take, client slot prediction or equipment source.
  Separate optional version-1 craft capability supports static shaped/shapeless recipes in exact vanilla
  player/table menus. DirectCrafting preflights whole output and paired returns; DirectCraftingNetwork
  performs at most 64 server-owned fill/native-take steps, checking recipe identity before each. Never use
  native repeating QUICK_MOVE clicks, predict output, or roll back after result-taking hooks have run.

Reserved areas have package documentation rather than placeholder implementations. Separate packages do not
imply separately published modules. Keep the project single-loader and single-module until a real need emerges.

## EMI reference

The independent upstream repository lives at `C:/mc/tools/emi-source`, outside this project and its build.
Do not rename or edit that checkout to implement NEXI. Port selected code into this repository when useful;
record imported paths and revisions in `docs/EMI-REFERENCE.md`. The reference currently targets Minecraft
1.21.1 and uses older APIs and Yarn names in its shared source. Its code is reusable, but those calls are
not evidence of a valid 26.2 signature. Preserve upstream notices on any imported code.

## Verification

Latest installation (2026-10-20): user closed Minecraft and requested install; deployJar passed process and
shutdown-log guards. Built/profile SHA-256 matches
a2fc52a95a887a8f20b9cb3a6324b53d1028033f7ce8826c9aa12b6657b8321f.
The 347-test offline fixes below are now installed. Earlier deployment-block statements are historical.
No game/server was launched; user no-server restriction remains active, with twelve live gates pending.

Current offline continuation (2026-10-20): 347 unit tests pass. Before the user withdrew server permission,
the opt-in isolated GameTest run passed 7 NEXI native cases plus 1 Minecraft built-in test. Evidence is in
docs/verification/native-server-2026-10-20.json. Fake-player history negotiation now guards missing transport
channels; screenshot requests/callbacks use a generation gate and clear with world teardown; saved-sidebar
global clear is independent of the right sidebar. JEI previews now reject changed runtime/catalog/entry/
player/menu state before and after simulation; screenshot native memory closes on crop/submission failures.
These later changes have offline build/test coverage only. New local SHA-256:
a2fc52a95a887a8f20b9cb3a6324b53d1028033f7ce8826c9aa12b6657b8321f.
deployJar refused replacement because normal-profile Minecraft is running; installed artifact remains
6730b66395ac58037a0637607f011fe6b38357a4adc13fdfee3b93d3199a1d21.
Isolated client attempts exited at onboarding, so they did not verify GUI/JEI runtime/profiling. Verification
source set and fixtures are opt-in, excluded from shipped jars, and are not authorization to launch them.
The user's later no-server instruction remains in force, including integrated-world verification.

Latest potion/firework follow-up (2026-10-20): 344 tests pass; guarded deployment succeeded. NativePlan
metadata enables separately revalidated read-only trees for brewing, world-source water filling and generated
firework samples. Do not equate supportsTree() with physical transfer/craft/default support: informational()
still blocks those actions. Potion plans use full three-bottle batches, one reagent, surplus potion accounting
and manual fuel. Plain default firework index queries expose generated variants; configured queries stay
exact. Shapes/trail/twinkle/fades and representative flight 1–3 rocket families are generated from native
assembly. Installed/local SHA-256: 6730b66395ac58037a0637607f011fe6b38357a4adc13fdfee3b93d3199a1d21.
Focused retests and broad user smoke report are recorded at the top of PENDING-TESTS.md. No game/server was
launched. The optional Aetherial compile-only API can now come from nexiAetherialApiJar or the configured
profile when its sibling build jar has been moved; never rebuild/edit the sibling just to recover this API.

Previous delivery (2026-10-20): 339 tests pass; guarded deployment succeeded. GUI changes replace the branded
settings atlas region with centered monospaced NE/XI lettering on two lines, reserve each native potion-effect
background separately, keep recipe action buttons inside per-row footers, and defer screenshot readback
until a tooltip-free frame finishes. Mob Drops pages
use bounded optional server entity-loot summaries; no kills/loot rolls are simulated. NEXI is required on
the server for these pages, and runtime global loot modifiers remain outside the summary. See current
COMPATIBILITY.md and the new top section of PENDING-TESTS.md. An older gameplay log exposed the map-expansion
schematic's invalid generated family; its native recipe id now belongs in the hashed identity, with other
generated bookmark ids preserved. Local and installed SHA-256 both match
5aea07b1e4271a4dab74929de22f7e8cebd1d80af44eac1b75a5b1d312b78075.
No game/server was launched. Twelve live execution gates remain open. Older status follows.

Current continuation: 330 tests pass; final guarded deployment succeeded. Local/profile SHA-256:
3020004aa411d06bc4621a3b35298d4b43a94382621f21d618dc00141ce7bf76.
Twelve native execution gates remain unchecked. Historical batch notes below are superseded by the
current status in docs/PENDING-TESTS.md.


2026-10-19 development batch: shared `RecipeCatalog` invalidation coordinates item/recipe snapshots,
resources/language, native book unlocks, tags/all client data maps, saved resolution and plugin registrations.
`ItemCatalog` caches level/revision/index-source documents; open surfaces refresh by snapshot identity.
`RecipeCatalog.Snapshot` indexes ids, categories and input/output item candidates, retaining exact native
component predicates and conservative custom/dynamic fallback. Bookmarks resolve through the same filtered
snapshot, including non-native plugin ids. Resource schemas live in RESOURCE-PACKS.md. Generated pages use
semantic ids or canonical codec hashes. Native brewing is sampled from current client rules/default/index
variants; special crafting uses synced native matches/assemble/remainders. Anvil/grindstone/world pages are
explicit illustrations. No generated page transfers, enters Craftables, or changes material budgets.
Farmland/path have no fabricated collectible output; their placed results are described in tooltips.
API v1 ghost targets accept items only. VStorage uses native ItemDropTarget zones/SearchBridge and retains
its server protocols; JEI keeps search ownership when installed. No sibling files changed. Larger grids are
bounded at 16×16, shrink within the viewport and do not widen native transfer support. Client `/nexi`
commands provide diagnostics, snapshot invalidation, recipe lookup and tree lookup. Full parity remains
open: 77 acceptance tasks, including fluids, widgets, configuration/layout/cheat breadth, other families,
bridges and live/release gates. See the new combined section in PENDING-TESTS.md for delivery state.
Final local build passes 308 tests (zero failures/errors/skips); SHA-256 is
`3bfd21edd49f1f1b9b50887c2d1d836e033850de8b27f61391eb030b7f32342a`.
`deployJar` refused replacement because Minecraft is running in the test profile. Installed hash stays
`c5f45e01ea17b77f83c32abd365788ba0140563cdbe5683431a8fd0178a358cb`. Do not describe this batch as installed.

The user requested larger related change batches on 2026-10-18. Group cohesive checklist work into one
build/deployment and one combined gameplay check instead of asking for a restart after each small slice.
Run automated checks throughout; report partial implementation or deployment guards honestly. The user
confirmed the guided persistent-default recipe selection, tree use, restart and clear checks work.

Play-session hold ended (2026-10-18): the user explicitly requested "install". The 257-test full
supported-item tree/Craftables batch is installed after the running-process check and shutdown-log
cooldown passed. Local/installed SHA-256 matches 12aa74c4f6b747469870e906bf1901dab7c71413c70fe9c915017a74e75f8460.
The prior guided tooltip/progress/pin checks are user-reported success; new combined checks remain pending.
The subsequent 275-test craft-history/favorite-drag batch is also installed after process/log guards.
Local/installed SHA-256 matches 19fbda70f827b821f3977cffe8ab9f3c8ae2e879f36d1b93c1897ba74c5e5304.
F03/F04 are implemented; F07 partially persists history/source, with hidden/non-item state still open.
The user replied "works" after the ten-step guided history ordering/deduplication, Shift take, item/recipe
drag insertion, reorder/removal, Escape cancellation and restart/source-persistence checks. These flows
are user-reported success; optional station hooks and the broader matrix remain individually pending.
Common history observation uses its own nexi.history.mixins.json; original GUI config stays client-only.
Crafting history reads the selected native result recipe; exact vanilla station awards use native assembly,
furnace pickups stay item-only. Unknown/custom station outcomes require adapters. No fuel/inventory changes.
Left ghost drags defer ordinary lookup until release, preserve item/recipe identity and canceled-release
ownership; synthetic rows/native slots are not drag sources. History/source fields extend old version-one
scope files retaining raw unresolved entries; writes coalesce at 250 ms and flush on logout.
Normal standing deployment authorization resumes, subject to process/log guards. Maintain
`docs/PENDING-TESTS.md`; never replace a loaded jar or launch the game automatically.

The subsequent V02/V03 fuel/composting batch passes 291 game-free tests and is installed after the user's
explicit install request, process/log guards and matching hash verification. ProcessingRecipes reads native default-stack burn hooks, furnace
remainders and synced compost data maps; fast stations halve native ticks with integer truncation.
ProcessingFacts keeps explanatory arithmetic and stable family/station/item keys game-free. Fuel has no
item output; favoriteStack/matchesFavorite provide its input icon and exact Uses replay. Generated ids
must never enter native transferRecipe resolution. Information pages cannot fill/craft, set/clear defaults
or join material trees/Craftables; compost averages are never material budgets. Zero-chance compost entries
do not produce recipes. Recipe/tag/client item-data-map sync invalidates previews and increments catalog
revision; logout clears state. See PENDING-TESTS.md for installed hashes and pending live checks.

Run from this directory, never from `C:/mc`:

```powershell
.\gradlew.bat build
```

The user explicitly authorized deploying current and future additions to
`C:/Users/MSI/AppData/Roaming/ModrinthApp/profiles/NeoForge 26.2/mods`. After code changes, run
`.\gradlew.bat deployJar`: it depends on the build and tests, then copies only the runtime jar. Verify the
deployed copy and tell the user which changed behavior to test. Do not ask for deployment permission again
for this profile. Never replace the loaded jar while Minecraft is running; the task checks for the profile's
process, recent log activity and conflicting NEXI jar versions. A blocked deployment must be reported rather
than described as completed. An idle log alone does not prove shutdown.
Do not launch the game automatically.

`runClient` and `runServer` provide ordinary development runs. Neither is launched automatically. The
user performs live-world and visual testing. Plain JUnit covers query semantics and paging without Minecraft.
See `docs/TESTING.md` for manual browser checks. Do not claim unrun gameplay tests. No datagen is configured
until the mod has generated content to produce.

The user confirmed standalone opening, revised sidebar, initial recipe lookup, basic favorites and the
corrected ingredient-versus-recipe favorite priority work.
They require EMI's recipe UI and one Crafting category. Recipe favorites now add EMI's corner badge, output
counts and a full recipe preview, replacing recipe-id tooltip text. That visual fix and detailed persistence/
inventory cases need live testing; 257 unit tests do not prove rendering, native sync or detailed drag cases.
The user later reported everything appears to work except automatic workstation selection; treat this as
a general smoke report, not an individual sign-off of every detailed PENDING-TESTS row.

VStorage auto-fill navigation requests a fresh native StationAction LIST on an actual fill, chooses a
loaded linked matching type (keep current match, otherwise stable link order), sends native OPEN and waits
for acknowledged page/slot sync before filling the exact saved output/quantity. Crafting from a station
uses native CRAFTING first. StationHandoff is game-free; no new protocol/server authority or sibling edits.
Cancel pending navigation on newer fill, menu/world/delegate change, lookup/reload/cursor change or timeout.
Preview/status drawing must never request a list or select a page. Fuel stays user-managed. Other station
inputs and the hidden crafting grid must not enter station availability. The 207-test search batch
is installed with verified matching hashes. The user reported the guided direct-crafting checks work;
broader permission/component/multiplayer and automatic-selection checks remain individually tracked.
The defaults follow-up was installed after the user closed Minecraft and the shutdown cooldown passed;
local/installed hashes match. The user confirmed its guided choice/tree/restart/clear flows work; broader
default codec/scope/reload checks remain individually tracked. The search batch is installed with matching
hashes and one combined live-check list; aliases and non-item search remain open. Session search settings
are searchModNames/searchTags/searchTooltips/searchSavedItems, all default off; no query history is persisted.
The user reports search works except its full-width help tooltip. The 226-test tooltip/progress/plan batch
is installed with matching SHA-256 d213f02fbbdeeebdc32cf076eb9c0678d18c81c9d2d55d82c49cac8b569ddaf7.
T09/T10/F06 are implemented; one combined gameplay pass remains in PENDING-TESTS.md. TooltipLines uses
Font.split for both deferred and modal hints; never pass long help to the one-line Component overload.

A toggles hovered item favorites. Within a recipe, occupied input/fuel slots keep item-only favorites;
output slots, arrows, empty slots and surrounding four-pixel padding toggle the output plus stable recipe
context. R/U still target hovered items and focused text fields retain A. Book display ids are not persisted as
recipe identities. Lookup history is a bounded persisted MRU list, not crafting history.
Recipe modal Back/Forward stacks are session-only and bounded to 64; preserve complete Lookup snapshots.
History also retains read-only tree models, choices, folds, target and camera; never retain an active drag.
Tree button/unbound GUI shortcut reuse the same host. MaterialPlan merges shared demand before rounding,
detects cycles/limits and rejects arithmetic overflow. RecipeTreeModel only accepts exact supported static
native recipes after matches/assembly/component checks. Keep unresolved needs separate from raw totals;
unknown custom behavior stays unsupported; native remainders/reserves/tool wear and declared chance
metadata now use the bounded cost model described below. Fuel stays user-managed. Current stock
prefers variants for full totals. InventoryMaterialPlan separately deducts exact stock from goal/intermediate
demand before shared input rounding, without changing routes or full costs. Progress polls at 250 ms on
open NEXI surfaces; strong screen/menu references must not survive with an active plan. Tree nodes expose
accessible/used/remaining/batch amounts and completed/partial marks. Crafting mode switches displayed counts
to remaining work and adds synthetic favorites after saved pins. One active session-only plan revalidates
on recipe/default sync, clears on completion/logout/level replacement or Stop plan/header right click.
Per-recipe input readiness is advisory; native fill/craft validation remains authoritative. Plan rows never
enter the journal automatically; A adds a separate saved favorite without removing existing equivalents.
No gathering HUD/layer checklist is approved. The local completion batch adds the remaining tree work:
exact per-slot variant/route/raw chooser, bounded joint native assembly selection, campfire/smithing trees,
native returned stacks, reusable reserves, fully verified linear tool wear, declared chance budgets,
fractional total/batch/item summaries and bounded recipe-cost previews. Unknown custom/chance data still
needs a concrete adapter; never guess it. Native deterministic returns are separate from upfront inputs.
Reusable reserves and identical tool lifetimes aggregate; mixed lifetimes retain conservative cohorts.
Tool proof is capped at 1,024 transitions; other replacement tools keep exact gross inputs/returns.
≈ marks rounded chance budgets including starting quantities, never guaranteed output or surplus.
RecipeEffects/CostFraction/MaterialDemand remain Minecraft-free. RecipeView.costEffects is internal
declared metadata, not a stable plugin API. Choosers stay within the existing screen; Escape closes them
first, > previews/opens the exact route, and Back restores the model/camera. Preview caches are bounded,
exact-output keyed, and cleared on sync/logout. Right-click Materials/Tree cycles summary basis.
Craftables is the third left sidebar source, using incremental read-only native handler previews and
shared query rules. Poll stock/menu at 500 ms; cap candidate slices at twelve/two ms and repeated access
at eight ms. Source close/logout/sync drops old snapshots. No packets/page switches from scanning; actual
fill/craft revalidates through the existing path. Craft history/drag persistence landed in the subsequent
275-test batch; non-item and hidden state remain backlog.
Cycling/raw choices remain session-local; saved
per-exact-output defaults apply to new generic item-root trees and unchosen dependencies. Explicit recipe
roots/session choices/raw overrides win; missing saved ids stay unresolved. EMI default button left toggles
the displayed output's preference, right clears. Tree Shift+middle saves/unsets, Shift+right clears; optional
GUI default key/mouse binding starts unbound, Shift clears. Keep repeat/focus/release ownership and sidebar
exclusions. Defaults follow SHARED/WORLD_SERVER and survive restart; unreadable files remain untouched.
Sync revalidates
chosen stable ids; removed choices show unresolved. Explicit logout clears the whole modal/history.
Fresh lookup clears Forward. Alt+Left/Right and mouse buttons 3/4 navigate history; bare arrows still page.
Reserve both history button bounds in sidebar exclusions and keep their press/release ownership.
All recipes has a browser button and unbound GUI key. Header/right-clicked tabs open full catalog at that
category, preserving history without empty MRU entries. Uses includes workstation relationships.
Ingredient views retain SlotDisplay trees and paired declared returns; tooltip context adds tags, amount,
displayed alternatives and returns after native lines. Never flatten returns across alternative inputs.
StockPreference combines exact-resource counts and ranks abundance stably; native/network planners share
it while residual matching protects narrow inputs. Keep true network counts above 64 for ranking; only
requested destination quantity caps borrowing. Plain fill preserves an already valid grid.
RecipeRenderer owns shared page/preview geometry and widgets.
Missing inputs use RecipeAvailability plus game-free MissingIngredients joint allocation. Draw red tint
above item models in a later stratum only while hovering the lookup + button or a pinned recipe's preview.
Never tint fuel, outputs, stations or
shaped holes. Use current native input predicates and eligible stock, including deduplicated VStorage
online/local sources. Fuel is not a requirement/source. Do not cache deficits across worlds.
RecipeCatalog resolves saved ids lazily from current native sync; invalidate preview caches on
sync/logout/world changes and retain unavailable pins.
Use ItemStack.CODEC with active registry serialization context and count one. Retain raw JSON across worlds,
clear decoded stacks on logout/native recipe sync, and never reuse a registry-dependent stack from another world.
Client data is in config/nexi/bookmarks; settings are in nexi-client.toml and the native Mods config screen.

Full sync uses OnDatapackSyncEvent.sendRecipes for seven vanilla types, with no custom recipe-sync packet.
Fill-one separately uses the optional server channel. Direct crafting has its own optional capability:
Alt+left on +/pins crafts to inventory, Alt+right to cursor, Shift up to 64 and Ctrl one. Four optional
GUI keyboard/mouse mappings start unbound; craftMouseGestures disables Alt clicks independently. Searches,
repeat ownership and release capture remain enforced. Only exact vanilla player/table static recipes opt
in; damaged outputs/returns, dynamic/custom recipes and mod menus remain unsupported. Ordinary containers
and stacked inputs are preflighted before native takes; fuel and other workstation fills remain input-only.
Saved recipe pins: Shift+left click requests maximum available sets (up to 64/stack limits), Ctrl+left click
requests exactly one set, with Ctrl precedence. Ordinary clicks/item-only pins retain lookup.
The recipe lookup + button uses the same Shift/Ctrl quantity selection; plain + retains default host behavior.
Share quantity selection between native sidebar and modal dispatch, and capture the press in only one layer. VStorage uses
its native maxTransfer protocol; saved quantity gestures fill the physical grid even in its Craft mode.
Remote servers without NEXI may supply only some types and unlocked recipe-book entries. Mark that catalog
limited; do not reconstruct server recipes from client resources. Unsupported custom displays/types and
larger-than-3x3 crafting remain pending. Workshop proposals remain discussion-only until approved.

Integration jars are not loaded automatically. An explicit test setup can reuse exact jars from
`../VanillaStorage/mods`; choose viewer coexistence deliberately instead of adding JEI to every run.
VStorage's local built jar and Core API jar are now compile-only inputs for the native optional adapter.
Only the real Minecraft.gui.screen may initialize sidebar state; embedded Tool Link init events must not
steal the outer screen's widgets or mouse ownership. VStorage fill/withdraw/deposit retest remains pending.
R/U/A need VStorage's embedded hit test, not the outer hovered slot. `VStorageWorkstations` reads private
inlineSlotAt/inlineScreen/drawnInlineMenu metadata only; verify drawn menu identity before reading a slot.
Backpack search wraps its EditBox, so use its explicit isSearchFocused predicate as well as native/NEXI focus.
Any focused search must bypass all recipe/usage/favorite actions, including modal and key-repeat paths.

## Workflow

Use four spaces, about 120 columns, `this.` on instance members and `final` on fields that are final.
Explain non-obvious decisions and rejected alternatives in comments. Verify unfamiliar signatures against
cached 26.2 sources and record findings in this repo's `docs/API-NOTES-26.2.md`, citing the shared notebook
by section title. Do not edit, commit, branch, or push sibling projects as part of NEXI work.

The local scaffold may be initialized on `feat/bootstrap`; no standing permission to commit, publish,
push or open pull requests is granted by this file. Keep unapproved gameplay and compatibility choices
as proposals in the overview rather than implementing them as requirements.

The user created their own discussion chat inside the project, working in `docs/feature-workshop/` and
Cellar. Use those documents for design context, respecting each document's implementation-approval status.
Preserve concurrent workshop edits. The earlier agent-created chat is not the active design reference.
Sending messages to another chat still requires the user's authorization.
