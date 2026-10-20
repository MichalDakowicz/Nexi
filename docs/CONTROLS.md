# NEXI controls and settings

Target: Minecraft 26.2, NeoForge 26.2.0.63, Java 25. This document describes implemented controls;
the gameplay verification matrix is separate in PENDING-TESTS.md.

## Browsing and navigation

Press O in a world to open the browser. R shows recipes; U shows uses, including workstation relationships.
Left/right ingredient clicks open recipes/uses. A toggles a favorite. Occupied input slots favorite that
ingredient; outputs and recipe padding preserve the stable recipe context. Secondary outputs retain their
own item identity. Fluid favorites retain exact rational millibucket quantities and components.

Back: Escape/Backspace, Alt+Left or mouse button 3. Forward: Alt+Right or mouse button 4. Arrow/Page keys
change recipe pages; Tab/Shift+Tab changes category. Category right-click opens the whole category.
All recipes is also available in the browser. History retains lookup, category, page and tree camera state.

The camera button beside a recipe saves its visible frame to `screenshots/nexi/`. Screenshot scale controls
PNG pixels per GUI pixel, from 1 to 4. Native GPU readback captures the rendered frame; enlarged exports do
not regenerate item models at a higher internal resolution. Saved feedback includes a clickable file name.

## Search

Name/id, `@mod`, `#tag`, `$tooltip`, quoted phrases, `-negation`, AND and `|` OR work on indexed items,
fluids and registered custom ingredients. `/regular expressions/` accept the supported bounded subset.
Malformed or excessive regexes show errors and discard the scan. Aliases participate in name searches.
Fields outside a prefix are included only when their search option is enabled.

Up/Down recalls search queries. Enter/Escape/Tab ends editing. Right click clears. Double left click
toggles native inventory matching highlights. Search focus/clear shortcuts start unbound. Focused native,
mod and NEXI text fields retain typing; input ownership also covers mouse rebindings and key repeats.

## Favorites, histories and panels

The saved header cycles Favorites, Lookup History, Craftables, Craft History and Index. Its arrows/wheel
page the selected source. The index surface has an independent configurable source. An optional saved
subpanel shows another source simultaneously, separated by a blue line; each source gets half the available
cells and advances with that surface's page. Craftables only advertises proven native handler readiness.

Drag a viewer ingredient to Favorites to insert/reorder. Drag an existing saved favorite outside the sidebars
to remove it. Escape, resize, reload or menu/world changes cancel stale gestures. Native cursor stacks do
not become ghost drags. Accepted integration targets highlight and are queried again on release. Item and
fluid filters use separate typed values; fluids never become bucket items as a shortcut.

SHARED is the default bookmark scope. WORLD_SERVER selects separate world/server files on the next item
screen. Both scopes remain intact. Recipe defaults and hidden entries use separate files in the same scope.
Missing ingredients/mods, unknown custom types and unreadable/future data remain serialized or untouched.
Lookups and crafting history are different journals; browsing never creates a completed-craft entry.

## Filling and crafting

`+`: fill a supported menu. Shift requests maximum whole sets; Ctrl requests one. Alt+left crafts to
inventory; Alt+right crafts to cursor; Shift requests up to 64 native result takes and Ctrl forces one.
Four separate direct-crafting key/mouse bindings are available. Fuel is always supplied manually.

Native fill supports the player/table crafting grids, furnace/blast/smoker inputs, stonecutter selection
and smithing. Direct take supports exact vanilla player/table menus and static shaped/shapeless recipes.
Ordinary remainders, reusable returned inputs and non-stackable worn tools are preflighted; exotic
stackable damaged returns and unsupported custom recipes refuse explicitly. Dynamic information examples
do not grant filling, crafting, tree or default capabilities. The server repeats menu revision, cursor,
permission, native recipe winner, exact output/components and capacity checks. The optional server channel
is required for actions; browsing works with limited native book data when it is absent.

## Potion and firework trees

Potion and firework recipe pages expose the tree button and existing tree shortcut. Brewing trees use
three bottles per reagent and show spare potions as leftovers. Water filling reaches glass-bottle crafting;
world water is an environmental requirement. Fuel remains separate. These generated plans are read-only;
their fill, craft and persistent-default actions remain unavailable. R on a plain firework star or rocket
opens its component variants; configured item queries keep exact components.

## Settings and safe live changes

The two-line NE/XI button at the lower right opens a searchable grouped overlay on the existing screen, keeping its native
menu alive. The eye control toggles sidebars. The native Mods config screen remains available outside this
overlay. Numeric settings validate ranges; red text is not applied. Each row has a default-reset control.
Preset buttons first explain their changes; Apply performs the selected preset. Hidden-entry recovery
unhides saved hidden entries without changing favorites, defaults or histories.

Settings include panel sides (left/right/top/bottom/hidden), columns/rows, margins/alignment, header visibility,
transparent/vanilla slot theme, sources/subpanel, recipe dimensions, workstation strip top/bottom/hidden,
tree button visibility, hover help, mod labels, fluid units, index source, comparison, search and developer
controls. Larger custom layouts and grids scale within the viewport. Wheel over the workstation strip
scrolls its overflow. Recipe-book button behavior and inventory effect placement are configurable; effect
bounds exclude sidebar cells.

Most settings are read live. Favorite scope changes at the next item-screen boundary. JEI bridge changes
use `/nexi reload`. Resource JSON and language files reload with F3+T. Item/fluid/index settings rebuild
catalog data when their cache key changes. Typed item comparison affects viewer matching; native recipe
predicates, saved exact identity and server transfer resource identity remain authoritative and exact.

## Global and instance preferences

Default operation uses `config/nexi-client.toml`. Global defaults are opt-in. Export global defaults saves
the current settings to `~/.nexi/client-defaults.json`; enabling `useGlobalDefaults` selects this precedence:
built-in defaults, then global defaults, then `config/nexi/client-overrides.json`. Edits in the NEXI overlay
record explicit instance overrides. Inherit global defaults clears those overrides. Native TOML remains
the mode selector and the configuration used when global inheritance is disabled. It does not outrank
explicit JSON instance overrides while global mode is active. Use the overlay to edit layered preferences.
Each profile is versioned and atomically saved; malformed/future profiles are left untouched.

## Creative and developer actions

All new action shortcuts start unbound in Controls → NEXI. Create to cursor/inventory uses a full legal stack;
Ctrl requests one. Delete cursor is a separate explicit gesture. Client cheat mode defaults DISABLED.
CREATIVE_ONLY permits creative players; ENABLED additionally permits native gamemaster operators when
the server allows it. `nexi-server.toml` can independently disable/restrict these actions. NEXI server
capability is required. Full destinations and stale menu/cursor snapshots refuse without partial creation.

Enable edit mode, then use Hide for one exact variant or Shift+Hide for every variant of the registry id.
Recovery is always available in settings. Copy id chooses the hovered recipe context first, then ingredient
id. Developer mode exposes recipe ids, category/default/decorator state and exclusion diagnostics.

Unbound shortcuts include visibility, settings, All recipes, Back, Forward, tree, default, filling/crafting,
hide, copy id, creation/deletion and screenshot. NeoForge's native key modifier and mouse binding support
applies; conflicting NEXI actions resolve once in priority order and retain the release.

Client commands: `/nexi diagnostics`, `/nexi reload`, `/nexi recipe <stable-id>`, `/nexi tree <item-id>`.
Diagnostics includes plugin failures, reload phases, catalog build times and GUI extraction counters/timings.
These counters are instrumentation, not a completed live rendering benchmark.
