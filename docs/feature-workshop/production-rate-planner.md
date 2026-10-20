# Production-rate planner

Status: Withdrawn by the user on 2026-10-17. Do not develop or implement this proposal.

Cellar: `nexi` idea `f9064418`, dropped at the user's request.

The proposal below is retained only as discussion history. Its questions and suggested behavior are no
longer active workshop requirements.

## Purpose

Help players plan sustained production by setting an output rate, such as 120 ingots per minute, rather
than calculating only the materials required for a finite crafting batch.

## Withdrawn proposal

- Set a target output rate and estimate required machine counts, input rates, fuel and byproducts.
- Calculate energy demand where reliable supported machine data is available.
- This feature has its own document and linked idea in the NEXI Cellar project.
- This workshop records design decisions only; it does not authorize code changes.

## Former open questions (withdrawn)

- Scope: one processing recipe, an entire selected production chain or both views.
- Sources of machine speed, upgrades and any manual overrides.
- Rate units, recipe selection, machine-count rounding and bottleneck presentation.
- Treatment of byproducts, chance outputs, loops and shared intermediate production.
- Whether plans describe theoretical production or inspect an existing setup.
- Persistence and integration with saved crafting plans.

## Calculation limits

Unknown processing times, energy use or machine rules must remain identified as unknown rather than
appearing as zero cost or unlimited throughput. No mod integration or machine-discovery API is assumed
to exist. Actual operation can depend on input supply, output space and other conditions beyond recipe
arithmetic; the design must distinguish calculated capacity from measured production.

## Related feature

The [crafting-layer checklist](crafting-layer-checklist.md) tracks a finite additional crafting batch.
Production-rate planning concerns sustained output. Their relationship and any shared recipe route remain
to be designed rather than treating the two target types as interchangeable.
