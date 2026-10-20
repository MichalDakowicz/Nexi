# EMI code reference

## Checkout

| Field | Value |
| --- | --- |
| Upstream | <https://github.com/emilyploszaj/emi> |
| Local clone | `C:/mc/tools/emi-source` (from NEXI: `../tools/emi-source`) |
| Branch at bootstrap | `1.21` |
| Recorded commit | `81f6453c0d0b6df2e503d0bc5f19f1c73fd12173` |
| Commit date | 2026-08-17 |
| Commit subject | Introduce some abstractions |
| Declared Minecraft target | 1.21.1 |
| Declared EMI version | 1.1.24 |
| Declared NeoForge version | 21.1.28 |
| License | MIT, confirmed in upstream `LICENSE` |

This is a full clone with upstream history, not a renamed NEXI fork. NEXI builds independently. Keep the
checkout intact for comparisons and copy selected implementations into NEXI only as they are ported.
Copied portions retain their applicable upstream notices.

To recreate the recorded reference on a machine without it, run from `C:/mc`:

```powershell
git clone https://github.com/emilyploszaj/emi.git tools/emi-source
git -C tools/emi-source checkout --detach 81f6453c0d0b6df2e503d0bc5f19f1c73fd12173
```

Do not rerun the clone over an existing checkout. Updating a local branch later does not change the revision
recorded here; update this document explicitly when choosing a new comparison baseline.

## Source map

Paths below are relative to the EMI clone. Most implementation lives under
`xplat/src/main/java/dev/emi/emi/`.

| Area | Starting points |
| --- | --- |
| Plugin lifecycle and registration | `api/EmiPlugin.java`, `api/EmiRegistry.java`, `registry/EmiRegistryImpl.java` |
| Item and ingredient representation | `api/stack/` |
| Item list and comparison defaults | `registry/EmiStackList.java`, `registry/EmiComparisonDefaults.java` |
| Search | `search/EmiSearch.java`, `screen/widget/EmiSearchWidget.java` |
| Recipe indexing and vanilla displays | `registry/EmiRecipes.java`, `VanillaPlugin.java`, `recipe/` |
| Overlay and screen integration | `screen/EmiScreenManager.java`, `runtime/EmiSidebars.java` |
| Favorites and persisted state | `runtime/EmiFavorites.java`, `runtime/EmiPersistentData.java` |
| Recipe trees and material costs | `bom/MaterialTree.java`, `bom/TreeCost.java` |
| Recipe filling | `registry/EmiRecipeFiller.java`, `api/recipe/handler/` |
| UI exclusions and ghost ingredients | `registry/EmiExclusionAreas.java`, `registry/EmiDragDropHandlers.java` |
| Reload lifecycle | `runtime/EmiReloadManager.java`, `data/` |
| JEI bridge | `jemi/JemiPlugin.java`, `jemi/impl/`, `jemi/runtime/` |
| Game API wrappers | `EmiPort.java` |

NeoForge-specific entrypoint:
`neoforge/src/main/java/dev/emi/emi/platform/neoforge/EmiClientNeoForge.java`.
The checkout also includes Fabric and Forge source; NEXI's initial build does not use those platforms.

## Porting boundary

The shared source uses Yarn names, while NEXI uses the current workspace's official names. Examples include
`MinecraftClient` versus `Minecraft`, and upstream's `net.minecraft.util.Identifier` versus 26.2's
`net.minecraft.resources.Identifier`. Older direct drawing calls, container render events, recipe APIs and
transfer code need checking against actual 26.2 sources; changing imports alone is not a port.

The plugin bridge is a research reference. Finding `jemi/` does not prove the old bridge supports the JEI
API currently installed in this workspace. Likewise, renaming `EmiPlugin` does not create binary compatibility
with existing EMI integrations.

## Imported code ledger

The 2026-10-19 resource/API/cache and generated-example batch uses the pinned EMI feature inventory as
behavior context. Native 26.2 source supplies brewing queries, dynamic display semantics and workstation/
world illustration rules; no old EMI/JEI binary bridge or additional upstream asset was copied. Existing
EMI atlas notices below remain bundled. API/pack compatibility boundaries are explicit in INTEGRATION-API.md
and RESOURCE-PACKS.md; this batch does not establish full EMI parity.

The item/search layer uses the recorded revision as a behavior reference. The recipe UI now ports its
layout and copies three GUI atlases unchanged. All paths below use commit
`81f6453c0d0b6df2e503d0bc5f19f1c73fd12173`. The upstream MIT copyright/permission notice is bundled at
`src/main/resources/META-INF/licenses/emi.txt`.

| EMI reference | NEXI destination | Adaptation |
| --- | --- | --- |
| `registry/EmiStackList.java` | `client/catalog/ItemCatalog.java` | Creative search variants plus registry fallback, strict component identity and hidden tags; current official 26.2 names and screen-owned snapshots |
| `search/EmiSearch.java`, `search/QueryType.java`, logical/regex query classes, `screen/widget/EmiSearchWidget.java` | `core/search/`, `client/search/` | Field prefixes, phrases, negation, AND/OR, bounded regex, syntax feedback/colors, session history/focus and matching tint; new game-free scanner/budget limits and native 26.2 EditBox; aliases and background/suffix-array search deferred |
| `config/EmiConfig.java`, `screen/EmiScreenManager.java` | `core/grid/SidebarLayout.java`, `core/grid/SidebarSpace.java`, `client/overlay/InventorySidebar.java` | Transparent right/top grid, twelve-column cap, two-pixel margins, paging above and centered 160-pixel bottom search; native 26.2 widgets and local cell exclusions |
| `api/recipe/EmiCraftingRecipe.java`, `screen/EmiScreenManager.java` | `core/recipe/`, `client/recipe/` | Shaped-slot placement, recipes/uses gestures and nested lookup as behavior references; new modal keeps native container alive and adapts 26.2 RecipeDisplay/native NeoForge sync |
| `screen/RecipeScreen.java`, `screen/RecipeTab.java`, `EmiRenderHelper.drawNinePatch`, `api/render/EmiTexture.java`, `screen/widget/SizedButtonWidget.java` | `client/recipe/EmiGui.java`, `RecipeOverlay.java`, `core/recipe/RecipePageLayout.java` | Ported frame/tab/header geometry, atlas coordinates, nine-patch scaling and compact row packing to GuiGraphicsExtractor; preserved native container lifecycle |
| `api/recipe/EmiCraftingRecipe.java`, `recipe/EmiCookingRecipe.java`, `EmiStonecuttingRecipe.java`, `EmiSmithingRecipe.java`, `api/widget/SlotWidget.java` | `RecipeOverlay.java`, `core/recipe/RecipeGrid.java` | Compact display sizes, nine crafting slots, large outputs, shapeless marker, arrows/flames and bottom workstation strip; shaped and shapeless share Crafting |
| `xplat/src/main/resources/assets/emi/textures/gui/{background,widgets,buttons}.png` | `src/main/resources/assets/nexi/textures/gui/emi/` | Exact unmodified asset copies; resource namespace changed to nexi; upstream MIT notice retained in jar |
| `runtime/EmiFavorites.java`, `EmiPersistentData.java`, `EmiSidebars.java`, `config/EmiConfig.java` | `client/library/`, `client/overlay/SavedSidebar.java`, `core/library/` | A favorite shortcut, component/recipe identity, MRU lookups and transparent left grid as behavior references; native 26.2 codec, atomic saves and user-selected configurable shared/world-server scopes |
| `runtime/EmiFavorite.java`, `EmiRenderHelper.renderRecipeFavorite`, `EmiRenderHelper.renderRecipe`, `screen/tooltip/RecipeTooltipComponent.java` | `SavedSidebar.java`, `EmiGui.java`, `RecipeRenderer.java`, `RecipeTooltipComponent.java` | Exact corner marker UVs, output amount, framed recipe tooltip dimensions and inset; shared page/preview widgets extracted through 26.2 ClientTooltipComponent, preserving native item tooltip images/style/hooks; hovered missing-input overlays added |
| `api/widget/RecipeFillButtonWidget.java`, `widget/RecipeButtonWidget.java`, `screen/RecipeDisplay.java` | `RecipeOverlay.java`, `RecipeFiller.java`, `EmiGui.java` | Fill button's 12x12 geometry, buttons atlas UV 24,0 with hover/disabled V offsets 12/24 and explanatory tooltip behavior; adapted to retained rendering and fill-one only. Shared pure allocator/planner and optional validated server protocol are new NEXI code; old EMI transfer packets are not copied |

When copying upstream implementation later, record the path, commit, NEXI destination, relevant notices and
the changes needed for 26.2 here.

Fuel/composting behavior and geometry reference (same pinned commit): `recipe/EmiFuelRecipe.java`,
`recipe/EmiCompostingRecipe.java` and the fuel/compost registration in `VanillaPlugin.java`. NEXI's
`ProcessingRecipes`, `ProcessingFacts`, `ProcessingTooltips` and `RecipeRenderer` adapt compact slots,
animated flame, chance/×7 arrow and recipe-context pins using the already licensed EMI atlases. Native
26.2 stack/type burn hooks and synced compost data maps replace older platform/static-map access. Fast
station durations and the guaranteed first compost layer follow current native code. No old transfer code,
universal mod-component support or probability-based tree formula is imported.

Cooking transfer behavior reference: `handler/CookingRecipeHandler.java` at the same pinned commit selects
the single input plus 36 inventory sources and keeps result-taking native. NEXI's `recipe/FurnaceTransfer`
and shared `core/recipe/SingleInputFillPlan` keep component identities, quantities and current 26.2 validation.
The earlier automatic fuel implementation was removed per user correction: only inputs move; fuel remains
exclusively user-managed in every host. Old native recipe-book placement calls are not copied.

All/category/workstation lookup uses `api/EmiApi.displayUses`, `displayAllRecipes`,
`registry/EmiRecipes.byWorkstation` and `screen/RecipeScreen` header behavior as references at the same pinned
commit. NEXI's modal retains its live menu; no old screen replacement code is copied. Ingredient metadata
uses native 26.2 `SlotDisplay`/`DisplayContentsFactory.ForRemainders` contracts to retain explicit tags,
mixed alternatives and paired returns rather than copying old EMI ingredient classes.

Read-only tree slice uses `widget/RecipeTreeButtonWidget.java` (12x12 button, atlas U36/V0 or12),
`screen/BoMScreen.java` (tree, target, material/surplus, fold/pan/zoom controls) and `bom/MaterialTree.java` /
`TreeCost.java` as behavior references at the same pinned commit. Destinations are RecipeTreeView,
RecipeTreeModel and EmiGui. Native 26.2 retained rendering keeps the live menu; old screen replacement and
inventory APIs are not copied. MaterialPlan, TreeBranches and TreeViewport are new game-free NEXI logic,
with exact shared-node demand/rounding and explicit unsupported/cycle/overflow states. Defaults, reusable
inputs/chance costs remained pending in that first slice; inventory progress/synthetic favorites are
implemented in the follow-up below.

Direct crafting uses `network/FillRecipeC2SPacket.java` and `registry/EmiRecipeFiller.java` at the same pinned
revision as behavior references for inventory/cursor destinations and one/many actions. New NEXI code lives
in DirectCrafting, DirectCraftingNetwork, CraftingTakePlan and CraftingGesture. No old packet slot ids,
client-supplied stack plans or repeating quick-move calls are copied: server-owned plans preflight whole
output/returns and validate exact native identity before each bounded native result take. Existing bundled
MIT notice remains unchanged.

Persistent defaults use `widget/RecipeDefaultButtonWidget.java` and `bom/BoM.java` at the same pinned
revision as behavior references. EmiGui uses the existing buttons atlas U48, V0/12 for unset and V36/48
for selected (V24 disabled). New RecipeDefaults/SavedRecipeDefaults code stores exact output codecs plus
stable recipe ids in separate scope files; original old registry/persistence APIs are not copied. Recipe
cards and tree nodes connect these preferences without replacing the host screen or mutating inventory.
Existing MIT notice continues to cover the imported UI assets/layout.

Combined search uses `search/EmiSearch.java`, `Regex{Name,Mod,Tag,Tooltip}Query.java`, `QueryType.java` and
`screen/widget/EmiSearchWidget.java` at the same pinned revision as behavior references. Core SearchQuery,
RegexLimits/BoundedRegex, SearchHistory/SearchSession and client SearchController/SearchBox/Highlights
are new implementations around 26.2 native EditBox formatters and retained rendering. Old unbounded regex
render-thread execution, global screen state and inventory actions are not copied. Regex supports an
explicitly documented bounded subset; unknown future ingredient/alias formats remain unimplemented.

Inventory progress and crafting-mode favorites use `bom/TreeCost.java`, `screen/BoMScreen.java` and
`runtime/EmiFavorites.java` (`updateSynthetic`/`countRecipes`) at the same pinned revision as behavior
references. New InventoryMaterialPlan/CraftingPlanEntries merge exact shared demands before deduction
and remaining batch rounding; RecipeTreeModel/RecipeTreeView/CraftingPlan/SavedSidebar adapt current
26.2 stock and retained rendering. No old inventory mutation, recipe execution or persistence APIs are
copied. Temporary plan entries remain separate from the persistent journal. The tooltip follow-up uses
native Font.split for both deferred and explicit modal hints; bundled upstream MIT notice is unchanged.

Tree completion uses `bom/MaterialNode.java`, `FlatMaterialCost.java`, `ChanceMaterialCost.java`,
`TreeCost.java`, `screen/BoMScreen.java` and `screen/tooltip/RecipeCostTooltipComponent.java` at the same
pinned revision as behavior references. New RecipeEffects/CostFraction/MaterialDemand/VariantChoice,
NativeToolCost/TreeChoices and cost-preview components use current native matches/assemble/remainder
contracts. Gross required/returned stacks stay separate, reusable seeds and tool-life cohorts aggregate,
and expected costs are explicitly estimated. No old chance arithmetic, renderer or inventory actions are
copied. Bounded native output checks and exact components replace the old display-only alternatives.
Craftables uses `runtime/EmiSidebars.java` / `EmiFavorite.Craftable` behavior as reference, with new
IncrementalFilter and current native/optional-handler readiness; no source scanning triggers execution.
The batch was held during play, then installed after the user's explicit request with matching hashes;
the existing bundled MIT notice is unchanged.

Completed history and favorite gestures use runtime/EmiHistory.java, runtime/EmiFavorites.java,
EmiFavorite.java, screen/EmiScreenManager.java (pressedStack, mouseDragged/mouseReleased), and
mixin/CraftingResultSlotMixin.java at the pinned revision as behavior references. New ItemJournal moves,
FavoriteGesture/FavoriteDrag and SavedLibraryData preserve exact raw identities and scope lists using
26.2 event/release ownership and native codecs. Thresholded left drags defer normal lookup until release;
synthetic rows stay separate, no native inventory action is copied. History uses a separately negotiated
clientbound payload and verified native result hooks, with a separate common mixin config. Old network,
registry and inventory APIs are not copied; existing bundled MIT asset notice remains unchanged.

## 2026-10-19 continuation: full implementation surface

Pinned upstream remains EMI 1.1.24 / commit 81f6453c0d0b6df2e503d0bc5f19f1c73fd12173. The continuation
adapts MicroTextRenderer glyph coordinates and imports microfont.png/config.png alongside the existing
background/widgets/buttons atlases. MicroAmounts uses retained GUI blits; the native 26.2 screenshot path
replaces the old framebuffer implementation. The bundled META-INF/licenses/emi.txt remains intact.

Typed ingredient JSON, exact fluid fractions, current model/tint APIs, native source/data audit, settings
profiles, public client hooks and server-authorized actions are NEXI adapters for this target. No old loader,
network/mixin/model code is copied under the assumption that 1.21.1 descriptors still link. Old EMI tag models
become pack-defined native icon data. Settings use current native widgets and the recorded EMI button atlas.
The tree uses its implemented native/code visuals; unused chess/easter-egg assets are not needed for parity.

Existing EMI addon support was researched separately: no dev.emi.emi binary shim is shipped. The opt-in JEI
bridge consumes official pinned 26.2 runtime contracts and stays outside any promise of old EMI addon support.
See COMPATIBILITY.md and VANILLA-26.2-AUDIT.md for exact supported contracts and remaining live gates.
