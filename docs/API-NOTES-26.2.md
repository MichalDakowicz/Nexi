# Minecraft 26.2 / NeoForge 26.2.0.63: NEXI notes

## Resource reload, brewing and current dynamic displays (2026-10-19)

Verified against the same local patched Minecraft source jar and NeoForge 26.2.0.63 source jar used by
the shared notebook's **Checking a signature** workflow; additions here stay in the NEXI repo.

- `AddClientReloadListenersEvent` is a mod-bus event. `addListener(Identifier, PreparableReloadListener)`
  accepts a `ResourceManagerReloadListener`; its apply callback is `onResourceManagerReload(ResourceManager)`.
  The 26.2 `reload` signature takes `SharedState`, task executor, preparation barrier and reload executor.
- `ResourceManager.listResourceStacks(String, Predicate<Identifier>)` returns layered resource lists;
  `Resource.openAsReader()` and `sourcePackId()` provide content and diagnostic origin. Do not assume the
  previous single-resource JSON loader signatures still apply.
- `ClientPacketListener.refreshRecipeBook` calls `ClientRecipeBook.rebuildCollections()` after additions,
  removals and settings updates, without a NeoForge recipe-map event. A client-only TAIL mixin invalidates
  the explicitly limited fallback so newly unlocked/removed recipes cannot leave a stale shared snapshot.
- `ClientLevel.potionBrewing()` delegates to the connection's registry, initialized once with NeoForge's
  `RegisterBrewingRecipesEvent`. Query that existing object; rebuilding/bootstrap while browsing would
  refire registration events. `isInput`, `isIngredient`, `hasMix(source, ingredient)` and
  `mix(ingredient, source)` include general mod-registered brewing recipes. The `mix` arguments are reversed.
- Potions are dynamic holders under `Registries.POTION`. `PotionContents.createItemStack(Item, Holder<Potion>)`
  supplies water and registered potion variants. Dye identity is component-based (`DataComponents.DYE`);
  old `Items.RED_DYE` / `BLUE_DYE` constants do not exist in this target.
- 26.2 has native `DyeRecipe`, `TransmuteRecipe` and `ImbueRecipe` classes. Dye displays use `DyedSlotDemo`;
  tipped-arrow-style Imbue displays use `WithAnyPotion`. Preserve their component semantics rather than
  hardcoding the older EMI special-recipe list. `SmithingTrimRecipe.applyTrim` reads
  `DataComponents.PROVIDES_TRIM_MATERIAL` from the addition and replaces the base's TRIM component.
- `CraftingInput.of(width,height,List<ItemStack>)` trims empty outer rows/columns. Native sample pages must
  use the resulting input width/height and matching `getRemainingItems` indices. `CraftingRecipe.assemble`
  takes the input alone in 26.2. Never mutate original indexed stacks while sampling.
- Anvil repair material checks use `ItemStack.isValidRepairItem`. One material repairs `maxDamage / 4`,
  item combination adds 12%, and survival operations costing 40+ levels are rejected. Grindstone combination
  uses a 5% bonus, strips non-curses and recalculates prior-work cost from retained curses. Browsing uses
  labeled vanilla illustrations; instantiating menus would fire gameplay anvil/grindstone hooks.
- Native strippables use `NeoForgeDataMaps.STRIPPABLES` / `strippedBlock()`. Target-pinned `DataMapHooks`
  methods for previous oxidation/waxing/unwaxing retain the same data-map-plus-vanilla-fallback behavior as
  native interactions. Some are deprecated in this target; replacing them with old static maps would lose
  data-map overrides. They are illustrations, not a general block-tool hook simulator.
- Client commands register on `RegisterClientCommandsEvent` with `CommandSourceStack`. Its client wrapper
  supports `sendSuccess(Supplier<Component>,boolean)` without server-admin access. Recipe/tree UI opens on
  the next client tick, after chat closes. There are no create/delete commands in this batch.


## Fuel and compost information pages

Verified in the local patched 26.2.0.63 source jar and matching NeoForge sources:

- `IItemStackExtension.getBurnTime(@Nullable RecipeType<?>, FuelValues)` calls the item hook and
  `EventHooks.getItemBurnTime`; it rejects negative values. `ClientLevel.fuelValues()` delegates to the
  current connection. Use the stack/type hook, not deprecated `FuelValues.burnDuration`.
- `AbstractFurnaceBlockEntity.getBurnDuration` uses that hook. Blast-furnace and smoker overrides divide
  by two with integer truncation; their standard recipes take 100 ticks versus ordinary furnace 200.
  These are equivalence baselines, not universal recipe durations. Fuel consumption reads the stack's
  `ItemStackTemplate` crafting remainder before shrinking and creates it when the fuel stack empties.
- `ComposterBlock.getValue(ItemStack)` reads `NeoForgeDataMaps.COMPOSTABLES` via `getData`, returning -1
  when absent. `Compostable.chance()` is a float in [0,1]. Native manual use requires a positive value;
  do not generate bone-meal-producing recipes for zero-chance entries.
- Native `ComposterBlock.addItem` guarantees layer one for positive chances; levels 1–6 use the random
  chance. Seven filled layers schedule 20 ticks of maturation before level eight can yield one bone meal.
  For a constant positive chance p, the average input from empty is 1 + 6/p; not a guaranteed budget.
- `TagsUpdatedEvent.ClientPacketReceived` runs after the client rebuilds its FuelValues. It also fires
  for integrated connections. `DataMapsUpdatedEvent` lives in `registries.datamaps`; `getCause()` equals
  `UpdateCause.CLIENT_SYNC` for remote sync, with `getRegistryKey()` selecting ITEM. This cause is not fired
  for in-memory connections; native tag/recipe sync provides their client invalidation. Never mutate client
  caches from the SERVER_RELOAD event's server/reload thread.

Source extracts: `build/reference-sources/net/minecraft/world/level/block/{ComposterBlock.java,entity/*}`,
`client/multiplayer/ClientPacketListener.java`, and NeoForge `common/extensions/IItemStackExtension.java`.
Compilation verifies the patched API; live native hooks and reload order remain gameplay checks.

The workspace reference is `../../VanillaStorage/docs/API-NOTES-26.2.md`. Cite its section titles rather
than copying numbered entries. Findings from NEXI belong here; do not edit a sibling's notebook as part of
this project.

## Bootstrap signatures checked

- `net.minecraft.resources.Identifier.fromNamespaceAndPath(String, String)` returns `Identifier`.
  Checked in `VanillaStorage/build/moddev/artifacts/minecraft-patched-26.2.0.63-sources.jar`.
- `net.neoforged.fml.common.Mod` supports a `value()` mod id and `Dist[] dist()`; the default includes
  client and dedicated server. Multiple entrypoints for one mod are supported. Checked in the cached
  `loader-11.0.16-sources.jar`, `net/neoforged/fml/common/Mod.java`.
- `FMLClientSetupEvent` is a client lifecycle event extending `ParallelDispatchEvent`. Checked in that
  loader source jar. Work that later touches game state must account for its parallel dispatch.
- The existing workspace uses constructor injection of `IEventBus` for client entrypoints. NEXI registers
  its client setup listener there. See the shared notebook's **Misc confirmed** section.

## Build constraints carried from the workspace

See **Build environment gotchas** in the shared notebook:

- Java 25 and Gradle 9.2.1 match the existing projects.
- Keep configuration cache disabled: Minecraft artifact creation has failed to serialize
  `artifactManifestEntries` in this environment.
- Use the workspace's pinned NeoForge version instead of upgrading one mod independently.
- The project path is ASCII, avoiding the documented test-worker classpath problem.

The notebook contains historical statements about which NeoForge builds were resolvable. Those are dated
observations, not a current release index. The reason for using 26.2.0.63 here is workspace consistency.

## Item browser signatures checked

Checked in the cached patched Minecraft 26.2.0.63 sources, extracted under ignored `build/reference-sources`:

- `CreativeModeTabs.allTabs()` returns tabs; `CreativeModeTab.Type.CATEGORY` identifies category tabs.
  `CreativeModeTab.buildContents(ItemDisplayParameters)` rebuilds a tab. Its
  `getSearchTabDisplayItems()` supplies search-visible stacks. `ItemDisplayParameters` accepts enabled
  feature flags, permission boolean and `HolderLookup.Provider`.
- `ItemStackLinkedSet.createTypeAndComponentsSet()` uses `ItemStack.hashItemAndComponents` and
  `isSameItemSameComponents`, preserving distinct component variants while ignoring count.
- `ItemStack.typeHolder().tags()` streams item tags; each `TagKey.location()` returns its identifier.
- `Item.TooltipContext.of(Level, Player)` supplies context to
  `ItemStack.getTooltipLines(TooltipContext, Player, TooltipFlag)`.
- `Screen.extractRenderState(GuiGraphicsExtractor, int, int, float)` draws the browser.
  `GuiGraphicsExtractor.item(ItemStack, int, int)` and
  `setTooltipForNextFrame(Font, ItemStack, int, int)` submit icons and native tooltips.
- `Screen.mouseScrolled(double, double, double, double)` handles paging;
  `EditBox(Font, int, int, int, int, Component)` and `setResponder(Consumer<String>)` handle search.
- Current screen access and opening use `Minecraft.gui.screen()` and `Minecraft.gui.setScreen(Screen)`.

Checked in NeoForge 26.2.0.63's cached source jar:

- `Tags.Items.HIDDEN_FROM_RECIPE_VIEWERS` and `Tags.Blocks.HIDDEN_FROM_RECIPE_VIEWERS` are standard tags.
- `RegisterKeyMappingsEvent.registerCategory(KeyMapping.Category)` registers the browser's controls heading.
  The binding uses `KeyConflictContext.IN_GAME`, and `ClientTickEvent.Post` drains its presses.

## Container sidebar signatures checked

Checked in cached Minecraft/NeoForge 26.2.0.63 sources:

- `ScreenEvent.Init.Post.addListener(GuiEventListener)` calls `Screen.addEventWidget`, which adds renderable,
  narratable and input roles automatically. `ScreenEvent.Render.Background` precedes these native widgets;
  `ScreenEvent.Render.Foreground` follows container contents and precedes the carried item and native tooltip.
- `AbstractContainerScreen.getLeftPos/getTopPos/getImageWidth/getImageHeight` expose native bounds. Active
  `screen.getMenu().slots` expose `slot.x` and `slot.y`; visible `AbstractWidget` bounds use `getX/getWidth`.
- Pre input events expose `getMouseButtonEvent`, `isDoubleClick`, `getKeyEvent`, `getCharacterEvent`, and drag
  deltas. Cancelling a press alone does not suppress a later container release, so sidebar captures both.
- `AbstractContainerScreen.hasClickedOutside(double, double, int, int)` returns `boolean`. Native
  `mouseReleased(MouseButtonEvent)` uses it before completing quick-craft bookkeeping. A head injection
  returns false inside NEXI's visible sidebar; native releases that began elsewhere can then finish normally.
- `AbstractRecipeBookScreen` overrides `hasClickedOutside`, bypassing a mixin that targets only the base
  container method. NEXI targets both implementations. Its narrow, expanded-recipe-book rendering path
  skips native widgets, while NeoForge's foreground event still fires; NEXI renders any skipped controls there.
- `CreativeModeInventoryScreen` overrides the same method and stores a private boolean `hasClickedOutside`
  for its drop handler. Its injection clears that field as well as returning false over the overlay.
- `Button` is abstract. `AbstractButton.extractWidgetRenderState` is final; custom page arrows override
  protected `extractContents(GuiGraphicsExtractor, int, int, float)` and call `extractDefaultSprite`.
  `EditBox.extractWidgetRenderState` is overridable. These hooks also track whether native controls rendered.
- Mixin config uses the shared notebook's **Setting up a Mixin at 26.2** section: `JAVA_25`, client-only list,
  `defaultRequire: 1`, and metadata `[[mixins]]`. ModDevGradle supplies the API without a refmap or processor.
- `EditBox.keyPressed(KeyEvent)` can return false for a printable key that is inserted later by `charTyped`.
  NEXI consumes focused non-Tab key presses to prevent falling through to native inventory shortcuts.

Compilation and game-free tests pass; runtime mixin application and drag behavior need the user's new client test.

## Recipe sync and displays checked

Verified against cached patched Minecraft and NeoForge 26.2.0.63 source:

- ClientLevel.recipeAccess exposes only item-property/stonecutter RecipeAccess, not RecipeManager.
  ClientRecipeBook.getCollections contains unlocked RecipeDisplayEntry records only.
- OnDatapackSyncEvent.sendRecipes(RecipeType<?>...) requests actual server recipe content on join/reload.
  RecipesReceivedEvent.getRecipeMap/getRecipeTypes exposes its snapshot and requested types. Clear registry
  references on ClientPlayerNetworkEvent.LoggingOut. No custom payload is necessary for vanilla-type recipes.
- RecipeMap.values exposes holders; RecipeHolder.value().display() supplies display variants. Native
  placementInfo().ingredients() exposes Ingredient.test(ItemStack), including NeoForge custom predicates.
- Shaped/shapeless crafting, furnace, smithing and stonecutter display records expose ingredients, result and
  station SlotDisplays. SlotDisplayContext.fromLevel(Level) supplies registry/fuel context for resolveForStacks.
  Furnace displays expose duration/experience. AbstractCookingRecipe also supplies AnyFuel for campfires;
  NEXI deliberately omits per-item campfire fuel and does not present XP as an awarded reward there.
- ItemStackTemplate.components returns DataComponentPatch; entrySet contains component types and Optional
  values. Match required patches while allowing unrelated user-added names/damage on plain output items.
- AbstractContainerScreen.removed calls menu.removed(player). Recipe lookup therefore stays over the current
  screen. getHoveredSlot is current API; getSlotUnderMouse is deprecated. MouseHandler.getScaledXPos and
  getScaledYPos(Window) supply key-lookup pointer coordinates. GUI KeyMapping.matches(KeyEvent) is supported.
- Foreground drawing precedes deferred tooltips; ScreenEvent.Render.Post follows screen drawing. Modal
  tooltips use ClientHooks.gatherTooltipComponents and GuiGraphicsExtractor.tooltip with actual stack,
  image, style and native hooks. Suppress native queued tooltips while the modal owns input.

The user confirmed initial recipe lookup works. Detailed reload/input safety and the revised EMI UI need retesting.

## EMI GUI port checked

- GuiGraphicsExtractor.blit has an overload accepting separate destination width/height and source
  width/height before atlas dimensions. This stretches EMI's nine-patch centers without stretching corners.
- NeoForge ClientHooks.extractScreenInternal posts Render.Post even when Render.Pre is canceled. The
  recipe view cancels native visuals, submits its own backdrop/page/sidebar, extracts deferred controls, and
  draws native item tooltips in Post. It does not replace the screen or remove its live container.
- Sidebar layout uses recipe-page bounds while browsing; invisible native widgets/slots do not reserve its
  cells. Search/paging input delegates to existing sidebar handlers, retaining press/release ownership.

## Favorites/history APIs checked

- Patched 26.2 ItemStack exposes CODEC and copyWithCount(int). RegistryAccess.createSerializationContext
  with JsonOps.INSTANCE preserves item/component registry references during encoding and parsing.
- Minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT) identifies the local save directory;
  getCurrentServer().ip supplies multiplayer address. Store hashed identities rather than display names.
- The client entrypoint supports ModContainer injection; registerConfig(ModConfig.Type.CLIENT, spec) and
  ConfigurationScreen::new via IConfigScreenFactory match the existing workspace. EnumValue defines the scope.
- LocalPlayer.sendOverlayMessage(Component) is the 26.2 client notification API; the older
  displayClientMessage(Component,boolean) signature is absent.
- ClientPlayerNetworkEvent.LoggingOut and RecipesReceivedEvent invalidate decoded saved stacks. Raw JSON
  survives unavailable item/component registries; native codec/config and live sidebar behavior need retesting.

## Recipe favorite previews checked

- ClientTooltipComponent requires getWidth(Font), getHeight(Font); image submission uses
  extractImage(Font,int x,int y,int width,int height,GuiGraphicsExtractor). Text extraction is a default method.
  Checked in the project's patched 26.2.0.63 sources jar.
- GuiGraphicsExtractor.tooltip(Font,List<ClientTooltipComponent>,int,int,ClientTooltipPositioner,
  Identifier,ItemStack) measures custom components and calls their extractImage after native text extraction.
  Append the recipe component to gathered item components, retaining existing item images, style and hooks.
- RecipeOverlay's Post pass handles saved-item tooltips in ordinary inventory as well as recipe mode;
  RenderTooltipEvent.Pre suppresses competing native deferred tooltips only for its owned region/modal.
- RecipeMap.byKey(ResourceKey<Recipe<?>>) returns a nullable RecipeHolder. Saved ids end with /displayIndex;
  split at the last slash so nested recipe paths survive. Resolve only requested current synced displays,
  verify the saved output still matches, cache missing ids too, and invalidate on sync/logout/world changes.
- EMI's recipe marker occupies widgets.png UV 16,252 with size 4x4, at itemX+12,itemY. Submit badges after
  item models in a later GUI stratum. Recipe preview uses background UV 27,0, four-pixel inset and two-pixel
  trailing space; width is recipe width+8 and height recipe height+10.

## Crafting fill signatures checked

See shared notebook sections **Networking (unchanged)**, **Item transfer — the single biggest change**,
**PlacementInfo lists one ingredient per slot, not one per distinct ingredient** and **Item count decorations
are unconstrained text**. Checked against this project's patched Minecraft sources and cached NeoForge
26.2.0.63 sources; extracted references stay under ignored build/reference-sources:

- AbstractCraftingMenu exposes getGridWidth/getGridHeight/getInputGridSlots. Exact InventoryMenu and
  CraftingMenu layouts include 36 main-inventory slots plus 4/9 grid slots; identify main slots by container
  identity and Slot.getSlotIndex(), excluding equipment/offhand/result. Slot exposes isActive, mayPickup,
  mayPlace, getMaxStackSize(ItemStack) and set(ItemStack). ItemStack.matches includes count and components.
- PlacementInfo.ingredients and slotsToIngredientIndex preserve duplicate requirements and shaped -1 holes.
  PlaceRecipeHelper.placeRecipe(width,height,recipe,entries,output) maps them to native grid coordinates.
  ShapedRecipe exposes getWidth/getHeight; shapeless uses available grid dimensions.
- CraftingInput.of(width,height,List<ItemStack>) trims empty outside rows/columns. Native CraftingRecipe
  matches(input,level) and assemble(input) validate planned inputs and exact output. RecipeManager.byKey
  returns Optional<RecipeHolder<?>>; getRecipeFor(RecipeType.CRAFTING,input,level) determines native winner.
- ServerPlaceRecipe uses StackedItemContents/Holder<Item>, then Inventory.findSlotMatchingCraftingIngredient.
  This is not a component-aware allocator for arbitrary native Ingredient.test predicates. NEXI therefore
  plans with immutable ItemResource identities and direct native predicates, rather than delegating to the
  recipe-book filler or using client-generated slot-click sequences.
- CraftingMenu.beginPlacingRecipe() and finishPlacingRecipe(ServerLevel,RecipeHolder<CraftingRecipe>) are
  public overrides. The former suppresses intermediate result recomputation; the latter updates native
  result with a hint. InventoryMenu updates from its normal slotsChanged hook. No result is taken by fill.
- RecipeCraftingHolder.setRecipeUsed(ServerPlayer,RecipeHolder<?>) enforces
  player.level().getGameRules().get(GameRules.LIMITED_CRAFTING) plus getRecipeBook().contains(recipe.id()).
  The fill handler checks that gate before mutation too.
- AbstractContainerMenu.getStateId, containerId, getCarried, stillValid and broadcastChanges support stale
  request validation and normal server sync. ServerPlayer.isAlive/isSpectator and resetLastActionTime are
  available; sendSystemMessage(Component,true) supplies action-bar feedback.
- RegisterPayloadHandlersEvent.registrar("1").optional().playToServer defaults to HandlerThread.MAIN.
  ClientPacketListener.hasChannel(CustomPacketPayload.Type<?>) detects negotiated optional support.
  ClientPacketDistributor.sendToServer sends the request; no client inventory prediction is applied.
  Identifier.STREAM_CODEC, ByteBufCodecs.VAR_INT and ItemResource.STREAM_CODEC accept RegistryFriendlyByteBuf.

The channel supports quantity fills for exact vanilla static shaped/shapeless recipe classes and
menus. Other handlers/actions, public integration contracts and native multiplayer verification remain open.

Saved pin quantity update: compiled MouseButtonEvent.hasShiftDown/hasControlDown exposes event modifiers.
NEXI fill protocol 2 adds requestedSets, restricted server-side to 0 (existing button behavior), 1 (exact set),
or 64 (maximum up to stack/material limits). Allocation treats counts/sets as whole variant-specific batches.
VStorage RecipeTransferPayload.maxTransfer already supports maximum transfer; no native protocol changed.

## Native furnace transfer checked

Checked cached patched 26.2.0.63 AbstractFurnaceMenu, FurnaceMenu, BlastFurnaceMenu, SmokerMenu,
FurnaceFuelSlot, SingleItemRecipe, AbstractCookingRecipe and furnace block-entity sources. See shared notebook
sections **Workstation recipe inputs and physical furnace execution** and **Backpack JEI transfer and furnace
smelting XP banking** for related execution, slot and native XP behavior.

- AbstractFurnaceMenu constants: INGREDIENT_SLOT=0, FUEL_SLOT=1, RESULT_SLOT=2. getResultSlot(), getSlot(int),
  getRecipeBookType(), isLit(), getBurnProgress() and getLitProgress() are public. Only slot 0 participates
  in NEXI plans; fuel/result slots are absent as both sources and destinations. Exact classes select types.
- canSmelt/isFuel are protected. FurnaceFuelSlot.mayPlace accepts native fuel or an empty bucket, with the
  latter limited to one. Therefore mayPlace alone is not evidence of a burnable fuel. Native burn handling
  uses ItemStack.getBurnTime(recipeType,level.fuelValues()), retaining NeoForge recipe-specific overrides;
  NEXI deliberately does not choose or transfer fuel.
- BlastFurnaceBlockEntity and SmokerBlockEntity override getBurnDuration to divide that result by two.
  Their faster cooking time does not double the items smelted per ordinary fuel item.
- AbstractCookingRecipe.input(), cookingTime(), getType(), matches(SingleRecipeInput,Level) and
  assemble(SingleRecipeInput) expose native predicates, duration and output. SingleRecipeInput(ItemStack)
  accepts the proposed input. RecipeManager.getRecipeFor(cooking.getType(),input,level) finds actual winner.
- AbstractFurnaceBlockEntity.canBurn checks exact result components/count/capacity; filling leaves that slot
  untouched and rejects an incompatible/full result. consumeFuel handles crafting remainders natively;
  burn handles wet sponge plus a fuel-slot bucket. NEXI does not consume fuel or grant cooking XP.
- Private menu ContainerData contains remaining lit duration/progress. Public access exposes only a flag
  and ratios. NEXI input planning ignores fuel and remaining heat entirely: fuel is exclusively user-managed.
- Native furnace cooking does not use RecipeCraftingHolder's limited_crafting gate. The shared server
  dispatcher now applies that gate only to CraftingRecipe, while retaining validity/stale-state/slot checks
  and exact native winner/output checks for both crafting and cooking.

Only ordinary native static SmeltingRecipe/BlastingRecipe/SmokingRecipe and their exact menus opt in.
Campfire and custom menu/recipe subclasses remain pending. Embedded VStorage native cooking pages use
the same input-only planner with explicit host sources and virtual network stock.

## Missing ingredient overlays

RecipeView display indices map through native PlacementInfo.slotsToIngredientIndex when available, retaining
shaped -1 holes and per-input Ingredient.test component semantics. Limited recipe-book displays fall back
to resolved display predicates. Joint game-free count allocation yields missing display indices, independent
of cycling examples. Known native input slots and unlocked main inventory are available; result/cursor/
unrelated container stock are not. VStorage overlay and fill share its deduplicated permitted local slots
plus online network entries. Invalid custom predicates suppress only that recipe's availability overlay.

GuiGraphicsExtractor.fill in a later stratum keeps translucent red tint above retained item models, matching
the existing recipe badge ordering. RecipeRenderer applies it to page slots only while hovering +;
hovered pinned previews also show shortages. Fuel is neither a requirement nor an input source.
No full-batch heat claim, input action or server packet is produced by rendering. World-sensitive stock and
predicates are read afresh rather than retained in an availability cache.

## VStorage optional integration checked

See shared notebook sections **Backpack JEI transfer and furnace smelting XP banking**, **Which container
clicks ask Slot.mayPickup**, and **Embedded native screens can overwrite TrashSlot's global GUI state**.
Verified local VStorage source/binary; built and installed profile jars have matching SHA-256:
`76e9e09e035184614cf60cd1c7e7637d3197d5d1c6be0d3717635b536a64a03c`.

- TerminalScreen exposes hoveredCell, sideTabOverflowAreas and AutocraftTarget. TerminalMenu exposes
  isCraftInputSlot and entries. NetworkItemEntry count minus offline is online stock.
- StorageScreenBase.getUpgradeSettingsControl().children() contains open BackpackTerminalTab. Its
  terminalOpen, hoveredCell, getX/getY/getWidth/getHeight and children expose virtual pane geometry.
  Core widgets are WidgetBase rather than AbstractWidget. Its virtual cells have no native slots.
- StorageContainerMenuBase.getUpgradeContainers contains open BackpackTerminalContainer; getRecipeSlots
  supplies nine inputs. BackpackRecipeTransfer.sources is the authenticated local source view;
  BackpackStripView.connected/entries supplies network stock. Native pickup gates are respected in previews.
- RecipeTransferPayload(int,List<ItemResource>,boolean,String) sends physical top-left 3x3 inputs and recipe
  id. VStorage negotiates its TYPE and validates current host/container, routing to TerminalMenu.handle or
  SophisticatedSupport.handleRecipeTransfer. NEXI copies no server movement code and needs no JEI classes.
- AutocraftTarget.autocraftActive/requestAutocraft selects native output/recipe preview in Craft mode;
  selecting preview does not start a job. Native VStorage owns rollback/displaced-material policy.
- Cached patched Gui.setScreen assigns current screen before Screen.init; Init.Post can require current
  screen identity. Embedded Tool Link also calls init and must not replace parent global sidebar state.
- Optional client integrations use vstorage/sophisticatedcore ModList gates. Local VStorage/Core API jars
  are compile-only and never bundled. Override Core jar with `-PnexiSophisticatedApiJar=<jar>` when checking
  a specific installed version. This private adapter is not a public plugin API or JEI binary bridge.

## VStorage embedded cooking transfer checked

Verified against the same local/installed VStorage jar and source (shared notebook sections **Workstation
recipe inputs and physical furnace execution** and **Backpack JEI transfer and furnace smelting XP banking**).

- TerminalMenu.inlineStation()/inlineStationPos() expose the selected native child without replacing the
  active host. SophisticatedSupport.workstationMenu(Player,int) publicly resolves the corresponding
  backpack delegate on either side; no private class casts or reflection are needed.
- StationSession.of(ServerPlayer) supplies server-owned station/link/terminal positions, network dimension,
  wireless flag/link. Resolve that dimension first, verify host/delegate validity, StationLinks.resolve and
  WirelessReach.resolve. Compare current station block entity with native input slot container so a
  replaced block cannot be written through an old menu between VStorage's periodic validity checks.
- NetworkGraphData.index().aggregate(data.wiring().linksIn(network)) is candidate stock, not permission to
  extract. NetworkRouter.extract(...,false,true) simulates current online/filter/mode availability. Only
  matching cooking ingredient resources enter the planner; explicit virtual sources have zero return capacity.
- Plans write permitted host source slots and child input only. NetworkRouter.extract(...,false,false)
  borrows only planned deficits before snapshot recheck/commit. Failed borrowing returns owned quantities
  with NetworkRouter.insert(...,false,false), disabling void sinks; refused remainders stay owned via native
  inventory/drop fallback. No client click sequence, menu swapping, result take or fuel write is involved.
- Child.broadcastChanges plus delegate/host broadcasts use VStorage's existing inline synchronizer and XP
  session. The new optional NEXI FillStationRecipePayload nests existing quantity/output/host guards and
  selected station position; standard VStorage 3x3 filling retains its native RecipeTransferPayload.
- Network-first displaced-input return is deferred to VanillaStorage Cellar task `8a48de93`, per user request.
  No sibling source or runtime jar is changed by this bridge. Native runtime/classloading tests remain pending.

## Embedded hover, native recipe selection and smithing checked

- VStorage TerminalScreen and package-private BackpackWorkstationPage both implement private
  inlineSlotAt(double,double), inlineScreen and drawnInlineMenu. Reusing their hit test preserves actual
  native scaling, scroll offset, clipping and non-inventory slot filtering. NEXI caches reflective class
  metadata only, compares drawnInlineMenu to the current selected child and reads the authoritative slot.
  BackpackTerminalTab.stationPage supplies its page; ModList gates preserve optional classloading.
- BackpackTerminalTab.isSearchFocused() is package-private and reads its SearchBox wrapper, whose EditBox
  is not a child in the vanilla focus chain. Explicitly check it alongside native/NEXI EditBoxes before
  R/U/A dispatch. Embedded anvil focus is read from its actual inlineScreen. No focus/mouse mutation is
  performed by the hover bridge; changed private APIs degrade to unavailable hover with one metadata log.
- StonecutterMenu has INPUT_SLOT=0, RESULT_SLOT=1, getVisibleRecipes(), getSelectedRecipeIndex(),
  clickMenuButton(Player,int), container and native slotsChanged. SelectableRecipe.SingleInputSet.entries
  carries Optional<RecipeHolder>; its client codec deliberately omits recipe identities. Server resolves
  stable id in its current filtered list; client/global button indexes are not a recipe identity.
- Stonecutter slotsChanged rebuilds choices only on item-type changes. Same-item component changes must
  validate current entry predicates too. Native clickMenuButton reselects/recomputes the result preview;
  it never takes it. Its invalid button ids do not reset selection, so rollback temporarily clears/restores
  menu-owned input to invoke vanilla's reset before reselecting the previous index.
- SmithingMenu constants are TEMPLATE_SLOT=0, BASE_SLOT=1, ADDITIONAL_SLOT=2, RESULT_SLOT=3. Its public
  createResult() uses the native smithing recipe winner and derived preview; normal result onTake consumes
  each occupied input and awards native hooks. SmithingRecipeInput takes template/base/addition stacks.
- Exact native SmithingTransformRecipe.assemble copies base components through TransmuteRecipe. Exact
  SmithingTrimRecipe.assemble reads base components plus addition PROVIDES_TRIM_MATERIAL; its pattern is
  recipe-owned, and same trim returns empty. Filter base by exact assembled output before allocation;
  trim addition must provide expected material. Use an actual eligible material example when evaluating
  base candidates. Optional native template/addition map to empty physical positions, not shifted inputs.
- Internal WorkstationHandler unifies preparation, native winner checks, station validity, selection and
  rollback. WorkstationInputs shares pure allocation with zero-capacity virtual return destinations. Fuel
  and result never enter physical plans. A failed native preview restores physical snapshots before the
  caller returns its network loan. This does not create a stable external plugin API.

Current implementation is installed in the test profile after the user ended the deployment hold. Native rendering, optional
classloading, multiplayer item movement and result-taking behavior still require the PENDING-TESTS checks.

## Structured ingredients, abundance and lookup follow-up

- Native Ingredient.display preserves HolderSet tag identity as SlotDisplay.TagSlotDisplay and explicit
  lists as Composite. displayForSingleItem wraps declared item remainders in WithRemainder. Keep this tree
  beside resolved examples; native Ingredient.test still decides matching rather than the tooltip label.
- SlotDisplay.resolve(ContextMap,DisplayContentsFactory<T>) supports ForStacks<T>.forStack(ItemStack) and
  ForRemainders<T>.addRemainder(T,List<T>). The default ItemStackContentsFactory implements only ForStacks,
  so resolveForStacks loses return metadata. A paired factory retains each alternative's declared returns
  without mixing bucket/container outputs belonging to different alternatives. No gameplay remainder is
  consumed or synthesized by this display adapter.
- Ingredient input tooltip context is appended before ClientHooks.gatherTooltipComponents; existing native
  images, tooltip style and hook dispatch remain. Render only bounded tag/return text and the currently
  displayed alternative's returns. Metadata is snapshot-local and is cleared by existing world/sync rules.
- NEXI's GUI All recipes key starts at GLFW_KEY_UNKNOWN, avoiding a new default key collision. Browser
  button, category heading and right-clicked tabs reuse the current modal owner and bounded history;
  empty catalog selections never enter persisted MRU. Uses includes workstation relations as EMI does,
  while station stacks remain outside ingredient budgets.
- Most-stocked tag/list choice ranks aggregated exact resources before whole-batch allocation. Retain
  actual eligible network counts for ranking even above 64; simulate native router permissions before
  planning and borrow only the chosen input deficit. Stable ties and residual matching preserve narrow
  exact-component requirements. The existing ordinary valid-grid path retains its original stacks.

Checked pinned EMI api/EmiApi.displayUses and RecipeScreen category header as behavior references, plus
cached 26.2 SlotDisplay, DisplayContentsFactory and Ingredient source for native contracts.

## Read-only recipe trees

- Cached SingleItemRecipe source confirms AbstractCookingRecipe extends it. Both use SingleRecipeInput,
  native matches and assemble; static outputs can be checked with ItemStack.matches including count and
  components. Native shaped grids use their own width/height and placement holes; shapeless inputs pad to
  3x3. Exact built-in classes are allowed; custom subclasses/dynamic assembly are explicitly unsupported.
- ItemStack.getCraftingRemainder() compiles as nullable ItemStackTemplate, not ItemStack. Check for null,
  not isEmpty. Declared paired display returns are also rejected by the initial consumption-only planner.
  Cached Item source likewise exposes nullable template remainders. Reusable inputs are not costed as
  consumed materials while their native remainder semantics are unimplemented.
- GuiGraphicsExtractor.pose() is a Matrix3x2fStack with pushMatrix/translate/scale/popMatrix. Enable the
  screen-space scissor before applying the tree camera; invert that exact camera for hit testing. Retained
  item tint needs a later stratum. Restore pose/scissor in finally before drawing either sidebar/tooltips.
- RecipeOverlay history owns modal-local tree state as well as Lookup, with explicit logout cleanup via
  ClientPlayerNetworkEvent.LoggingOut. Native sync revision changes rebuild route indices and recalculate;
  selected stable display ids are checked rather than retaining their previous positional index.

EMI widget/RecipeTreeButtonWidget uses buttons atlas U=36, V=0/12; BoMScreen supplies tree controls and
fold/pan/zoom behavior references. MaterialPlan, TreeBranches and TreeViewport are game-free NEXI code.

## Automatic VStorage page selection

Verified local VStorage source for TerminalMenu.hasWorkArea/stations/applyStations, StationActionPayload,
StationEntry, BackpackWorkstationMenu, native transfer handlers and StationInlineSyncPayload:

- StationActionPayload LIST returns current server-derived loaded/linked station rows; OPEN revalidates
  adoption/network and creates the native child using the existing inline synchronizer. CRAFTING closes
  that child while retaining the host. SophisticatedSupport.workstationMenu publicly resolves the same
  delegate for an open backpack terminal. No new reflection or sibling changes are needed.
- TerminalMenu.applyStations replaces the client list snapshot. Auto-fill requests LIST on a real click
  and waits for a replacement snapshot; it never queries/scans/selects pages from preview rendering.
  StationEntry carries link/station positions, item icon and loaded/linked flags. Keep a correct current
  page; otherwise select exact supported station item in stable link-position order. Native OPEN remains
  authoritative, so stale rows never authorize a fill themselves.
- A native switch may send an empty inline snapshot before the new page, separately from host inventory
  state. StationHandoff accepts that transition, requires matching target/type and waits a full client tick
  before re-resolving the exact bookmark output and original quantity against current host state. Existing
  NEXI fill payload/session guards still own all physical/network moves. There are no predicted slot writes.
- Pending state is screen-local navigation, canceled on newer fill, screen/menu/delegate/world change,
  cursor pickup, lookup/reload, unexpected selected page or six-second timeout. Logout/close clear it even
  without another tick. Client-only registration stays behind the VStorage mod gate; no Core types enter
  the new navigation class. Crafting recipes select CRAFTING before existing physical/planner dispatch.
- Station availability only includes a selected matching child's inputs plus authenticated local sources
  and online network stock. A different furnace's input remains in its block, and the hidden crafting grid
  is not a station-fill source. Fuel and result are absent from those plans as before.

Seven game-free selection/handshake tests pass. Native asynchronous replies, optional classloading,
multiplayer and item movement still require the dedicated PENDING-TESTS rows.

## Native direct crafting and returned-item capacity

Verified against cached patched 26.2 sources: AbstractContainerMenu, AbstractCraftingMenu, CraftingMenu,
InventoryMenu, ResultSlot, Inventory, CraftingInput, CraftingRecipe, KeyMapping and InputConstants. This
extends the shared notebook's **Workstation recipe inputs and physical furnace execution** and
**Inventory Essentials shift-drag quick-move path**; no sibling source was changed.

- `AbstractCraftingMenu.getResultSlot()` is public. `menu.clicked(slot.index, 0, ContainerInput.PICKUP,
  player)` takes a cursor result through native hooks. `menu.quickMoveStack(player, slot.index)` executes
  one inventory result take. `clicked(..., QUICK_MOVE, ...)` loops internally while the result has the same
  item; it cannot enforce exact recipe identity or whole-output capacity between crafts, so is not used.
- Native player/table `quickMoveStack` inserts output into main inventory in reverse menu-slot order
  before `ResultSlot.onTake` consumes ingredients. It merges matching stacks, then tries only the first
  accepting empty slot, and drops leftover output on a partial move. Capacity must fit the complete output
  before consuming any input and must reproduce the first-empty-slot restriction.
- `CraftingInput.ofPositioned(width,height,items)` trims empty rows/columns and retains `left/top`.
  `CraftingRecipe.getRemainingItems(input)` returns entries for that cropped input; remap into physical
  coordinates. ResultSlot removes one from each occupied cell, returns into an emptied cell, merges equal
  exact components there, or calls Inventory.add for a conflicting return. Preflight includes all returns
  jointly after output insertion. Remainders stay native; predictions never grant output or consume input.
- `Inventory.add` tries selected stack, matching offhand, other matching main stacks, then empty main slots;
  damaged returns take a distinct empty-slot path. Current preflight conservatively reserves main slots
  only and refuses damaged returned tools/outputs. Inventory.getSelectedSlot() supplies return preference.
- `CraftingMenu.beginPlacingRecipe/finishPlacingRecipe` suspend intermediate grid recomputation and restore
  an exact recipe hint. InventoryMenu updates as slots change. Recheck native result before taking it;
  restore a rejected fill only before result-taking. Never roll back snapshots after native hooks may
  already have granted outputs or consumed inputs.
- `KeyMapping.matchesMouse(MouseButtonEvent)` includes current conflict/modifier context.
  `InputConstants.isKeyDown(Window,int)` supplies Alt hover state; event modifiers decide actual actions.
  Four optional unbound GUI mappings own keyboard repeats and mouse releases. Alt gestures have a live
  client config switch. Separate optional craft payload version 1 leaves fill payload version 2 intact.

171 game-free tests pass. Native result hooks, optional capability negotiation, rendering and multiplayer
conservation remain gameplay checks rather than claims from the pure planner tests.

## Persistent recipe defaults and exact-output resolution

Uses the already verified ItemStack.CODEC/active registry serialization context, ItemResource.of exact
component identity, RecipesReceivedEvent and ClientPlayerNetworkEvent.LoggingOut contracts above, plus
the shared notebook's **Focused filter keys cannot fall through to container shortcuts** input rule.

- Defaults use the active SavedItems scope filename in a separate recipe-defaults subfolder. Count is
  normalized to one. Raw output JSON and stable view ids survive unavailable mod items/recipes; only
  decoded ItemResource indexes are discarded on sync/logout. No ItemStack/registry index is persisted.
- Native codec-created JSON numeric wrappers and Gson 2.14 parser-created wrappers compared equal in
  round-trip tests but had different hashes. Raw defaults therefore use bounded structural comparisons,
  not JsonElement hash keys; frequent client lookups use decoded ItemResources. Round-trip upsert and
  removal are regression-tested. Minecraft resolves Gson 2.14.0; tests now use that same version.
- File parsing validates the complete replacement before changing memory. Bad/future/duplicate/oversized
  files remain untouched/read-only. AtomicFile preserves the prior file on write failure; choices remain
  in memory and the failure message is not overwritten by a success message.
- Route precedence is session raw override, explicit/session recipe choice, saved exact-output default,
  then ordinary first route. Missing chosen ids yield unresolved costs; clearing a saved default does not
  erase explicit session choices. Explicit recipe tree buttons keep their root; the generic item tree
  shortcut permits a saved root default. Recipe sync revalidates routes; Back/Forward retains the tree.
- EMI default widget uses buttons atlas U48 with selected V36/48, idle V0/12 and disabled V24. Its bounds
  join tree/fill/navigation exclusions so controls near the page edge cannot compete with sidebars.
  Optional default keyboard/mouse mapping owns press/release and repeat/focus behavior; tree node
  Shift+middle toggles saved preference, Shift+right clears. All actions are client-local preferences.

181 tests pass; recipe defaults are installed with matching local/installed hashes after the shutdown guards passed.
Native codec reload, preference controls/rendering, restart and scope switching remain live checks.

## Shared search formatting, focus and read-only matching highlights

Verified cached 26.2 EditBox, FormattedCharSequence, KeyEvent, Screen, InputConstants and existing
ScreenEvent APIs. Extends the shared notebook's **Focused filter keys cannot fall through to container
shortcuts** and **Item count decorations are unconstrained text** rendering/input contracts.

- `EditBox.addFormatter(TextFormatter)` accepts `(String text, int offset) -> FormattedCharSequence`.
  The substring offset is the absolute query index, including scroll and cursor split; return styled
  codepoints with indices relative to that substring. Preserve UTF-16/codepoint lengths when coloring.
  `extractWidgetRenderState(GuiGraphicsExtractor,int,int,float)` adds field/error border after native text.
- `EditBox.mouseClicked(MouseButtonEvent,boolean doubleClick)` can own right-clear/double-left highlight
  gestures; other clicks retain native selection/caret behavior. `KeyEvent.key()` and native modifier
  methods are current signatures. Native EditBox handles Up/Down poorly for query history, so shared
  SearchBox intercepts those only while focused, preserving an uncommitted draft.
- Register shared search ScreenEvent handlers before RecipeOverlay at HIGHEST priority. Focused key
  presses and characters remain consumed even when EditBox returns false for printable key presses.
  Enter/Escape/Tab first blur search; a held press cannot then fall through to close/navigation. Optional
  focus/clear keys start unbound and support `KeyMapping.matchesMouse`; matching clicks own releases via
  RecipeOverlay.capture. Suppress the character/repeats belonging to focus/clear shortcuts themselves.
- SearchSession/SearchHistory retain only detached strings/settings/query syntax, never a catalog,
  screen/menu, slot or ItemStack. A changed revision synchronizes the active native widget and filters its
  current screen-owned catalog. Field option changes apply live; optional saved-list filtering preserves
  raw saved entries and keeps a short saved scan from clearing the index's work-limit warning.
- Matching tint reads currently active visible native slots. It derives exact stack documents on the
  client thread and draws gold/dim overlays in a later stratum, excluding optional workspace panes and
  recipe modal rendering. Empty/error queries skip tint. It never clicks a slot, sends packets or owns
  stock. No native tooltip/registry cache survives the frame; virtual-network-cell tint remains unsupported.
- Current runtime is Java 25. Regex Pattern receives a charging CharSequence, not raw String: 16,384 input
  operations per field and 4,000,000 per catalog, 128 pattern/1,024 field characters. A syntax guard also
  rejects nested/zero-width quantifiers, empty group branches, >256 counted repeats, depth >16, references,
  lookarounds/inline flags and quoted blocks before compilation. This covers zero-width work which would
  otherwise bypass charAt budgets. Exhaustion discards the whole source result with REGEX_LIMIT; negation
  never inverts a failed scan into a match. No background worker receives registry/tooltip callbacks.

207 tests pass, including 26 new search regressions. Combined batch is installed with verified matching
hashes. Runtime GUI formatting/focus, tints, scales and optional host behavior still need one live test pass.

## Wrapped hints and inventory-relative tree progress

Verified cached 26.2 Font, GuiGraphicsExtractor and ClientTooltipComponent sources; stock reuses the
existing **Missing ingredient overlays** contracts rather than introducing new slots.

- `GuiGraphicsExtractor.setTooltipForNextFrame(Component,int,int)` delegates with
  `List.of(component.getVisualOrderText())`: it does not word-wrap or split explicit newlines. Long search
  help therefore spanned the viewport. `Font.split(FormattedText,int)` returns
  `List<FormattedCharSequence>`; the list overload `setTooltipForNextFrame(List<FormattedCharSequence>,int,int)`
  preserves wrapped lines. `graphics.guiWidth()` supplies current GUI width. TooltipLines caps hints at
  min(280, viewport minus 24), floored at one pixel.
- Modal tooltips use an explicit pass because the native tooltip event is cancelled while recipes/tree
  cover the live menu. That path must also split hints. `ClientTooltipComponent.create(FormattedCharSequence)`
  converts each line for the existing `GuiGraphicsExtractor.tooltip(...)` call. Splitting only SearchBox's
  deferred tooltip leaves recipe/tree help broken.
- RecipeTreeModel now holds separate immutable full/progress plans. Poll eligible read-only stock at
  250 ms or immediately on screen identity change; retain only a weak screen reference. Progress never
  reselects ingredient variants as stock changes. Explicit Refresh/default/sync edits rebuild full routes.
- InventoryMaterialPlan processes the existing parent-before-input order, reducing demand with exact
  owned resources once before propagating remaining batches. Shared demands aggregate before rounding;
  zero remaining demand propagates no inputs. Owned unsupported/cyclic intermediates may satisfy a branch;
  unresolved missing amounts stay separate. Overflow refuses numeric progress instead of saturating.
- CraftingPlan owns one explicit session-only model, revalidates on native recipe/default revisions and
  clears on completion/logout/level replacement. SavedSidebar appends detached synthetic Display entries
  after saved favorites; no synthetic entry enters ItemJournal without explicit A. A uses add-only behavior
  for synthetic rows so an existing saved equivalent cannot be toggled off accidentally. Header right-click
  clears only the temporary plan and uses existing captured press/release ownership.
- Synthetic readiness counts direct exact inputs for whole outstanding batches, independently per recipe.
  It is not a shared reservation or server permission claim. Actual fill/craft still uses native current
  validation. Stock failure yields unknown readiness, never a false available state. Fuel remains excluded.

226 tests pass, including 19 new progress/plan-entry regressions and 1,000 randomized shared-graph checks.
Guarded deployment succeeded; installed/local hashes match. The user's search success report excludes
the fixed tooltip; tooltip visuals, live progress and optional-host behavior remain one combined live pass.

## Complete supported-item tree costs, native alternatives and bounded Craftables

Verified cached 26.2 CraftingRecipe, CraftingInput, ItemStack, SmithingRecipe/Input,
SmithingTransformRecipe/SmithingTrimRecipe and CampfireCookingRecipe sources. Extends this repo's
**Missing ingredient overlays** and **Wrapped hints and inventory-relative tree progress** contracts.

- `CraftingRecipe.getRemainingItems(CraftingInput)` returns `NonNullList<ItemStack>`. The default calls
  each input's `getCraftingRemainder()` and creates its `ItemStackTemplate` via `create()`. Use native
  remainders after matches/assembly, with the same untrimmed width/height/slot positions; validate list
  size and repeatability. Never flatten a display's alternate returns into actual per-slot costs.
- `CraftingInput.width()/height()/size()/getItem(int)` support detached probes. `ItemStack.isDamageableItem()`,
  `getDamageValue()`, `setDamageValue(int)`, `getMaxDamage()` are current signatures. Only copied stacks
  are modified. NativeToolCost proves each remaining linear-wear transition (up to 1,024), unchanged
  output and repeatable remainders through breakage before extrapolating replacement counts. Otherwise
  the exact chosen input and its returned stack stay gross per-batch quantities; no damage curve is guessed.
- `SmithingRecipe.matches(SmithingRecipeInput,Level)` validates optional template/addition and required
  base; `SmithingRecipeInput(template,base,addition)` keeps three positions. Native transform placement
  uses `PlacementInfo.createFromOptionals(...)`. Keep holes, then call native assemble and exact output
  matching. Transform inherits base components, trim derives material; use bounded joint alternatives
  rather than the first independent display example. Campfire uses the native single-input path, no fuel.
- VariantChoice enumerates stable stock/display choices with a 512-assembly cap. Fixed per-slot user
  choices are singleton lists. No native match/output proof means unresolved, not a fabricated route.
  In-tree choices preserve exact output+recipe+slot keys and survive Back/Forward. Reload validates old
  choices again; removed ids/invalid variants remain explicit. Preview cache keys include exact output,
  have an eight-root bound and clear on recipe sync/close/logout; subtree summaries reuse current choices.
  Pinned output counts match item and components, not item type alone. RecipeTooltipComponent also fixes
  a pin/tree's exact output while ingredient examples may cycle; otherwise one trim/potion variant could
  show a different output or another variant's quantity and cost after the wall-clock display tick.
- RecipeEffects defines exact native returns, reusable reserves, linear tool consumption and declared
  input/output probabilities. CostFraction uses reduced nonnegative rationals with a 256-bit bound.
  MaterialDemand merges shared consuming/reserved/tool-life demand before rounding, reserves all
  simultaneous tool slots, and allows the final breaking use when wear does not divide durability.
  Equal lifetimes share a cohort; mixed lifetimes retain conservative cohorts. Arithmetic overflow
  refuses complete numeric summaries, including durability/returned totals, before rendering.
- Chance metadata is internal `RecipeView.costEffects`, not a public plugin API or guessed probability
  from display examples. Native vanilla adapters provide deterministic effects. Rounded estimated
  budgets preserve starting input slots and carry ≈/no-guarantee feedback into trees/previews/synthetic
  pins. Uncertain production creates no guaranteed surplus. Normalized per-batch/per-target-item rows
  use exact fractions of rounded totals, and do not imply partial physical item stacks.
- Native returned stacks stay separate from upfront input requirements: a future return cannot fund a
  recipe before it runs. Tree summaries also separate reusable reserves and declared tool wear. ≡ or
  Ctrl+left selects routes/raw/slot variants, > previews/opens an exact recipe, Escape closes choices
  first and existing history keeps the live container. Reset fits visible nodes within existing zoom bounds.
- Craftables uses existing read-only `RecipeFiller.status` / optional workspace previews for each exact
  synced output. Scan does not invoke returned actions, request a station list or select a page. Current
  eligible stock/menu state polls at 500 ms; twelve candidates / two ms per slice and an eight-ms repeated
  access guard bound work between callbacks. One native callback cannot be interrupted. A changed source
  drops stale rows; unchanged-state rescans publish atomically. IncrementalFilter isolates a failed custom
  predicate to one candidate. Native execution independently revalidates permissions/stock as before.
- The third left source always uses shared search. Sources/decoded views clear on close, recipe revision
  and logout; none enter persistent journals automatically. No native slots, cursor, result or fuel move
  during tree/cost/Craftables rendering. No server protocol or sibling project changes were needed.

257 tests pass, including 31 new regressions and 2,000 additional randomized reserve/return cases.
The user confirmed the previous guided tooltip/progress/pin flows. This completion batch is installed
after their explicit request and shutdown cooldown, with matching hashes. Native rendering/tool callbacks/optional-host
sync and the consolidated gameplay matrix in PENDING-TESTS.md are unrun for the new batch.

## Completed craft observation and favorite gestures

Verified against the cached 26.2 merged sources and NeoForge 26.2.0.63 sources. Related shared sections:
"Recipe sync" and "Retained-mode GUI rendering"; these notes remain in NEXI only.

- PlayerEvent.ItemCraftedEvent exposes getCrafting(): ItemStack and getInventory(): Container.
  ResultSlot.checkTakeAchievements fires this server event with the actual crafted stack before calling
  RecipeCraftingHolder.awardUsedRecipes(player, craftSlots.getItems()), which then clears the recipe holder.
  AbstractCraftingMenu.getInputGridSlots(): List<Slot> and getResultSlot(): Slot expose the matching input
  and result containers. Slot.container is public. RecipeCraftingHolder.getRecipeUsed(): nullable
  RecipeHolder<?> retains the selected recipe at this point. Re-querying recipes can select another match.
- CraftingContainer.asPositionedCraftInput().input() supplies trimmed native CraftingInput. It is not
  needed to guess a craft's recipe when the actual result container already exposes its selected holder.
- PlayerEvent.ItemSmeltedEvent.getSmelting(): ItemStack and getAmountRemoved(): int report result pickup.
  FurnaceResultSlot.checkTakeAchievements awards recipes/XP before firing this event; the furnace's used
  recipe data has already been cleared. NEXI keeps item-only context instead of guessing a recipe by output.
- ServerPlayer.triggerRecipeCrafted(RecipeHolder<?>, List<ItemStack>): void triggers the native criterion.
  RecipeCraftingHolder.awardUsedRecipes invokes it during result taking. StonecutterMenu's result slot and
  SmithingMenu.onTake call awardUsedRecipes before shrinking inputs. Their lists are one stonecutter input
  and three ordered smithing inputs. Exact vanilla StonecutterRecipe/SmithingTransformRecipe/SmithingTrimRecipe
  support matches(input, Level) and assemble(input); SingleRecipeInput and SmithingRecipeInput construct
  those native inputs. NEXI's separate common history mixin observes this hook, limited to exact native
  menu/recipe classes; unknown station result behavior needs another adapter.
- PayloadRegistrar.playToClient(Type<T>, StreamCodec<? super RegistryFriendlyByteBuf,T>) registers a
  clientbound codec without linking a client handler. The client-only RegisterClientPayloadHandlersEvent
  is in net.neoforged.neoforge.client.network.event and register(Type<T>, IPayloadHandler<T>) dispatches
  on the main thread. Optional version-one history capability is independent of fill/craft capabilities.
- PacketDistributor.sendToPlayer(ServerPlayer, CustomPacketPayload, CustomPacketPayload...) sends completed
  history only to players whose connection.hasChannel(historyType) succeeds. IPayloadContext.connection()
  exposes Connection; compare it and context.player() with current client connection/player to reject stale
  callbacks after disconnect. Payload fields use ItemResource.STREAM_CODEC and ByteBufCodecs.STRING_UTF8.
- ScreenEvent.MouseButtonReleased exposes getMouseButtonEvent() with x()/y(); MouseDragged exposes
  getMouseX()/getMouseY()/getMouseButton(). A five-GUI-pixel threshold distinguishes click from ghost drag.
  FavoriteDrag owns the release at the highest recipe event layer, including after Escape invalidation;
  it does not call container handlers, mutate cursor/slots or send inventory actions. Resize/reload/menu/
  level/scope changes invalidate pending gestures. Exact serialized identities anchor insertion through
  filtered/unresolved rows, keeping item-only and recipe pins distinct.
- SavedLibraryData extends existing version-one files with optional crafted and sidebarSource fields.
  Strict integer version/source checks reject unsupported data without rewriting it. Three journals retain
  raw unknown stack codecs; completed history uses separate bounded MRU order. Bulk craft writes coalesce
  at 250 ms and flush on logout, so unflushed recent entries can be lost on forced process exit.

275 game-free tests pass. Live event/mixin execution, native codec/component behavior, rendered ghost
position and remote-server compatibility remain pending in PENDING-TESTS.md.

## Full port continuation: typed rendering, controls and native mechanics (2026-10-19)

Verified with the pinned merged NeoForm sources and NeoForge 26.2.0.63 sources. The shared notebook's
**retained-mode GUI rendering**, **recipe inputs/display changes** and **client-only classloading** guidance
remains applicable; no sibling notebook was edited.

- Fluid rendering now comes from `Minecraft.getModelManager().getFluidStateModelSet().get(defaultFluidState)`.
  The model's `stillMaterial().sprite()` and `fluidTintSource().colorAsStack(FluidStack)` feed the native
  `GuiGraphicsExtractor.blitSprite(RenderPipeline, TextureAtlasSprite, x, y, width, height, color)` overload.
  Current `IClientFluidTypeExtensions` does not expose the older still-texture/tint API. `FluidStack.CODEC`
  is registry-aware; normalize FlowingFluid to its source and preserve native component data.
- `Screenshot.takeScreenshot(RenderTarget, Consumer<NativeImage>)` owns asynchronous GPU readback.
  `gameRenderer.mainRenderTarget()` supplies the current target. NativeImage getPixel/setPixel/writeToFile
  support cropped recipe exports; copies close after asynchronous writes. Captures use detached rectangles
  and never retain owner screens/menus in the IO callback.
- Native server permissions use `player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)`.
  Optional create/delete payloads recheck server mode, creative/operator authority, exact menu id/state,
  liveness, stillValid and expected cursor. Inventory insertion plans all 36 main slots before commit.
- `AbstractRecipeBookScreen.getRecipeBookButtonPosition()` is the current protected position hook.
  A client Invoker exposes it for press interception; the native button action otherwise remains untouched.
  `ScreenEvent.RenderInventoryMobEffects` supplies current horizontal offset, available space and compact
  flag. Compact/left/hidden settings use that native event and reserve its rendered bounds.
- All native KeyMapping instances retain NeoForge's getKeyModifier and matches(KeyEvent/Key) behavior;
  keyboard/mouse input is intercepted before native containers and releases remain owned across modal close.
- Native non-stackable damaged tools have the same empty-slot capacity semantics as the pure take plan;
  exotic stackable damaged returns remain refused. Server result taking stays native and never rolls back
  after result hooks. Native Inventory.add's damaged branch was checked before extending support.
- DyeRecipe/ImbueRecipe/TransmuteRecipe replace several older special recipe families. MapExtendingRecipe
  needs actual client-known saved map state; no synthetic map id is installed. The separate
  VANILLA-26.2-AUDIT.md records serializer/data changes, cauldron thirds, source/flow interactions and loot.
- Vanilla Pipes exposes VPFilterScreen.ghostArea/ghost and VPFilterSpec.Entry(ItemResource, FluidResource,
  tag). Explicit fluid drags retain FluidResource components; bucket items can stay item filter entries.
- Aetherial exposes native rune creation/check/application. Display assembly only receives detached item
  copies and a virtual free purse; there is no player/menu/currency/world mutation from browsing.
- JEI 30.25.0.177 uses IRecipeType, getIdentifier, IRecipeLayoutDrawable and ingredient codec/helper/renderer
  APIs. The opt-in static runtime subset is documented in COMPATIBILITY.md. The older EMI jemi reference
  does not establish current binary compatibility. Runtime execution remains a manual verification gate.

Common-distribution bytecode tests scan emitted constants/descriptors, including lambdas/static initializers,
for references to client/NEXI client/JEI classes without loading Minecraft. This does not prove server bootstrap
or mixin application. Runtime/pack/multiplayer and retained-GUI profiling remain explicitly pending.

## Reported GUI defects and entity loot (2026-10-19)

Verified against the pinned merged Minecraft and NeoForge sources:

- `EffectsInInventory.extractBackground` uses `min(maxTextureWidth, 39 + max(nameWidth, durationWidth))`;
  compact maximum width is 32, expanded maximum is available width minus seven. Each background is 32
  pixels high, separated by 33 pixels or `132 / (count - 1)` for more than five effects. Reserving the entire
  available width was incorrect and removed unrelated item cells.
- `RenderFrameEvent.Post` fires after `GameRenderer.render`. Recipe screenshots now queue a request,
  suppress tooltips during the next recipe frame, and begin native framebuffer readback in that post event.
  Reading back immediately during the mouse event captured the preceding tooltip-bearing frame.
- `EntityType.getDefaultLootTable()` returns an optional loot-table resource key.
  `MinecraftServer.reloadableRegistries().getLootTable(key)` reads resolved server tables, and
  `LootTable.DIRECT_CODEC` encodes table contents using the reloadable registry serialization context.
  `OnDatapackSyncEvent.getRelevantPlayers()` plus negotiated optional payload channels supports join/reload
  summaries without client-only references in common code. References are recursively resolved with bounds;
  no entity is spawned and no loot table is rolled. Runtime global loot modifiers remain outside this summary.
- `SpawnEggItem.byId(EntityType<?>)` returns `Optional<Holder<Item>>`; entities without eggs keep their name
  heading. Native `RecipeMap.getRecipesFor(SMELTING, SingleRecipeInput, level)` supplies illustrative cooked
  variants only for entries carrying a native `furnace_smelt` function.
