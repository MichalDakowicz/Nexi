# Equipment comparison

Status: Discussion draft. The user chose to develop this feature concept. Implementation is not authorized.

Cellar: `nexi` idea `1babaf5f`, open for design discussion and future implementation.

## Purpose

Help players choose between two tools, weapons or armor pieces by comparing their properties side by side.

## Confirmed direction

- Compare two equipment items side by side, including their stats, components and enchantments.
- Automatically compare the hovered equipment item against its equipped counterpart, rather than
  requiring the player to pin a reference item first.
- Display the comparison while a configurable comparison key is held over the item. Automatic reference
  selection does not mean the expanded comparison appears on every normal hover.
- For tools and weapons, use the main-hand item as the reference even when the two items have different
  equipment types.
- Armor compares against the matching equipped slot, such as helmet against helmet. If the slot is
  empty, show `Nothing equipped` rather than pretending there is a reference item.
- Show values side by side with colored numeric differences. Distinguish properties that are not
  applicable to one item from numeric zero; color must supplement visible numeric differences.
- Show enchantment/component differences explicitly and calculate their effects on equipment stats
  wherever reliable data is available. Calculations supplement the property list rather than replacing it.
- Label conditional calculations with their conditions; do not silently treat a conditional bonus as a
  universal stat increase or invent values for unknown modded effects.
- Offer an optional target/block selector for relevant conditional calculations, such as target-specific
  damage or block-specific mining stats. Apply the same selected context to both compared items.
- Keep the held-key view for quick checks. A contextual `Compare equipment` action in the
  [item quick-action wheel](quick-action-wheel.md) opens an expanded interactive comparison screen where
  the player can operate the target/block selector.
- This feature has its own document and linked idea in the NEXI Cellar project.
- This workshop records design decisions only; it does not authorize code changes.

## Decisions under discussion

- Empty main-hand reference behavior and equipment types outside the ordinary armor slots.
- Supported hover surfaces, exact panel layout and color semantics for tradeoffs.
- Treatment of unknown modded properties and non-comparable stats across unlike equipment types.
- Navigation between comparison and detailed enchantment information.

## Related features

The [enchantment explorer](enchantment-explorer.md) records level previews and Aetherial information where
reliable data exists. Equipment comparison can share that context if chosen, but must not invent effects
for unknown components or imply a universal best item across different uses.
