# NEXI client API v1

`RecipeView.supportsTree()` is distinct from `informational()`: a `ProcessingFacts.NativePlan` page may
offer a separately validated read-only material tree while remaining ineligible for fill/craft/default
actions. Built-in adapters validate native brewing, source-water filling and firework assembly. Declaring
that metadata does not grant a transfer capability or bypass exact native output checks.

`nexi.api.client` is a client-only, source-level integration API for Minecraft 26.2 / NeoForge 26.2.0.63.
`NexiRuntime.API_VERSION` is 1. Compile against the NEXI jar; do not shade it. No separate API artifact is
needed for the current built-in workspace consumer. EMI binary plugins are not loaded. An optional pinned JEI runtime bridge consumes plugins already loaded by JEI; see COMPATIBILITY.md.
Do not reference these classes from common/server entrypoints.

## Discovery and lifetime

Provide a public no-argument `NexiPlugin` implementation and list its fully qualified class name in
`META-INF/services/nexi.api.client.NexiPlugin`. Alternatively call `NexiRuntime.register(plugin)` during
client setup, before first catalog access. Each plugin has a namespaced `id()` and integer `order()`.
Ordering is numeric order, id, then class name. Duplicate ids are rejected after the first ordered plugin.
Bad service providers, invalid metadata and initialization failures are logged without stopping other plugins.

`initialize()` runs once. `register(NexiRegistry)` runs on the client thread for every viewer revision,
including recipe/tag/data-map sync, resource/language reload and level replacement. Registrations commit
only when the callback completes successfully. The registry freezes afterwards, including when the callback
throws. Never retain it for late registration. Registration failures retry on the next revision; individual
runtime callbacks that throw are disabled until reload. `/nexi diagnostics` lists active ids and disabled callbacks.

Do not retain levels, registry holders, screens, menus, slots or mutable ingredient stacks across revisions.
Resolve data during `register`, and screen state during the actual screen callback. NEXI drops registration
snapshots on invalidation/logout. There are no background Minecraft callbacks and no automatic inventory moves.
Do not open viewer navigation or recursively query/build catalogs from registration/index/display callbacks;
recursive construction fails that integration instead of overflowing the call stack.

## Registration surface

- `addRecipe(RecipeView)` / `removeRecipes(Predicate<RecipeView>)`: stable display data and filters.
  Built-in layouts use `RecipeView.Kind`; register arbitrary stable categories with `category(RecipeCategory, Predicate<RecipeView>)`. Category records supply localized title, typed icon, order and workstations.
- `information(id, stack, component)`: a stable plugin information page with native stack tooltips,
  favorites and text wrapping. Text resolves in the current language on each registration revision.
- `displayAdapter(RecipeDisplayAdapter)`: handle an otherwise unsupported native `RecipeDisplay` using
  its stable id, current `ContextMap` and nullable original recipe. Return an empty list when unsupported.
- `addIndex(ItemStack)` / `removeIndex(Predicate<ItemStack>)`: component-preserving additions and filters.
  Providers receive copies where mutation could affect index state. Native hidden/feature restrictions remain.
- `aliases(Function<ItemStack,List<String>>)`: resolved alias strings for name search. Resolve translation
  keys yourself; callbacks rerun when index documents rebuild after language/resource changes.
- `screens(ScreenHooks)`: supported screens, exclusions, virtual hover, focused text and item ghost targets.
- `recipeHandler(RecipeHandler)`: menu-specific stock and transfer previews. Null means unsupported; a
  disabled transfer carries a user-facing reason. An enabled transfer carries an action. Use your mod's
  authenticated server protocol; revalidate live menu/session/permissions/components on the server.

`IngredientValue` is the detached serialized contract: a type id, defensive JSON data and positive exact
`CostFraction` quantity. Built-in types are `minecraft:item`, `minecraft:fluid`, `nexi:tag` and `nexi:list`.
`Ingredients` performs registry-aware native encode/decode/render/tooltip matching on the client thread.
Fluid quantities are exact millibuckets, including thirds. Units affect presentation only. Tag/list values
retain structure; unavailable/future serialized values stay raw in the journal.

`ingredientAdapter(IngredientAdapter)` supplies a custom type's current availability, identity predicate,
name, native tooltip, renderer and index. Type ids and codecs must remain stable across reloads. Opaque
adapter JSON is the serializer contract; NEXI preserves it without reconstructing missing ingredients.
`comparison(type, predicate)` provides a default typed comparison. Native transfer predicates and exact
physical resource identity are never weakened by viewer comparison options.

`addIndex(IngredientValue, before)` inserts relative to an exact typed identity (null appends).
`removeIngredients(Predicate<IngredientValue>)` filters all typed index entries. Existing native item
index methods remain supported. `decorate(UnaryOperator<RecipeView>)` changes presentation while retaining
stable recipe ids. `deferred(Consumer<NexiRegistry>)` runs after a successful registration callback and before
commit; it cannot enqueue another phase. Failed callbacks publish nothing and do not execute their deferred
work. `invalidate()` drops plugin-owned registry/menu caches before the next revision/disconnect.

`RecipeView` retains explicit native `SlotDisplay` trees, paired returns, native input predicates, exact
alternatives, optional declared material effects and `IngredientProperties` (chance, catalyst, tool wear,
typed returns). `withWidgets(RecipeWidgets.Layout)` uses one layout for page/preview/hover geometry.
Widgets include text, custom drawables, fixed/generated slots, fluid tanks and custom tooltip/click regions.
Layouts validate bounds and limits, and scale with the viewport. Output widgets participate in output lookup
and secondary-output favorites. Generators must expose their supported alternatives conservatively; do not
invent native execution or resource costs. `processing` metadata marks an informational recipe, disabling
transfers/defaults/material budgets regardless of category. It does not convert illustrations into recipes.

## Screen and ghost contract

Screen hooks see the actual outer screen. All bounds use GUI pixels. Exclusions reserve only overlapping
sidebar cells; hover providers resolve virtual grids without making fake native slots. `textFocused` protects
wrapped mod search/name fields from NEXI shortcuts.

`itemTargets` receives a count-one item copy and returns `ItemTarget(bounds, accepts, accept)` values.
Targets are freshly queried while dragging and again at release. Only an accepted target receives a drop.
Native carried stacks are never changed. The integration action may send its normal server-validated filter
packet. Resize/reload/world/menu/scope changes cancel existing gestures. Starting a recipe-tile drag dismisses
the modal so the live host's targets remain reachable. `ingredientTargets` adds exact typed `IngredientTarget(bounds, accepts, accept)` hooks for fluids/custom values. `hoveredIngredient` exposes typed virtual hover. Targets retain fluid components and quantities; no bucket conversion is performed.

## Runtime navigation

`NexiRuntime` exposes search get/set/focus, all recipes, item/typed recipes/uses, stable recipe selection, item/typed favorites,
recipe trees and persistent default set/clear. Invoke on the client thread. Navigation requires a current
screen, preserves live container lifecycle, and respects carried-stack restrictions. Recipe ids and exact
output components identify favorite/default context; plain item ids do not identify component variants.

```java
public final class ExamplePlugin implements NexiPlugin {
    @Override public String id() { return "example:nexi"; }
    @Override public void register(NexiRegistry registry) {
        registry.aliases(stack -> stack.is(Items.STICK) ? List.of("wooden shaft") : List.of());
        registry.screens(new ScreenHooks() {
            @Override public boolean supports(Screen screen) { return screen instanceof ExampleScreen; }
            @Override public List<Bounds> exclusions(Screen screen) {
                return ((ExampleScreen) screen).extraBounds();
            }
            @Override public List<ItemTarget> itemTargets(Screen screen, ItemStack stack) {
                ExampleScreen target = (ExampleScreen) screen;
                return List.of(new ItemTarget(target.filterBounds(), item -> !item.isEmpty(), target::setGhostFilter));
            }
        });
    }
}
```

The example's screen methods belong to the consuming mod. A working in-repository consumer is
`nexi.client.compat.VStoragePlugin`: public screen/ghost/handler hooks wrap existing native terminal/backpack
contracts without changing VanillaStorage. Search uses its native `SearchBridge` when JEI is absent; JEI
keeps the single-owner bridge when installed. VStorage's own per-screen search-sync setting still applies.
VStorage's server owns transfers and filter validation; Sophisticated Core remains independently optional.

Game-free tests cover plugin transaction isolation, closing failed registrations, optional-API linkage failures,
alias field behavior, deterministic indexes and layered resource data. Native callbacks, drag targets and optional
hosts still require the combined live pass in PENDING-TESTS.md.
