# Enchantment explorer

Status: Discussion draft. The user chose to develop this feature concept. Implementation is not authorized.

Cellar: `nexi` idea `64f2c6e8`, open for design discussion and future implementation.

## Purpose

Let players inspect enchantments and understand which items and enchantment combinations they can use.

## Confirmed direction

- Inspect compatible items, enchantment level ranges and conflicts.
- Cover vanilla and modded enchantments, with particular focus on Aetherial Enchanting. This focus does
  not restrict the explorer to Aetherial entries.
- Include known acquisition methods for each enchantment alongside compatibility, level and conflict
  information. Unknown or integration-specific acquisition rules must not be invented.
- Let players select an enchantment level and preview effects at that level wherever reliable data is
  available. A preview must not fabricate values for unknown or unsupported effects.
- A contextual `Inspect enchantments` action in the [item quick-action wheel](quick-action-wheel.md)
  opens the explorer when relevant to the hovered item.
- Opening from equipment initially shows its current enchantments together with compatible additions
  and conflicts, preserving the hovered item's enchantment context.
- Use one level selector that clearly marks the normal level limit and the extended range supplied by
  Aetherial or other supported rules. Only display extended ranges supported by reliable data.
- Include known Aetherial instability and backlash information for the selected level and item alongside
  effect previews. Unknown risk data must remain identified as unknown rather than implying zero risk.
- This feature has its own document and linked idea in the NEXI Cellar project.
- This workshop records design decisions only; it does not authorize code changes.

## Decisions under discussion

- Other entry points, search and detailed layout of the equipment-focused view.
- Presentation of compatible equipment, conflicting enchantments and information that an integration
  cannot determine.
- Layout of acquisition methods and level-based effect previews; whether previews can select equipment.

## Integration context

Aetherial Enchanting is an existing workspace integration candidate. Support for its runes, component
variants and extended levels must be designed and verified separately. This document does not claim a
working integration or assume that all modded enchantment rules can be discovered automatically.
