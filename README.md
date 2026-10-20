# NEXI

**Not Exactly Excessive Items** — an EMI-inspired ingredient and recipe viewer for Minecraft 26.2,
NeoForge 26.2.0.63 and Java 25.

The checklist feature build, reported GUI fixes, NE/XI settings button, mob-drop pages and map-expansion
schematic correction are installed in the configured test profile. The full checklist is
not signed off: native gameplay, multiplayer, selected-pack/JEI execution and retained-GUI profiling gates
remain open. Latest delivery evidence and combined live matrix: [PENDING-TESTS.md](docs/PENDING-TESTS.md).

The latest offline history/cancellation/JEI transfer guards pass 347 tests and are installed in the normal
test profile. Further server/world verification is disabled by the user's request.

## Features

- Component-aware item variants and exact typed fluids, tags, alternative lists and custom ingredients.
- Shared item/recipe indexes; name, mod, tag, tooltip, alias and bounded regex search.
- EMI recipe UI, native vanilla adapters and labeled generated mechanics examples; larger/custom layouts,
  tanks, tool/remainder/chance metadata, secondary outputs and recipe PNG capture.
- Server-backed mob-drop pages with native loot-table conditions, count modifiers and smelted variants.
  Requires NEXI on the server; runtime loot hooks are not exhaustively evaluated.
- Persistent favorites, lookup/craft history, defaults and recoverable hidden entries with SHARED/WORLD_SERVER scopes.
- Material trees, exact/fractional budgets, current-stock progress and native-handler Craftables.
- Read-only potion brewing chains with three-bottle batches, plus native firework star/fade/rocket trees.
- Server-validated supported crafting/workstation filling and direct vanilla player/table crafting.
  Fuel is always manual. Unsupported or ambiguous actions refuse explicitly.
- Searchable settings on the existing live menu; panel placement/sources/subpanel, presets, fluid units,
  layout/render/help controls and opt-in global defaults with instance overrides.
- Explicit create/delete shortcuts, disabled on the client by default, with independent server permissions.
- Guarded Vanilla Storage, Vanilla Pipes and Aetherial integrations; experimental opt-in JEI runtime subset.
- Layered resource-pack data, public client source API v1, English/Polish controls and reload diagnostics.

[Controls and settings](docs/CONTROLS.md) · [Compatibility and bridge limits](docs/COMPATIBILITY.md) ·
[Full checklist](docs/EMI-PORT-CHECKLIST.md) · [Client API](docs/INTEGRATION-API.md) ·
[Pack schema](docs/RESOURCE-PACKS.md) · [Native 26.2 audit](docs/VANILLA-26.2-AUDIT.md)

## Use

O opens the browser. R/U shows recipes/uses; A favorites. NE/XI button at the lower right opens NEXI settings;
eye toggles sidebars. Native Controls → NEXI contains additional unbound keyboard/mouse shortcuts.
The native Mods config screen remains available. Containers keep their real menu while browsing/settings
are open. See CONTROLS.md for fill/craft gestures, scope behavior, hidden recovery and global precedence.

Client commands: `/nexi diagnostics`, `/nexi reload`, `/nexi recipe <stable-id>`, `/nexi tree <item-id>`.
F3+T reloads client resources/languages. The snapshot reload does not alter server recipes.

## Development and packaging

Pinned toolchain: Gradle 9.2.1, ModDevGradle 2.0.144, Minecraft 26.2, NeoForge 26.2.0.63, Java 25.
Run from this project:

```powershell
.\gradlew.bat build
.\gradlew.bat deployJar
```

Runtime and sources jars are in `build/libs/`. Deployment uses `nexiDeployDir` from gradle.properties,
checks the exact profile's Minecraft process and shutdown-log cooldown, and refuses duplicate NEXI jars.
It never starts/stops Minecraft. Latest local/profile hashes are recorded in PENDING-TESTS.md.

The build runs 330 Minecraft-free tests for search/indexing, typed identity/quantities, allocation,
conservation, tree math/cycles, persistence/profile migrations, layout/gestures, plugin transactions,
translation format coverage and common-distribution bytecode isolation. Passing these does not prove
native rendering, mixin execution, server bootstrap, remote packets or live integration behavior.

Workspace VStorage/Vanilla Pipes/Aetherial jars, Sophisticated Core and JEI 30.25.0.177 API artifacts are
compile-only. They are never bundled or added to the development runtime automatically. Optional integration
classes load only for their owning mods. No sibling repository is changed by NEXI work.

`runClient` and `runServer` are available for explicitly requested/manual development runs. Automated
work must not launch the game or replace a jar used by a running profile. No datagen is configured.

## Provenance and scope

EMI reference: 1.1.24, commit `81f6453c0d0b6df2e503d0bc5f19f1c73fd12173`. Imported GUI assets retain
`META-INF/licenses/emi.txt`; adaptations are recorded in EMI-REFERENCE.md. Networking/render/model APIs
use verified 26.2 contracts. Existing EMI addon binaries are not supported by a compatibility shim.
The JEI bridge requires JEI itself and exposes only the documented experimental runtime subset.
Workshop proposals remain separate from this port and are not implicitly approved features.
