# Block palette finder

Status: Discussion draft. The user chose to develop this feature concept. Implementation is not authorized.

Cellar: `nexi` idea `775b6471`, open for design discussion and future implementation.

## Purpose

Help builders find blocks that look good together without browsing every block individually.

## Confirmed direction

- Pick a block and find other blocks with matching colors and textures.
- Matching considers color and texture together; neither color-only nor texture-only matching is the
  chosen primary behavior. The exact scoring method has not been chosen.
- Players can save and edit named palettes of blocks.
- Named palettes form a global personal library shared across worlds and servers.
- Show the selected block beside a ranked grid of matching blocks, with a saved palette strip below.
- Support both clicking matching blocks and dragging them into the palette strip to add them. Exact
  removal and match-preview interactions remain undecided.
- Include shape filters such as full blocks, slabs, stairs and walls alongside color/texture ranking.
- A contextual `Find matching blocks` action in the [item quick-action wheel](quick-action-wheel.md)
  opens the finder for a relevant hovered block item.
- This feature has its own document and linked idea in the NEXI Cellar project.
- This workshop records design decisions only; it does not authorize code changes.

## Decisions under discussion

- Other entry points, removing palette entries and previewing a result as the new matching reference.
- Controls for creating, naming, editing and deleting palettes.
- Handling saved palette entries whose blocks are unavailable in the current world or modpack.
- Treatment of blocks with different faces, transparency, animated textures and component variants.
- Shape classification for modded blocks and whether additional building-function filters are useful.

## Implementation relationship

The existing item catalog can provide design context. Visual similarity, texture analysis and a palette UI
are proposed behavior, not claims about implemented NEXI functionality. No particular matching algorithm
or integration API has been chosen.
