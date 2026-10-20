# Integration support and bridge audit

Pinned target: Minecraft 26.2 / NeoForge 26.2.0.63 / Java 25. Optional jars are compile-only and are never
bundled or automatically installed. No sibling source or jar is modified by NEXI.

| Integration | Implemented contract | Runtime verification |
| --- | --- | --- |
| Vanilla Storage 0.1.0 workspace build | Public screen/exclusion/hover hooks, native SearchBridge, item ghost targets, validated network/planner and embedded station transfers | Existing user smoke reports cover earlier paths; new public-hook/ghost/search cases remain pending |
| Vanilla Pipes 0.1.0 workspace build | Exact item/fluid resource ghosts, all nine native filter zones, fluid hover and whole-screen exclusions; native authenticated filter packet | Pending live item/fluid and reload checks |
| Aetherial 0.1.0 workspace build | Prepared rune variants/levels, component identity, Rune Inscriber category with native checked/assembled examples and price facts, screen exclusions | Pending native rune/screen checks; pages are illustrations and send no ritual action |
| JEI 30.25.0.177 for 26.2 | Opt-in live-runtime bridge described below | Compiles against pinned official source/API artifacts; live bridge matrix not yet passed |
| EMI 1.1.24 / Minecraft 1.21.1 addon binaries | No binary plugin loader or runtime compatibility | Unsupported; source-port route only |

## JEI subset and boundaries

The audit used official `jei-26.2-common-api` and `jei-26.2-neoforge-api` 30.25.0.177 sources from the
resolved Gradle cache. Current contracts include `IRecipeType`, native `GuiGraphicsExtractor`, category
width/height and `getIdentifier`, `IRecipeLayoutDrawable`, typed slot views, ingredient codecs/helpers/renderers,
runtime availability callbacks and transfer simulation via `doTransfer=false`. They differ materially from
the old EMI `jemi` implementation's 1.21.1 / JEI 19.19.6.233 calls.

`jeiRuntimeBridge` defaults off. JEI itself must be installed and own plugin discovery/registration.
NEXI's `@JeiPlugin` receives its live runtime; the NEXI plugin reads that runtime on each viewer revision.
This is not a substitute JEI loader and never instantiates arbitrary binary JEI plugins without JEI.

The imported subset consists of visible non-minecraft categories, stable named recipe identities, category
stations and static native drawable layouts. Slots supply lookup/favorite geometry; the JEI drawable renders
the recipe, avoiding a guess at its custom graphics. Built-in item/fluid values retain native components and
quantities. Other ingredient types require a working JEI serialization codec; NEXI adapts their codec,
helper identity/name and renderer/tooltip into a versioned typed value. Unknown/unavailable saved types stay raw.
Anonymous recipes, oversized layouts and failing codecs/entries are skipped and logged.

JEI interactive input widgets, arbitrary focus-sensitive output selection and a complete custom rich-tooltip
event bridge are outside this static subset. Recipes with alternative outputs cannot use bridge transfers.
An available native JEI transfer handler receives its own raw recipe and slot view. Preview simulates only;
click repeats current menu/cursor checks and simulation before executing that handler. Server authority
belongs to the host mod/JEI protocol. NEXI does not translate that into guessed slot clicks or direct crafting.
Unsupported transfers show a refusal; use JEI's focused display where needed. Recipe hiding/additions performed
at runtime require a NEXI reload to rebuild the imported snapshot.

Both viewers can have visible overlays; users must choose their controls/layout to avoid overlaps. VStorage
search bridge ownership stays with JEI while JEI is installed. NEXI never forcibly changes JEI settings.
M05 stays open until the selected live subset passes the combined bridge test matrix.

## EMI addon investigation

The local reference is EMI 1.1.24 at `81f6453c0d0b6df2e503d0bc5f19f1c73fd12173`, targeting Minecraft
1.21.1 and NeoForge 21.1.28. `EmiPlugin` uses `initialize(EmiInitRegistry)` / `register(EmiRegistry)`;
NeoForge discovery scans `@EmiEntrypoint`, while Fabric uses the `emi` loader entrypoint. Addons link
`dev.emi.emi` stack/category/widget/handler classes and older Minecraft types. Matching method names in
`nexi.api.client` cannot satisfy those JVM descriptors, loader metadata, mixins or renderer dependencies.

NEXI intentionally has its own package and client source API. No `dev.emi.emi` binary shim is shipped.
Supported versions of existing EMI addon binaries: **none**. Supporting an addon requires an authorized
source port to `NexiPlugin`, or a separately researched version-specific adapter with a concrete consumer
and native 26.2 tests. The old `jemi` module informs the JEI audit but is not copied as a working binary bridge.

## Release and language boundaries

The local runtime/sources jars are development artifacts. They retain EMI's MIT notice and the copied
background/widgets/buttons/config/microfont assets. Rendering and networking calls were adapted to 26.2.
Tag icons use version-1 NEXI `tag_icons` native item-stack/model data, with cycling member/# fallback;
obsolete EMI tag model registration calls are not advertised as compatible pack formats.

English is the complete base language. Polish provides translated controls, settings, categories, major
feedback and search help; missing detailed strings use Minecraft's English fallback. Native item/fluid/tag
names and mod tooltips retain the supplying mod's localization. Generated native-mechanics example prose
currently includes English explanations and explicit illustrative provenance.

Dedicated server bytecode isolation is checked without loading game classes. This checks references, not
an actual server bootstrap, mixin application or remote capability negotiation. Those remain live gates.

## Deferred JEI transfer validation

JEI transfer previews expire when the catalog revision, JEI runtime, registered recipe entry, bridge setting,
player or menu state changes. A fresh simulation must still pass the same guards before executing the
native JEI handler. This is an offline-audited guard; live bridge execution remains a pending verification gate.

## Read-only potion and firework material plans

Native brewing, source-water bottle filling and generated firework crafting pages now support trees.
These routes remain separate from fill/craft support: each plan rechecks exact native inputs and output
components, and firework plans reassemble the synced native special recipe. No new inventory action or
server transfer capability is introduced. Other information/world/loot examples remain outside trees.

Brewing uses full three-bottle batches with one reagent per batch; a smaller request exposes unused
potions as leftovers. Fuel remains user-managed. Source water is a reusable environmental prerequisite,
so that route consumes glass bottles without adding a fabricated bucket cost. Custom brewing rules that
return multiple items per bottle remain display-only rather than receiving guessed batch arithmetic.

Plain default firework-star/rocket index entries open generated component variants. A query already
carrying components still matches exactly. Star examples cover dye colors, five shapes and independent
trail/twinkle flags; fading examples seed faded rocket examples for each represented shape/effect family
and flight durations one through three. These are validated finite examples, not all multicolor combinations.

## Mob-drop pages (server loot)

NEXI now supplies a Mob Drops category from the server's resolved entity loot tables. NEXI must be installed
on the server (including the integrated singleplayer server) to negotiate this optional data channel.
Client-only installations do not substitute local vanilla tables for unknown remote server loot.

Pages expose possible item/tag outputs, count ranges, selection conditions, weights and item modifiers.
Referenced entity tables and native smelted variants are included; conditions are displayed rather than
converted into fabricated unconditional probabilities. Entity headings and spawn-egg inputs support lookup.
These informational pages cannot fill, craft, set material defaults or contribute tree budgets.

Runtime global loot modifiers, death-hook additions, dynamic entity loot-table overrides and arbitrary
function-produced component variants are not exhaustively evaluated. Their effects are labeled in tooltips;
the summaries never execute loot functions or simulate kills. Join and datapack reload replace the snapshot
atomically, and disconnect clears it. Dedicated-server and remote execution still require live verification.
