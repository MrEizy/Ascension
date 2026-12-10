# Developers

This documentation is Targeted at Developers, and assumes a minimum understanding of Java, OOP and the neoforge ecosystem

## Topics



### Datapack Types

If you have read through the datapack documentation or already had a peek at the code
you may have discovered the existence of Physique/Bloodline/Path types etc. These are objects 
that tell Minecraft how to decode a specific java file. this means 2 physiques can have completely different 
JSON formats, yet still produce a valid Physique object.

If one of the built-in datapack types does not suit your use case you will have to make your own.
This is the exact same for all Types except Tribulations, see [Tribulations](#tribulations).


The basic process.

1. Create a new Type, and a Class your type Provides
2. Provide a [Codec](https://docs.neoforged.net/docs/datastorage/codecs/)
3. Register your new type in the correct registry

You can view a List of possible Types in `TypeRegistries.java`

#### Example

for this example I will just show How SimplePhysiqueType is handeld

```java

public class SimplePhysiqueType extends PhysiqueType {
    @Override
    public MapCodec<? extends Physique> codec() {
        return RecordCodecBuilder.<SimplePhysique>mapCodec(instance ->
                instance.group(
                        ComponentSerialization.CODEC.fieldOf("name").forGetter(SimplePhysique::name),
                        ComponentSerialization.CODEC.fieldOf("description").forGetter(SimplePhysique::description),
                        Identifier.CODEC.listOf().fieldOf("paths").forGetter(SimplePhysique::unlockedPaths),
                        Identifier.CODEC.listOf().optionalFieldOf("skills", List.of()).forGetter(SimplePhysique::skills),
                        ValueContainer.BASE_MODIFIER_CODEC.listOf().optionalFieldOf("base_stats",List.of()).forGetter(SimplePhysique::baseStats),
                        ValueContainerModifier.MAP_CODEC.optionalFieldOf("stat_modifiers", Map.of()).forGetter(SimplePhysique::statModifiers),
                        BaseAffinity.CODEC.listOf().optionalFieldOf("base_affinity",List.of()).forGetter(SimplePhysique::baseAffinities),
                        Codec.unboundedMap(Identifier.CODEC,AffinityModifier.CODEC.listOf()).optionalFieldOf("affinity_modifiers",Map.of()).forGetter(SimplePhysique::affinityModifiers),
                        AscensionItemTooltipDefinition.CODEC.optionalFieldOf("item_tooltip").forGetter(SimplePhysique::itemTooltip)
                ).apply(instance, SimplePhysique::new)
        );
    }


}
```

When extending the type you want to make, You must override `codec()` This must return a codec that creates an instance of your desired class

It is that simple.

For details on Codecs look [here](https://docs.neoforged.net/docs/datastorage/codecs/)

### Physiques
A physique is a registry entry (`data/<namespace>/ascension/physiques/`) that holds the configuration and logic, the per-origin state lives in its `PhysiqueData`. It follows the same pattern as skills, an origin holds at most one physique.

A physique is split into 3 parts
- `Physique<D>` the registry entry, `D` is the `PhysiqueData` it creates and runs on. It provides `newData()`, a `SerializerHandler<D>` and a `SyncHandler<D>`. Physiques without state use `EmptyPhysiqueData` and its shared handlers
- `PhysiqueData` the per-origin state, it holds no logic or serialization
- `PhysiqueInstance<D>` held by the `PhysiqueHolder`, wraps a Physique, its id and its data. Every hook receives the instance

#### Methods
| Method | Purpose |
|---|---|
| `getType()` | links the physique with the type that created it, required for datapack registries |
| `getName(data)` / `getDescription(data)` | display Components, `data` is null when shown without an owner (physique essences, tooltips) |
| `onAdded(source, instance)` | ran when the physique is set on an origin source. Returns the paths to try and unlock, they are owned by the physique's id |
| `onRemoved(source, instance)` | ran when the physique is removed, before the new physique is added. Returns the paths to try and remove (a path with other owners is kept) |
| `applyToEntity(entity, instance)` | ran when an entity attaches to the source or the physique was added, for entity only bonuses |
| `removeFromEntity(entity, instance)` | ran when an entity detaches or the physique was removed, cleans up `applyToEntity` |
| `newData` / `serializerHandler` / `syncHandler` | create, save and sync the data. `syncHandler().decode` writes into `newData()` |
| `itemTooltip()` | the tooltip the physique essence displays |

#### Changing the physique
```java
AscensionOriginSourceHelper.setPhysique(source, physiqueId);           //fresh instance, checks requirements
AscensionOriginSourceHelper.setPhysique(source, instance, false);      //an instance you created
PhysiqueInstance<?> current = AscensionOriginSourceHelper.getPhysique(source);
```
`PhysiqueChangedEvent.Pre` carries the old and new `PhysiqueInstance` and can swap the new one with `setNewPhysique(id, access)` or `setNewPhysiqueInstance(instance)`. New paths are added before the old ones are removed, so a path both physiques unlock keeps an owner. After changing a physique's data call `markPhysiqueDirty`.

### Tribulations
Tribulations differ from other datapack types in that the registry entry holds the logic as well as the configuration.
A tribulation is always defined in the tribulation registry (`data/<namespace>/ascension/tribulations/`) and is referenced by its registry id, it cannot be defined inline.

A tribulation is split into 4 parts
- `TribulationType` provides the codec for the Tribulation, the codec for its TribulationData, and the `StreamCodec` used to sync that data to clients
- `Tribulation` the registry entry. Contains the configuration (strikes, damage, delay etc.) and the logic (`tick`, `onStart`, `onFinished`, `onTargetDeath`)
- `TribulationData` created when a tribulation starts. It is saved with the active tribulation and can be kept after it is completed (paths keep it per realm, using `onAdded`/`onRemoved` to apply bonuses)
- `TribulationInstance` created by the `TribulationManager`, wraps a Tribulation, its data, its position and an optional target. You never create these directly

#### Starting a tribulation
```java
UUID id = TribulationManager.get(server)
        .create(Identifier.parse("ascension:test_tribulation"))
        .targeting(entity, DimensionChangeBehaviour.STAY) //optional, use at(level, pos) for a tribulation without a target
        .onSuccess(new RealmChangeResolutionAction(pathId, realm, 1))
        .onFailure(new EndBreakthroughResolutionAction(pathId))
        .start();
```
Use `.beforeStart(instance -> ...)` to modify the tribulation's data before `onStart` runs, and `startInstance()` instead of `start()` to get the started `TribulationInstance` back.
`instance.as(MyTribulation.class)` narrows an instance to a concrete tribulation, so `getData()` returns its own `TribulationData` type. After changing the data of a tribulation that is already running call `instance.markDataDirty()`.

Inside `tick` call `instance.succeed()` or `instance.fail()` to finish the tribulation.
If the tribulation tracks an entity, extend `EntityTargetingTribulation`, which splits ticking into `tickWithTarget` and `tickWithoutTarget`.

#### Manually triggering a path tribulation
A realm whose tribulation has `"tribulation_mode": "manual"` waits at full progress instead of starting it. An external source (e.g. a skill) triggers it through the helper, naming the tribulation it expects so a changed realm/datapack is never triggered by mistake:
```java
Identifier tribulation = Identifier.parse("ascension:test_tribulation");
if (AscensionOriginSourceHelper.canTriggerPathTribulation(source, pathId, tribulation)) {
    TribulationInstance<?> started = AscensionOriginSourceHelper.triggerPathTribulation(source, pathId, tribulation, caster, instance -> {
        TribulationInstance<MyTribulationData> typed = instance.as(MyTribulation.class);
        if (typed != null) typed.getData().setStrikes(typed.getData().getStrikes() + 2);
    });
}
TribulationInstance<?> running = AscensionOriginSourceHelper.getActivePathTribulation(source, pathId);
```
The trigger only succeeds if the current realm's tribulation is the given one, it is manual, the realm's progress is full and no tribulation is running. Success and failure resolve exactly like an automatic breakthrough tribulation, a failed manual tribulation can be triggered again.

#### Resolution actions
`TribulationResolutionAction`s are saved alongside the active tribulation, and run once it finishes, only the success or the failure list runs.
Since the world or datapack may have changed between starting and finishing, an action should verify any state it depends on.
For example `RealmChangeResolutionAction` checks the target is still at the realm the tribulation started at, and that the realm still has the same tribulation.
Actions are registered in `TRIBULATION_RESOLUTION_ACTION_TYPE_REGISTRY` and need a codec.
If an action `requiresLoadedTarget()` and the target is not loaded when the tribulation finishes, resolution waits for the target to join the world again.

#### Lifecycle
- tribulations stay in memory while the server runs, but only tick while the chunk they are in is loaded
- an entity tracking tribulation follows its target, `DimensionChangeBehaviour` decides what happens when the target changes dimension (`STAY` by default, `FOLLOW` or `FAIL`)
- on load an active tribulation is discarded without running any logic if its id is no longer in the registry, or its data/actions fail to load. `Tribulation.validateLoadedData(data, access)` can also reject or adjust loaded data (it gets registry access, so it can check anything the data references still exists)- `/reload` does not affect running tribulations, restart the server for datapack changes to apply

#### Client
Tribulations are synced to every player tracking the chunk they are in. Register a `TribulationRenderer` for your type with `TribulationRenderers.register(type, renderer)` during client setup to get `clientTick` and `render` hooks. Clients receive the same `TribulationData` as the server instance (`ClientTribulation.getData()`). It is encoded with `TribulationType.dataStreamCodec()`, which defaults to the data codec, override it for a more compact network format. Call `instance.markDataDirty()` when the data changes so it is resent.

### Skills
A skill is a registry entry (`data/<namespace>/ascension/skills/`) that holds the configuration and logic, the per-origin state lives in its `SkillData`.

A skill is split into 3 parts
- `Skill<D>` the registry entry, `D` is the `SkillData` it creates and runs on. It provides `newData()`, a `SerializerHandler<D>` (saving through ValueInput/ValueOutput) and a `SyncHandler<D>` (syncing through a ByteBuf)
- `SkillData` the per-origin state, it holds no logic or serialization
- `SkillInstance<D>` held by the `SkillHolder`, wraps a Skill, its id and its data. Every hook (`onAdded`, `onRemoved`, `applyToEntity`, `removeFromEntity`) receives the instance, so a skill always gets its own typed data and its id

#### Data handlers
- `serializerHandler().read` is expected to return new data
- `syncHandler().decode` writes into existing data, so always call `newData()` first and decode into that. Do not use `SyncHandler.StreamCodecSyncHandler` for skills, its decode does nothing
- each skill's data is length prefixed when synced, so a skill the client does not know is skipped instead of breaking the rest of the sync

#### Accessing skills
```java
SkillInstance<?> instance = AscensionOriginSourceHelper.getSkill(source, skillId);
//narrow to a concrete skill class to get typed data
SkillInstance<PassiveSkill.Data> passive = instance.as(PassiveSkill.class);
```
For toggleable skills use `ToggleableSkills` (`isEnabled`, `enable`, `disable`, `tick`), it handles the typing for you.

Skills are added and removed with an owner (`AscensionOriginSourceHelper.addSkill(source, skill, owner)`), a skill is only removed once every owner has removed it.
After changing a skill's data call `AscensionOriginSourceHelper.markSkillDirty(source, skillId)`, partial syncs only send dirty and removed skills.

#### Castable skills
A `CastableSkill<D, C, E>` can be slotted in the hot bar and cast. `C` is the `CastData` of a single cast, `E` is the `EquipSkillData` kept while the skill is slotted (use `EquipSkillData.Empty` for none).

- `SkillSlot<D, E>` wraps a slotted skill. It receives `onEquip`/`onUnequip`, and `onSelected`/`onUnselected` when the slot gains or loses selection (both sides, useful for UI). `getSkillData()`/`markSkillDataDirty()` reach the owner's skill data, `markEquipDataDirty()` resyncs the hot bar
- `CastingSkillInstance<D, C, E>` wraps a cast. It holds the cast data, the equip data of the slot it was cast from, the current phase and the ticks into that phase
- a phase is just an `Identifier`. `startCast` sets the first phase (or ends the cast for an instant skill), `tickCast` decides what each phase does and moves between phases with `setPhase`, and the cast ends with `end(reason)`. `endCast` runs once it has ended, for any reason
- `getPhaseTicks()` is the number of ticks completed in the current phase, it only advances while the cast continues. It is tracked by the server and synced with the phase, so clients render from it
- read the cast input with `isInputHeld()` rather than the action manager directly. It reads the caster's zenithlib `ActionManager`, which every living entity has: players hold it with the cast key, a boss or mob AI calls `actionStart`/`actionEnd` with `CastingSkillInstance.CAST_INPUT` itself
- `SkillCastEvent` (`Start.Pre` cancellable, `Start.Post`, `PhaseChanged`, `End`) is posted on the server only
- any `LivingEntity` can cast through its `SkillCaster` (`SkillCaster.of(entity).startCast(...)`). Players additionally have a `SkillCastHandler` holding the hot bar, synced only to that player
- the cast is synced to everyone tracking the caster when it starts, ends, changes phase or its cast data changes. Clients advance the phase ticks between syncs, only the casting player's own client runs skill logic (prediction), other clients only display the cast

### Techniques
A technique is a registry entry (`data/<namespace>/ascension/techniques/`) that holds the configuration and logic, the per-origin state lives in its `TechniqueData`. It follows the same pattern as skills.

A technique is split into 3 parts
- `Technique<D>` the registry entry, `D` is the `TechniqueData` it creates and runs on. It provides `newData()`, a `SerializerHandler<D>` (saving through ValueInput/ValueOutput) and a `SyncHandler<D>` (syncing through a ByteBuf)
- `TechniqueData` the per-origin state, it holds no logic or serialization
- `TechniqueInstance<D>` held by the `TechniqueHolder`, wraps a Technique, its id and its data. Every hook (`onAdded`, `onRemoved`, `applyToEntity`, `removeFromEntity`) receives the instance, so a technique always gets its own typed data and its id

`getName` and `getDescription` receive the typed data so they can change with custom progression. The data is `null` when the technique is shown without an owner (technique manuals, tooltips), so always handle that case. Use `instance.getName()` when you have an instance.

#### Data handlers
- `serializerHandler().read` is expected to return new data
- `syncHandler().decode` writes into existing data, so always call `newData()` first and decode into that. Do not use `SyncHandler.StreamCodecSyncHandler`, its decode does nothing
- each technique's data is length prefixed when synced, so a technique the client does not know is skipped instead of breaking the rest of the sync

#### Accessing techniques
```java
TechniqueInstance<?> instance = AscensionOriginSourceHelper.getTechnique(source, techniqueId);
//narrow to a concrete technique class to get typed data
TechniqueInstance<SimpleTechnique.Data> simple = instance.as(SimpleTechnique.class);
```
Techniques are added with `AscensionOriginSourceHelper.addTechnique(source, techniqueId)`, which checks the technique's requirements, or `addTechnique(source, instance, checkRequirements)` to add an instance you created yourself.
After changing a technique's data call `AscensionOriginSourceHelper.markTechniqueDirty(source, techniqueId)`, partial syncs only send dirty and removed techniques.

`TechniqueEvent` (`Added.Pre`/`Removed.Pre` cancellable, `Added.Post`, `Removed.Post`) carries the `TechniqueInstance`.

### Bloodlines
Bloodlines follow the same pattern as skills and techniques.
- `Bloodline<D>` the registry entry (`data/<namespace>/ascension/bloodlines/`), provides `newData()`, a `SerializerHandler<D>` and a `SyncHandler<D>`
- `BloodlineData` the per-origin state. Every bloodline tracks a purity (`getPurity`/`setPurity`), purity progression actions and conditions rely on it
- `BloodlineInstance<D>` held by the `BloodlineHolder`, every hook (`onAdded`, `onRemoved`, `purityUp`, `purityDown`, `applyToEntity`, `removeFromEntity`) receives it. `onAdded`/`onRemoved` return the paths the bloodline wants to add or remove, they are owned by the bloodline's id

Change purity with `instance.handlePurityChange(source, newPurity)`, it clamps the value and steps through every purity in between so each step runs its actions.

```java
BloodlineInstance<?> instance = AscensionOriginSourceHelper.getBloodline(source, bloodlineId);
BloodlineInstance<SimpleBloodlineData> simple = instance.as(SimpleBloodline.class);
```
`AscensionOriginSourceHelper.addBloodline(source, instance, checkRequirements)` adds the instance, if the bloodline is already held its purity is merged into the held one instead. After changing a bloodline's data call `markBloodlineDirty`.

### Paths
Paths follow the same pattern, but the instance also exposes the realm and progression queries everything else uses.
- `Path<D>` the registry entry (`data/<namespace>/ascension/paths/`). It holds the realm definitions **and all the progression logic**: `progress`, `changeRealm`, `simulateProgression`, `removeFromSource` and the queries that depend on its definitions (`getMaxProgress`, `canProgress`, `canBreakthrough`, `getNextRealm` ...)
- `PathData` the per-origin state, it exposes the read only realm and progress getters (`getCurrentMajorRealm`, `getCurrentMinorRealm`, `getCurrentRealm`, `getProgress`)
- `PathInstance<D>` held by the `PathHolder`. It forwards every query and action to its path, so callers use `instance.progressPath(...)`, `instance.getNextRealm()`, `instance.handleRealmChange(...)` without knowing the path type

The instance is passed as the context data of the path's progress actions, `RealmChangeAction`/`RealmChangeActionCondition` read the realm from it.

`SimplePath` keeps its state in `SimplePathData`, whose fields and mutators are package private: only `SimplePath` can change them. Code outside the package narrows the instance and calls the path:
```java
PathInstance<SimplePathData> simple = instance.as(SimplePath.class);
((SimplePath) simple.getPath()).limitBreakRealm(source, simple, majorRealm, ownerId);
```
Paths are ownership counted (`addPath(source, pathId, owner)`), saved paths are cached until an owner adds them again and are simulated once the source finishes loading. After changing a path's data call `markPathDirty`.

#### Foundations
A foundation is its own path of type `ascension:dao_foundation_path` (`DaoFoundationPath`, `impl/core/path/dao_foundation/`), naming its parent with `parent`. The shipped ones are `paths/dao_foundation/{body,essence,soul}.json`, generated from the parents' realm costs.
```json
{
  "type": "ascension:dao_foundation_path",
  "name": { "translate": "ascension.path.dao_foundation.essence.name" },
  "description": { "translate": "ascension.path.dao_foundation.essence.desc" },
  "parent": "ascension:foundation/essence",
  "migration_tier": 2,
  "realms": [
    { "name": { "translate": "ascension.path.foundation.essence.realm.0.name" }, "minor_realms": [
      { "name": { "translate": "ascension.dao_foundation.tier.weak" }, "progress": 37796, "stat_scale": -0.5 },
      { "name": { "translate": "ascension.dao_foundation.tier.flawed" }, "progress": 75593, "stat_scale": -0.1 },
      { "name": { "translate": "ascension.dao_foundation.tier.normal" }, "progress": 113389, "stat_scale": 0.05 },
      { "name": { "translate": "ascension.dao_foundation.tier.strong" }, "progress": 151186, "stat_scale": 0.25 },
      { "name": { "translate": "ascension.dao_foundation.tier.peerless" }, "progress": 0, "stat_scale": 0.5,
        "requires": { "parent_minor_realm_below": 1, "max_impurities": 0 } }
    ] }
  ]
}
```
| Field | Meaning |
|---|---|
| `parent` | The parent path |
| `migration_tier` | Optional, default `2`. The tier players who held the parent before foundations existed get for every major realm they hold (Normal) |
| `realms` | One tier ladder per parent major realm, in order. With fewer entries than the parent has major realms, the last one is reused |
| `stat_scale` | Optional on any minor realm, default `0`. While the tier is held, the parent's foundation-scaled stats for that major realm are multiplied by `1 + stat_scale` |
| `authority` | Optional on any minor realm, default `0`. Authority stages (minor realms) the parent's channel gains while this tier is held in the parent's current major realm. Negative for a weak foundation. See Authority bonuses below |
| `requires` | Optional. Checked when breaking through into the tier: `parent_minor_realm_below` (the parent's minor realm must be lower, `1` = still at low) and `max_impurities` (medicinal impurities at most this). Until both pass, progress stays full and the player is told why |

How it behaves:
- **One major realm per parent major realm**, its minor realm is the tier. Only the parent's current major realm can be built. A new parent major realm starts at the first tier (Weak). Past tiers are kept for good.
- **Building.** While cultivation is suppressed (the Foundation mode of a manual, see `ASCENSION_SKILLS.md`), `CultivationUtil.cultivate` sends the progress to the foundation (`CultivationUtil.receiver`). A full or blocked foundation loses the qi rather than sending it to the parent. Progress sources check `receiver(...).canProgress()`. Tiers break through on their own once their requirements pass. The top tier never progresses.
- **Stats.** The parent opts in with `ascension:give_scaled_realm_stats_using_dao_foundation`, the same body as `give_scaled_realm_stats`. It splits the total into each major realm's share and scales each share by that realm's tier. Without a foundation it gives exactly the plain total. A tier change re-runs only these actions (`ProgressActionHolder.runMatching`).
- **Players only.** `DaoFoundationService` grants the foundation when the parent is added to an origin attached to a `ServerPlayer`, or when a saved foundation waits in the cache while loading. Mobs never get one. Players who held the parent before foundations existed get it once on login, at `migration_tier`, with suppression switched off.
- **Paths menu.** Dao Foundation paths are left out of the path list. The selected path shows its Dao Foundation as the vertical bar right of the information panel (`DaoFoundationBar`): it fills bottom-up from Weak to Peerless in the colour of the tier held (sprites at u 175 + 11 per tier, v 184, 9x84 in `path_menu.png`), and its tooltip names the tier and the progress to the next.

#### Authority bonuses

Combat authority (`CultivationAuthority`, used by `AuthorityCombat` and `/authority`) starts from the realm curve in `config/realm_effectiveness/default.json` for each base path (body, essence, soul). Bonus **stages** then move it up or down. One stage is worth one minor realm of the current major realm, times that realm's `authority_efficiency` (below).

Stages per channel come from:

| Source | How it is given | How it adds up |
|---|---|---|
| Dao Foundation tier | `authority` on the tier (above), for the parent's current major realm only | As is |
| Techniques, physiques, skills | Path bonus category `ascension:authority` on the base path (`give_path_bonuses`, a physique's `path_bonus`) | Summed |
| Bloodlines | Path bonus category `ascension:bloodline_authority` (`give_path_bonuses_using_purity`, so it is already scaled by purity) | The strongest counts fully, each next one half as much (100/50/25/12.5%). Negative entries count fully |

The total then passes the soft cap from the curve JSON: it counts fully up to `authority_soft_cap` (default `3.0`) and eases toward `authority_ceiling` (default `3.75`) without reaching it. The ceiling is the knob for how often a lower realm can win. Negative totals are not capped. A positive total is then multiplied by `authority_efficiency`, one number per major realm (one number or a list, the last entry reused, default `1`). It makes the higher realms harder to bridge: better items arrive there, and one realm up is a far bigger multiplier (×500 at realm 10 against ×2 at realm 0). `/authority <entity>` prints each channel's stages after the cap and the efficiency.

The last major realm has no next anchor, so it grows by `terminal_growth`. Keep it at least the previous realm's growth (realm 10's ×500), or a stage is suddenly worth less after the breakthrough and authority drops.

In combat, builds close realm gaps but don't widen them. `AuthorityCombat` splits each channel's attacker/defender ratio into the realm part (the curve alone) and the build part (the stages). A build part that pushes against the realm part (a lower realm bridging up, or the defender's build doing so) counts fully until both sides are even. Whatever is left over, a build part that points the same way as the realm part, and any build gap between two fighters of the same realm, count only at `authority_surplus` (0 to 1, default `1` = always fully; the default JSON uses `0.25`). At realm 10, a full build against an unbuilt player of the same realm goes from about ×38 per hit to ×2.5, while bridging up a realm is unchanged. Mobs have no stages, so they count as unbuilt. The damage trace shows both the full and the realm-only authority of each side.

Values by rank. Every findable Profound-and-up bloodline, physique and technique carries them, on the base path(s) it names (a bloodline or physique with only elemental paths uses essence). Ordinary is 0, so Ordinary items carry nothing. A bloodline's entry is written **per purity point** (`give_path_bonuses_using_purity` multiplies by the raw purity, 1 to 100), so a Heaven bloodline's 0.25 is written `0.0025`:

| | Ordinary | Profound | Heaven | Saint | God | Heaven's Path |
|---|---|---|---|---|---|---|
| Technique | 0 | 0.15 | 0.35 | 0.6 | 0.85 | 1.1 |
| Physique | 0 | 0.1 | 0.25 | 0.4 | 0.6 | 0.8 |
| Bloodline (at full purity) | 0 | 0.1 | 0.25 | 0.45 | 0.65 | 0.85 |

Dao Foundation tiers: Weak -0.35, Flawed -0.20, Normal +0.05, Strong +0.60, Peerless +1.0.
- **Reloads keep tiers.** A foundation applies nothing itself, so its `simulateProgression`/`removeFromSource` do nothing and `changeRealm` only moves the tier inside the current major realm (`/cultivation` on the foundation path sets a tier for testing). Only a genuine drop of the parent's major realm (`PathInstance.handleRealmChange` posts `PathMajorRealmLostEvent`) discards the lost realms' foundations, so climbing back up rebuilds them from Weak.
- Foundation paths have no `actions`.

#### Path interactions and affinity
Interactions are stored in the `ConfigurationDataMaps.PATH_INTERACTIONS` data map on the path registry, keyed by the target path. Read them through `PathInteractionHelper`:
- `getInteractions(access, target)` and the typed `getInteractions(access, target, type)` / `getRelated` / `getGenerative` / `getDestructive`
- `getInteractionsFrom(access, source[, type])`, which scans the data map for interactions a path causes
- `getInteraction(access, source, target)` and `hasInteraction(access, source, target[, type])`

The interaction methods on `Path` (`getAllTargetInteractions`, `hasSourceInteraction`, ...) are defaults that call the helper.

Raw affinity lives in the `ascension:affinity` path bonus category. Use `PathInteractionUtil` instead of reading it directly when the interactions should apply:
- `getEffectiveAffinity(entity, path)` or `getEffectiveAffinity(access, PathBonusProvider | ToDoubleFunction<Identifier>, path)` applies related, generative and destructive interactions (formula in `DATAPACK_HELP.md#path-interactions`). It works for any provider, including chunk affinity.
- `getPathMultiplier(provider, category, path)` returns `1 + bonus` for every other category. These never interact with other paths.
- `getCollisionMultiplier(attacker, defender, path)` compares both sides' effective affinities when a path-tagged attack lands. `AscensionDamageHandler` applies it automatically to any damage carrying an `AscensionDamageTypeHolders.PATH` holder.

The tuning constants (`C`, `W`, `T_MAX`) are at the top of `PathInteractionUtil`.
