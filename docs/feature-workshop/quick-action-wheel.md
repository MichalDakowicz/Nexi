# Item quick-action wheel

Status: Discussion draft. The user chose to develop this feature concept. Implementation is not authorized.

Cellar: `nexi` idea `620e396f`, open for design discussion and future implementation.

## Purpose

Make common item actions available through one compact menu rather than requiring the player to remember
a separate shortcut for every action.

## Confirmed direction

- Hold a key over an item to open a quick-action wheel.
- Keep the key held while pointing at an action, then release it to select that action. Clicking an
  action is not the chosen primary interaction.
- The starting actions are recipes, uses, favorite and crafting-plan actions.
- The wheel works on items in the NEXI grid, inventory slots and recipe ingredients.
- Include contextual `Find matching blocks` and `Inspect enchantments` actions when relevant to the
  hovered item. They open the [palette finder](block-palettes.md) and
  [enchantment explorer](enchantment-explorer.md), respectively.
- Keep action positions fixed across items. Dim unavailable actions rather than removing them and
  rearranging the wheel; unavailable actions cannot execute.
- The crafting-plan action opens the recipe tree so the player can choose the route and then press
  `Track crafting`. Selecting the wheel action does not immediately save a plan with a default route.
- Players can configure the activation key and reorder action positions. The chosen layout remains
  stable across hovered items; unavailable actions stay dimmed in their configured positions.
- Include a contextual `Compare equipment` action for equipment items. It opens the expanded interactive
  [equipment comparison](equipment-comparison.md) screen; the separate comparison key provides a quick
  held-key view.
- This feature has its own document and linked idea in the NEXI Cellar project.
- This workshop records design decisions only; it does not authorize code changes.

## Decisions under discussion

- Default activation key and controls for editing action positions.
- Exact support for other screens and handling of item/component variants across supported surfaces.
- Exact wheel layout, labels and cancellation behavior.

## Related feature

The [crafting-layer checklist](crafting-layer-checklist.md) records saved plans and selected recipe routes.
The wheel is an additional entry point to actions; its design must preserve those choices. This document
does not claim that the wheel or every proposed underlying action is implemented.
