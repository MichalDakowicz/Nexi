# Pending gameplay verification

## Latest artifact installed (2026-10-20)

The user requested installation after closing Minecraft. The process guard passed; after waiting for the
shutdown-log cooldown, `deployJar` succeeded. Built and installed SHA-256 match:

`a2fc52a95a887a8f20b9cb3a6324b53d1028033f7ce8826c9aa12b6657b8321f`

This installs the 347-test offline history, screenshot cancellation/memory cleanup, sidebar teardown and
stale JEI transfer guards. Earlier deployment-block notes below are historical. No game/server was launched;
the no-server restriction and twelve pending live verification gates remain unchanged.

## Current offline continuation; server runs stopped (2026-10-20)

User confirmed the potion/firework follow-up works. This confirms the focused availability/tree repair;
it does not establish the entire multiplayer/pack/profiling matrix.

The user initially authorized isolated verification, then withdrew permission with "can you not run server".
All isolated runs have exited. No further dedicated servers or integrated singleplayer worlds will be
launched without a new explicit instruction. Normal-profile Minecraft was neither stopped nor modified.

Before that withdrawal, an isolated native GameTest server completed **8 required tests: 7 NEXI cases and
1 Minecraft built-in case**, all passing. [Recorded native evidence](verification/native-server-2026-10-20.json)
covers real recipe registries, brewing/firework assembly, fill/craft conservation, stale/output/cursor
refusals, creative-only create/delete and entity loot. Native handlers were invoked using real server
players/menus with no transport; this is not real-socket multiplayer or full capacity/permission coverage.

That run found and fixed a history capability probe against fake players without a network channel.
History now refuses unavailable transports before native result-taking hooks can be interrupted. The
passing rerun includes that regression. Isolated client attempts loaded NEXI and pinned JEI but exited
at accessibility onboarding before joining a world. No recipe GUI, JEI runtime bridge, render profile or
client reload/lifecycle check passed from those attempts. Client verification now requires a fresh explicit
passing report, so an early clean JVM exit cannot produce a false green result.

Offline lifecycle review also fixed pending screenshot ownership and late-callback races across world
changes. Old callbacks cannot complete a newer capture; queue references clear immediately on world
teardown. Saved-sidebar teardown no longer depends on a separate right-sidebar owner being present.
Three game-free regression tests cover cancellation, duplicate callbacks and newer-task ownership.

Further offline audit guards JEI transfer previews against catalog revision changes, runtime replacement,
bridge disablement, entry removal, player replacement and changed menu state. The same guards run again
after native simulation before execution. Screenshot cropping now closes native image memory if pixel
conversion fails or submission to the file writer is rejected. These paths compile and the full unit suite
passes; live JEI/GPU failure injection remains unrun under the current restriction.

**347 unit tests pass; zero failures/errors/skips.** Jar audit finds no bundled verification files or
Minecraft/NeoForge/JEI/workspace dependency classes. Latest local artifact SHA-256:

`a2fc52a95a887a8f20b9cb3a6324b53d1028033f7ce8826c9aa12b6657b8321f`

Deployment is blocked because normal-profile Minecraft is running. Installed SHA-256 remains:

`6730b66395ac58037a0637607f011fe6b38357a4adc13fdfee3b93d3199a1d21`

The twelve checklist execution gates remain open. Native server results add partial evidence for C11,
Q02, Q07 and Q08; the offline cancellation fix adds partial P08 evidence. None proves the complete live
acceptance contracts, so no boxes were closed by inference. Remaining checks require manual results under
the current no-server restriction.

## Potion-tree and firework follow-up: installed (2026-10-20)

User reports that other behavior appears to work, with two remaining observed defects: potion trees were
unavailable and firework star/fade/rocket pages could not be found. This is a broad smoke report, not an
individual sign-off of every earlier multiplayer, reload, pack or profiling gate.

Brewing, world-source water-bottle filling and generated native firework samples now expose read-only
trees. Exact native mixes/assembly are checked again when resolving material formulas. Brewing uses
three-bottle batches and one reagent; spare potions appear as leftovers. Fuel remains separate. Other
information examples and all physical transfer/craft/default permissions retain their existing boundaries.

Plain default firework index items now find generated component variants; configured queries remain
exact. Star examples cover five shapes and independent trail/twinkle flags. Fade outputs seed representative
rocket shape/effect/fade families at all three flight durations. Registry-default dyes remain candidates
even when hidden from the index. These finite native examples do not enumerate every multicolor combination.

**344 tests pass; zero failures, errors or skips.** Five new tests cover chained potion batch arithmetic,
partial-batch leftovers, repeated batches, plain firework variant lookup and exact configured-query identity.
`deployJar` passed process/log guards and installed the artifact. Local/profile SHA-256 match:

`6730b66395ac58037a0637607f011fe6b38357a4adc13fdfee3b93d3199a1d21`

Focused retest after starting Minecraft:

1. Open Healing II or another upgraded potion and click its tree. Follow the chain through base potion,
   awkward/water bottles and glass-bottle crafting. Three final potions should use one reagent per brewing
   step; source water is an environmental requirement. A request for one exposes two spare final potions.
2. Repeat splash and lingering conversion trees. Generated routes remain read-only and do not move items.
3. R on plain Firework Star: inspect base colors/shapes, independent trail/twinkle examples and fading.
4. R on plain Firework Rocket: inspect flight durations 1–3 and representative base/faded-star examples.
   Follow a rocket or faded-star tree back through its exact star inputs. Configured component variants
   should not match another configuration; no native crafting action is sent by tree browsing.

Build recovery: the Aetherial runtime jar had been moved out of its sibling build folder. NEXI now permits
`nexiAetherialApiJar` and falls back to the existing configured profile API jar when needed; it stays
compile-only. No sibling source/jar was changed. No game/server was launched during verification.

## Current delivery: all reported fixes installed (2026-10-20)

`gradlew deployJar` passed the complete build/tests and the configured profile process/log guards. The
installed artifact now includes NE/XI monospaced button lettering, per-effect exclusions, in-row recipe
actions, deferred tooltip-free recipe capture, and server-backed Mob Drops pages.

Review of the existing 2026-10-19 gameplay log also exposed a map-expansion schematic failure:
`IllegalArgumentException: Invalid generated family`. Its native namespaced recipe id was incorrectly
appended to the generated family path. It now stays in the hashed identity; other existing generated
bookmark ids remain unchanged. Regression coverage includes vanilla and custom namespaced map ids.

**339 automated tests pass; zero failures, errors or skips.** Local and installed SHA-256 match:

`5aea07b1e4271a4dab74929de22f7e8cebd1d80af44eac1b75a5b1d312b78075`

No game or server was launched, and no running-profile jar was replaced. The earlier deployment block
below is resolved. The five screenshot-report retests below remain pending; additionally open the map
expansion schematic and confirm the generated-family warning no longer appears.

The full checklist still has twelve live execution gates: C11, M05, P06, P08 and Q02–Q09. Installation,
unit tests and inspection of an older gameplay log do not close those gates. The combined matrix below
records the native gameplay, multiplayer, dedicated startup, JEI and profiling evidence still required.

## Latest screenshot-report fixes: built, deployment blocked (2026-10-19)

The four supplied screenshots exposed incorrect effect exclusions, recipe action placement and screenshot
timing; the settings button also used EMI's logo. The button now uses the user's requested monospaced
`NE` / `XI` two-line pixel lettering, centered with equal padding. Those paths are corrected, and server-backed Mob Drops
pages have been added. **338 automated tests pass, with zero failures, errors or skips.** The eight added
tests cover per-effect exclusion widths/stacking, recipe action/footer bounds and capture separation, and
conditional/referenced/inline/smelted/bounded loot summaries. Rendering and networking require live retest.

`deployJar` completed its build/tests but refused installation because Minecraft is still running in the
configured profile. The loaded profile jar was not replaced.

- New local artifact SHA-256: `b93242a5c48dec3fd1e2ec8695ad03110881cab84b4a4de1f4b286deb3baa061`.
- Still-installed previous artifact SHA-256: `3020004aa411d06bc4621a3b35298d4b43a94382621f21d618dc00141ce7bf76`.

After Minecraft closes, run the guarded `deployJar` task, then check these together:

| Report                         | Retest                                                                                                                                                                                                                                       |
| ------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Settings shows EMI icon        | Lower-right settings control shows equal-width `NE` / `XI` lettering on two centered lines and opens the existing settings overlay                                                                                                           |
| Huge gap around potion effects | Inventory with several named/leveled effects: item cells fill free space beside each effect background; effect text remains unobstructed; repeat compact/left modes                                                                          |
| Recipe PNG includes tooltip    | Hover screenshot button until its tooltip appears, click, then inspect saved PNG; repeat key binding over an ingredient. No tooltip or footer control appears in the crop                                                                    |
| Buttons leave recipe panel     | Open wide tag pages and short two-slot recipes at multiple GUI scales and configured page heights. Camera/default/tree/fill controls remain inside row footer and do not cover adjacent recipes/workstations                                 |
| Mob drops absent               | Singleplayer or server with this NEXI build: R on bone/rotten flesh/porkchop/cooked porkchop opens Mob Drops; U on spawn eggs finds their pages. Verify count/chance/kill/fire/looting conditions; reload datapack entity loot and reconnect |

Mob tables are synced only when NEXI is installed on the server. Runtime global loot modifiers, arbitrary
entity overrides and function-produced component variants are labeled limitations, not simulated results.
The original twelve checklist execution gates remain open. Earlier installed status below is historical.

## Current full-checklist continuation: installed 2026-10-19

Implementation source is complete for the checked feature contracts: **142 checked items, 12 unchecked
native verification gates** in EMI-PORT-CHECKLIST.md. The 12 open boxes are C11, M05, P06, P08 and Q02–Q09.
No native gameplay, rendering, multiplayer, dedicated bootstrap or live JEI result is claimed from compilation.

Final `gradlew deployJar` passed build/tests and the exact profile process/log guards. It installed
`nexi-0.1.0-dev.jar` into `C:/Users/MSI/AppData/Roaming/ModrinthApp/profiles/NeoForge 26.2/mods`.
No game was launched/stopped; no running-profile jar was replaced. Local and installed SHA-256 match:

`3020004aa411d06bc4621a3b35298d4b43a94382621f21d618dc00141ce7bf76`

**330 tests passed; zero failures, errors or skips.** Added tests cover typed/fractional identity, opaque
saved values, hidden-data retention, config precedence, source indexes/cancellation, layout placement,
tool-wear returns, server cheat policy, translation keys/placeholders and emitted common-bytecode isolation.
Jar inspection finds no bundled Minecraft/NeoForge/JEI/VStorage/Pipes/Aetherial/Sophisticated dependency
classes; the EMI notice, client mixins, API classes and Polish resources are present. Static isolation is
not a substitute for dedicated server startup. Earlier failed approval/build or deployment attempts below
are historical; this installed continuation supersedes those artifacts.

Current features and exact boundaries: CONTROLS.md, COMPATIBILITY.md, INTEGRATION-API.md,
RESOURCE-PACKS.md and VANILLA-26.2-AUDIT.md. JEI bridge defaults off; create/delete defaults off on the client.
Information examples never grant transfers, direct crafts, defaults or tree budgets.

One combined user-run pass:

| Gate      | Combined check                                                                                                                                                                                                                                                                                                                              | Required evidence                                                                                                                                                              |
| --------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Q02       | Inspect every vanilla family: all seven base types; brewing bottle/container variants; anvil material/combine/enchant; grindstone books/curses; dye/transmute/map/book/banner/shield/fireworks/repair/imbue/stew; smithing names/damage/trim; world tool/copper/wax/concrete/carving/cauldron/source/generator/fill/mud/flower interactions | Actual 26.2 outputs, components, returns/catalysts and bounds match labeled native/example provenance; no fabricated saved map or transfer on an information page              |
| Q03       | Open ordinary, creative and recipe-book inventories plus installed workspace menus at small/large GUI scales. Move each sidebar to all four sides, change width/rows/margins/alignment/theme/headers/sources and subpanel                                                                                                                   | Grid hit regions match drawn cells. Native slots/widgets/effects/exclusions remain clickable. Custom layouts scale into the viewport; workstation strip scrolls top/bottom     |
| Q04       | Rebind R/U/A, search, tree/default/history, screenshot and developer actions to keys with modifiers and mouse buttons. Type in native/mod/NEXI fields; test held keys, full press/release/drag, Escape, resize and modal settings/navigation                                                                                                | One owner per gesture; no repeated action, leaked native click/drop or closed native menu. Screenshot PNG and feedback resolve correctly                                       |
| Q05       | Save exact item/fluid/tag/list/custom pins; restart; change scope; remove/restore an ingredient provider. Hide exact/all variants and recover. Set defaults/history/source choices. Test malformed/future/read-only files on copies                                                                                                         | Original raw unknown data retained; no cross-scope loss; clear override/recovery behavior; failed writes reported without replacing unreadable data                            |
| Q06       | F3+T, switch English/Polish, reload server data, dimension/world switch, disconnect/rejoin, and join a server without NEXI                                                                                                                                                                                                                  | Catalogs/documents/tooltips/holders/registrations rebuild together; language fallback works; limited data/capabilities stay explicit                                           |
| C11 / Q07 | On a real remote server, test native fill and direct crafting plus explicit create/delete with no permissions, server disabled, stale menu/cursor, overlapping component variants, returned tools and full destinations                                                                                                                     | No duplication, deletion outside the explicit authorized gesture, wrong variant consumption or cursor/menu desync; all refusal paths preserve physical stock                   |
| Q08       | Start a dedicated 26.2 server with NEXI, join with compatible client, then test client-only browsing against a server without NEXI                                                                                                                                                                                                          | Actual bootstrap/mixins/classloading succeed; optional capabilities negotiate/refuse correctly; common bytecode audit alone does not close this row                            |
| Q09       | Selected pack: VStorage terminal/backpack search/virtual slots/stations/filter ghosts; Pipes nine item/fluid filters; Aetherial rune variants/price illustrations/screens; tooltip/render/inventory mods                                                                                                                                    | Live host APIs and native server protocols behave correctly, with optional absence and no duplicated input ownership                                                           |
| M05       | With JEI 30.25.0.177 installed, enable opt-in runtime bridge and reload. Check stable non-vanilla categories, static layouts, custom codec ingredients, exact output pins and native transfer simulation/refusal/execution. Also test runtime hide/reload and alternative-output refusal                                                    | Record successful selected subset and failures. Interactive JEI widget inputs and anonymous recipes remain outside documented subset; VStorage search ownership stays with JEI |
| P06       | Use a large catalog/custom item renderer, browse/scroll/hover recipe previews and collect `/nexi diagnostics` extraction timings plus native profiler/frame data                                                                                                                                                                            | Live retained-render bottlenecks measured before selecting a batching strategy; game-free scan tests are not a GPU profile                                                     |
| P08       | Repeat reload/world/logout during drags, settings, tree/history, crafting scan, tooltips and screenshot readback                                                                                                                                                                                                                            | No stale screen/menu/holder/worker result leaks; cancellation and external runtime teardown proven in game                                                                     |

Report outcomes against these rows before checking the remaining boxes. Older matrix/history follows for
specific earlier behavior and user reports; it does not override the current pending state.

## Earlier 2026-10-19 port batch (308 tests): superseded development snapshot

The full-checklist request remains incomplete: this batch closes 25 of the original 102 open acceptance
items; 77 remain open in EMI-PORT-CHECKLIST.md. New code adds layered pack data/aliases/priorities,
shared item/recipe snapshots and indexes, client API v1, VStorage public-hook/search/ghost integration,
native brewing queries, special/firework examples, anvil/grindstone/world illustrations, tag/information
pages, larger-grid rendering, preferred page dimensions and `/nexi` client commands.

Deployment attempt on 2026-10-19 was blocked by `deployJar`: "Minecraft is still running in the NEXI
test profile. Quit it before deploying a replacement jar." The installed jar was not replaced; the
profile hash remains the previous fuel/composting build. No game was launched or stopped.

Final local jar: `C:/mc/Nexi/build/libs/nexi-0.1.0-dev.jar`, SHA-256
`3bfd21edd49f1f1b9b50887c2d1d836e033850de8b27f61391eb030b7f32342a`.
Current profile jar SHA-256: `c5f45e01ea17b77f83c32abd365788ba0140563cdbe5683431a8fd0178a358cb`.
The final `gradlew build` passed all 308 tests, zero failures/errors/skips. Runtime jar inspection retains
the EMI notice and client mixin and finds no bundled Minecraft/VStorage/Sophisticated classes.

308 automated tests cover existing search/persistence/allocation/tree behavior plus new alias isolation,
candidate indexing, canonical generated ids, layered data precedence, expanded page packing and plugin
registration failure isolation. Compilation uses the target-pinned native and optional VStorage APIs.
This does not verify native game callbacks, mixin application, rendering, dedicated-server linkage or multiplayer.

One combined live pass after installation:

| Step                      | Action                                                                                                                                                             | Expected result                                                                                                                                                                                                                                                                                                                                      |
| ------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1. Existing routes        | Open O, native inventory sidebars, recipe pins, a tree and Craftables; run an ordinary crafting fill/direct craft                                                  | Existing component identity, ownership, fuel policy and native menu validation remain intact. Information pages never enter Craftables or replace tree costs                                                                                                                                                                                         |
| 2. Brewing                | R/U water/awkward and splash/lingering variants; inspect native/mod brewing rules                                                                                  | Exact sample transformation, reagent, native output components and 20-second explanation. Tooltip distinguishes one-bottle display from up to three matching bottles per reagent. Fuel stays manual; no generated transfer                                                                                                                           |
| 3. Special examples       | Browse Firework stars/fades/rockets, shield/book copies and crafting repair examples from synced recipes                                                           | Meaningful native assembled components/counts and paired returns. Firework-star samples feed fading/rocket samples even if creative tabs have no preconfigured stars. Invalid native sample combinations are omitted. These are bounded examples, not every possible component combination                                                           |
| 4. Anvil/grindstone/world | U a damaged tool, repair material, enchanted book, log, copper and concrete powder; hover the illustration                                                         | Native default-stack repair support and labeled vanilla examples; curses retained in grindstone examples. Strip/scrape/unwax show a damaged returned axe; wax uses honeycomb. Water is a reusable environmental catalyst for concrete. Farmland/path have no fabricated collectible output. No information-page fill/craft/default/tree actions      |
| 5. Tag/info pages         | R/U a tagged item; browse Tags; add a version-1 information entry in a client resource pack                                                                        | Synced membership, translated tag-name fallback, cycling native member icons, text wrapping/full hover explanation and stable saved-page replay. Excluding a tag page does not change ingredient matching                                                                                                                                            |
| 6. Resources/config       | F3+T after changing aliases, category visibility/order, recipe priorities, exact index rules and pack defaults; include a malformed sibling entry                  | Open browser/sidebar/recipe pages refresh together. Valid siblings survive invalid data; `/nexi diagnostics` reports parsing origin. User exact-output defaults win over pack fallback; raw pins remain retained when filtered. CREATIVE/REGISTRY index source and page sizes apply live                                                             |
| 7. VStorage               | With JEI absent, enable native terminal/backpack search sync; type in each search. Drag index, saved and recipe-tile items into native filter zones                | Two-way native SearchBridge sync; focused native text keeps keys. Current accepted item targets are highlighted/requeried; recipe drags dismiss modal without closing menu. Native server filter actions receive count-one exact components. Successful drops do not remove source favorites. With JEI installed, it retains search bridge ownership |
| 8. Cancellation/layout    | Escape/resize/close during ghost drags; change host tab, menu, world or resources. Test small/large GUI scales, an available 4×4+ display and workstation overflow | Canceled/stale gestures send no drop. Shrunk slots keep matching hover bounds; large displays stay inside the viewport and retain exact grid holes. Native 2×2/3×3 transfer limits stay enforced. Workstation strip scrolls through overflow                                                                                                         |
| 9. Commands/reload        | Run `/nexi diagnostics`, `/nexi reload`, `/nexi recipe <stable-id>`, `/nexi tree <item-id>`; unlock/remove a fallback recipe on a limited server                   | Diagnostics list API/revision/recipe/plugin state; snapshot reload does not alter server recipes. Navigation opens after chat closes. Missing ids report failure; book changes invalidate fallback. Saved native/generated/plugin contexts resolve against the same filtered snapshot                                                                |
| 10. Lifecycle/hosts       | F3+T/language change, datapack reload, dimension change, disconnect/rejoin and optional-mod absence; run dedicated-server classloading separately                  | No stale decoded registry objects, translations, plugin registrations or delayed command requests. Optional hosts fail closed. Client API/GUI classes stay out of common bootstrap; multiplayer permissions and server-validated transfers remain native                                                                                             |

Remaining implementation includes fluid/custom ingredient contracts and persistence, complete widgets,
remaining vanilla/world families, broad sidebar/config/shortcut/creative tools, other workspace integrations,
selected JEI/EMI compatibility research, performance profiling and the release matrix. Anvil/grindstone/
world pages are explicitly vanilla illustrations; arbitrary server/mod hook behavior is not reconstructed.
API v1 supports built-in category/layout types and item ghost targets only. No sibling repo changed.

## Fuel/composting batch: installed, gameplay checks pending

V02/V03 are implemented in the 291-test batch. After the user's explicit install request, `gradlew deployJar`
passed its process/log guards and installed the jar in the configured NeoForge 26.2 profile. Local and
installed SHA-256 hashes match. No game was launched or stopped by the agent.

Local jar: `C:/mc/Nexi/build/libs/nexi-0.1.0-dev.jar`, SHA-256
`c5f45e01ea17b77f83c32abd365788ba0140563cdbe5683431a8fd0178a358cb`.
Installed jar: `nexi-0.1.0-dev.jar`, SHA-256
`c5f45e01ea17b77f83c32abd365788ba0140563cdbe5683431a8fd0178a358cb`.
The previous installed history/favorites hash is retained in its historical section below.

Build passes 291 tests, zero failures/errors. Sixteen new game-free tests cover station-specific burn
halving and odd-tick rounding, large values, 2,000 randomized equivalence cases, compost averages and
zero/invalid chances, stable generated identities and raw saved-pin restart retention. Native callbacks,
rendering, input, network reload order, optional integration and server classloading remain unrun.

One combined live pass after deployment:

| Step                         | Action                                                                                                                                                                               | Expected result                                                                                                                                                                                                                                                                        |
| ---------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1. Fuel lookup               | U/right-click coal, lava bucket, a wood fuel and furnace/blast/smoker; also use All recipes → Fuel                                                                                   | Coal shows 1,600 ticks/80 s/8 standard smelts in furnace; blast/smoker show 800 ticks/40 s/8 standard smelts. Native type-aware mod overrides can differ. Each row identifies its station; nonfuels have no row. Fuel never appears as a manufactured item output                      |
| 2. Fuel returns and pins     | Hover lava-bucket ingredient; A on ingredient, then A on flame/text/padding. Drag a saved pin to reorder; click it, resize/reopen and restart                                        | Native tooltip shows bucket return. Ingredient A is item-only; flame/text/padding A pins the exact fuel row, with badge/preview and matching station. Saved fuel pin reopens Uses despite having no output; order/source survive. No item moves                                        |
| 3. Composting                | U on wheat seeds/apple/cake; R on bone meal; U on composter. Hover input, arrow and output                                                                                           | Positive native data-map chance, ×7 progression and one bone meal shown. Chance tooltip explains guaranteed first layer, maturation and estimated average from empty (seeds ≈21, 100% input 7); this is not one bone meal per input. Zero/absent entries have no productive row        |
| 4. Compost pins and controls | Pin two different compost routes through output/padding, reopen each; try +, Alt craft, tree/default buttons and bound actions, then open a normal bone-meal material tree           | Pins keep exact route despite shared bone-meal icon. Information pages cannot fill/craft, set or clear defaults, or calculate trees; no Craftables rows, phantom stock or compost-cost substitution. Native crafting/fill/default behavior remains usable                              |
| 5. Reload and hosts          | Datapack-reload changed fuel/compost data, including removing/restoring a pinned input; repeat after reconnect, on remote server and in VStorage/backpack, at small/large GUI scales | Open catalog and previews revalidate after native recipe/tag/item-data-map sync. Missing pins remain serialized and resolve when restored; no old world facts persist. Tooltips and compact rows remain readable; no station navigation or inventory packets from information controls |

New family ids use `nexi-generated/fuel/<smelting|blasting|smoking>/<item-id>` and
`nexi-generated/composting/<item-id>`. Display facts come from native client/default stacks, explicitly
labeled; arbitrary component-dependent mod variants require adapters. V22 remains partial for other families.

## Previous installed baseline

The 275-test craft-history/favorite-drag batch is installed in the Modrinth NeoForge 26.2 profile after
process/log guards passed. It includes the prior full supported-item tree/Craftables batch. Its installed
hash is recorded below. The game was not launched automatically. The user's "continue"
request does not confirm the prior completion batch's detailed gameplay matrix.

User report, 2026-10-18: everything appears to work except automatically selecting the correct workstation.
This is a general smoke-test report; detailed rows have not been confirmed individually.

Direct crafting report, 2026-10-18: the user replied "works continue" to the guided one/inventory,
one/cursor, Shift/Ctrl quantities, full/partial-output overflow, cake/bucket returns, saved-pin and ordinary
fill checks. Record these as user-reported success for those guided flows. This does not individually
confirm the broader component/modded-input/permissions/rebinding/multiplayer matrix below.

Defaults report, 2026-10-18: the user replied "works continue" after the guided save-iron-smelting,
iron-pickaxe tree, restart persistence and right-click-clear checks. Those guided flows are user-reported
success; component/scope/missing-data/rebinding cases remain individually pending. The user requested
larger cohesive batches and fewer test restarts; search S01/S03–S08 is one combined delivery/check list.

Search report, 2026-10-18: the user reports search works apart from the help tooltip stretching across
the screen. Record general search success without treating every detailed edge-case row as individually
confirmed. Tooltip width was fixed in the installed progress batch.

Progress report, 2026-10-18: the user replied "works" after the compact search-tooltip check, torch
target-5 / owned-2 progress and green-pin check, and craft-completion/preserved-favorites check. Record
guided success for those flows. The user asked to finish the entire tree and more while they play;
the full supported-item tree/Craftables batch was held locally until their subsequent explicit install request.

Previous installed baseline: `nexi-0.1.0-dev.jar`, SHA-256
`72e79133346aad4e3f403a7efd341c905fbaa09b1b5cc9dbd331853f3a828cb3`.

Previous installed build: `nexi-0.1.0-dev.jar`, 149 tests,
SHA-256 `b7c5db81810e95971830819a75d111ffcba1830992181043a90cf46bdcfc2055`.

Previous installed automatic-workstation build: 156 tests,
SHA-256 `5c79bec00ca8881dd049723473eb53bfd830aa18bda17bb1746fdd5e8f343e3b`.

Previous installed direct-crafting build: `nexi-0.1.0-dev.jar`, 171 tests, zero failures/errors,
SHA-256 `09c0ccb9eb17cd1549dd857748d515f285b7f10b869ff38277a7e35c286cc886`.
Previous installed defaults build: `nexi-0.1.0-dev.jar`, 181 tests, zero failures/errors,
SHA-256 `42bca1e97125f269fd94f00c932256c4f167a1d24d1d78278b91794b95a37c0c`.
Previous installed search build: 207 tests, zero failures/errors,
SHA-256 `caf9f5adf8b0cc7db1cf606d7be7f90e96c37aa6d3e8c543ca16a05244e1afe9`.
Previous installed progress build: `nexi-0.1.0-dev.jar`, 226 tests, zero failures/errors,
SHA-256 `d213f02fbbdeeebdc32cf076eb9c0678d18c81c9d2d55d82c49cac8b569ddaf7`.
Previous installed completion build: `C:/mc/Nexi/build/libs/nexi-0.1.0-dev.jar`, 257 tests, zero failures/errors,
SHA-256 `12aa74c4f6b747469870e906bf1901dab7c71413c70fe9c915017a74e75f8460`.

## Installed history/favorites batch: guided pass user-reported success; broader matrix pending

History/favorites report, 2026-10-18: the user replied "works" after the ten-step guided test: browsing
does not create completed crafts, planks/sticks history ordering and deduplication, Shift result taking,
index-item and recipe-output drag insertion, recipe/item pin separation, reorder, outside-sidebar removal,
Escape cancellation and restart persistence of history/order/source. Record user-reported success for
those guided flows. Optional stonecutter/smithing/furnace checks were not separately confirmed. Ctrl-fill
without a take, NEXI Alt crafting, filtered/multiple-page and capacity cases, component variants,
resize/reload/carried-stack/scope changes, unreadable files and multiplayer remain individually pending.

Installed history/favorites jar: `nexi-0.1.0-dev.jar`, SHA-256
`19fbda70f827b821f3977cffe8ab9f3c8ae2e879f36d1b93c1897ba74c5e5304`.
The copies match; final packaging includes separate common history and client-only GUI mixin configs.

275 tests pass, zero failures/errors. Eighteen new regressions cover exact drag anchors, full-list moves,
separate craft/lookup ordering, cancellation and legacy scope-file envelopes, including 2,000 randomized
pin-conservation moves. Automated tests do not prove native result hooks, rendering or multiplayer behavior;
the guided gameplay report above supplies user confirmation only for its specified flows.

| Area                          | Check                                                                                                                                                                                                                                                                           | Expected result                                                                                                                                                                                                                                                                                                      |
| ----------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Completed history             | Cycle left heading to Craft History. Browse and Ctrl-fill without taking output; then craft/take torches or planks, craft a different item, then repeat the first craft. Try normal and Shift takes and NEXI Alt crafting                                                       | Browsing/filling alone adds nothing. Completed items appear newest first with exact recipe context when proven. Repeating moves its entry to front without duplicates. Lookup History stays separate. NEXI server capability is required                                                                             |
| Native stations               | Take stonecutter slabs, smith an upgrade/trim with component-bearing base, and pick up smelted output from furnace/blast/smoker                                                                                                                                                 | Native stonecutter/smithing entries keep selected recipe and assembled components. Furnace pickup is item-only; no guessed recipe or fuel change. Campfire pickups and arbitrary custom/embedded stations remain outside this adapter                                                                                |
| Drag and clicks               | Hold left on an index item or recipe input/output, move into Favorites; drop before another pin or in blank grid space. Reorder a pin, then drag it outside both sidebars to remove. Try item-only and two recipe pins for the same item, filtered favorites and multiple pages | Favorites appears during drag; green insertion mark. Exact recipe/component pins stay distinct; existing pins move rather than duplicate. Hidden/unresolved entries survive. Blank space appends; outside-sidebar removal affects only saved pin. Ordinary clicks open on release; right/modified fill gestures work |
| Cancel, persistence and scope | Escape mid-drag then release over native slots; repeat with resize/reload/close. Start with carried stack. Leave Craft History selected, quit/rejoin/restart; switch SHARED/WORLD_SERVER and back                                                                               | No native drops, slot moves or accidental lookups. Carried stack prevents ghost drag. Synthetic rows stay separate. History/order/source survive restart within scope; old lists/components intact; scopes never merge. Broken/future files untouched                                                                |

History writes coalesce at 250 ms and flush on logout; forced process exit before flush may lose last
entries. Native station history supports exact vanilla menu/recipe classes; arbitrary mod result callbacks
still need adapters. Earlier tree/Craftables checks below remain available for the same run.

## Installed completion batch: one combined gameplay pass pending

| Area                           | Later check                                                                                                                                                                                                     | Expected result                                                                                                                                                                                                                                                         |
| ------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Exact choices and history      | Open a tag-input tree; ≡ / Ctrl+left on a node; select another route, exact variant in one slot, raw leaf; Done/Escape; inspect > hover, click >, then Back                                                     | Scrollable in-tree chooser; green selection; chosen native output/components validated; per-slot choice retained; raw remains explicit; exact output/components/count stay fixed in recipe previews; Back restores choices/folds/camera and no drag resumes             |
| Remainders and reusable inputs | Cake target 2, compare total vs Crafting remaining; inspect returned buckets; where available try a same-stack returned catalyst and a tool with native linear damage                                           | Milk buckets remain required, buckets listed separately as future returns; reusable reserve is not multiplied per batch. Only proven full-life linear tool transitions use replacement counts; other tools show gross inputs and exact native returns. Fuel unchanged   |
| Summaries and cost hovers      | Right-click Materials/Tree through total / batch / item; hover recipe tree buttons and selected-node > controls; try narrow GUI scale and a large tree, Reset/fold/zoom                                         | Exact fractions normalize rounded totals; returned/reserved/wear rows stay separate; bounded cost previews mark omitted rows/partial data; view fits within zoom limits and transformed controls match visible bounds                                                   |
| More native routes and reload  | Campfire food, netherite upgrade and trim trees; component-bearing bases, optional holes; change/remove selected recipe on reload                                                                               | Native predicates and exact assembly choose eligible components; optional slots remain empty; unsupported/removed choice stays unresolved. Chooser/cost caches refresh; no workstation/fuel/result mutation                                                             |
| Craftables                     | Left heading: favorites → history → Craftables; acquire/spend/move ingredients, filter by query, use recipe lookup / Ctrl-fill / Shift-fill, test vanilla table/furnace/stonecutter/smithing and VStorage hosts | Current supported handler readiness only; updates scan incrementally with … heading, changed stock drops stale rows; unchanged rescans do not flicker; exact output/context preserved; native execution revalidates and no scan sends actions or switches station pages |
| Input/scope/cleanup            | Type shortcut letters in search with chooser open; click/drag/release over underlying native slots; close, reload, switch world/server and disconnect                                                           | Search/press/release ownership preserved; no accidental drops/recipes/favorites; source and preview snapshots discarded. Persistent favorites/default scope files untouched by temporary tree/Craftables state                                                          |

Current vanilla recipe adapters have deterministic cost metadata. Declared chance estimates are covered
by game-free tests and internal RecipeView.costEffects wiring, not by a fabricated vanilla random recipe.
Arbitrary mod probabilities/custom/fluid recipes still require their own adapters; those are separate
ingredient/plugin tasks. Mixed tool lifetimes reserve conservative cohorts, and future returns are not
credited before execution. Native tool callbacks/rendering/optional host behavior above remain unrun.

31 new tests cover effects/fractions, native-output alternative selection logic, bounded/atomic catalog
filtering and viewport fitting, including 2,000 new randomized returned/reserve conservation cases.

## Installed progress batch: guided pass user-reported success; broader matrix tracked

| Step                                     | Action                                                                                                                                                                                                                                 | Expected result                                                                                                                                                                                                                                                                                       |
| ---------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1. Tooltip wrap                          | Hover search in browser, inventory, recipes and tree, including a malformed regex and narrow GUI scale                                                                                                                                 | Short help lines wrap at at most 280 GUI pixels / viewport minus 24; diagnostics/highlight text also wraps; no screen-wide line                                                                                                                                                                       |
| 2. Progress and temporary pins           | Keep exactly 2 normal torches, 1 stick and 1 coal accessible. Open the normal torch recipe tree, set target 5, click Crafting, inspect root/Materials and return to inventory                                                          | Root: 3 remaining, 1 batch; owned stick/coal fund it; no missing raw materials. Temporary torch pin has green readiness, 3 remaining / 5 full, 1 outstanding batch; full totals remain available when mode is off                                                                                     |
| 3. Live completion and saved separation  | With that plan active, craft/take one torch batch normally into inventory (6 total torches). Reopen inventory/tree. Separately activate an unfinished plan, A a synthetic pin, then Stop plan or right-click favorites/history heading | Remaining costs/pins refresh within 250 ms on open NEXI surfaces; satisfied goal clears temporary plan. A creates one ordinary favorite, repeating A on synthetic row does not remove it; stopping removes only temporary rows                                                                        |
| 4. Remaining safety/compatibility matrix | Change target/route/raw/default; Back/Forward; move eligible stock, split stacks, try component variants, missing recipe on reload, disconnect/rejoin, VStorage terminal/backpack with online/offline stock and another station page   | Counts share exact stock once; full totals/choices stay fixed until explicit Refresh/default/sync recalculation; green/gold node marks and all/some/missing/unresolved pin states stay consistent; native slot/fuel permissions remain authoritative; old plans clear on disconnect/level replacement |

Steps 1–3 are now user-reported success. Step 4 is the broader compatibility matrix, still individually
unrun. Nineteen new game-free tests include 1,000 randomized shared-demand conservation cases; they do
not establish native rendering, live VStorage sync, optional classloading or multiplayer behavior.

## Prior search batch: user-reported general success; detailed edge cases tracked

| Step                           | Action                                                                                                                                                                                         | Expected result                                                                                                                                                                                                                     |
| ------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1. Query/diagnostics           | In O browser, search `iron -sword`, `@minecraft #ingots`, `/^(iron\|gold).*ingot$/`; then type `/[a-/`, an unclosed `/iron`, and correct them                                                  | Existing terms still work; regex supports each field and internal OR; prefixes/operators/regex colored; invalid/incomplete regex shows red field and helpful hover without freezing or partial results; correcting restores results |
| 2. History/focus/clear         | Search iron, Enter; search gold, Enter; type a draft and Up/Down; right-click clear; bind Focus/clear search in Controls, including a mouse button                                             | Up/Down browses committed strings and restores draft; right click clears; Enter/Escape/Tab unfocus first; repeat key/character/releases do not navigate modal, close inventory, fill/craft or move stacks                           |
| 3. Cross-screen state/settings | Search in inventory, open recipe/tree, edit search, Back and reopen browser/container; toggle searchModNames/searchTags/searchTooltips and searchSavedItems                                    | Query follows all NEXI surfaces; field switches apply live while @/#/$ stay explicit; optional saved-list search filters without deleting pins/history; default off keeps pins reachable                                            |
| 4. Matching tint/input         | With iron and unrelated stacks in survival inventory/chest, search iron and double-left-click search; acquire/move stacks normally, clear text, toggle off; repeat with VStorage/backpack open | Matching visible native stacks gold, others dim; live names/components/tags/tooltips used; empty/error query no tint; no action packets from highlight; covered/virtual embedded panes retain native visuals                        |
| 5. Regression/scale            | Use focused r/u/a and craft/default keys, Ctrl+A/clipboard/caret drag, narrow GUI scales and recipe-book/creative screens; use Back/Forward and favorites                                      | Text receives input, query survives resize/return, no stale focus/owned release leaks; page buttons and default/tree/fill controls stay outside sidebar cells; existing navigation/fill/defaults unchanged                          |

This is one combined test pass for seven checklist items. Aliases and fluid/custom ingredient search are
not included. Native render/input behavior, optional menus and live reload have not been run by the agent.

## Recipe defaults: installed; live checks pending

| Change                               | Live check after installation                                                                                                                                                                      | Expected result                                                                                                                                                |
| ------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Recipe preference and unset          | Open iron-ingot recipes, select a smelting route with the new default button beside the tree button; left toggle, right clear; repeat with a saved pin and optional default binding                | Preference belongs to the exact displayed output, selected icon/hint names saved id; clearing restores automatic routing in new trees                          |
| Tree dependencies and explicit roots | Set an iron-ingot smelting default; open iron-pickaxe tree; bind Show recipe tree and use over a plain ingot; also open tree button on a different explicit ingot recipe                           | Dependencies and generic item-root tree use saved route; explicit recipe-root tree keeps its selected recipe                                                   |
| Node edits and history               | Middle-click tree node to cycle, Shift+middle to save/unset, Shift+right to clear; R/U drill down and Back/Forward                                                                                 | Cycling stays local until explicitly saved; default star/id updates; local route/raw choices and camera remain preserved                                       |
| Restart and scopes                   | Save defaults, restart/rejoin; switch SHARED/WORLD_SERVER and reopen item screen                                                                                                                   | Exact output/default survives restart; scope lists stay independent; favorites/history files unchanged                                                         |
| Exact variants and missing data      | Save different defaults for component-bearing outputs; reload with recipe/item removed; restore it later                                                                                           | Variants stay distinct; missing selected recipe shows unresolved instead of selecting another; raw missing data remains serialized and can resolve later       |
| Failure and input guards             | Use malformed/future defaults file in a test copy, failed write destination, book-only server data; focus searches, hold default key and bind mouse; click/release near sidebars at several scales | Unreadable file untouched, write failure visible, defaults remain in memory; unstable ids disabled, search/press/release safe, buttons do not overlap sidebars |

## Newly installed changes awaiting gameplay checks

| Change                              | Live check after installation                                                                                                                                                | Expected result                                                                                                                                                                               |
| ----------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Direct craft destinations/amounts   | Alt+left/right on + and saved pins in player/table; add Shift and Ctrl+Shift; use multi-output recipes                                                                       | Inventory/cursor destination correct; one or at most 64 complete crafts; Ctrl wins; ordinary fills unchanged                                                                                  |
| Output/remainder overflow           | Full inventory, partial output-stack room, near-full cursor, cake/buckets and stacked inputs with conflicting returns                                                        | Whole output and all returns fit before step mutates; no partial-output drops, duplication or voided containers; later shortage stops without undoing completed crafts                        |
| Craft identity and native hooks     | Named/component ingredients, overlapping native recipes, reusable returns; take results normally afterward                                                                   | Exact native recipe/output rechecked each step; native recipe awards/events/returns retained; damaged returned tools/outputs refused                                                          |
| Craft controls and ownership        | Focus fields, hold craft keys, bind mouse buttons, release over native slots; disable craftMouseGestures                                                                     | Search keeps input, one action per press, release owned after dismissal; Alt setting and independent bindings behave as documented                                                            |
| Craft failure/capability handling   | VStorage/backpack and other workstations, dynamic/custom recipes, old fill-only server, stale menu/state, limited crafting, spectator/death                                  | Direct action refuses clearly without routing modded-menu crafts; fill/planner capability stays independent; server inventory/cursor authoritative                                            |
| Direct-craft hover/server loading   | Alt-hover + with one destination full; load dedicated server and client without optional mods                                                                                | Both destination hints accurate; new common payload/handler avoids client/optional classloading                                                                                               |
| Automatic workstation selection     | In terminal/backpack, keep crafting or wrong station selected; use +, Shift+, Ctrl+ and pinned Ctrl/Shift for furnace/blast/smoker/stonecutter/smithing                      | Fresh server station list queried, matching loaded linked page selected, then original exact recipe/output/quantity filled after sync; already-correct station stays selected; fuel untouched |
| Automatic crafting return           | From any selected workstation, fill a shaped/shapeless recipe through + or pin; repeat plain + in native Craft mode                                                          | Crafting page selected before fill/planner request; native return policy retained; modifier quantity and exact selected output preserved                                                      |
| Handoff cancellation and failure    | Close menu, open another menu/lookup, move carried stack, switch pages, reload recipes, remove/unload target, or interrupt connection during selection; click a newer recipe | No delayed/repeated fill into another menu/page; missing target/timeout reported; newer fill supersedes older request; existing native/server guards still decide every move                  |
| Station choice and shortage preview | Link multiple furnaces; keep a matching one selected; switch to wrong station with useful input stored there and hover +                                                     | Selected matching station retained; otherwise stable loaded linked match chosen; other station's physical input and hidden crafting grid do not inflate station availability                  |

## Installed changes awaiting gameplay checks

| Change                                         | Live check after deployment                                                                                                                                                   | Expected result                                                                                                                                                                                          |
| ---------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Missing ingredients in hovered recipe pins     | Hover pinned recipes in inventory, terminal and backpack; acquire/remove ingredients; repeat with recipe modal open                                                           | Preview shows red only on missing occupied inputs using current eligible stock; fuel/output/holes remain untinted                                                                                        |
| Lookup shortage hover rule                     | Hover +, then leave + and hover ingredient/output/blank space                                                                                                                 | Page shortage tint appears only while + is hovered                                                                                                                                                       |
| R/U/A over embedded workstation slots          | Use furnace input/fuel/result, stonecutter result, smithing/anvil/grindstone inputs/results in terminal and backpack                                                          | Correct hovered stack opens recipes/uses or toggles favorite; same parent stays alive                                                                                                                    |
| Embedded viewport mapping                      | Resize, change GUI scale, scroll tall workstation page, then use R/U on visible/clipped slots                                                                                 | Visible slots target correct items; clipped/offscreen slots never target stale items                                                                                                                     |
| Text focus                                     | Type r/u/a in terminal/backpack search and embedded anvil name field                                                                                                          | Text receives letters; shortcuts do not open lookup/favorite while typing                                                                                                                                |
| Search focus with pointer over items/pins      | Focus standalone/NEXI/VStorage/backpack search; hover ordinary items, pins and workstation slots; type r/u/a, including key repeat and Ctrl+A; repeat with modal open         | No recipe/usage/favorite action; characters and selection remain search input; unfocusing restores shortcuts                                                                                             |
| Fuel safety regression from installed baseline | Fill furnace/blast/smoker with empty fuel and valuable burnable items nearby; repeat embedded and with Ctrl/Shift                                                             | Inputs only; fuel slot never supplies/receives items; quantity independent of fuel                                                                                                                       |
| Stonecutter input fill                         | Use +, Shift+, Ctrl+ and pinned Ctrl/Shift on native stonecutter and selected terminal/backpack stonecutter pages                                                             | Correct input quantity and exact recipe selected; result remains an untaken native preview                                                                                                               |
| Stonecutter recipe identity                    | Choose different cuts of same input, including recipes with equal outputs; change input and scroll native recipe buttons before filling                                       | Server resolves selected recipe id against current native list; old/global button index is never reused                                                                                                  |
| Stonecutter failure handling                   | Missing/locked stock, carried item, full inventory with displaced input, stale menu/page, unsupported custom menu                                                             | Refusal preserves all physical/network items; output preview never becomes an owned input                                                                                                                |
| Workstation return/sync regression             | Switch crafting/furnace/stonecutter pages, reopen backpack, disconnect/rejoin                                                                                                 | Correct host stock and current page used; hidden/previous station input does not inflate crafting availability                                                                                           |
| Smithing upgrade/trim fill                     | Fill native smithing table and selected terminal/backpack smithing pages using + and pinned Ctrl/Shift                                                                        | Template/base/addition land in correct slots; exact native output appears; result remains untaken                                                                                                        |
| Smithing variant safety                        | Mix plain, named, damaged, enchanted and differently trimmed bases; choose specific output/trim material                                                                      | Only bases/materials assembling the selected exact output are eligible; wrong component variants stay untouched                                                                                          |
| Smithing optional slots/maximum                | Use native transform recipe with optional template/addition; Shift-fill with one nonstackable tool                                                                            | Optional physical slots stay empty; displaced items must fit; maximum respects base stack limit and shared source counts                                                                                 |
| Smithing native behavior after fill            | Take result normally; repeat with duplicate/overlapping recipes, reload and stale requests                                                                                    | Vanilla consumes inputs and awards hooks; server refuses a different native recipe winner or mismatched result                                                                                           |
| Back/Forward navigation                        | Drill into recipe/uses, change category/page, Back then Forward with buttons, mouse Back/Forward and Alt+Left/Right                                                           | Each lookup restores its current item/mode/category/page; disabled Forward does nothing                                                                                                                  |
| History branches and live changes              | Back then open a new item; resize or reload between Back/Forward; close modal at root                                                                                         | New lookup clears old forward branch; removed categories/pages clamp safely; close discards session history                                                                                              |
| History button input ownership                 | Click navigation near sidebar edges at small/large GUI scales; release over native slots                                                                                      | Buttons reserve sidebar space; press/release stays owned and cannot move inventory items                                                                                                                 |
| Tag/alternative preference                     | Fill chest/sticks or another same-output tag recipe with small oak stack first and more birch split among slots/network                                                       | New fills and Ctrl/Shift choose most-stocked eligible exact variant; split sources aggregate; scarce exact requirements remain satisfiable                                                               |
| Tag exclusions and retained grid               | Lock abundant stock, put it offline, compare component variants, then plain-fill an already valid grid                                                                        | Inaccessible stock never wins; variants stay distinct; plain fill preserves valid existing stacks; explicit quantity requests rechoose                                                                   |
| Embedded tag counts above 64                   | Put 80 of first variant and 4,000 of second in network; fill supported same-output tag recipe                                                                                 | Second variant preferred; only requested quantity withdrawn; local and server plans agree                                                                                                                |
| All recipes entry                              | Use browser All recipes button and assign optional GUI keybind; repeat with no hovered item, carried stack, focused search and limited sync                                   | Modal opens on same menu; carried stack refuses; search blocks shortcut; limited catalog stays labeled                                                                                                   |
| Category/workstation lookup                    | Right-click category tab, click heading, U/right-click crafting table, furnace, smoker, campfire and bottom workstation strip                                                 | Full category selected with history; workstation Uses includes performed recipes and ingredient uses without duplicates                                                                                  |
| Ingredient structure/tooltips                  | Hover #logs, mixed tag/list alternatives, component filters and multi-count inputs                                                                                            | Original tag names, displayed alternative count and amount appear beside native tooltip; predicates unchanged                                                                                            |
| Returned containers                            | Cycle alternatives with different returns; inspect bucket inputs and mod WithRemainder displays                                                                               | Only displayed alternative's declared returns shown, with count; native tooltip style/images/hooks preserved                                                                                             |
| Tooltip reload/compatibility                   | Reload resources/datapack, reconnect, change world and use tooltip mods                                                                                                       | No old registry/tag/remainder metadata retained; broken display isolated to its recipe                                                                                                                   |
| Tree entry and native menu preservation        | Open tree icon left of selected recipe; bind Show recipe tree and use over ordinary items and recipe pins in inventory/table/terminal/backpack                                | Correct selected recipe/output opens; parent menu and grid stay alive; no slot or network movement                                                                                                       |
| Tree totals and targets                        | Open torch recipe; target 5 using arrows/+/-; Shift adjusts by 64; inspect root/intermediate tooltips and Materials                                                           | Two torch batches, coal 2/log 1 for selected stick/plank chain; surplus torch 3/stick 2/plank 2; shared intermediates round once; costs are full totals, not shortages                                   |
| Tree alternatives and safety                   | Mix tag variants, press Refresh, middle-click node to cycle recipes, right-click raw; try ingot/block cycles, cake/buckets, smithing and limited server data                  | Most-stocked eligible exact variant preferred; native output revalidated; cycle/returned-container/dynamic/unsynced routes explicitly unresolved; unresolved needs separate from raw totals; fuel manual |
| Tree viewport/folding                          | Drag empty space, wheel at node, left-click fold/unfold shared branches; resize and change GUI scale; Reset; scroll Materials                                                 | Cursor stays anchored during zoom; transformed hit targets match visible clipped nodes; shared inputs remain through open parents; folding never changes material totals                                 |
| Tree history/reload                            | Change target, routes, raw choices, folds and camera; R/U drill into node; Back/Forward via keys/mouse; reload recipes with selected route changed/removed; disconnect/rejoin | Tree state restores; drag never resumes from history; native sync recalculates costs; removed selected recipe becomes unresolved; no old world state survives                                            |
| Tree input ownership                           | Click/drag/release tree, controls and navigation over underlying slots; use search and type shortcut letters with tree open; try carried item and optional tree key           | All tree interactions remain owned; search blocks shortcuts; carried item refuses opening; no unexpected favorites, slot changes, drops or furnace fuel placement                                        |

Installed build includes workstation fills, navigation, structured ingredient tooltips, stock preference and
read-only recipe trees/material totals, automatic workstation selection and direct vanilla crafting.
226 game-free tests pass. Installation completed under the user's standing authorization after the
profile shutdown guards passed. Persistent tree defaults are included in the installed jar.
Inventory-relative progress and synthetic plan favorites are included in the current combined pass above.
The installed 257-test batch now includes reusable/chance/per-batch/remainder cost work and Craftables;
its consolidated gameplay checks above remain pending.

Detailed rows are not individually confirmed by the user's general smoke-test report. New automatic
selection rows remain unrun after installation. Unit tests and compilation do not prove native GUI hit
tests, optional classloading, recipe sync or multiplayer item movement.

## Follow-ups recorded in other projects

These are Cellar notes only; no sibling source/runtime jar changed:

| Project              | Entry      | Requested follow-up                                                                                                     |
| -------------------- | ---------- | ----------------------------------------------------------------------------------------------------------------------- |
| Vanilla Storage      | `8a48de93` | Return displaced recipe inputs to terminal network first on recipe switches                                             |
| Vanilla Storage      | `22586101` | Auto-refill by tag after a variant runs out, preferring abundant stock and requiring identical recipe/output components |
| Aetherial Enchanting | `71fc27d8` | Brazier tiers provide more depth per block, reducing the roughly 12-brazier footprint                                   |
