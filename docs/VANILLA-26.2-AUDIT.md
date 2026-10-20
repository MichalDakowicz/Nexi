# Native 26.2 recipe/mechanics audit

Verified against the pinned merged NeoForm 26.2 sources and vanilla 26.2 client data in the local Gradle
cache. This is a source/data audit, not a claim that the live recipe matrix passed.

| Older inventory family | Actual 26.2 source/data | NEXI handling |
| --- | --- | --- |
| Armor/horse/wolf armor dyeing | `DyeRecipe` with native target/dye ingredients, `DataComponents.DYE` and `DYED_COLOR` | Native display plus exact native assembly samples including recoloring existing components |
| Shulker coloring and map cloning | `TransmuteRecipe`, count bounds and `createWithOriginalComponents` | Native display plus matching component-bearing samples; known inventory maps preserve actual map ids |
| Suspicious stew | Ordinary `ShapelessRecipe` entries with result `SUSPICIOUS_STEW_EFFECTS` | Standard server-sync adapter; no obsolete special-stew class assumed |
| Tipped arrows | `ImbueRecipe`, potion source at center and eight materials | Native display plus exact assembled potion-component examples |
| Map extension | `MapExtendingRecipe` checks known saved map, non-exploration and scale < 4; result schedules post-processing | Samples only for maps this client knows; always-available schematic explains constraints without fabricating a server map id |
| Book copies | `BookCloningRecipe` and `WrittenBookContent` | Native match/assemble/remainders, including original book return and generation constraints |
| Shield/banner | `ShieldDecorationRecipe`, `BannerDuplicateRecipe`, `BannerPatternLayers` | Native component samples include patterned carriers even when creative tabs omit them |
| Fireworks | Star, fade and rocket special serializers still exist | Native samples cover five shapes and independent trail/twinkle flags; stars seed fades and representative rocket families at flights 1–3. Plain default index queries find variants; configured queries stay exact. Native reassembly validates read-only trees |
| Crafting repair | `RepairItemRecipe` | Native matches/assembly samples; tool eligibility and returned inputs stay native |
| Smithing transform | Optional template/addition and inherited base component patch | Native adapter plus assembled examples with name/damage/component preservation |
| Smithing trim | `PROVIDES_TRIM_MATERIAL`, pattern holder, native `applyTrim`; identical reapplication returns EMPTY | Actual template/base/material samples and component-aware lookup; empty results omitted |
| Brewing | Existing current-level `PotionBrewing` instance, including mod registrations | Native `isInput`/`isIngredient`/`hasMix`/`mix` on potion/default/index candidates; three-bottle material plans use one reagent per batch and expose leftovers. Water filling reaches glass-bottle crafting; fuel stays manual. Custom multi-output mixes remain display-only |
| Anvil/grindstone | Native repair eligibility, 25% material repair, 12% anvil and 5% grindstone combination, curse preservation | Explicit vanilla illustrations, never hidden menu simulation or gameplay hooks |
| Axe/copper/wax | Synced NeoForge STRIPPABLES and DataMapHooks | Current block relationships, damaged returned tools and explicit placed-state provenance |
| Hoe/shovel | Native eligibility/state conditions | Placed farmland/path instructions with no fake collectible output |
| Pumpkin carving | `PumpkinBlock` changes placed block, damages shears and invokes `carve/pumpkin` loot | Multiple-output illustration; default four seeds is explicitly loot-dependent |
| Cauldron washing | Dyed item tag, banner last-layer removal, shulker `transmuteCopy`; one fill level per operation | Components preserved; exact 1000/3 mB water cost; cauldron is a workstation |
| Fluid generation | NeoForge `FluidInteractionRegistry`, `LavaFluid`, `FlowingFluid` source creation/gamerule/hooks | Source/flow/catalyst distinctions and vanilla geometry explanations; no mod callback is executed on a fake world |
| Mud/bottles/flowers | Native convertible-to-mud tag, bottle return, nonconsumed water block, `TallFlowerBlock` bonemeal drop | Typed environmental examples; source water/catalyst and returned bottle are explicit |

The pinned `RecipeSerializers.bootstrap` contains shaped/shapeless, dye, imbue, transmute, decorated pot,
book cloning, map extension, fireworks, banner/shield/repair, four cooking types, stonecutting and two smithing
serializers. Native displays handle ordinary and decorated-pot recipes; special samples supplement native
server data rather than reconstructing executable recipes from client JSON. Unsupported mod displays can
register an explicit adapter. Information examples remain ineligible for transfer, Craftables and tree budgets.

Native hooks can change anvil/grindstone/world mechanics and server loot/data can differ. Those pages are
labeled illustrations. A limited remote recipe-book catalog remains explicitly limited; no local data pack
is used to pretend undiscovered server recipes were synchronized.
