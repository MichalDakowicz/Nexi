# Crafting-layer item counts, checklist and gathering HUD

Status: Discussion draft. Confirmed behavior is recorded below; remaining details are listed separately.
Implementation is not authorized by this document.

Cellar: `nexi` idea `1ba6ae28`, kept open for continued design discussion and future implementation.

## Purpose

Help players keep track of the items needed at each layer of a recipe tree, using an item-count viewer
with checkmarks that automatically reflect inventory availability. An optional gathering HUD keeps
shortages visible during normal gameplay, and container highlights help locate useful stacks.

## Confirmed context

- NEXI is an EMI-inspired viewer targeting a newer Minecraft version, with selected additions for players.
- This workshop is for feature discussion and documentation only. It does not authorize implementation.
- Each feature has one Markdown document in `docs/feature-workshop/`, with a linked idea in the NEXI
  Cellar project.
- The user's initial suggestion is a crafting-layer recipe item-count viewer with checkboxes.
- The viewer covers each recipe-tree layer.
- Checkmarks are automatic inventory checks rather than manual collection marks.
- Do not create or switch branches for this workshop. Other agents are working in the same checkout;
  keep edits confined to this workshop's documents.

## Confirmed behavior

### Recipe-tree layers

The user chose "Each recipe-tree layer" rather than a combined base-material list or both views.
The checklist follows the selected layer and the selected crafting recipe within that layer.
The selected recipe determines which ingredient requirements the panel shows; it does not combine every
recipe in the layer into one checklist.

The user chose direct selection: clicking a recipe in the tree selects its recipe and layer, and the
bottom-left checklist follows that selection.

### Starting a tracked crafting target

The user chose a `Track crafting` button in the recipe-tree view. Pressing it starts the checklist for that
tree's crafting target and selected recipe route.

### Multiple crafting targets

The user chose several saved plans with one active checklist. Players can switch the active plan instead
of replacing the previous plan or combining multiple targets into a single checklist.

Each plan retains its own crafting target, target quantity and selected recipe route so switching back
restores that plan's context. Availability is checked against current stock when a plan becomes active.
This does not reserve or duplicate inventory for inactive plans.

The user chose a button above the checklist that opens the full saved-plan list, rather than tabs or a
compact dropdown. Selecting a plan there makes its checklist active.

Saved plans are separate for each world or server and survive restarts. Returning to that world or server
restores its saved plans; plans are not shared automatically across unrelated worlds or servers.

### Crafting progress and completed plans

The user chose to advance the additional-item target only with newly crafted final outputs. Finding,
withdrawing or otherwise acquiring existing final items does not advance progress. For example, finding
16 torches in a chest after starting a 64-torch plan leaves all 64 torches to craft.

A completed plan stays saved and marked complete until the player removes it or restarts it. Completion
does not automatically delete the plan. Attribution of crafted outputs when several saved plans share a
target, including whether inactive plans receive progress, remains undecided.

### Automatic checkmarks

The user chose "Automatic inventory check". Ingredient checkmarks reflect whether the available inventory
contains enough of the required ingredient. They are status indicators, not manual collection marks.

Available amounts combine the player's inventory and the connected VStorage network when available.
Without a connected network, only the player's inventory contributes. This records the user's selected
counting scope; it does not promise that network access has been implemented.

Exact inventory-slot rules and allocation of shared ingredients across layers are not yet specified.

### Left sidebar layout

The user chose to split the existing left favorites sidebar into equal upper and lower halves:

- Favorites occupy the upper 50%.
- The crafting checklist occupies the lower 50% and stays anchored to the bottom of the left sidebar.

```text
Left sidebar
+-----------------------+
| Favorites             |
|                       | 50%
+-----------------------+
| Crafting checklist    |
|                       | 50%
+-----------------------+ <- bottom anchor
```

This records the user's intended layout. It does not assert that NEXI currently implements this sidebar.

### Recipe picks shared with VStorage autocraft

The user requires Vanilla Storage (VStorage) autocrafting to use the recipes picked in the crafting plan.
The recipe choices behind the checklist must also guide autocrafting, so the player plans and crafts using
the same recipe route.

This is a requested integration behavior, not a claim that a compatible autocraft API or this integration
already exists. Implementation and changes to Vanilla Storage remain outside this documentation workshop.

### A picked recipe cannot run

The user requires the following behavior:

1. Stop autocrafting instead of silently switching recipes.
2. Show the missing ingredients for the chosen recipe.
3. Offer alternative recipes for the user to inspect and choose.
4. Change the recipe only if the user accepts an alternative. Declining keeps the original recipe choice.

### Quantity scaling

The user chose whole-batch counts. Ingredient requirements at the selected recipe and layer scale to the
quantity set on the final crafting target, rather than showing one recipe execution in isolation.

Counts must account for how many items each selected recipe produces. For example, a target of 64 torches
requires 16 executions of a recipe that produces 4 torches per execution. Intermediate recipe requirements
follow the selected recipe route for that whole target batch.

The target quantity means additional final items to craft, not a total-stock goal. For a target of 64
torches with 16 torches already owned, the plan still requires crafting 64 more torches. Existing final
outputs do not subtract from the requested batch. Existing intermediate items still reduce the deeper
ingredient requirements as described below.

### Count format

The user chose to show available, required and missing amounts together in the ingredient row:

```text
10 / 24 · missing 14
```

In this example, the selected recipe needs 24 iron for the target batch and 10 are available across the
player inventory and connected VStorage network, leaving a shortage of 14.

### Existing intermediate items

The user requires the full recipe tree to remain visible while available intermediate items reduce the
ingredients that still need to be crafted or gathered below them. Availability uses the same player
inventory plus connected VStorage scope as the automatic checkmarks.

- If the selected route needs 16 sticks and 8 are available, deeper layers plan ingredients for only the
  missing 8 sticks, accounting for the selected stick recipe's output amount.
- If all 16 sticks are available, their crafting ingredients contribute nothing to the remaining plan.
- Apply this behavior recursively through the selected recipe route. A covered branch must not remove
  requirements for the same ingredient that are still needed by another uncovered branch.

The user chose to keep skipped ingredients visible, dimmed and labeled `Already covered`. The full recipe
remains inspectable; these rows explain the recipe but do not add to remaining crafting or gathering needs.
They must be distinguishable from ingredients that still need stock.

### Gathering HUD

The user chose to add the gathering HUD to this existing crafting-layer feature, rather than giving it a
separate feature document or Cellar entry.

The HUD is a small movable panel showing missing materials from the active crafting plan during normal
gameplay, so the player can gather without reopening the recipe tree. Counts update as available stock
changes, using the same inventory and connected VStorage scope as the checklist. A hotkey toggles the HUD.

The user chose missing base materials across the entire active plan. The HUD aggregates the leaf
ingredients in the selected recipe route rather than following the individual recipe selected for the
sidebar checklist. Owned intermediates reduce the requirements before base-material shortages are shown.
Repeated base materials are combined without allocating the same available stock twice.

Because this HUD lists shortages, a material leaves the list once its shortage reaches zero. The recipe
tree still keeps its covered branches visible as specified above. Exact default placement and row limits
remain open.

### Ingredient highlights in containers

The user chose to include container ingredient highlighting in this existing crafting-layer feature.
Opening a chest with a crafting plan active highlights stacks that are still needed by that plan. Hovering
a highlighted stack shows how many of that ingredient are still required.

Highlights follow current shortages. An ordinary chest's contents do not silently become available stock:
the counting scope remains the player inventory plus connected VStorage. Moving stock into that scope
updates the checklist, gathering HUD and highlights. Access to a connected network must not count the same
stack again merely because its container is also open.

The user chose to highlight useful intermediate items as well as missing base materials. For example,
both needed sticks and the logs that could produce missing sticks can be highlighted. Taking ready-made
sticks updates the plan and reduces the deeper log requirement; highlights recalculate accordingly.
Covered branches contribute no ingredient highlights unless another uncovered branch still needs them.

Exact visual treatment and support for other container screens are not yet specified.

### Gather needed from the open chest

The user chose one `Gather needed` button that takes all needed items from the open chest into the
player inventory. One press examines the chest's stacks and collects for the active plan automatically;
the player does not hover, click or pick each stack individually.

Transfers take only remaining shortages, leaving surplus in the chest. Amounts are limited by source
contents and available inventory space. The action can collect useful intermediates and missing base
materials, using the same requirement scope as container highlights.

Account for useful intermediates before collecting their deeper ingredients, so gathering ready-made
sticks reduces the logs still needed during that same action. Never collect both an intermediate and the
raw materials it replaces for the same requirement. Actual transfer results determine what remains to
collect. Availability, shortage counts, highlights and the gathering HUD update accordingly.

Opening a chest alone does not trigger collection; the button starts the operation. Exact button placement
and which storage screens support the action remain open.

### Workshop conversation

The user needs questions presented while the chat remains active so they can answer them. Ask through the
question tool, allow the answer to arrive, then continue the discussion and record decisions here and in
Cellar. Do not end the turn immediately after asking a question.

## Decisions under discussion

### Remaining details

- Attribution of crafted outputs between active and inactive saved plans, especially plans with the same
  final item.
- Allocation of shared stock across competing recipe branches without counting the same items twice.
- Exact inventory-slot rules.
- Controls for editing the target quantity and managing the saved-plan list.
- Gathering HUD default placement and row limits.
- Container highlight visual treatment and supported container screens.
- Placement of the `Gather needed` button and supported storage screens.

## Implementation relationship

NEXI already has a broader Cellar task for recipe trees, material costs and crafting assistance
(`824bb5b1`). This document explores an addition within that area; it does not replace or complete the
baseline task. It does not promise that any part of this feature is implemented.
