# Ascension Skills
This page documents the datapack format used to create Ascension skills and techniques.

It is written for content authors first. The intended workflow is:

**idea → skill JSON → technique JSON → game**

Most normal content should require no Java. Active skills are assembled from targeting, cast behaviour, costs, and ordered actions. Passive skills are assembled from levels, modifiers, and optional triggers. Techniques grant skills through their `on_added` actions.

## Quick links
- [Files and workflow](#files-and-workflow)
- [Active skills](#active-skills)
- [Cast modes and mastery](#cast-modes-and-mastery)
- [Advanced active skills](#advanced-active-skills)
- [Passive skills](#passive-skills)
- [Runtime conditions](#runtime-conditions)
- [Scheduled actions and variables](#scheduled-actions-and-variables)
- [State and form passives](#state-and-form-passives)
- [Golden core forming skills](#golden-core-forming-skills)
- [Absorption cultivation skills](#absorption-cultivation-skills)
- [Techniques](#techniques)
- [Scaled values](#scaled-values)
- [Targeting](#targeting)
- [Actions and definitions](#actions-and-definitions)
- [Damage](#damage)
- [Fx actions](#fx-actions)
- [Runtime objects](#runtime-objects)
- [Datapack resources](#datapack-resources)
- [Visuals and particle fields](#visuals-and-particle-fields)
- [Complete miniature technique](#complete-miniature-technique)
- [Complete aura skills](#complete-aura-skills)
- [Glossary](#glossary)

# Files and workflow
| Content | Path |
|---|---|
| Skills | `data/<namespace>/ascension/skills/...` |
| Techniques | `data/<namespace>/ascension/techniques/...` |
| Runtime visuals | `data/<namespace>/ascension/skill_system/visuals/...` |
| Beam definitions | `data/<namespace>/ascension/skill_system/runtime/beams/...` |
| Datapack resources | `data/<namespace>/ascension/skill_system/resources/...` |
| Textures | `assets/<namespace>/textures/...` |
| Models | `assets/<namespace>/models/...` |

`data/example/ascension/skills/fire/sun_lance.json` becomes `example:fire/sun_lance`.

Useful shipped references:
```text
skills/castable/sword_projection.json
skills/castable/celestial_constellation_circulation/aquila_crossing.json
skills/castable/cultivation/celestial_constellation_circulation.json
skills/passive/sustained_spirit.json
techniques/3_heaven/celestial_constellation_circulation.json
```

Normal workflow:
1. Choose `ascension:active` or `ascension:passive`.
2. Add only the behaviour the skill actually needs.
3. Use fixed numbers until something genuinely needs scaling.
4. Put reusable gameplay objects in `definitions`.
5. Put reusable presentation in runtime visual files.
6. Grant the skill from a technique's `on_added` list with `ascension:grant_skills`.

| Skill type | Use it for |
|---|---|
| `ascension:active` | Instant, charge, channel, combat, movement, projectile, and cultivation skills |
| `ascension:active_advanced` | Everything `ascension:active` does, plus clean-up for auras, followers, and other effects that outlive the cast |
| `ascension:passive` | Always-on, levelled, toggleable, defensive, resource, projectile, and attack-triggered passives |
| `ascension:absorption_cultivation` | Hold-to-absorb skills that take in blocks and items to cultivate a path, or to evolve a physique or bloodline |

# Active skills
Minimal active skill:
```json
{
  "type": "ascension:active",
  "name": "Pulse",
  "description": "Releases a short burst of force.",
  "actions": [{ "type": "ascension:damage", "base": 6 }]
}
```

Targeting defaults to the caster, cooldown defaults to `0`, and cost is optional.

Typical active skill:
```json
{
  "type": "ascension:active",
  "name": "Radiant Palm",
  "description": "Strike a nearby enemy with spiritual force.",
  "target": { "type": "ascension:ray", "range": 8 },
  "actions": [
    {
      "type": "ascension:damage",
      "base": { "base": 8, "per_mastery": 2 },
      "stats": { "ascension:spirit": 0.4 }
    },
    {
      "type": "ascension:sound",
      "subject": "target",
      "sound": "minecraft:block.amethyst_block.hit",
      "pitch": 1.3
    }
  ],
  "cost": { "resource": "ascension:qi", "amount": 12 },
  "cooldown": 40
}
```

| Root field | Default | Meaning |
|---|---|---|
| `name`, `description` | Required | Display text or translated components |
| `definitions` | Empty | Local reusable gameplay definitions |
| `cast` | Instant | Instant, charge, or channel behaviour |
| `target` | Self | Entity or position targeting |
| `require_targets` | `true` | Whether no target fails execution |
| `actions` | Empty | Ordered behaviour list |
| `cost` | Empty | One resource cost or a list |
| `cooldown` | `0` | Cooldown in ticks |
| `mastery_cap` | `initiate` | Base mastery ceiling |
| `mastery_xp` | Default curve | Optional XP overrides |

One cost:
```json
"cost": { "resource": "ascension:qi", "amount": 12 }
```
Multiple:
```json
"cost": [
  { "resource": "ascension:qi", "amount": 12 },
  { "resource": "ascension:stamina", "amount": 6 }
]
```
Costs default to `ascension:consume` from `ascension:skill_casting`. Actions execute in list order.

# Cast modes and mastery
All active skills share one cast runtime.

## Instant
Instant is the default, so omit `cast`.

## Charge
Charge builds progress from `0.0` to `1.0`.
```json
"cast": {
  "mode": "charge",
  "minimum_ticks": 10,
  "maximum_ticks": 60,
  "cost": {
    "resource": "ascension:qi",
    "cumulative_cost": { "base": 4, "charge": 16 },
    "release_on_failure": true
  },
  "movement": { "horizontal_drag": 0.7, "disable_sprinting": true },
  "interruption": {
    "damage_threshold": 12,
    "accumulation_window": 20,
    "release_after_minimum": false
  }
}
```
`cumulative_cost` is the total that should have been paid at the current charge; each tick pays only the increase.

## Channel
Channel repeatedly resolves target, root costs, and actions while held.
```json
"cast": {
  "mode": "channel",
  "maximum_ticks": 200,
  "movement": { "horizontal_drag": 0.35, "disable_sprinting": true }
}
```
If `maximum_ticks` is omitted or `0`, the channel may continue until released or stopped. Cultivation is a channelled active skill using `ascension:cultivate`.

Charge/channel stages may contain `threshold`, `particle_field`, and periodic `sounds`.

## Animation
A cast may play a player animation on its caster for as long as it lasts (Player Animation Library, files in
`assets/<namespace>/player_animations/`; the id is the animation's name inside the file, not the file name):
```json
"cast": {
  "mode": "channel",
  "animation": {
    "id": "ascension:meditate",
    "seated_from": 2.0,
    "end": "ascension:meditate_end",
    "seated_end": "ascension:meditate_land"
  }
}
```
`animation` can also be just the id (`"animation": "ascension:meditate"`). `seated_from` is the second to start at when
the caster is already sitting on a cushion, skipping a sit-down at the start of the animation (default `0`). `end` plays
once when the cast stops (standing back up), and `seated_end` when it stops on a cushion (floating back down, holding the
seated pose); without them the player snaps back. Endings can be made from the intro with `convert.js --reverse`.
`seated_only: true` plays the animation only on a cushion. Off a cushion, a cast animation (or its `end`) is cut off as
soon as the player moves or is hit, and stays off until that cast ends. All cultivation skills use `ascension:meditate`
with `seated_only` and `seated_end` (people often walk around while cultivating, which looked odd mid-meditation). Every client plays it from the cast state it already has, so nothing extra is
synced. A player on a cushion who isn't casting shows `ascension:sit_crosslegged`.

## Mastery
| Rank | JSON | Default XP |
|---|---|---:|
| Initiate | `initiate` | Starting rank |
| Minor Mastery | `minor_mastery` | 100 |
| Major Mastery | `major_mastery` | 300 |
| Perfection | `perfection` | 900 |
| Transcendence | `transcendence` | 2500 |

Using the skill trains it toward its accessible mastery cap.

Optional per-skill curve:
```json
"mastery_xp": {
  "minor_mastery": 80,
  "major_mastery": 250,
  "perfection": 700,
  "transcendence": 1800
}
```

`mastery` uses raw rank `1..5`; `per_mastery` counts ranks above Initiate:
```json
"base": { "base": 10, "per_mastery": 2 }
```
This resolves to `10, 12, 14, 16, 18`.

Use a mastery gate for new behaviour:
```json
{
  "type": "ascension:mastery_gate",
  "minimum": "major_mastery",
  "actions": [{ "type": "ascension:stagger", "amount": 20 }]
}
```

# Advanced active skills
`ascension:active_advanced` is `ascension:active` plus lifecycle handling for long-lived effects. It accepts **every** field of `ascension:active` (cast, target, actions, cost, cooldown, mastery, definitions...) and adds two:

| Extra field | Default | Meaning |
|---|---|---|
| `on_remove` | Empty | Actions run on every entity holding the skill when the skill is removed from them |
| `end_auras_on_remove` | `true` | Auras this skill started end quietly when the skill is removed or detached from the entity |
| `block_list` | Empty | Blocks the skill may highlight, with outline colours, unlocked by mastery. Read by [`ascension:tremor_sense`](#tremor_sense) |
| `cast_requirements` | Empty | Conditions that must hold for the skill to start, each with the message shown when it fails |

```json
{
  "type": "ascension:active_advanced",
  "name": "Foxfire Manipulation",
  "description": "Summon foxfire orbs that circle you and burn nearby enemies.",
  "cooldown": 900,
  "mastery_cap": "transcendence",
  "actions": [ { "type": "ascension:aura", "key": "example:foxfire", "duration": 600 } ],
  "on_remove": [ { "type": "ascension:message", "message": "The foxfire fades." } ]
}
```

### Cast requirements
`cast_requirements` is a list of [runtime conditions](#runtime-conditions), each with the message the player sees when it fails. They are checked every time the skill is cast, before cooldown and cost, so the player is told what is missing.

```json
"cast_requirements": [
  {
    "condition": { "type": "ascension:holding_item", "hand": "main_hand", "tag": "minecraft:swords" },
    "message": "You need a sword in your hand."
  }
]
```

`condition` is any runtime condition (`all_of`, `any_of`, `not`, `health`, `resource`, `entity_state`...). `message` is text and defaults to "Requirements not met". `ascension:holding_item` is new:

| Field | Default | Meaning |
|---|---|---|
| `subject` | `caster` | Whose hands are checked |
| `hand` | `main_hand` | `main_hand`, `off_hand`, or `either` |
| `tag` | None | Any item in this item tag |
| `items` | Empty | Or any of these item IDs. With both a tag and a list, either match counts |

### Block list
`block_list` names the blocks a sensing skill can reveal and the outline colour of each. It can be a plain list (every entry is available from the start), or an object keyed by mastery rank where **each rank adds** its entries to the ones below it.

```json
"block_list": {
  "initiate": [ "#minecraft:coal_ores, #D0D0D0", "minecraft:red_mushroom, #E04848" ],
  "minor_mastery": [ "#minecraft:gold_ores, #FFD83A" ],
  "major_mastery": [ { "tag": "minecraft:diamond_ores", "color": "#4AEDD9" } ],
  "perfection": [ { "block": "minecraft:ancient_debris", "color": "#A86A55" } ]
}
```
```json
"block_list": [ "minecraft:coal_ore, #D0D0D0", "minecraft:diamond_ore, #4AEDD9" ]
```

An entry is either a string `"block_or_#tag, #RRGGBB"` or an object with `block` or `tag` and an optional `color`. A leading `#` on the name makes it a block tag. The colour is optional and defaults to white. Ranks are the usual mastery ranks (`initiate`, `minor_mastery`, `major_mastery`, `perfection`, `transcendence`). A block ID that does not exist is ignored, so you can list blocks from mods that may not be installed. When an entry for a block appears twice, the first one wins, and a direct block entry wins over a tag.

Use it for any skill that leaves something running after the cast: [auras](#auras), followers, effects that follow the caster, timed destruction. The [Fx actions](#fx-actions) are registered globally, so a plain `ascension:active` skill can use them too; the difference is that only `active_advanced` cleans up the auras it started when the skill goes away.

# Passive skills
All normal passives use `ascension:passive`.
```json
{
  "type": "ascension:passive",
  "name": "Stone-Bone Foundation",
  "description": "Reinforces the cultivator's body.",
  "modifiers": [
    {
      "type": "ascension:defense",
      "flat_reduction": 1,
      "percentage_reduction": 0.08
    }
  ]
}
```

| Field | Default | Meaning |
|---|---|---|
| `levels` | `1` | Maximum numeric level |
| `level_cap` | `1` | Base accessible level cap |
| `level_xp` | Empty | XP for each next level |
| `modifiers` | Empty | Persistent/queried behaviour |
| `triggers` | Empty | Event-driven actions |
| `definitions` | Empty | Definitions used by triggers |
| `toggleable` | `false` | Player may enable/disable |
| `enabled_by_default` | `true` | Initial state |
| `upkeep` | Empty | Periodic resource cost |
| `state_group` | None | Exclusive group shared with other toggleable states/forms |
| `granted_skills` | `[]` | Skills owned while the state is enabled |
| `enable_conditions` | `[]` | Runtime conditions required to enable the state |
| `on_enable` | `[]` | Actions run when enabled |
| `on_disable` | `[]` | Actions run when disabled |

`"levels": 3, "level_xp": [100, 300]` means level `1→2` costs `100 XP` and `2→3` costs `300 XP`.

Built-in modifiers:
| Modifier | Purpose |
|---|---|
| `ascension:stats` | Stats and affinities |
| `ascension:defense` | Damage/stagger mitigation |
| `ascension:qi_shield` | Pay part of each hit with qi (or another resource) instead of health |
| `ascension:resources` | Resource transactions |
| `ascension:projectiles` | Normal projectile profiles |
| `ascension:weapon_damage` | Weapon, empty-hand/tag, arrow, or trident damage |
| `ascension:movement` | Flight, flying-speed, and fall-damage state |

Movement example:
```json
{
  "type": "ascension:movement",
  "allow_flight": true,
  "flight_speed_multiplier": 1.25,
  "no_fall_damage": true
}
```

Movement modifiers are applied while the passive is active. They are especially useful on toggleable states/forms.

Example defense:
```json
{
  "type": "ascension:defense",
  "flat_reduction": { "base": 0.5, "per_level": 0.5 },
  "percentage_reduction": { "base": 0.03, "per_level": 0.02 },
  "stagger_resistance": 0.15
}
```

Example qi shield (the Qi Coating passive uses this):
```json
{
  "type": "ascension:qi_shield",
  "share": 0.3,
  "cost_per_damage": 1.0
}
```

| Field | Default | Meaning |
|---|---|---|
| `share` | Required | Share of each matching hit (after defences) paid with the resource instead of health, 0 to 1 |
| `cost_per_damage` | `1.0` | Resource spent per point of damage absorbed |
| `resource` | `ascension:qi` | The resource that pays |
| `filter` | All damage | Same filter as `defense` (`include_damage_types`, `include_classifications`, ...) |

When the resource runs out, the shield absorbs only what it could pay for and the rest is taken as normal. Several shields apply one after another.

Weapon-damage matches:
```text
held_weapon
empty_hand_or_tag
arrow
trident
```

Passive triggers execute normal skill actions when their event fires.

Events:

```text
attack
damage_dealt
damage_taken
kill
skill_cast
resource_changed
```

Trigger fields:

| Field | Default | Meaning |
|---|---|---|
| `event` | Required | Event to react to |
| `weapon_tag` | None | Attack-only held-item tag filter |
| `allow_empty_hand` | `false` | Attack-only empty-hand match |
| `cooldown` | `0` | Trigger cooldown in ticks |
| `priority` | `0` | Higher-priority reactions run first |
| `cost` | Empty | Resource cost paid before actions |
| `conditions` | `[]` | Runtime conditions that must all pass |
| `actions` | `[]` | Ordered actions to execute |

```json
"triggers": [
  {
    "event": "damage_taken",
    "cooldown": 40,
    "conditions": [
      {
        "type": "ascension:health",
        "comparison": "at_most",
        "value": 0.5
      }
    ],
    "actions": [
      {
        "type": "ascension:resource",
        "resource": "example:resolve",
        "operation": "ascension:restore",
        "amount": 8
      }
    ]
  }
]
```

`attack` preserves the weapon-filter behaviour used by weapon passives and selects the highest-priority matching attack trigger. Other events run matching reactions in priority order and may expose a target and runtime variables to their conditions/actions.

Toggle/upkeep:
```json
"toggleable": true,
"enabled_by_default": false,
"upkeep": {
  "resource": "ascension:qi",
  "amount": { "base": 2, "per_level": 1 },
  "interval": 20
}
```
If upkeep cannot be paid, the passive disables.

# Runtime conditions
Runtime conditions are small tests used by `ascension:conditional`, passive triggers, and state/form enable checks.

Conditional action:

```json
{
  "type": "ascension:conditional",
  "condition": {
    "type": "ascension:health",
    "comparison": "at_most",
    "value": 0.5
  },
  "if_true": [
    { "type": "ascension:message", "message": "Low health branch." }
  ],
  "if_false": [
    { "type": "ascension:message", "message": "Normal branch." }
  ]
}
```

Built-in conditions:

| Type | Main fields |
|---|---|
| `ascension:all_of` | `conditions` |
| `ascension:any_of` | `conditions` |
| `ascension:not` | `condition` |
| `ascension:requirement` | `requirements` |
| `ascension:health` | `subject`, `comparison`, `value`, `percentage` |
| `ascension:resource` | `subject`, `resource`, `comparison`, `value`, `percentage` |
| `ascension:entity_state` | `subject`, `state`, `value` |
| `ascension:distance` | `comparison`, `value` |
| `ascension:variable` | `variable`, `comparison`, `value` |
| `ascension:random` | `chance` |
| `ascension:holding_item` | `subject`, `hand`, `tag`, `items` |

Comparisons:

```text
at_least, at_most, greater_than, less_than, equal
```

Entity states:

```text
sneaking, sprinting, airborne, on_fire, in_water
```

`health` uses a percentage by default. `resource` uses a raw amount by default; set `"percentage": true` to compare against `0.0..1.0` of the maximum. `random.chance` also uses `0.0..1.0`.

The requirement condition wraps the normal origin requirement system:

```json
{
  "type": "ascension:requirement",
  "requirements": [
    {
      "type": "ascension:has_physique",
      "physique": "example:iron_bloom"
    }
  ]
}
```

`ascension:variable` reads values already provided by the current runtime context. Current useful trigger values include:

```text
ascension:trigger/damage
ascension:trigger/resource_requested
ascension:trigger/resource_applied
ascension:trigger/resource_before
ascension:trigger/resource_after
ascension:trigger/resource_maximum
```

Damage triggers provide `trigger/damage`; resource-change triggers provide the resource transaction values. Cast contexts also expose normal cast variables such as `ascension:cast/progress`.

# Scheduled actions and variables
Actions may schedule normal nested actions for later execution.

Delay:
```json
{
  "type": "ascension:delay",
  "ticks": 20,
  "actions": [
    { "type": "ascension:message", "message": "One second later." }
  ]
}
```

Repeat:
```json
{
  "type": "ascension:repeat",
  "times": 4,
  "interval": 5,
  "actions": [
    { "type": "ascension:particles", "particle": "minecraft:electric_spark", "count": 4 }
  ]
}
```

`repeat` schedules the first run after one `interval`; it does not execute an immediate extra copy.

Runtime variables use an ID and may be set, added, or multiplied:

```json
{
  "type": "ascension:variable",
  "variable": "example:power",
  "operation": "set",
  "value": 4
}
```

Operations:
```text
set, add, multiply
```

Variables remain available to later actions in the same execution and are carried into delayed/repeated actions. Read one through a runtime condition or the normal `ascension:context` ScaledValue source:

```json
{
  "base": 0,
  "terms": [
    {
      "source": {
        "type": "ascension:context",
        "key": "example:power"
      },
      "scale": 2
    }
  ]
}
```

# State and form passives
Toggleable passives can act as persistent states, stances, transformations, or forms.

```json
{
  "type": "ascension:passive",
  "name": "Resolve Form",
  "description": "Maintains a focused combat state.",
  "toggleable": true,
  "enabled_by_default": false,
  "state_group": "example:combat_form",
  "granted_skills": ["example:resolve_burst"],
  "enable_conditions": [
    {
      "type": "ascension:resource",
      "resource": "example:resolve",
      "comparison": "at_least",
      "value": 10
    }
  ],
  "upkeep": {
    "resource": "example:resolve",
    "amount": 3,
    "interval": 20
  },
  "on_enable": [
    { "type": "ascension:message", "message": "Resolve Form enabled." }
  ],
  "on_disable": [
    { "type": "ascension:message", "message": "Resolve Form disabled." }
  ]
}
```

When one enabled passive has a `state_group`, enabling another passive with the same group disables the previous one. Modifiers and `granted_skills` remain active only while the state is enabled. `enable_conditions` are checked when enabling; upkeep failure disables the state normally.

Persistent form visuals use `ascension:persistent_visual`:

```json
"on_enable": [
  {
    "type": "ascension:persistent_visual",
    "key": "example:form_aura",
    "visual": "example:form_aura"
  }
],
"on_disable": [
  {
    "type": "ascension:persistent_visual",
    "action": "remove",
    "key": "example:form_aura"
  }
]
```

`key` identifies the owned visual instance. Persistent visuals are restored when an enabled passive is attached to the player again, without replaying unrelated enable actions.

# Golden core forming skills
A castable skill that forms a golden core by triggering a path's manual golden core tribulation. It is instant and grants nothing itself, see `ASCENSION_GOLDEN_CORES.md` for the full flow.
```json
{
  "type": "ascension:golden_core_forming",
  "name": "Condense Golden Core",
  "description": "Call down the tribulation that tempers your golden core.",
  "golden_core": "ascension:test_core",
  "path": "ascension:foundation/essence",
  "realm": { "major": 1, "minor": 2 },
  "cast_time": 60
}
```
| Field | Meaning |
|---|---|
| `golden_core` | The golden core the tribulation forms, replacing the tribulation's `default_golden_core` |
| `path` | The path that must be cultivated, and that the core tracks |
| `realm` | The realm the path must be at exactly, its tribulation must be an `ascension:golden_core` tribulation with `"tribulation_mode": "manual"` |

| `cast_time` | Optional, default `0`. Ticks the cast input must be held before the tribulation starts, releasing early cancels the cast. `0` starts it straight away |

The cast fails unless the path is held, at exactly `realm`, and that realm's tribulation is ready to be triggered (progress is full and no tribulation is running). The tribulation only starts once the cast completes, and readiness is checked again at that point. Taking damage does not interrupt the cast.

# Absorption cultivation skills
A castable skill that absorbs blocks around the player and/or the item in their hand. Everything absorbed either gives progress on a path, or evolves a physique or bloodline (see `ASCENSION_PHYSIQUES.md` and `ASCENSION_BLOODLINES.md`). It is cast like an active skill: equip it and hold the cast input to absorb, releasing the input ends the cast.
```json
{
  "type": "ascension:absorption_cultivation",
  "name": "Earth Absorption",
  "description": "Draw the strength of stone and treasure into the body.",
  "path": "ascension:foundation/body",
  "cooldown": { "base": 200 },
  "environment_absorption_type": [
    {
      "radius": 3,
      "shape": "sphere",
      "breaking_animation": true,
      "evolution_type": true
    },
    {
      "time_needed": 15
    },
    {
      "blocks": ["minecraft:stone, 5", "minecraft:amethyst_block, 25"],
      "block_tags": ["minecraft:base_stone_overworld, 10"]
    }
  ],
  "item_absorption_type": [
    {
      "evolution_type": true,
      "cultivation_type": true
    },
    {
      "time_needed": 20
    },
    {
      "items": ["minecraft:diamond, 40", "minecraft:nether_star, 500"],
      "item_tags": ["minecraft:swords, 100"]
    }
  ]
}
```
| Field | Default | Meaning |
|---|---|---|
| `name`, `description` | Required | Display Components |
| `path` | Required | The path the absorbed progress goes to. The cast fails if the player does not have it |
| `cooldown` | `0` | Ticks before the skill can be cast again, a ScaledValue. Starts when a cast ends by releasing the input |
| `environment_absorption_type` | None | Blocks around the player that are absorbed |
| `item_absorption_type` | None | The item in the main hand that is absorbed |

At least one of `environment_absorption_type` and `item_absorption_type` is required.

Both sections are written as a list of objects. The fields of all the objects are merged, so they can be spread over several objects or put in one, and a single object instead of a list works too. Later objects override earlier ones for single values, and `blocks`, `block_tags`, `items` and `item_tags` add up. `enviroment_absorption_type` (the old spelling) is accepted as well.

## Blocks
| Field | Default | Meaning |
|---|---|---|
| `radius` | `2` | How far from the player a block can be, `1` to `8` |
| `shape` | `sphere` | `sphere` or `cube`, the player is in the middle of it |
| `breaking_animation` | `true` | Shows the vanilla block breaking animation while the block is absorbed |
| `time_needed` | `20` | Ticks one block takes to absorb |
| `evolution_type` | `false` | Lets an absorbed block act as an `absorb_catalyst` of an evolution |
| `blocks` | `[]` | Block IDs and the progress each gives |
| `block_tags` | `[]` | Block tag IDs and the progress each gives. A direct `blocks` entry wins over a tag |

`sphere` takes every block whose distance from the player is at most `radius`. `cube` takes every block no further than `radius` on each axis, which is a cube with sides of `radius * 2 + 1` blocks. The block the player is standing on is never absorbed with either shape. Blocks beneath and around it are fine.

The nearest absorbable block is taken first, one at a time. Air, unbreakable blocks and blocks with a block entity (chests, furnaces and so on) are skipped. The block is removed without dropping anything once it has been absorbed. If the player moves too far away, or onto the block, the absorption starts again.

## Items
| Field | Default | Meaning |
|---|---|---|
| `cultivation_type` | Required | `true` makes an absorbed item give its progress on the path, `false` does not allow cultivating with items |
| `evolution_type` | `false` | Lets an absorbed item act as an `absorb_catalyst` of an evolution |
| `time_needed` | `20` | Ticks one item takes to absorb |
| `items` | `[]` | Item IDs and the progress each gives |
| `item_tags` | `[]` | Item tag IDs and the progress each gives. A direct `items` entry wins over a tag |

The item has to be in the main hand while the skill is held. One item is used up per absorption (creative players keep it).

## Entries
`blocks`, `block_tags`, `items` and `item_tags` are lists of strings written as an ID and the progress it gives, separated by a comma. The progress can be left out and is then `1`.

```json
"blocks": ["minecraft:stone, 5", "ascension:frost_silver_block, 10"],
"item_tags": ["minecraft:swords, 100"]
```

## Cultivate or evolve
An absorbed item or block does one of two things, never both at once:

1. If it can evolve something the player has right now, it evolves it. That needs `evolution_type`, the ID listed in the `absorb_catalyst` of the player's evolution physique or bloodline, and every requirement of that evolution met.
2. Otherwise it gives its progress on `path` (always for blocks, only with `cultivation_type` for items), as long as the path can still progress.

If it can do neither, it is not absorbed and the item or block is left alone.

# Techniques
A technique is a generic source that grants skills (and stats or path bonuses) through its `on_added` actions. It is not tied to a path.
```json
{
  "type": "ascension:simple_technique",
  "name": "Ember Body Art",
  "description": "Tempered breath circulates through flesh and blood.",
  "on_added": [
    {
      "type": "ascension:grant_skills",
      "skills": [
        "example:ember_body/cultivation",
        "example:ember_body/iron_pulse",
        "example:ember_body/scarlet_step"
      ]
    }
  ]
}
```

Every skill is granted when the technique is learned, owned by the technique's ID, and removed again when the technique is removed.

| Technique field | Meaning |
|---|---|
| `on_added` | Progression actions run on learn, reversed on removal |
| `requirements` | Acquisition requirements |
| `item_tooltip` | Technique manual presentation |

See `ASCENSION_TECHNIQUES.md` for the full technique format, including `ascension:connected_technique` for techniques that need a physique, bloodline or path first.

# Scaled values
Many numeric fields accept a `ScaledValue`.

Fixed:
```json
"cooldown": 40
```
Common scaling:
```json
"cooldown": { "base": 80, "per_mastery": -10, "minimum": 20 }
```

| Shorthand | Reads |
|---|---|
| `mastery` | Raw active mastery `1..5` |
| `per_mastery` | Ranks above Initiate `0..4` |
| `level` | Raw passive level |
| `per_level` | Levels above 1 |
| `charge` | Cast progress `0..1` |
| `minimum`, `maximum` | Final clamps |

Use `terms` for another source, powers, multiplication, or explicit ordering:
```json
{
  "base": 8,
  "terms": [
    {
      "source": { "type": "ascension:stat", "stat": "ascension:spirit" },
      "scale": 0.4
    },
    {
      "source": {
        "type": "ascension:path_realm_multiplier",
        "path": "ascension:foundation/soul",
        "bonus_per_major_realm": 0.05
      },
      "operation": "multiply"
    }
  ]
}
```

A term computes `source^power × scale + offset`, then applies `add`, `multiply`, or `set`. Term order matters.

Built-in sources:
```text
ascension:constant
ascension:mastery
ascension:level
ascension:charge
ascension:path_realm_multiplier
ascension:stat
ascension:affinity
ascension:context
ascension:skill_effect
```

`ascension:context` reads runtime variables by ID:

```json
{
  "type": "ascension:context",
  "key": "example:power",
  "fallback": 0
}
```
`ascension:skill_effect` can read `potency`, `stacks`, `duration`, or `count`, aggregated with `sum`, `max`, or `min`.

# Targeting
If `target` is omitted, the caster is targeted. Explicit self is `"target": "self"`.

| Type | Main fields |
|---|---|
| `ascension:ray` | `range`, `width`, `filter` |
| `ascension:cone` | `range`, `angle`, `maximum_targets`, `sort`, `filter` |
| `ascension:radial` | `radius`, `maximum_targets`, `sort`, `filter` |
| `ascension:look_position` | `range`, `include_fluids`, `fallback_to_maximum_range` |

Examples:
```json
"target": {
  "type": "ascension:ray",
  "range": 16,
  "filter": { "relations": ["hostile"] }
}
```
```json
"target": {
  "type": "ascension:look_position",
  "range": 24,
  "fallback_to_maximum_range": true
}
```

`maximum_targets: 0` means unlimited.

Relations:
```text
self, ally, neutral, hostile
```
Sorts:
```text
nearest, furthest, lowest_health, highest_health, closest_to_view
```
Filter fields:
```text
relations, include_players, line_of_sight
```

Actions may operate on `caster`, `target`, `origin`, or `position`. Damage defaults to `target`; weapon swings to `caster`; visuals to `origin`.

# Actions and definitions
Built-in actions:
| Action | Purpose |
|---|---|
| `ascension:mastery_gate` | Rank-gated nested actions |
| `ascension:conditional` | Runtime condition with `if_true`/`if_false` actions |
| `ascension:delay` | Run nested actions after a delay |
| `ascension:repeat` | Schedule repeated nested actions |
| `ascension:variable` | Set/add/multiply a runtime variable |
| `ascension:message` | Overlay/chat text |
| `ascension:sound` | Sound |
| `ascension:particles` | Simple-particle burst |
| `ascension:resource` | Resource transaction |
| `ascension:cultivate` | Cultivation progress |
| `ascension:damage` | Damage profile |
| `ascension:effect` | Skill effect |
| `ascension:buildup` | Registered buildup |
| `ascension:stagger` | Stagger control |
| `ascension:barrier` | Barrier apply/repair/remove |
| `ascension:projectile` | Virtual projectile |
| `ascension:field` | Area field |
| `ascension:network` | Anchor network |
| `ascension:construct` | Owner-bound construct |
| `ascension:move` | Movement |
| `ascension:anchor` | Movement anchor |
| `ascension:visual` | Runtime visual |
| `ascension:persistent_visual` | Apply/remove an owned persistent visual |
| `ascension:beam` | Spawn a gameplay beam definition |
| `ascension:weapon_swing` | Projected weapon attack/VFX |
| `ascension:particle_shape` | Particle shape: slashes, rings, bells, helixes, scatter; instant, growing, sweeping, or following |
| `ascension:area_effect` | Hit everything in a volume |
| `ascension:block_break` | Block destruction engine |
| `ascension:aura` | Timed session with hooks and auto-attacking followers |
| `ascension:screen_fx` | Tint, vignette, shake, FOV, post-effect on screens |
| `ascension:tremor_sense` | Outlines the blocks of the skill's `block_list` that mastery has unlocked, with a wave |
| `ascension:render` | Starts a render effect (ground rings, discs, mist columns, domes, waves) |
| `ascension:render_clear` | Stops a render effect by key |
| `ascension:particle_stream` | Particle streams between you and entities in an area |

Common forms:
```json
{ "type": "ascension:particles", "particle": "minecraft:electric_spark", "count": 20, "spread": 0.5 }
```
```json
{
  "type": "ascension:cultivate",
  "path": "ascension:foundation/body",
  "secondary_path": "ascension:elemental/fire",
  "rate": 2.5
}
```
```json
{ "type": "ascension:effect", "definition": "#mark", "duration": 200, "potency": 1 }
```

`ascension:cultivate` takes the progress it grants from the atmospheric Qi of the chunk the caster stands in (`"consume_atmospheric_qi": true`, the default). Where the air holds little Qi it grants little or nothing, whatever the `rate`. Set `"consume_atmospheric_qi": false` for a skill that cultivates from something else, such as draining life or absorbing items, so that it grants `rate` directly.

A skill can define:
```json
"definitions": {
  "effects": {},
  "projectiles": {},
  "fields": {},
  "networks": {},
  "constructs": {},
  "barriers": {},
  "stagger": {},
  "beams": {}
}
```

References are:
```text
inline object
#local_name
namespace:global_definition
```
Use inline data once, `#local` inside one skill, and global definitions when unrelated content intentionally shares an object. Runtime visuals are separate registry-backed visual definitions.

# Damage
`ascension:damage` describes offensive inputs for the shared damage path:
```json
{
  "type": "ascension:damage",
  "base": { "base": 8, "per_mastery": 2 },
  "weapon": 1,
  "stats": { "ascension:strength": 0.5 },
  "attributes": { "example:spell_power": 0.25 },
  "classifications": ["ascension:skill", "ascension:weapon"],
  "path": "ascension:foundation/body"
}
```

| Field | Meaning |
|---|---|
| `base` | Skill base damage |
| `weapon` | Held-weapon contribution multiplier |
| `stats` | Stat ID → coefficient |
| `attributes` | Attribute ID → coefficient |
| `minimum`, `maximum` | Raw profile clamps |
| `damage_type` | Minecraft damage type |
| `classifications` | Semantic damage metadata |
| `path`, `technique` | Optional attribution |

Every coefficient may be a ScaledValue:
```json
"weapon": { "base": 0.75, "per_mastery": 0.1 }
```

The complete profile is composed before normal Minecraft damage processing. Ascension modifiers, passive defense, constructs, and barriers then participate through the shared RPG damage flow.

Weapon swings use the same profile:
```json
{
  "type": "ascension:weapon_swing",
  "weapon_tag": "minecraft:swords",
  "damage": { "base": 6, "weapon": 1 },
  "path": "ascension:weapon/sword",
  "classifications": ["ascension:skill", "ascension:weapon", "ascension:sword"]
}
```

# Fx actions
Eleven actions add data-driven visuals, area effects, world destruction, persistent sessions, screen effects, block sensing, client-side render effects, and particle streams. They are ordinary actions: they go in `actions`, in `on_start`/`on_end`, in trigger lists, inside `delay`/`repeat`/`conditional`/`mastery_gate`, or in the hooks of an aura.

| Action | Purpose |
|---|---|
| `ascension:particle_shape` | Draw any [shape](#shapes) with particles: instantly, growing, sweeping, or following a subject |
| `ascension:area_effect` | Hit everything in a volume: damage, knockback, ignite, nested actions |
| `ascension:block_break` | World destruction engine: any volume, instant or rippling, drops, debris, regrowth |
| `ascension:aura` | Timed session on the caster: hooks, absorbed damage, orbiting followers that auto-attack |
| `ascension:screen_fx` | Tint, vignette, camera shake, FOV punch, post-effect on players' screens |
| `ascension:tremor_sense` | Divine Sense for blocks: outlines the ores and herbs in the skill's [`block_list`](#block-list) |
| `ascension:render` | Starts a [render effect](#render-effects): pulsing and expanding ground rings, glowing discs, mist columns with flowing light, domes, waves |
| `ascension:render_clear` | Stops a render effect by key |
| `ascension:particle_stream` | Streams of particles between you and every entity in an area (drain, absorb, mark), plus particles drawn on those entities |
| `ascension:slash_wave` | A slash that flies forward and cuts a ravine through the world, damaging everything in it |
| `ascension:blink_chain` | A channelled movement: rise and hover, then blink forward again and again at the same height |

Subjects follow the normal rules: `caster`, `target`, `origin`, `position`. `origin` (the default for most fx actions) is the middle of the caster's body; `target`/`position` actions run once per resolved target.

## Numbers
Every numeric field in the fx actions (durations, radii, counts, damage, ranges, strengths) accepts three forms:

```json
"radius": 5
"radius": { "base": 5, "per_mastery": 1 }
"radius": { "start": 5, "per_major_realm": 1, "per_minor_realm": 0.2, "path": "ascension:foundation/body", "per_mastery": 0.5 }
```
1. A plain number.
2. Any [ScaledValue](#scaled-values) (the `base` form, with `terms`, `stat`, `ascension:context`...).
3. The **scaling object**, recognised by its `start` key. It adds realm scaling without writing terms:

| Field | Default | Meaning |
|---|---|---|
| `start` | Required | Starting value |
| `per_major_realm` | `0` | Added per major realm of `path` |
| `per_minor_realm` | `0` | Added per minor realm of `path` |
| `path` | None | Path whose realm is read; realm terms need it |
| `per_mastery` | `0` | Added per mastery rank above Initiate (`0..4`), same as ScaledValue |
| `attribute`, `attribute_factor` | None, `1` | Adds an entity attribute's value times the factor |
| `plus` | `0` | Any ScaledValue added on top |
| `floor` | `false` | Round down before the multiplier |
| `multiplier` | None | Another number (any form) the result is multiplied by |
| `min`, `max` | None | Final clamps |

`value = (start + plus + major × per_major_realm + minor × per_minor_realm + ranks × per_mastery + attribute × factor)`, floored if asked, times `multiplier`, then clamped. Realm terms are read from the caster; a caster without the path gets `0` for them.

Example, damage that is `(2 + 0.5 per major realm)` multiplied by `(attribute + 0.8 per major + 0.2 per minor)`:
```json
"amount": {
  "start": 2, "per_major_realm": 0.5, "path": "ascension:foundation/soul",
  "multiplier": {
    "start": 0, "attribute": "example:skill_damage_multiplier",
    "per_major_realm": 0.8, "per_minor_realm": 0.2, "path": "ascension:foundation/soul", "min": 1
  }
}
```

## Shapes
A shape says **where** things go. Particles, orbit trails, and beams all use the same shape object. Everything is built in a local frame (+Y up, +Z forward), then spun, rotated, offset, and mapped into the world.

```json
"shape": { "type": "ring", "radius": 3, "points": 36, "offset": [0, -0.9, 0] }
```

| Field | Default | Meaning |
|---|---|---|
| `type` | `point` | Shape type, see below |
| `radius`, `height`, `length` | `1`, `2`, `4` | Size; which ones matter depends on the type. Numbers (see [Numbers](#numbers)) |
| `arc` | `360` | Degrees covered by `ring`/`arc` |
| `points` | `32` | Point count (per ring for ringed shapes with `precise`/`jittered`) |
| `spacing` | `0` | Blocks between points; overrides `points` for lines/arcs/rings/helixes. For ringed shapes, the distance between rings |
| `placement` | `precise` | `precise` evenly spaced, `jittered` staggered rings plus noise, `random` random samples |
| `frame` | `yaw` | `world`, `yaw` (+Z is the subject's horizontal facing), `look` (+Z is where the subject looks) |
| `offset` | `[0,0,0]` | Moved after rotation, before the frame is applied. Relative to the anchor (the middle of the subject's body) |
| `rotation` | `[0,0,0]` | Degrees `[x, y, z]`. `z` tilts a slash |
| `spin` | `0` | Degrees per tick the shape turns around its own Y axis |
| `jitter` | `0` | Random noise in blocks added to every point |
| `turns` | `2` | Turns of a `helix` or `spiral` |
| `thickness` | `0` | Random spread across a `ring`, `arc`, or `line` |
| `profile` | Empty | Revolved curve for `profile` |

| Type | Description |
|---|---|
| `point` | One point at the anchor |
| `ring` | Circle of `radius`. With `arc` below 360 it is centred on forward |
| `arc` | A slice of a ring centred on forward: slashes, crescents |
| `line` | From the anchor along +Z for `length` |
| `helix` | Circle rising over `height`, `turns` times |
| `spiral` | Flat spiral from the centre out to `radius` |
| `disc` | Filled disc |
| `sphere` | Sphere surface |
| `sphere_volume` | Filled sphere |
| `box` | `±radius` on X, `0..height` on Y, `0..length` on Z |
| `cylinder` | Cylinder surface of `radius` and `height`, in rings |
| `cone` | Apex at the anchor opening along +Z: base radius `radius` at `length` |
| `profile` | Surface of revolution: the radius at each height fraction is `radius × scale` |
| `custom` | Drawn by hand: you place the points, lines and curves yourself (see [Hand-drawn shapes](#hand-drawn-shapes)) |

A `profile` makes bells, vases, domes, and pagodas. `at` runs `0` (bottom) to `1` (top) along `height`:
```json
"shape": {
  "type": "profile", "radius": 2, "height": 2.2, "points": 18, "spacing": 0.3,
  "profile": [
    { "at": 0.0, "scale": 0.75 },
    { "at": 0.3, "scale": 1.0 },
    { "at": 0.7, "scale": 1.0 },
    { "at": 1.0, "scale": 0.6 }
  ]
}
```
With `precise` the rings line up into straight vertical meridians; with `jittered` alternate rings are staggered.

### Hand-drawn shapes
`custom` lets you draw any shape directly in the JSON instead of using a preset. It is optional: every preset shape still works, and a datapack can mix both in different actions. A custom shape is a list of `parts`. Each part has a list of points in the shape's local frame (`+X` right, `+Y` up, `+Z` forward), and says how they are used:

```json
{
  "type": "custom",
  "radius": 1.5,
  "frame": "look",
  "parts": [
    { "points": [[0, 3, 0], [0.4, 2, 0], [-0.2, 1.5, 0], [0.3, 0.6, 0], [0, 0, 0]], "mode": "lines", "spacing": 0.2 },
    { "connect": true, "points": [[0.9, -0.5, 0]], "mode": "lines" },
    { "points": [[0, 3.2, 0]], "mode": "points" }
  ]
}
```

| Part field | Default | Meaning |
|---|---|---|
| `points` | Required | Positions, `[x, y, z]` |
| `mode` | `lines` | `points`: a particle at each point, nothing in between. `lines`: straight lines joining the points in order. `smooth`: a smooth curve passing through every point |
| `closed` | `false` | Join the last point back to the first (outlines, rings, stars) |
| `spacing` | `0.3` | Blocks between particles along lines and curves |
| `connect` | `false` | Start this part from the last point of the previous part, so parts chain into one continuous drawing. Ignored by `points` |

- All coordinates are multiplied by the shape's `radius` (default `1`), so a drawing can scale with realm and mastery like any other shape, using any [number form](#numbers).
- `frame`, `offset`, `rotation`, `spin` and `jitter` apply to the whole drawing, like any shape. `points`, `placement` and `arc` are ignored.
- Particles are placed in order along the drawing, so `reveal` in [`particle_shape`](#particle_shape) animates it being drawn.
- With the emitter motion `tangent`, particles move along the line in the direction it was drawn, and `radial_out` moves them away from the shape's origin.

A five-pointed star outline, standing upright in front of the caster:
```json
{
  "type": "ascension:particle_shape",
  "shape": {
    "type": "custom", "radius": 2, "frame": "look", "offset": [0, 0, 4],
    "parts": [
      { "mode": "lines", "closed": true, "spacing": 0.2,
        "points": [[0, 1, 0], [0.588, -0.809, 0], [-0.951, 0.309, 0], [0.951, 0.309, 0], [-0.588, -0.809, 0]] }
    ]
  },
  "emitter": { "particle": "minecraft:end_rod" },
  "anim": { "duration": 12, "reveal": true }
}
```

## Particle emitters
An emitter says **what** is drawn at each point and how it moves.

```json
"emitter": { "particle": "minecraft:dust", "color": "#FFCC00", "motion": "radial_out", "speed": 0.3, "speed_jitter": 0.5 }
```

| Field | Default | Meaning |
|---|---|---|
| `particle` | `minecraft:end_rod` | Particle type. `minecraft:dust` and `minecraft:dust_color_transition` use the colour fields; other particles must be simple (no options) |
| `color`, `end_color` | None | `#RRGGBB`. `end_color` is the fade colour of `dust_color_transition` |
| `size` | `1` | Dust size |
| `per_point` | `1` | Particles per shape point |
| `motion` | `none` | How each particle moves, see below |
| `speed` | `0` | Velocity along the motion direction. A number (see [Numbers](#numbers)) |
| `speed_jitter` | `0` | Random fraction (`0.5` is ±50%) |
| `direction` | `[0,1,0]` | Fixed world direction for `motion: direction` |
| `spread` | `0` | Random extra velocity |
| `chance` | `1` | Chance each point emits |
| `max_particles` | `2048` | Safety cap per emission |

| Motion | Moves |
|---|---|
| `none` | Stays |
| `radial_out` / `radial_in` | Away from / toward the shape's axis |
| `tangent` | Around the axis (swirls on rings and helixes) and **along** a `line` or `arc` |
| `up` / `down` | Straight up / down |
| `direction` | Along `direction` |
| `random` | Random direction |
| `toward_center` | Toward the anchor |

To fire particles out of the caster, use a `line` on the `look` frame with `motion: tangent`: the particles stream along the line.

## particle_shape
Combines a shape, an emitter, and optional animation.

```json
{
  "type": "ascension:particle_shape",
  "subject": "origin",
  "shape": { "type": "ring", "radius": 5, "points": 48 },
  "emitter": { "particle": "minecraft:flame", "motion": "radial_out", "speed": 0.1 },
  "anim": { "duration": 10, "grow_from": 0.1 }
}
```

| Field | Default | Meaning |
|---|---|---|
| `subject` | `origin` | Where the shape is anchored and whose facing it uses |
| `shape` | `point` | See [Shapes](#shapes) |
| `emitter` | `end_rod` | See [Particle emitters](#particle-emitters) |
| `anim` | Instant | Animation below |

| `anim` field | Default | Meaning |
|---|---|---|
| `duration` | `0` | Ticks the shape lasts. `0` draws once. `-1` lasts until its `bind` aura ends (hard cap 72000) |
| `interval` | `1` | Ticks between draws |
| `delay` | `0` | Ticks before the first draw |
| `grow_from` | `1` | Radius and length start at this fraction and grow to full over `duration`: shockwaves |
| `reveal` | `false` | Draw the shape progressively over `duration` instead of all at once: a slash sweeping through its arc |
| `follow` | `false` | Re-anchor to the subject (position **and** facing) every draw |
| `bind` | None | Aura key. The animation stops when that aura is not active on the caster |

Common patterns:
```json
// slash that sweeps through its arc, tilted 35 degrees
{
  "type": "ascension:particle_shape",
  "shape": { "type": "arc", "radius": 4, "arc": 140, "points": 40, "rotation": [0, 0, 35],
             "thickness": 0.3, "offset": [0, 0.3, 1.0], "placement": "jittered", "frame": "look" },
  "emitter": { "particle": "minecraft:end_rod", "motion": "tangent", "speed": 0.2 },
  "anim": { "duration": 6, "reveal": true }
}

// particles swirling around you while an aura is up
{
  "type": "ascension:particle_shape",
  "shape": { "type": "helix", "radius": 1.2, "height": 2.2, "turns": 2, "points": 40, "offset": [0, -0.9, 0], "spin": 12 },
  "emitter": { "particle": "minecraft:soul_fire_flame", "motion": "tangent", "speed": 0.05 },
  "anim": { "duration": -1, "interval": 2, "follow": true, "bind": "example:my_aura" }
}

// a stream shooting out of you along your look direction
{
  "type": "ascension:particle_shape",
  "shape": { "type": "line", "length": 6, "points": 12, "frame": "look", "offset": [0, 0, 0.5] },
  "emitter": { "particle": "minecraft:electric_spark", "motion": "tangent", "speed": 0.8, "per_point": 2 }
}

// random burst: sphere_volume with random placement
{
  "type": "ascension:particle_shape",
  "shape": { "type": "sphere_volume", "radius": 2.2, "points": 40, "placement": "random", "frame": "world" },
  "emitter": { "particle": "minecraft:dust", "color": "#FFCC00", "motion": "radial_out", "speed": 0.3 }
}
```
Every particle is sent with its own velocity, so keep `points × per_point` reasonable and prefer `interval: 2..4` for long-lived follow shapes.

## area_effect
Hits everything inside a volume.

```json
{
  "type": "ascension:area_effect",
  "area": { "type": "sphere", "radius": 5 },
  "filter": { "players": true, "monsters": true, "other": true },
  "select": "all",
  "damage": {
    "amount": 0,
    "from_variable": "example:stored",
    "variable_multiplier": 0.5,
    "minimum": 2,
    "falloff": "linear",
    "knockback": { "damage_scale": 0.2, "upward": 0.3, "mode": "away" }
  },
  "on_hit": [ { "type": "ascension:sound", "subject": "target", "sound": "minecraft:entity.generic.explode" } ]
}
```

| Field | Default | Meaning |
|---|---|---|
| `subject` | `origin` | Centre and facing of the area |
| `area` | Sphere radius 3 | Volume, see below |
| `filter` | Monsters and other, not players | Who may be hit, see below |
| `select` | `all` | `all`, `nearest`, `farthest`, `random`, `lowest_health`, `highest_health`, `last_hurt_by_owner` |
| `max_targets` | `0` | Cap after selecting (`0` is no cap) |
| `damage` | None | Damage profile below |
| `on_hit` | Empty | Actions run once per hit entity (`target` is that entity) |
| `hit_burst` | None | `{ "shape": ..., "emitter": ... }` drawn on each hit entity |
| `on_complete` | Empty | Actions run **once**, as the caster, after every entity has been hit, and only if at least one was. `ascension:area/targets` holds how many were hit, so a reward can scale with it (for example cultivation per entity drained) |

Area volumes (also used by `block_break`):

| `type` | Uses |
|---|---|
| `sphere` | `radius` |
| `cylinder` | `radius`, and `height` (`axis: y`, upright) or `length` (`axis: forward`, a tunnel) |
| `box` | Half extents `radius` (X), `height` (Y), `length` (Z) |
| `cone` | Apex at the origin, base `radius` at `length`, opening forward |
| `sector` | Flat pie slice: `radius`, half-height `height`, full `angle` degrees, facing forward. Melee arcs |

Other area fields: `angle` (default `120`), `clip` (`none`, `upper`, `lower`: keep only the half above / below the origin), `frame` (default `yaw`), `offset` (centre shift in the frame). Numbers accept [every form](#numbers).

Filter:

| Field | Default | Meaning |
|---|---|---|
| `players` | `false` | Hit players |
| `monsters` | `true` | Hit hostile mobs |
| `other` | `true` | Hit everything else living |
| `allies` | `false` | Hit teammates and the caster's pets |
| `line_of_sight` | `false` | Require line of sight from the caster |
| `include`, `exclude` | Empty | Entity type ID lists |

Damage:

| Field | Default | Meaning |
|---|---|---|
| `amount` | `0` | Flat damage. Any [number form](#numbers) |
| `from_variable`, `variable_multiplier` | None, `1` | Adds a runtime variable times the multiplier (for example damage an aura stored) |
| `minimum` | `0` | Floor before jitter and falloff |
| `jitter_min`, `jitter_max` | `1`, `1` | Random multiplier range per hit |
| `falloff` | `none` | `none`, `linear`, `quadratic` with distance from the centre |
| `damage_type` | `minecraft:magic` | Minecraft damage type |
| `classifications`, `path`, `technique` | Empty | Same meaning as in [Damage](#damage) |
| `ignite_ticks` | `0` | Set the target on fire |
| `knockback` | None | `strength`, `damage_scale`, `upward` (`0.3`), `mode` (`away`, `toward`, `look`, `up`) |

Knockback is `strength × falloff + damage dealt × damage_scale`. This damage goes through the shared damage path, but it is a flat amount; when you need stats, weapon, and attributes, put a normal `ascension:damage` in `on_hit` instead.

Runtime variables available in `on_hit`: `ascension:area/fraction` (`0` centre to `1` edge) and `ascension:area/targets` (number of hit entities). `on_complete` sees `ascension:area/targets` too.

Read a variable in a ScaledValue with `ascension:context`, for example `{ "base": 0, "terms": [ { "source": { "type": "ascension:context", "key": "ascension:area/targets" }, "scale": 0.8 } ] }` is `0.8` per entity hit.

## block_break
Destroys blocks inside an area.

```json
{
  "type": "ascension:block_break",
  "area": { "type": "sphere", "radius": 6, "clip": "lower", "offset": [0, -1, 6] },
  "pacing": { "mode": "ripple", "duration": 12, "max_blocks": 6000 },
  "filter": { "max_hardness": 50, "blacklist_tag": "minecraft:wither_immune" },
  "result": { "debris": 3, "debris_speed": 0.4, "effect_chance": 0.15, "regen_after": 200 },
  "respect_protection": true
}
```

| Field | Default | Meaning |
|---|---|---|
| `subject` | `origin` | Anchor and facing of the area |
| `area` | Sphere radius 3 | Any [area volume](#area_effect). Radius is capped at 64 |
| `respect_protection` | `true` | Ask protection and claim mods before each block of a player's skill |

Pacing:

| Field | Default | Meaning |
|---|---|---|
| `mode` | `instant` | `instant`, or `ripple`: blocks go from the centre outward |
| `duration` | `10` | Ticks a ripple spreads over |
| `blocks_per_tick` | `0` | Fixed batch size; `0` derives it from `duration` |
| `max_blocks` | `20000` | Closest blocks kept when the volume is bigger |

Filter:

| Field | Default | Meaning |
|---|---|---|
| `max_hardness` | `-1` | Skip blocks harder than this (`-1` is no limit) |
| `whitelist_tag` | None | Only blocks in this block tag |
| `blacklist_tag` | None | Never blocks in this block tag |
| `destroy_unbreakable` | `false` | Allow bedrock and similar |
| `skip_block_entities` | `true` | Leave chests, furnaces, spawners alone |
| `allow_fluid_breaking` | `false` | Also break fluids: source and flowing fluid blocks, and the water inside waterlogged blocks. When `false`, fluid blocks are left alone, and waterlogged blocks break but leave their water behind. `break_fluids` is the old name and still works |
| `fluid_update` | `true` | After a block is cut, wake the fluids next to it so water and lava flow into the gap. When `false`, a block next to a fluid is changed without the neighbour updates that make fluid flow, so the cut never nudges the fluid into the gap and an ocean can stay parted. Fluid that was already flowing when the cut happened keeps running its scheduled flow, and later block changes next to the fluid can set it off again. Blocks that are not next to any fluid still update normally (sand still falls) |

Result:

| Field | Default | Meaning |
|---|---|---|
| `drops` | `false` | Blocks drop their items |
| `drop_chance` | `1` | Chance a broken block drops |
| `replace_with` | Air | Block left behind (scorched earth, obsidian, magma) |
| `regen_after` | `0` | Ticks until the block is restored (`0` is permanent) |
| `debris` | `0` | Debris particles per block |
| `debris_speed` | `0.3` | Debris velocity |
| `effect_chance` | `0.2` | Chance per block of the vanilla break sound and particles |

Regeneration only restores a block if nothing else was built there in the meantime, and anything still pending is restored when the server stops, so a shutdown never leaves permanent holes.

## Auras
An aura is a timed session on the caster that outlives the cast. It owns its own variables, per-tick actions, hooks for taking and dealing damage, and orbiting followers that can attack on their own. Foxfire (orbs that shoot nearby enemies) and Indestructible Vajra (absorb damage, release it when it ends) are both auras.

```json
{
  "type": "ascension:aura",
  "key": "example:my_aura",
  "duration": 200,
  "stacking": "refresh",
  "on_start": [],
  "on_tick": [],
  "on_end": [],
  "hurt": { "absorb": 1, "store_variable": "example:stored", "actions": [] },
  "hit": { "cooldown": 10, "actions": [] },
  "orbitals": []
}
```

| Field | Default | Meaning |
|---|---|---|
| `key` | Required | Aura ID. Unique per caster; `bind` and `stacking` use it |
| `duration` | `200` | Ticks. Any [number form](#numbers). Capped at 72000 |
| `stacking` | `refresh` | What casting again does while it is up: `refresh` restarts the timer, `replace` ends it and starts a new one, `ignore` does nothing, `toggle` ends it |
| `tick_interval` | `1` | Ticks between `on_tick` runs |
| `on_start`, `on_tick`, `on_end` | Empty | Actions. `on_end` runs on a natural end or a toggle, not on death, logout, dimension change, or skill removal |
| `hurt` | None | Runs when the caster takes damage |
| `hit` | None | Runs when the caster damages something |
| `orbitals` | Empty | Orbiting followers |

The caster is the aura's owner in every hook. Actions inside see the usual variables from the cast plus:

| Variable | Meaning |
|---|---|
| `ascension:aura/age` | Ticks since start |
| `ascension:aura/remaining` | Ticks left |
| `ascension:aura/damage_taken` | Damage of the hit being processed in `hurt` |
| `ascension:aura/hit_damage` | Damage of the hit being processed in `hit` |
| Your own, from `store_variable` | Whatever the aura has stored |

Variables stored by the aura can be read with `ascension:context` in any ScaledValue, with `from_variable` in fx damage, or in a runtime `variable` condition.

An aura ends when its duration runs out, when the caster dies, logs out, or changes dimension, when it is toggled or replaced, or, for `ascension:active_advanced` skills, when the skill is removed.

### hurt
| Field | Default | Meaning |
|---|---|---|
| `absorb` | `0` | Fraction `0..1` of each incoming hit negated |
| `store_variable` | None | Variable the absorbed damage is added to |
| `store_ratio` | `1` | Multiplier on what is stored |
| `max_stored` | None | Cap on the stored total |
| `actions` | Empty | Run per hit; `target` is the attacker |

### hit
| Field | Default | Meaning |
|---|---|---|
| `cooldown` | `0` | Ticks between runs |
| `actions` | Empty | Run when the caster hurts something; `target` is the victim. Damage dealt by these actions does not retrigger the hook |

### Orbitals
Followers drawn with particles that circle, trail, or surround the caster. Each can attack nearby targets by itself.

| Field | Default | Meaning |
|---|---|---|
| `count` | `3` | Followers (max 64). Any [number form](#numbers) |
| `layout` | `ring` | `ring` flat circle, `wheel` vertical circle facing forward, `figure_eight`, `trail` follows the caster's path `lag` ticks apart, `behind` a fan behind the caster |
| `radius` | `2` | Layout size |
| `height` | `1.5` | Height above the caster's feet |
| `bob_amplitude`, `bob_speed` | `0`, `0.05` | Vertical bobbing |
| `angular_speed` | `5` | Degrees per tick around the layout |
| `spread` | `120` | Fan angle for `behind` |
| `lag` | `6` | Ticks of delay between followers for `trail` |
| `body` | None | `{ "shape": ..., "emitter": ... }` drawn at each follower every tick |
| `trail` | None | Same, drawn at each follower's previous position |
| `attack` | None | Auto-attack, below |

Attack:

| Field | Default | Meaning |
|---|---|---|
| `range` | `10` | Search radius around the caster. Any [number form](#numbers) |
| `interval` | `20` | Ticks between each follower's attacks (they start staggered) |
| `select` | `nearest` | Target choice, same options as [area_effect](#area_effect) |
| `targets` | `1` | Targets per attack |
| `filter` | Monsters and other | Same as the area filter |
| `damage` | None | [Damage](#area_effect) profile; `falloff` has no effect here |
| `on_hit` | Empty | Actions run on each hit target |
| `beam` | None | Emitter drawn on a line from the follower to the target |
| `beam_points` | `20` | Points on that line |
| `impact` | None | `{ "shape": ..., "emitter": ... }` drawn on the target |
| `sound` | None | Sound ID played on the target |

A follower with nothing in range looks again after 5 ticks instead of every tick.

## screen_fx
Screen-space effects sent to players.

```json
{
  "type": "ascension:screen_fx",
  "targets": "radius",
  "radius": 24,
  "duration": 14,
  "fade_in": 1,
  "fade_out": 10,
  "shake": 1.0,
  "shake_speed": 3.0
}
```

| Field | Default | Meaning |
|---|---|---|
| `targets` | `caster` | `caster`, `target`, `tracking` (the caster and players tracking it), `radius` |
| `radius` | `32` | Range for `radius` |
| `duration`, `fade_in`, `fade_out` | `20`, `2`, `10` | Ticks. The effect eases in and out |
| `tint` | None | `#RRGGBB` colour wash |
| `vignette` | `0` | Dark edge strength |
| `shake` | `0` | Camera shake amplitude |
| `shake_speed` | `1` | Shake frequency |
| `fov_delta` | `0` | Degrees added to the field of view (negative zooms in) |
| `post_effect` | None | A post-effect chain ID: a full-screen shader |
| `intensity` | `1` | Scales every effect. Any [number form](#numbers) |

`post_effect` loads a vanilla post-effect definition, so it lives in `assets/<namespace>/post_effect/` with its shaders alongside. Its uniforms are the static ones in that file, they are not animated per frame. For shaders that live in the world rather than on the screen, use `ascension:visual` with a [runtime visual](#visuals-and-particle-fields) in the same hooks.

## tremor_sense
A wave spreads from the caster and outlines, through walls, the blocks in the skill's [`block_list`](#block-list) that the caster's mastery has unlocked. It is Divine Sense for blocks: it reuses the Divine Sense wave visual (in the colour you choose) and adds outlines around the blocks it reaches. It needs an `ascension:active_advanced` skill, because that is where `block_list` lives.

```json
{
  "type": "ascension:tremor_sense",
  "radius": { "base": 14, "per_mastery": 6, "maximum": 64 },
  "speed": { "base": 12, "per_mastery": 3 },
  "duration": { "base": 100, "per_mastery": 40 },
  "color": "#8B5A2B"
}
```

| Field | Default | Meaning |
|---|---|---|
| `radius` | `16` | Blocks from the caster that are scanned (max `64`). Any [number form](#numbers) |
| `speed` | `12` | Blocks per second the wave travels. Any [number form](#numbers) |
| `duration` | `100` | Ticks the outlines stay (max `12000`). Any [number form](#numbers) |
| `color` | `#8B5A2B` | Colour of the wave |
| `wave` | `true` | Show the wave. `false` draws only the outlines |
| `max_blocks` | `1500` | Nearest blocks kept when more match (max `4096`) |

- Radius, duration and speed take mastery through the usual `per_mastery`, so a high-mastery caster senses further and for longer, and the `block_list` ranks add rarer blocks as mastery grows.
- Outlines appear as the wave reaches each block, flare white, then settle into a slow pulse of the entry's colour and fade out at the end. A block mined in the meantime loses its outline.
- Touching blocks of the same colour share one connected outline, drawn like the Tablet of Destruction preview: only the silhouette edges, never the edges between two touching faces, so an ore vein reads as one shape.
- Only loaded chunks are scanned, and chunk sections that cannot contain a listed block are skipped, so a large radius stays cheap.
- Only the casting player sees anything. If nothing matches, the caster gets a message.

## Render effects
`ascension:render` starts a visual that is drawn on the client by **one renderer class** (the `UniversalRenderer`). Divine Sense waves, Tremor Sense outlines, ground rings, mist columns and domes are all render effects, so every skill shares the same drawing code, the same fading, and the same options. Render effects are shapes drawn with light, not particles; for particles use [`particle_shape`](#particle_shape) and [`particle_stream`](#particle_stream).

```json
{
  "type": "ascension:render",
  "key": "example:field/ring",
  "kind": "ring",
  "duration": 8,
  "size": { "radius": 8, "width": 0.55 },
  "style": { "color": "#BF050A", "alpha": 0.88 },
  "pulse": { "speed": 1.2, "amplitude": 0.12 },
  "audience": { "targets": "tracking", "interval": 4 }
}
```

| Field | Default | Meaning |
|---|---|---|
| `key` | Unique each time | Effect ID. Sending the same key again **refreshes** the running effect (extends it without restarting its animation), so a channelled skill keeps one effect alive by sending it every few ticks. A new unique effect is made when omitted |
| `kind` | `ring` | `ring`, `disc`, `column`, `dome`, `wave` (see below) |
| `subject` | `caster` | Whose feet the effect is anchored at |
| `follow` | `true` | Follow the subject while it moves. `false` fixes it where it started |
| `offset` | `[0,0,0]` | Shift from the subject's feet |
| `duration` | `40` | Ticks, counted from the last send. Any [number form](#numbers) |
| `fade_in`, `fade_out` | `4`, `8` | Ticks to ease in and out |
| `size` | See below | `radius` (`3`), `height` (`2`), `width` (`0.55`). Any [number form](#numbers) |
| `style` | See below | `color` (`#FFFFFF`), `alpha` (`0.8`), `additive` (`true` glows, `false` is plain translucent), `through_walls` (`false`), `hemisphere` (`false`, for `dome`) |
| `pulse` | None | `speed` (cycles per second), `amplitude`: the alpha breathes by this fraction |
| `flow` | None | Light travelling along the shape: `speed` (blocks per second, positive up), `strength` (`0..1`), `bands` (bright bands along the length), `streaks` (vertical rays around a column) |
| `expand` | None | `period` ticks and `count`: waves that are born at the centre, travel out to `radius`, and merge into the circle line (which flares as they arrive), over and over |
| `wave_speed` | `12` | Blocks per second for `wave` |
| `audience` | Caster | `targets` (`caster`, `target`, `tracking`, `radius`), `radius`, and `interval`: only send every this many game ticks. Use `interval` with a short `duration` for per-tick channels |

| Kind | Draws |
|---|---|
| `ring` | A circle line on the ground at `radius`: only its outer edge glows and the middle stays empty. It pulses with `pulse`. With `expand`, waves are also born at the centre, travel out and merge into the line, which flares as each one arrives |
| `disc` | A filled glow on the ground, brightest in the middle |
| `column` | A cylinder wall of mist of `radius` and `height`, solid at the bottom and fading to the top. `flow` sends bands of light up (or down) it and `streaks` adds rays |
| `dome` | A sphere shell (`hemisphere: true` for half): shields, domains. `flow` runs light up it |
| `wave` | The Divine Sense wave: an expanding shell that lights up the scene out to `radius`. `expand.period` repeats it every that many ticks, and `follow` makes it start from the subject as it moves. It outlines no entities; only Divine Sense itself does that |

The renderer draws rings, discs, columns and domes with depth, so the ground and walls hide them, unless `through_walls` is `true`. Under an Iris shader pack they are drawn with the pack's lightning type, so `additive` has no effect there.

Stop an effect early with `render_clear`:
```json
{ "type": "ascension:render_clear", "key": "example:field/ring", "audience": { "targets": "tracking" } }
```

## particle_stream
Streams of particles between the subject and every entity in an area: a drain, an absorb, a mark. Each entity gets its own line of particles flowing toward you (or away from you).

```json
{
  "type": "ascension:particle_stream",
  "area": { "type": "sphere", "radius": 8 },
  "filter": { "players": true, "monsters": true, "other": true },
  "flow": "to_subject",
  "points": 5,
  "jitter": 0.15,
  "emitter": { "particle": "minecraft:crimson_spore", "motion": "toward_center", "speed": 0.06 },
  "on_target": {
    "shape": { "type": "sphere_volume", "radius": 0.5, "points": 4, "placement": "random", "frame": "world" },
    "emitter": { "particle": "minecraft:dust", "color": "#BF050A", "motion": "up", "speed": 0.04 }
  }
}
```

| Field | Default | Meaning |
|---|---|---|
| `subject` | `origin` | The centre of the area and the end the particles flow to (or from) |
| `area`, `filter`, `select`, `max_targets` | As [area_effect](#area_effect) | Which entities get a stream |
| `flow` | `to_subject` | `to_subject`: from each entity to you. `from_subject`: from you out to each entity |
| `points` | `5` | Particles along each line, spaced evenly |
| `jitter` | `0.15` | Random scatter around the line |
| `from_height` | `0.5` | Where on each entity's height the stream leaves or arrives (`0` feet, `1` head) |
| `to_height` | `0.75` | The same for the subject |
| `emitter` | `end_rod` | See [Particle emitters](#particle-emitters). Use `motion: toward_center` to aim every particle at the destination, or `tangent` to run them along the line |
| `on_target` | None | `{ "shape": ..., "emitter": ... }` drawn on each entity in the area |

Run it every tick from a channelled skill's `actions` for a continuous stream.

## slash_wave
A slash that flies the way you look, so it can go up and down as well as forward, and cuts the world open as it goes: a crevasse (a crack that is widest at the top of its cut and narrows with depth) carved through whatever it meets, damaging everything that stands in it. A crescent of particles flies at its front.

```json
{
  "type": "ascension:slash_wave",
  "range": { "start": 20, "per_major_realm": 3, "per_mastery": 3, "path": "ascension:weapon/sword", "max": 90 },
  "width": 3,
  "height": 4,
  "depth": 8,
  "taper": 0.65,
  "tilt": 20,
  "damage": { "amount": 20, "falloff": "linear" },
  "block_filter": { "max_hardness": 50 },
  "blade": { "inner_color": "#5A0000", "outer_color": "#200000", "additive": false, "length": 12, "thickness": 0.45 }
}
```

| Field | Default | Meaning |
|---|---|---|
| `subject` | `caster` | Who it flies from. It starts one block ahead, flying along their full look direction, pitch included |
| `speed` | `1.4` | Blocks per tick (max `4`) |
| `range` | `24` | Blocks it flies before it ends (max `96`) |
| `width` | `4` | Full width of the cut at its widest (max `48`) |
| `height` | `3` | Blocks cut above the path, along the blade's up direction (max `32`) |
| `depth` | `6` | Blocks cut below the path, the depth of the crevasse (max `48`) |
| `taper` | `0.6` | `0` keeps the walls straight, `1` narrows the cut to a point at the bottom (a V-shaped crevasse) |
| `tilt` | `20` | Each cast the whole slash rolls a random angle up to this many degrees to either side, so it stays upright but can run diagonally. The cut and the crescent tilt together |
| `damage` | None | [Damage profile](#area_effect). It hits each entity once, as it passes; `falloff` weakens it with the distance flown |
| `filter` | Monsters and other | Who it may hit, same as the area filter |
| `on_hit` | Empty | Actions run once on each entity hit |
| `block_filter` | Defaults | Which blocks it may cut: `max_hardness`, `whitelist_tag`, `blacklist_tag`, `destroy_unbreakable`, `skip_block_entities`, `allow_fluid_breaking`, `fluid_update` (see [block_break](#block_break)) |
| `block_result` | Defaults | What happens to cut blocks: `drops`, `drop_chance`, `replace_with`, `regen_after`, `debris`, `debris_speed`, `effect_chance` |
| `respect_protection` | `true` | Ask protection and claim mods before each block of a player's skill |
| `blade` | None | The visible slash: one curved blade of light that flies with the wave (see below) |
| `trail` | None | Optional particles, `{ "shape": ..., "emitter": ... }`, drawn a little behind the front, **starting at the bottom of the cut** and building upward. Particles stay where they spawn, so a trail lingers behind the slash; leave it out if only the blade should show |

**The blade.** One upright line of light whose middle curves out forward, with pointed ends, drawn by the Universal Renderer. It is drawn only where the wave is right now, so it moves smoothly with the cut and nothing is left behind it; there is only ever one. `length` is the blade's height: make it about `height + depth` so it spans the cut. It is centred on the middle of the cut and rolled by the cast's `tilt`, together with the cut itself. `bulge` is how far the middle curves forward as a fraction of the length (`0.14`; `0` is a straight line), `thickness` the width of the light, `alpha` how strong it is. Everyone tracking the caster sees it.

**Blade colours.** `inner_color` is the colour along the middle of the blade and `outer_color` the colour at its edges; the light blends smoothly from one to the other, so the example above is dark red in the middle going to an even darker red at the edges. Colours take `#RRGGBB` or `#AARRGGBB`, the same as the wave: in the 8-digit form the first two digits are transparency, so a transparent `outer_color` softens the edge. Leave `outer_color` out for a single colour. `color` still works and means `inner_color`. `additive` (default `true`) draws the blade by adding light, which looks like a glow but can never be darker than the world behind it, so for dark colours set `additive` to `false`.

**Direction.** Looking up, down, or sideways sends the slash that way; the cut stays perpendicular to the flight, with `width` sideways and `height` and `depth` along the blade. The cut edges are slightly ragged, so the crevasse does not look machined.

Every size takes any [number form](#numbers), so realm and mastery can lengthen the cut and widen and deepen the crevasse. The wave keeps cutting until it runs out of `range`, and blocks that are too hard are left in place. Set `regen_after` in `block_result` if the crevasse should heal. Play a sound with a normal `ascension:sound` action next to it.

## blink_chain
A channelled movement. The caster rises into the air and hovers, then blinks forward again and again along the way they face, always at the same height. Put it in the `actions` of a skill whose cast mode is `channel`: the action runs every tick while the key is held, the first call starts the movement and the later calls only say the key is still held. It ends when the key is released, when the blinks run out, or when there is no room ahead. Only players can use it.

```json
{
  "type": "ascension:blink_chain",
  "rise": { "start": 20, "per_major_realm": 2, "per_minor_realm": 0.4, "per_mastery": 2, "path": "ascension:foundation/soul", "max": 64 },
  "distance": 10,
  "teleports": { "start": 3, "per_major_realm": 0.5, "per_mastery": 1, "path": "ascension:foundation/soul", "floor": true },
  "on_top": [ { "type": "ascension:render", "kind": "wave", "follow": false, "duration": 12, "size": { "radius": 4 }, "wave_speed": 8, "audience": { "targets": "tracking" } } ]
}
```

**The sequence**
1. **Launch:** the caster is pushed up `rise` blocks at `rise_speed` blocks per tick. If a ceiling is in the way they hover where they stopped. `on_launch` runs at the start.
2. **Top:** they hover at that height and `on_top` runs (the white wave). The skill waits `pause` ticks so the wave can finish.
3. **Marker:** a marker starts `marker_height` blocks above the landing point, `distance` blocks ahead along the way the caster is facing right now (horizontally; looking up or down changes nothing), and falls slowly over `descend_ticks` ticks, drawing the `marker` particles at each step.
4. **Blink:** when the marker lands, `marker_land` is drawn, `on_teleport` runs where the caster is leaving, the caster is moved to the landing point at the same height, and `on_arrive` runs where they arrive. If there is no room for the full distance it is shortened block by block; if there is none, the skill ends.
5. After `pause` ticks, the next marker is sent ahead of them, until `teleports` blinks are done. Then `on_end` runs.

Throughout, the caster has no gravity, is held at the hover height, and is kept from being kicked for floating. At the end gravity returns, and they take no fall damage for `safe_landing_ticks` ticks.

| Field | Default | Meaning |
|---|---|---|
| `rise` | `20` | Blocks to rise (max `200`). Any [number form](#numbers) |
| `rise_speed` | `2` | Blocks per tick while rising |
| `distance` | `10` | Blocks per blink (`2` to `64`) |
| `teleports` | `3` | Number of blinks (`0` to `64`) |
| `pause` | `12` | Ticks to wait at the top and after each arrival |
| `descend_ticks` | `30` | Ticks the marker takes to fall. Longer is slower and gentler |
| `marker_height` | `10` | How high above the landing point the marker starts |
| `safe_landing_ticks` | `200` | Ticks without fall damage after the skill ends |
| `marker` | Empty | List of `{ "shape": ..., "emitter": ... }` drawn at the marker every tick |
| `marker_land` | Empty | The same, drawn once where the marker lands |
| `on_launch`, `on_top`, `on_teleport`, `on_arrive`, `on_end` | Empty | Actions run on the caster at that moment: sounds, [render effects](#render-effects) (everyone tracking the caster sees `audience.targets: "tracking"`), screen effects, anything |

## Limits
- Shapes are capped at 4096 points; shape dimensions are clamped to 128 blocks.
- Block volumes enumerate a cube of at most 64 blocks around the centre, and keep at most `max_blocks` of the closest blocks.
- Auras last at most 72000 ticks; followers per group at most 64.
- Particle animations end after 72000 ticks even with `duration: -1`.

# Runtime objects
Built-in resource operations:
```text
ascension:consume, ascension:drain, ascension:restore,
ascension:generate, ascension:accumulate
```
A direct transaction:
```json
{
  "type": "ascension:resource",
  "resource": "ascension:stamina",
  "operation": "ascension:restore",
  "amount": 10
}
```

Effects support stacking policies `refresh`, `stronger_replaces`, and `stack`; scopes include `definition`, `source_entity`, `source_skill`, `source_entity_and_skill`, and `independent`.

Frozen buildup:
```json
{
  "type": "ascension:buildup",
  "channel": "ascension:frozen",
  "amount": { "base": 0.1, "per_mastery": 0.04 }
}
```

Stagger profiles live in `definitions.stagger`; stagger actions are `apply`, `reduce`, `clear`, `immunity`, and `break`.

Projectile definition:
```json
"definitions": {
  "projectiles": {
    "bolt": {
      "speed": 2,
      "range": 32,
      "hit_radius": 0.3,
      "pierces": 1,
      "on_entity_hit": [{ "type": "ascension:damage", "base": 10 }]
    }
  }
}
```
Spawn with:
```json
{ "type": "ascension:projectile", "definition": "#bolt", "direction": "look" }
```
`pierces` counts additional hits after the first.

Other runtime definitions:
| Object | Main purpose |
|---|---|
| Field | Sphere/cylinder area with enter/tick/exit/expire actions |
| Barrier | Durability, absorption, filters, projectile response, callbacks |
| Construct | Owner-bound stability object with optional interception |
| Network | Positioned nodes/links, optionally carrying a child field |
| Beam | Continuous look-direction ray with repeated hit actions |

Beam definition:
```json
"definitions": {
  "beams": {
    "lance": {
      "range": 32,
      "width": 0.6,
      "duration": 20,
      "tick_interval": 2,
      "stop_on_block": true,
      "filter": { "relations": ["hostile"] },
      "on_hit": [
        { "type": "ascension:damage", "base": 6 }
      ],
      "visual": "example:energy_beam"
    }
  }
}
```

Spawn with:
```json
{ "type": "ascension:beam", "definition": "#lance" }
```

Beam fields include `range`, `width`, `duration`, `tick_interval`, `maximum_targets`, `stop_on_block`, `filter`, `knockback`, `on_hit`, `on_block`, `on_expire`, and optional `visual`. `maximum_targets: 0` means unlimited. Beam hit actions expose `ascension:beam/distance` and `ascension:beam/range_fraction` as runtime variables.

Runtime action values are `apply`, `repair`, and `remove`. Barrier projectile responses include `none`, `stop`, `discard`, and `deflect`.

Movement modes are `directional`, `target_position`, and `anchor`.
```json
{
  "type": "ascension:move",
  "mode": "target_position",
  "maximum_distance": { "base": 8, "per_mastery": 4 },
  "stopping_distance": 0.6,
  "collision": "stop_before_collision"
}
```
Collision values are `fail` and `stop_before_collision`.

# Datapack resources
Custom resources live in:

```text
data/<namespace>/ascension/skill_system/resources/
```

A resource definition needs no Java:

```json
{
  "maximum": 100,
  "starting": 100,
  "regeneration": 2,
  "regeneration_interval": 20
}
```

The file path is the resource ID. For example:

```text
data/example/ascension/skill_system/resources/resolve.json
-> example:resolve
```

Fields:

| Field | Default | Meaning |
|---|---:|---|
| `maximum` | `100` | Maximum stored amount |
| `starting` | `0` | Initial amount before the resource has stored data |
| `regeneration` | `0` | Amount restored each regeneration interval |
| `regeneration_interval` | `20` | Regeneration interval in ticks |

`maximum`, `starting`, and `regeneration` accept ScaledValues.

The resource then works everywhere normal resources do:

```json
"cost": { "resource": "example:resolve", "amount": 20 }
```

```json
"upkeep": {
  "resource": "example:resolve",
  "amount": 3,
  "interval": 20
}
```

```json
{
  "type": "ascension:resource",
  "resource": "example:resolve",
  "operation": "ascension:restore",
  "amount": 15
}
```

This uses the same transaction path as built-in resources, so passive resource modifiers and `resource_changed` triggers apply normally.

# Visuals and particle fields
Runtime visuals live in:
```text
data/<namespace>/ascension/skill_system/visuals/
```

Visual definition:
```json
{
  "elements": [
    {
      "type": "ascension:decal",
      "texture": "ascension:vfx/magic_circle_01",
      "radius": 1
    }
  ]
}
```

Spawn:
```json
{
  "type": "ascension:visual",
  "subject": "caster",
  "visual": "ascension:generic/magic_circle_01",
  "duration": 40,
  "scale": 2,
  "spin": 1.5,
  "tint": [120, 200, 255, 220],
  "follow": true
}
```

Element types:
```text
ascension:particles, ascension:sprite, ascension:decal, ascension:model,
ascension:ring, ascension:shell, ascension:beam, ascension:energy_beam,
ascension:aura, ascension:trail, ascension:afterimage,
ascension:entity_overlay, ascension:custom, ascension:composite
```

Common fields:
```text
position, offset, rotation, scale
tint, secondary_tint, line_width, filled, no_depth
radius, inner_radius, height, width, length, segments, count, style
spin, pulse, pulse_speed, bob, bob_speed, interval, history
texture, model, particle, visual, frames, frame_ticks
```

`ascension:energy_beam` is the volumetric beam visual intended for gameplay beams; the older `ascension:beam` element remains useful for thin links and network lines.

`ascension:aura` supports:

```text
flame, flowing, mist, storm
```

Example:
```json
{
  "type": "ascension:aura",
  "position": "owner",
  "radius": 1.1,
  "height": 3.2,
  "count": 7,
  "style": "flame",
  "tint": [255, 220, 80, 145]
}
```

Multiple aura elements may be layered in one visual definition for a larger, softer outer field or mixed styles.

Texture IDs omit `textures/` and `.png`:
```text
assets/ascension/textures/vfx/orb_01.png -> ascension:vfx/orb_01
```

The skill-side visual action can override duration, scale, spin, tint, follow/rotation, offset, point data, progress, primary/secondary values, and stage.

Channel stages may use particle fields:
```json
"particle_field": {
  "style": "gathering_ring",
  "particles": [
    "minecraft:end_rod",
    { "particle": "ascension:particle_field_wisp", "weight": 4 }
  ],
  "colours": ["#EAF7FF", "#9CCBFF"],
  "density": 18,
  "radius": { "min": 0.75, "max": 1.65 },
  "height": { "min": 0.05, "max": 1.8 },
  "full_bright": true
}
```

Styles:
```text
rising, inward_flow, spiral, meridian_flow, gathering_ring, breath_flow
```
Particles accept registered particle IDs. Range fields may be a fixed number or `{ "min": ..., "max": ... }`.

# Complete miniature technique
This miniature technique uses two skill files and one technique file.

## `example:ember_body/cultivation`
```json
{
  "type": "ascension:active",
  "name": "Ember Meridian Breathing",
  "description": "Draw fire-aspected energy through the meridians.",
  "cast": {
    "mode": "channel",
    "stages": [
      {
        "particle_field": {
          "style": "spiral",
          "particles": ["minecraft:flame", "ascension:particle_field_mote"],
          "colours": ["#FFB25A", "#FF694A"],
          "density": 16,
          "radius": { "min": 0.6, "max": 1.4 }
        }
      }
    ]
  },
  "require_targets": false,
  "actions": [
    {
      "type": "ascension:cultivate",
      "path": "ascension:foundation/body",
      "secondary_path": "ascension:elemental/fire",
      "rate": { "base": 1.5, "per_mastery": 0.25 }
    }
  ]
}
```

## `example:ember_body/falling_mountain_cut`
```json
{
  "type": "ascension:active",
  "name": "Falling Mountain Cut",
  "description": "Bring the weapon down with the weight of a mountain.",
  "target": {
    "type": "ascension:ray",
    "range": 5,
    "filter": { "relations": ["hostile"] }
  },
  "actions": [
    {
      "type": "ascension:damage",
      "base": { "base": 6, "per_mastery": 2 },
      "weapon": { "base": 1, "per_mastery": 0.1 },
      "stats": { "ascension:strength": 0.35 },
      "classifications": ["ascension:skill", "ascension:weapon", "ascension:body"],
      "path": "ascension:foundation/body"
    },
    {
      "type": "ascension:visual",
      "subject": "target",
      "visual": "ascension:generic/impact_ring_01",
      "duration": 10,
      "tint": [255, 180, 110, 230]
    }
  ],
  "cost": { "resource": "ascension:stamina", "amount": 12 },
  "cooldown": { "base": 60, "per_mastery": -5, "minimum": 30 }
}
```

## `example:ember_body_art`
```json
{
  "type": "ascension:simple_technique",
  "name": "Ember Body Art",
  "description": "Temper flesh with disciplined fire circulation.",
  "on_added": [
    {
      "type": "ascension:grant_skills",
      "skills": [
        "example:ember_body/cultivation",
        "example:ember_body/falling_mountain_cut"
      ]
    }
  ],
  "item_tooltip": {
    "theme": "ascension:technique_manual",
    "template": "ascension:default_cultivation_technique",
    "rank": "ascension:profound"
  }
}
```

Result: learning the manual grants Ember Meridian Breathing and Falling Mountain Cut; forgetting the technique removes both.

# Complete aura skills
These two skills replace the old hard-coded Foxfire Manipulation and Indestructible Vajra. They scale with the caster's realm and with mastery, and train through the normal `mastery_xp` curve. The path IDs and the damage attribute are examples; use your own.

## `example:foxfire_manipulation`
Orbs circle the caster for a long time and each fires at a random nearby enemy every second.

```json
{
  "type": "ascension:active_advanced",
  "name": "Foxfire Manipulation",
  "description": "Summon foxfire orbs that circle you and burn nearby enemies.",
  "cooldown": 900,
  "actions": [
    {
      "type": "ascension:aura",
      "key": "ascension:foxfire_manipulation",
      "duration": {
        "start": 600,
        "per_major_realm": 100,
        "per_mastery": 75,
        "path": "ascension:foundation/soul"
      },
      "stacking": "refresh",
      "on_start": [
        {
          "type": "ascension:particle_shape",
          "shape": {
            "type": "sphere_volume",
            "radius": 2.0,
            "points": 50,
            "placement": "random",
            "frame": "world"
          },
          "emitter": {
            "particle": "minecraft:soul_fire_flame",
            "motion": "radial_out",
            "speed": 0.1
          }
        },
        {
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 2.5,
            "points": 36,
            "offset": [
              0,
              -0.9,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:enchanted_hit",
            "motion": "up",
            "speed": 0.05
          }
        }
      ],
      "on_end": [
        {
          "type": "ascension:particle_shape",
          "shape": {
            "type": "sphere_volume",
            "radius": 2.0,
            "points": 30,
            "placement": "random",
            "frame": "world"
          },
          "emitter": {
            "particle": "minecraft:cloud",
            "motion": "up",
            "speed": 0.05,
            "speed_jitter": 0.5
          }
        }
      ],
      "orbitals": [
        {
          "count": {
            "start": 3,
            "per_major_realm": 0.5,
            "per_mastery": 0.5,
            "path": "ascension:foundation/soul",
            "floor": true
          },
          "layout": "ring",
          "radius": {
            "start": 2.0,
            "per_mastery": 0.25
          },
          "height": 1.5,
          "bob_amplitude": 0.5,
          "bob_speed": 0.05,
          "angular_speed": 5.7,
          "body": {
            "shape": {
              "type": "point"
            },
            "emitter": {
              "particle": "minecraft:soul_fire_flame"
            }
          },
          "trail": {
            "shape": {
              "type": "point"
            },
            "emitter": {
              "particle": "minecraft:enchant",
              "motion": "random",
              "speed": 0.02
            }
          },
          "attack": {
            "range": {
              "start": 10.0,
              "per_mastery": 1.5
            },
            "interval": 20,
            "select": "random",
            "targets": 1,
            "filter": {
              "players": true,
              "monsters": true,
              "other": true
            },
            "beam": {
              "particle": "minecraft:soul_fire_flame",
              "motion": "random",
              "speed": 0.05
            },
            "beam_points": 20,
            "impact": {
              "shape": {
                "type": "sphere_volume",
                "radius": 0.5,
                "points": 15,
                "placement": "random",
                "frame": "world"
              },
              "emitter": {
                "particle": "minecraft:soul_fire_flame",
                "motion": "radial_out",
                "speed": 0.1
              }
            },
            "damage": {
              "amount": {
                "start": 2.0,
                "per_major_realm": 0.5,
                "per_mastery": 0.5,
                "path": "ascension:foundation/soul",
                "multiplier": {
                  "start": 0.0,
                  "per_major_realm": 0.8,
                  "per_minor_realm": 0.2,
                  "path": "ascension:foundation/soul",
                  "attribute": "ascension:skill_damage_multiplier",
                  "min": 1.0
                }
              },
              "jitter_min": 0.7,
              "jitter_max": 1.3,
              "damage_type": "minecraft:magic",
              "ignite_ticks": 100,
              "minimum": 1.0
            }
          }
        }
      ]
    }
  ],
  "mastery_cap": "transcendence",
  "mastery_xp": {
    "minor_mastery": 100,
    "major_mastery": 300,
    "perfection": 900,
    "transcendence": 2500
  },
  "cost": {
    "resource": "ascension:qi",
    "amount": 15
  }
}
```

| Part | What it does |
|---|---|
| `duration` | `600` ticks plus `100` per major realm plus `75` per mastery rank above Initiate (the original `20 × (30 + 5 × major)`) |
| `orbitals[0].count` | `floor(3 + 0.5 × major)` plus half an orb per mastery rank |
| `orbitals[0].body`, `trail` | Soul-fire flame at each orb, enchant glyphs on its trail |
| `attack.range` | `10` blocks plus `1.5` per rank |
| `attack.damage.amount` | `(2 + 0.5 × major + 0.5 × ranks)` times `(damage attribute + 0.8 × major + 0.2 × minor)`, minimum `1`, random `0.7..1.3` per orb, ignites for 5 seconds |
| `attack.beam`, `impact` | The soul-fire line from orb to target and the burst on impact |
| `cost`, `cooldown` | `15` qi, 45 seconds |

## `example:indestructible_vajra`
A golden bell wraps the caster, absorbs every hit, and on ending releases half of what it absorbed as a shockwave.

```json
{
  "type": "ascension:active_advanced",
  "name": "Indestructible Vajra",
  "description": "Wrap yourself in a golden bell that absorbs all damage, then shatters and returns it as a shockwave.",
  "cooldown": 2400,
  "actions": [
    {
      "type": "ascension:aura",
      "key": "ascension:indestructible_vajra",
      "duration": {
        "start": 100,
        "per_major_realm": 20,
        "per_mastery": 25,
        "path": "ascension:foundation/body"
      },
      "stacking": "ignore",
      "hurt": {
        "absorb": 1.0,
        "store_variable": "ascension:vajra/stored",
        "actions": [
          {
            "type": "ascension:sound",
            "sound": "minecraft:block.bell.use",
            "volume": 1.4,
            "pitch": 0.7
          },
          {
            "type": "ascension:particle_shape",
            "shape": {
              "type": "ring",
              "radius": 2.8,
              "points": 40,
              "offset": [
                0,
                0.1,
                0
              ],
              "frame": "world"
            },
            "emitter": {
              "particle": "minecraft:dust",
              "color": "#FFE9A0",
              "size": 1.6,
              "motion": "radial_out",
              "speed": 0.12
            },
            "anim": {
              "duration": 8,
              "grow_from": 0.4
            }
          },
          {
            "comment": "absorbed force pulled into the bell",
            "type": "ascension:particle_shape",
            "shape": {
              "type": "sphere_volume",
              "radius": 1.4,
              "points": 10,
              "placement": "random",
              "frame": "world"
            },
            "emitter": {
              "particle": "minecraft:dust",
              "color": "#FFCC00",
              "size": 1.2,
              "motion": "radial_in",
              "speed": 0.15
            }
          },
          {
            "comment": "the striking log swings in",
            "type": "ascension:particle_shape",
            "shape": {
              "type": "line",
              "length": 1.5,
              "points": 8,
              "offset": [
                0,
                0.2,
                -2.1
              ]
            },
            "emitter": {
              "particle": "minecraft:end_rod",
              "motion": "tangent",
              "speed": 0.4
            }
          },
          {
            "type": "ascension:screen_fx",
            "targets": "caster",
            "duration": 6,
            "fade_in": 1,
            "fade_out": 4,
            "shake": 0.6,
            "shake_speed": 3.0
          }
        ]
      },
      "on_start": [
        {
          "type": "ascension:sound",
          "sound": "minecraft:block.bell.use",
          "volume": 2.0,
          "pitch": 0.5
        },
        {
          "type": "ascension:sound",
          "sound": "minecraft:block.bell.resonate",
          "volume": 1.0,
          "pitch": 0.5
        },
        {
          "comment": "the bell forms from the mouth upward",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "profile",
            "radius": 1.6,
            "height": 2.5,
            "points": 18,
            "spacing": 0.15,
            "offset": [
              0,
              -0.9,
              0
            ],
            "profile": [
              {
                "at": 0.0,
                "scale": 1.0
              },
              {
                "at": 0.05,
                "scale": 0.9
              },
              {
                "at": 0.14,
                "scale": 0.78
              },
              {
                "at": 0.45,
                "scale": 0.76
              },
              {
                "at": 0.75,
                "scale": 0.7
              },
              {
                "at": 0.88,
                "scale": 0.52
              },
              {
                "at": 0.95,
                "scale": 0.3
              },
              {
                "at": 1.0,
                "scale": 0.12
              }
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFE9A0",
            "size": 1.2
          },
          "anim": {
            "duration": 12,
            "reveal": true
          }
        },
        {
          "comment": "bell body: flared mouth, straight waist, rounded shoulders, crown",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "profile",
            "radius": 1.6,
            "height": 2.5,
            "points": 12,
            "spacing": 0.25,
            "offset": [
              0,
              -0.9,
              0
            ],
            "profile": [
              {
                "at": 0.0,
                "scale": 1.0
              },
              {
                "at": 0.05,
                "scale": 0.9
              },
              {
                "at": 0.14,
                "scale": 0.78
              },
              {
                "at": 0.45,
                "scale": 0.76
              },
              {
                "at": 0.75,
                "scale": 0.7
              },
              {
                "at": 0.88,
                "scale": 0.52
              },
              {
                "at": 0.95,
                "scale": 0.3
              },
              {
                "at": 1.0,
                "scale": 0.12
              }
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#C9A227",
            "size": 1.0
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "eight vertical ribs (casting seams)",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "profile",
            "radius": 1.6,
            "height": 2.5,
            "points": 8,
            "spacing": 0.25,
            "offset": [
              0,
              -0.9,
              0
            ],
            "profile": [
              {
                "at": 0.0,
                "scale": 1.0
              },
              {
                "at": 0.05,
                "scale": 0.9
              },
              {
                "at": 0.14,
                "scale": 0.78
              },
              {
                "at": 0.45,
                "scale": 0.76
              },
              {
                "at": 0.75,
                "scale": 0.7
              },
              {
                "at": 0.88,
                "scale": 0.52
              },
              {
                "at": 0.95,
                "scale": 0.3
              },
              {
                "at": 1.0,
                "scale": 0.12
              }
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#8C6A1E",
            "size": 0.8
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 1.25,
            "points": 24,
            "offset": [
              0,
              -0.55,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFE9A0",
            "size": 1.4
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 1.22,
            "points": 24,
            "offset": [
              0,
              0.22,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFE9A0",
            "size": 1.4
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 1.12,
            "points": 24,
            "offset": [
              0,
              0.97,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFE9A0",
            "size": 1.4
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "heavy rim at the mouth",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 1.62,
            "points": 36,
            "offset": [
              0,
              -0.87,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#8C6A1E",
            "size": 1.8
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "eight lotus-petal flames around the mouth",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 1.78,
            "points": 8,
            "offset": [
              0,
              -0.84,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:flame"
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "studs, first row",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 1.18,
            "points": 12,
            "offset": [
              0,
              0.5,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFF1B8",
            "size": 2.0
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "studs, second row, offset half a step",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 1.16,
            "points": 12,
            "rotation": [
              0,
              15,
              0
            ],
            "offset": [
              0,
              0.7,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFF1B8",
            "size": 2.0
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "hanging loop on top",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": 0.3,
            "points": 14,
            "rotation": [
              90,
              0,
              0
            ],
            "offset": [
              0,
              1.92,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#8C6A1E",
            "size": 1.4
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "neck between crown and loop",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "line",
            "length": 0.32,
            "points": 4,
            "rotation": [
              90,
              0,
              0
            ],
            "offset": [
              0,
              1.6,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#8C6A1E",
            "size": 1.4
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "striking log hanging behind the bell",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "line",
            "length": 1.5,
            "points": 8,
            "offset": [
              0,
              0.2,
              -2.1
            ]
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#6B4423",
            "size": 1.8
          },
          "anim": {
            "duration": -1,
            "interval": 5,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "comment": "light on the ground inside the bell",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "disc",
            "radius": 1.5,
            "points": 10,
            "placement": "random",
            "offset": [
              0,
              -0.85,
              0
            ]
          },
          "emitter": {
            "particle": "minecraft:end_rod",
            "motion": "up",
            "speed": 0.02
          },
          "anim": {
            "duration": -1,
            "interval": 8,
            "follow": true,
            "bind": "ascension:indestructible_vajra"
          }
        },
        {
          "type": "ascension:screen_fx",
          "targets": "caster",
          "duration": 20,
          "fade_in": 2,
          "fade_out": 18,
          "tint": "#FFCC00",
          "vignette": 0.4,
          "fov_delta": -4.0
        }
      ],
      "on_end": [
        {
          "type": "ascension:sound",
          "sound": "minecraft:block.bell.resonate",
          "volume": 2.0,
          "pitch": 0.5
        },
        {
          "type": "ascension:repeat",
          "times": 3,
          "interval": 6,
          "actions": [
            {
              "type": "ascension:sound",
              "sound": "minecraft:block.bell.use",
              "volume": 2.0,
              "pitch": 0.5
            },
            {
              "type": "ascension:particle_shape",
              "shape": {
                "type": "ring",
                "radius": 2.8,
                "points": 40,
                "offset": [
                  0,
                  0.1,
                  0
                ],
                "frame": "world"
              },
              "emitter": {
                "particle": "minecraft:dust",
                "color": "#FFE9A0",
                "size": 1.6,
                "motion": "radial_out",
                "speed": 0.12
              },
              "anim": {
                "duration": 8,
                "grow_from": 0.4
              }
            }
          ]
        },
        {
          "comment": "bell shatters",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "sphere_volume",
            "radius": 2.2,
            "points": 40,
            "placement": "random",
            "frame": "world"
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFCC00",
            "motion": "radial_out",
            "speed": 0.3,
            "speed_jitter": 0.5
          }
        },
        {
          "comment": "expanding shockwave ring, 10 ticks, same radius as the damage area",
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": {
              "start": 5.0,
              "per_major_realm": 1.0,
              "per_mastery": 0.5,
              "path": "ascension:foundation/body"
            },
            "points": 48,
            "offset": [
              0,
              -0.9,
              0
            ],
            "frame": "world",
            "thickness": 1.0
          },
          "emitter": {
            "particle": "minecraft:dust",
            "color": "#FFD633",
            "per_point": 2
          },
          "anim": {
            "duration": 10,
            "grow_from": 0.1
          }
        },
        {
          "type": "ascension:particle_shape",
          "shape": {
            "type": "ring",
            "radius": {
              "start": 5.0,
              "per_major_realm": 1.0,
              "per_mastery": 0.5,
              "path": "ascension:foundation/body"
            },
            "points": 36,
            "offset": [
              0,
              -0.9,
              0
            ],
            "frame": "world"
          },
          "emitter": {
            "particle": "minecraft:flame",
            "motion": "radial_out",
            "speed": 0.1
          },
          "anim": {
            "duration": 10,
            "grow_from": 0.1,
            "interval": 2
          }
        },
        {
          "type": "ascension:area_effect",
          "area": {
            "type": "sphere",
            "radius": {
              "start": 5.0,
              "per_major_realm": 1.0,
              "per_mastery": 0.5,
              "path": "ascension:foundation/body"
            }
          },
          "filter": {
            "players": true,
            "monsters": true,
            "other": true
          },
          "damage": {
            "amount": {
              "start": 0.0,
              "per_mastery": 1.0
            },
            "from_variable": "ascension:vajra/stored",
            "variable_multiplier": 0.5,
            "minimum": 2.0,
            "falloff": "linear",
            "damage_type": "minecraft:magic",
            "knockback": {
              "damage_scale": 0.2,
              "upward": 0.3,
              "mode": "away"
            }
          },
          "hit_burst": {
            "shape": {
              "type": "sphere_volume",
              "radius": 0.4,
              "points": 6,
              "placement": "random",
              "frame": "world"
            },
            "emitter": {
              "particle": "minecraft:firework",
              "motion": "random",
              "speed": 0.1
            }
          }
        },
        {
          "type": "ascension:screen_fx",
          "targets": "radius",
          "radius": 24.0,
          "duration": 14,
          "fade_in": 1,
          "fade_out": 10,
          "shake": 1.0,
          "shake_speed": 3.0
        },
        {
          "type": "ascension:mastery_gate",
          "minimum": "perfection",
          "actions": [
            {
              "type": "ascension:area_effect",
              "area": {
                "type": "sphere",
                "radius": {
                  "start": 5.0,
                  "per_major_realm": 1.0,
                  "per_mastery": 0.5,
                  "path": "ascension:foundation/body"
                }
              },
              "filter": {
                "players": true,
                "monsters": true,
                "other": true
              },
              "damage": {
                "amount": 0.0,
                "ignite_ticks": 100
              }
            }
          ]
        }
      ]
    }
  ],
  "mastery_cap": "transcendence",
  "mastery_xp": {
    "minor_mastery": 100,
    "major_mastery": 300,
    "perfection": 900,
    "transcendence": 2500
  },
  "cost": {
    "resource": "ascension:qi",
    "amount": 10
  }
}
```

| Part | What it does |
|---|---|
| `duration` | `100` ticks plus `20` per major realm of the body path plus `25` per rank (the original `20 × (5 + major)`) |
| `hurt` | Negates all damage and stores it in `ascension:vajra/stored`. Every absorbed hit tolls the bell: a bell sound, a ripple ring expanding from the bell, force pulled into it, the log swinging in, and a small camera shake |
| `on_start` | A temple bell that forms from the mouth upward and then follows the caster until the aura ends (`follow` + `bind`): a flared mouth with a heavy rim and eight flame petals, a straight waist with eight casting seams and three decorated bands, two rows of studs on the shoulder, a rounded crown with a neck and hanging loop, and the striking log hung behind it. A bell tone rings as it forms, plus a golden screen tint |
| `on_end` area_effect | Everything within `5 + major + 0.5 × ranks` takes half the stored damage (at least `2`) with linear falloff and knockback scaled by the damage |
| `on_end` tolling | The bell tolls three times (`repeat`), each with a ripple, before it shatters |
| `on_end` shockwave | An expanding ring that matches the damage radius, then a camera shake for players within 24 blocks |
| `mastery_gate` | From Perfection the shockwave also ignites everything it hits |

## `example:tremor_sense`
A sensing skill built on Divine Sense: it feels the ores and herbs buried around the caster. Mastery widens the reach (`14` to `38` blocks), lengthens the sense (5 to 13 seconds), speeds the wave, and unlocks rarer blocks rank by rank.

```json
{
  "type": "ascension:active_advanced",
  "name": "Tremor Sense",
  "description": "Send a tremor through the earth to feel the ores and herbs buried around you. Mastery widens the reach, lengthens the sense, and attunes it to rarer finds.",
  "target": {
    "type": "ascension:self"
  },
  "require_targets": false,
  "block_list": {
    "initiate": [
      "#minecraft:coal_ores, #D0D0D0",
      "#minecraft:copper_ores, #E07B39",
      "#minecraft:iron_ores, #E8C3A8",
      "minecraft:red_mushroom, #E04848",
      "minecraft:brown_mushroom, #B0803F"
    ],
    "minor_mastery": [
      "#minecraft:gold_ores, #FFD83A",
      "#minecraft:redstone_ores, #FF2A2A",
      "#minecraft:lapis_ores, #3F6BFF",
      "minecraft:sweet_berry_bush, #C23B5A"
    ],
    "major_mastery": [
      "#minecraft:diamond_ores, #4AEDD9",
      "#minecraft:emerald_ores, #17DD62",
      "minecraft:nether_quartz_ore, #F2EBDD",
      "minecraft:nether_gold_ore, #FFB347"
    ],
    "perfection": [
      "minecraft:ancient_debris, #A86A55",
      "minecraft:amethyst_cluster, #B77DFF",
      "minecraft:budding_amethyst, #9A5BE8"
    ],
    "transcendence": [
      "minecraft:spawner, #FF4FD8",
      "minecraft:sculk_catalyst, #31C7C0"
    ]
  },
  "actions": [
    {
      "type": "ascension:tremor_sense",
      "radius": {
        "base": 14.0,
        "per_mastery": 6.0,
        "maximum": 64.0
      },
      "speed": {
        "base": 12.0,
        "per_mastery": 3.0,
        "maximum": 40.0
      },
      "duration": {
        "base": 100.0,
        "per_mastery": 40.0,
        "maximum": 400.0
      },
      "color": "#8B5A2B",
      "max_blocks": 1500
    },
    {
      "type": "ascension:sound",
      "sound": "minecraft:block.deepslate.break",
      "volume": 1.6,
      "pitch": 0.5
    },
    {
      "type": "ascension:sound",
      "sound": "minecraft:entity.iron_golem.step",
      "volume": 1.4,
      "pitch": 0.6
    },
    {
      "type": "ascension:particle_shape",
      "shape": {
        "type": "ring",
        "radius": {
          "base": 14.0,
          "per_mastery": 6.0,
          "maximum": 64.0
        },
        "points": 64,
        "offset": [
          0,
          -0.85,
          0
        ],
        "frame": "world",
        "thickness": 0.4
      },
      "emitter": {
        "particle": "minecraft:dust",
        "color": "#8B5A2B",
        "size": 1.6,
        "per_point": 2,
        "motion": "radial_out",
        "speed": 0.05
      },
      "anim": {
        "duration": 14,
        "grow_from": 0.05
      }
    },
    {
      "type": "ascension:particle_shape",
      "shape": {
        "type": "disc",
        "radius": 2.5,
        "points": 24,
        "placement": "random",
        "offset": [
          0,
          -0.8,
          0
        ],
        "frame": "world"
      },
      "emitter": {
        "particle": "minecraft:smoke",
        "motion": "up",
        "speed": 0.03
      }
    },
    {
      "type": "ascension:screen_fx",
      "targets": "caster",
      "duration": 20,
      "fade_in": 1,
      "fade_out": 16,
      "shake": 0.4,
      "shake_speed": 2.0,
      "tint": "#8B5A2B"
    }
  ],
  "cost": {
    "resource": "ascension:qi",
    "operation": "ascension:consume",
    "source": "ascension:skill_casting",
    "amount": {
      "base": 25.0
    }
  },
  "cooldown": {
    "base": 240.0
  },
  "mastery_cap": "transcendence",
  "mastery_xp": {
    "minor_mastery": 100,
    "major_mastery": 300,
    "perfection": 900,
    "transcendence": 2500
  }
}
```

| Part | What it does |
|---|---|
| `block_list` | Initiate: coal, copper, iron, mushrooms. Minor: gold, redstone, lapis, berry bushes. Major: diamond, emerald, nether ores. Perfection: ancient debris, amethyst. Transcendence: spawners, sculk catalysts. Swap in your own herb blocks |
| `ascension:tremor_sense` | Scans, sends the wave in brown, and outlines each block in its own colour |
| `sound` and `particle_shape` | A rumble, a brown dust ring that grows to the sensing radius, and dust rising from the ground |
| `screen_fx` | A soft brown tint and a small shake for the caster |

## `example:sword_slash`
Needs any item in the `minecraft:swords` tag in the main hand to cast. Sends an upright crescent of sword qi flying the way you look, up or down as well as forward, that tears a deep crevasse through everything it meets and hurts what stands in it. Realm of the sword path and mastery lengthen, widen and deepen the cut and raise the damage.

```json
{
  "type": "ascension:active_advanced",
  "name": "Sword Slash",
  "description": "Cut the air with your sword and send an upright crescent of sword qi flying the way you look, up or down as well as forward. It tears a deep crevasse through everything it meets. Realm and mastery lengthen the cut, widen and deepen the crevasse, and make it hit harder.",
  "target": {
    "type": "ascension:self"
  },
  "require_targets": false,
  "cast_requirements": [
    {
      "condition": {
        "type": "ascension:holding_item",
        "hand": "main_hand",
        "tag": "minecraft:swords"
      },
      "message": "You need a sword in your hand."
    }
  ],
  "actions": [
    {
      "type": "ascension:sound",
      "sound": "minecraft:entity.player.attack.sweep",
      "volume": 1.2,
      "pitch": 1.0
    },
    {
      "type": "ascension:slash_wave",
      "speed": {
        "start": 1.4,
        "per_mastery": 0.15,
        "max": 3.0
      },
      "range": {
        "start": 20.0,
        "per_major_realm": 3.0,
        "per_mastery": 3.0,
        "path": "ascension:weapon/sword",
        "max": 90.0
      },
      "width": {
        "start": 3.0,
        "per_major_realm": 0.5,
        "per_mastery": 0.5,
        "path": "ascension:weapon/sword",
        "max": 30.0
      },
      "height": {
        "start": 4.0,
        "per_major_realm": 0.4,
        "per_mastery": 0.5,
        "path": "ascension:weapon/sword",
        "max": 14.0
      },
      "depth": {
        "start": 6.0,
        "per_major_realm": 1.2,
        "per_mastery": 1.2,
        "path": "ascension:weapon/sword",
        "max": 40.0
      },
      "taper": 0.65,
      "damage": {
        "amount": {
          "start": 6.0,
          "per_major_realm": 2.5,
          "per_mastery": 2.0,
          "path": "ascension:weapon/sword",
          "max": 200.0
        },
        "falloff": "linear",
        "damage_type": "minecraft:player_attack",
        "classifications": [
          "ascension:skill",
          "ascension:weapon",
          "ascension:sword"
        ],
        "path": "ascension:weapon/sword",
        "knockback": {
          "strength": 0.5,
          "upward": 0.35,
          "mode": "away"
        }
      },
      "filter": {
        "players": true,
        "monsters": true,
        "other": true
      },
      "block_filter": {
        "max_hardness": 50.0,
        "blacklist_tag": "minecraft:wither_immune",
        "allow_fluid_breaking": false,
        "fluid_update": true
      },
      "block_result": {
        "debris": 2,
        "debris_speed": 0.35,
        "effect_chance": 0.1
      },
      "respect_protection": true,
      "tilt": 20,
      "blade": {
        "alpha": 0.9,
        "length": {
          "start": 10.0,
          "per_major_realm": 1.6,
          "per_mastery": 1.7,
          "path": "ascension:weapon/sword",
          "max": 54.0
        },
        "bulge": 0.14,
        "thickness": 0.45,
        "inner_color": "#D6F1FF",
        "outer_color": "#6FAEDB",
        "additive": true
      }
    },
    {
      "type": "ascension:screen_fx",
      "targets": "caster",
      "duration": 8,
      "fade_in": 1,
      "fade_out": 6,
      "shake": 0.5,
      "shake_speed": 3.0,
      "fov_delta": 2.0
    }
  ],
  "cost": {
    "resource": "ascension:qi",
    "operation": "ascension:consume",
    "source": "ascension:skill_casting",
    "amount": {
      "base": 25.0
    }
  },
  "cooldown": {
    "base": 120.0
  },
  "mastery_cap": "transcendence",
  "mastery_xp": {
    "minor_mastery": 100,
    "major_mastery": 300,
    "perfection": 900,
    "transcendence": 2500
  }
}
```

| Part | What it does |
|---|---|
| `cast_requirements` | Fails with "You need a sword in your hand." unless the main hand holds a sword |
| `slash_wave` direction | The full look direction, so it can fly up or down. Each cast it tips up to `20` degrees to a side at random, so it can run diagonally |
| `range` | `20` blocks plus `3` per major realm plus `3` per mastery rank, up to `90` |
| `width`, `height`, `depth` | `3` wide, `4` high and `6` deep at the start, growing with realm and mastery. `taper` `0.65` narrows the cut as it deepens |
| `damage` | `6` plus `2.5` per major realm plus `2` per rank, weakening with distance, with knockback away from the cut and the sword path and weapon classifications |
| `block_filter` | Cuts anything up to obsidian hardness and leaves wither-immune blocks alone. Cut blocks leave debris particles |
| `blade` | One upright line of pale blue light whose middle curves forward, flying with the wave and leaving nothing behind, blending from `inner_color` at the middle to a deeper blue `outer_color` at the edges. Its `length` is `height + depth`, so it spans the cut. For a dark blade, set darker colours and `additive: false` |
| `block_filter` fluids | `allow_fluid_breaking: false` leaves water and lava alone (waterlogged blocks keep their water); `fluid_update: true` lets fluids flow into the cut |
| `sound` and `screen_fx` | The sweep sound is its own `ascension:sound` action, then a short shake and field-of-view punch for the caster |

## `example:skyward_blink`
A channelled movement skill. Hold it to rise 20 blocks and hover, then blink forward again and again at that height, in the way you face. Realm and mastery raise you higher, lengthen each blink, and give you more of them.

```json
{
  "type": "ascension:active_advanced",
  "name": "Skyward Blink",
  "description": "Hold to rise high into the air and hover there. A white wave marks the top, then a light falls slowly ahead of you and you blink to where it lands, again and again, always at the same height and always the way you face. Realm and mastery raise you higher, lengthen each blink and give you more of them. Release to let go.",
  "target": {
    "type": "ascension:self"
  },
  "require_targets": false,
  "cast": {
    "mode": "channel"
  },
  "actions": [
    {
      "type": "ascension:blink_chain",
      "rise": {
        "start": 20.0,
        "per_major_realm": 2.0,
        "per_minor_realm": 0.4,
        "per_mastery": 2.0,
        "path": "ascension:foundation/soul",
        "max": 64.0
      },
      "rise_speed": 2.0,
      "distance": {
        "start": 10.0,
        "per_major_realm": 1.0,
        "per_minor_realm": 0.2,
        "per_mastery": 1.0,
        "path": "ascension:foundation/soul",
        "max": 40.0
      },
      "teleports": {
        "start": 3.0,
        "per_major_realm": 0.5,
        "per_minor_realm": 0.15,
        "per_mastery": 1.0,
        "path": "ascension:foundation/soul",
        "floor": true,
        "max": 16.0
      },
      "pause": 12,
      "descend_ticks": 30,
      "marker_height": 10.0,
      "safe_landing_ticks": 200,
      "on_launch": [
        {
          "type": "ascension:sound",
          "sound": "minecraft:entity.player.attack.sweep",
          "volume": 1.0,
          "pitch": 0.6
        }
      ],
      "on_top": [
        {
          "type": "ascension:render",
          "key": "ascension:skyward_blink/top",
          "kind": "wave",
          "follow": false,
          "duration": 12,
          "fade_in": 0,
          "fade_out": 0,
          "size": {
            "radius": 4.0
          },
          "style": {
            "color": "#FFFFFF"
          },
          "wave_speed": 8.0,
          "audience": {
            "targets": "tracking"
          }
        },
        {
          "type": "ascension:sound",
          "sound": "minecraft:block.beacon.activate",
          "volume": 1.0,
          "pitch": 1.6
        }
      ],
      "marker": [
        {
          "shape": {
            "type": "line",
            "length": 3.0,
            "points": 8,
            "rotation": [
              90,
              0,
              0
            ],
            "frame": "world"
          },
          "emitter": {
            "particle": "minecraft:end_rod"
          }
        },
        {
          "shape": {
            "type": "sphere_volume",
            "radius": 0.35,
            "points": 5,
            "placement": "random",
            "frame": "world"
          },
          "emitter": {
            "particle": "minecraft:end_rod",
            "motion": "random",
            "speed": 0.02
          }
        }
      ],
      "marker_land": [
        {
          "shape": {
            "type": "sphere_volume",
            "radius": 1.2,
            "points": 20,
            "placement": "random",
            "frame": "world"
          },
          "emitter": {
            "particle": "minecraft:end_rod",
            "motion": "radial_out",
            "speed": 0.15
          }
        }
      ],
      "on_teleport": [
        {
          "type": "ascension:sound",
          "sound": "minecraft:entity.enderman.teleport",
          "volume": 1.0,
          "pitch": 1.0
        }
      ],
      "on_arrive": [
        {
          "type": "ascension:render",
          "key": "ascension:skyward_blink/arrive",
          "kind": "wave",
          "follow": false,
          "duration": 12,
          "fade_in": 0,
          "fade_out": 0,
          "size": {
            "radius": 4.0
          },
          "style": {
            "color": "#FFFFFF"
          },
          "wave_speed": 8.0,
          "audience": {
            "targets": "tracking"
          }
        },
        {
          "type": "ascension:repeat",
          "times": 4,
          "interval": 8,
          "actions": [
            {
              "type": "ascension:sound",
              "sound": "minecraft:entity.warden.heartbeat",
              "volume": 1.2,
              "pitch": 1.0
            }
          ]
        }
      ],
      "on_end": [
        {
          "type": "ascension:sound",
          "sound": "minecraft:entity.enderman.teleport",
          "volume": 0.6,
          "pitch": 1.4
        }
      ]
    }
  ],
  "cost": {
    "resource": "ascension:qi",
    "operation": "ascension:consume",
    "source": "ascension:skill_casting",
    "amount": {
      "base": 1.5
    }
  },
  "cooldown": {
    "base": 300.0
  },
  "mastery_cap": "transcendence",
  "mastery_xp": {
    "minor_mastery": 100,
    "major_mastery": 300,
    "perfection": 900,
    "transcendence": 2500
  }
}
```

| Part | What it does |
|---|---|
| `cast` | `channel`: the `blink_chain` action runs every tick while the key is held, and the `cost` is paid every tick. Releasing the key ends it |
| `rise` | `20` blocks plus `2` per major realm, `0.4` per minor realm and `2` per mastery rank, up to `64` |
| `distance` | `10` blocks plus `1` per major realm, `0.2` per minor realm and `1` per mastery rank, up to `40` |
| `teleports` | `3` plus `0.5` per major realm, `0.15` per minor realm and `1` per mastery rank, rounded down, up to `16` |
| `on_top` | The Divine Sense wave effect in white from the caster's feet, range `4` (just the wave: no entities are outlined), visible to everyone tracking them, and a soft chime |
| `marker` | A line of light above a glowing point, falling slowly (30 ticks) from 10 blocks above the landing point to the hover height |
| `on_teleport` | The enderman teleport sound where the caster leaves |
| `on_arrive` | The same wave again from the caster's feet where they arrive, and the warden heartbeat four times (`repeat`) |
| `safe_landing_ticks` | `200` ticks without fall damage once it ends |

## `example:bloodfeast_banquet`
A channelled skill: hold the key to drain everything around you and turn it into cultivation. It shows the field with render effects, drains with an area effect, and pulls the life to you with a particle stream.

```json
{
  "type": "ascension:active_advanced",
  "name": "Bloodfeast Banquet",
  "description": "Hold to drain the life of everything around you and feed it into your cultivation. The red field marks how far your hunger reaches.",
  "target": {
    "type": "ascension:self"
  },
  "require_targets": false,
  "cast": {
    "mode": "channel",
    "movement": {
      "horizontal_drag": 0.35,
      "disable_sprinting": true
    }
  },
  "actions": [
    {
      "type": "ascension:render",
      "key": "ascension:bloodfeast_banquet/ring",
      "kind": "ring",
      "follow": true,
      "duration": 8,
      "fade_in": 4,
      "fade_out": 6,
      "size": {
        "radius": {
          "start": 6.0,
          "per_major_realm": 1.5,
          "per_mastery": 1.0,
          "path": "ascension:foundation/soul",
          "max": 40.0
        },
        "width": 0.55
      },
      "style": {
        "color": "#BF050A",
        "alpha": 0.88
      },
      "audience": {
        "targets": "tracking",
        "interval": 4
      },
      "pulse": {
        "speed": 0.19,
        "amplitude": 0.12
      }
    },
    {
      "type": "ascension:render",
      "key": "ascension:bloodfeast_banquet/wave",
      "kind": "wave",
      "follow": true,
      "duration": 8,
      "fade_in": 0,
      "fade_out": 0,
      "size": {
        "radius": {
          "start": 6.0,
          "per_major_realm": 1.5,
          "per_mastery": 1.0,
          "path": "ascension:foundation/soul",
          "max": 40.0
        }
      },
      "style": {
        "color": "#BF050A"
      },
      "wave_speed": {
        "start": 2.4,
        "per_major_realm": 0.6,
        "per_mastery": 0.4,
        "path": "ascension:foundation/soul",
        "max": 16.0
      },
      "expand": {
        "period": 60,
        "count": 1
      },
      "audience": {
        "targets": "tracking",
        "interval": 4
      }
    },
    {
      "type": "ascension:render",
      "key": "ascension:bloodfeast_banquet/mist",
      "kind": "column",
      "follow": true,
      "duration": 8,
      "fade_in": 4,
      "fade_out": 6,
      "size": {
        "radius": {
          "start": 6.0,
          "per_major_realm": 1.5,
          "per_mastery": 1.0,
          "path": "ascension:foundation/soul",
          "max": 40.0
        },
        "height": 2.0
      },
      "style": {
        "color": "#BF050A",
        "alpha": 0.45
      },
      "audience": {
        "targets": "tracking",
        "interval": 4
      },
      "pulse": {
        "speed": 0.19,
        "amplitude": 0.18
      },
      "comment": "a wall of mist with bands of light flowing upward"
    },
    {
      "type": "ascension:area_effect",
      "area": {
        "type": "sphere",
        "radius": {
          "start": 6.0,
          "per_major_realm": 1.5,
          "per_mastery": 1.0,
          "path": "ascension:foundation/soul",
          "max": 40.0
        }
      },
      "filter": {
        "players": true,
        "monsters": true,
        "other": true
      },
      "damage": {
        "amount": {
          "start": 0.5,
          "per_major_realm": 0.1,
          "path": "ascension:foundation/soul"
        },
        "damage_type": "minecraft:magic"
      },
      "on_complete": [
        {
          "type": "ascension:cultivate",
          "path": "ascension:foundation/soul",
          "consume_atmospheric_qi": false,
          "rate": {
            "base": 0.0,
            "terms": [
              {
                "source": {
                  "type": "ascension:context",
                  "key": "ascension:area/targets"
                },
                "scale": 0.8
              }
            ]
          }
        }
      ]
    },
    {
      "type": "ascension:particle_stream",
      "area": {
        "type": "sphere",
        "radius": {
          "start": 6.0,
          "per_major_realm": 1.5,
          "per_mastery": 1.0,
          "path": "ascension:foundation/soul",
          "max": 40.0
        }
      },
      "filter": {
        "players": true,
        "monsters": true,
        "other": true
      },
      "flow": "to_subject",
      "points": 5,
      "jitter": 0.15,
      "from_height": 0.5,
      "to_height": 0.75,
      "emitter": {
        "particle": "minecraft:crimson_spore",
        "motion": "toward_center",
        "speed": 0.06
      },
      "on_target": {
        "shape": {
          "type": "sphere_volume",
          "radius": 0.5,
          "points": 4,
          "placement": "random",
          "frame": "world"
        },
        "emitter": {
          "particle": "minecraft:dust",
          "color": "#BF050A",
          "size": 1.0,
          "motion": "up",
          "speed": 0.04
        }
      }
    }
  ],
  "cost": {
    "resource": "ascension:qi",
    "operation": "ascension:consume",
    "source": "ascension:skill_casting",
    "amount": {
      "base": 2.0,
      "terms": [
        {
          "source": {
            "type": "ascension:path_realm_multiplier",
            "path": "ascension:foundation/soul",
            "bonus_per_major_realm": 0.5
          },
          "operation": "multiply"
        }
      ]
    }
  },
  "mastery_cap": "transcendence",
  "mastery_xp": {
    "minor_mastery": 100,
    "major_mastery": 300,
    "perfection": 900,
    "transcendence": 2500
  }
}
```

| Part | What it does |
|---|---|
| `cast` | A channel: the actions below run every tick while held, and the `cost` is paid every tick |
| `ascension:render` ring | The red circle line on the ground, middle left empty, breathing slowly (about once every 5 seconds). Sent every 4 ticks with a short `duration`, so it keeps refreshing while you hold and fades out when you let go |
| `ascension:render` mist | The same circle rising as a wall of mist two blocks high. It is brightest at the bottom, starts fading right away, and keeps a faint tail so the top is still noticeable |
| `ascension:render` wave | The Divine Sense wave, repeating every 3 seconds (`expand.period`) from the caster as they move (`follow`), with no entity outlines, so it is only the wave. `wave_speed` is the radius divided by 2.5, so the wave crosses the field in 2.5 seconds and reaches the circle line |
| `area_effect` | Each tick every living thing in the field takes `0.5 + 0.1 per major realm` magic damage. Its `on_complete` then runs `ascension:cultivate` once with a rate of `0.8` per entity hit (`ascension:area/targets`) |
| `consume_atmospheric_qi: false` | The cultivation comes from the life drained, not from the air. See the note under [Actions and definitions](#actions-and-definitions) |
| `particle_stream` | A line of crimson spores from every entity in the field into your chest, plus a rising red mist drawn on each of them |
| `cost` | `2 × (1 + 0.5 per major realm)` qi per tick, the old `2 + 1 per realm` |
| radius | `6` blocks plus `1.5` per major realm plus `1` per mastery rank, capped at `40`. Replace with your realm range formula |

## Grant them from a technique
```json
{
  "type": "ascension:simple_technique",
  "name": "Golden Bell Art",
  "description": "Temper flesh into an indestructible vessel.",
  "on_added": [
    { "type": "ascension:grant_skills", "skills": [ "example:indestructible_vajra" ] }
  ]
}
```
Forgetting the technique removes the skill, and because the skill is `ascension:active_advanced` its running aura ends with it.

## World destruction
A slash that cuts the ground open, with a crater that ripples outward, throws debris, and heals itself after ten seconds:
```json
"actions": [
  {
    "type": "ascension:particle_shape",
    "shape": { "type": "arc", "radius": 4, "arc": 140, "points": 40, "rotation": [0, 0, 35],
               "thickness": 0.3, "offset": [0, 0.3, 1.0], "placement": "jittered", "frame": "look" },
    "emitter": { "particle": "minecraft:end_rod", "motion": "tangent", "speed": 0.2 },
    "anim": { "duration": 6, "reveal": true }
  },
  {
    "type": "ascension:block_break",
    "area": { "type": "sphere", "radius": 6, "clip": "lower", "offset": [0, -1, 6] },
    "pacing": { "mode": "ripple", "duration": 12, "max_blocks": 6000 },
    "filter": { "max_hardness": 50, "blacklist_tag": "minecraft:wither_immune" },
    "result": { "debris": 3, "debris_speed": 0.4, "effect_chance": 0.15, "regen_after": 200 },
    "respect_protection": true
  }
]
```

# Glossary
**Absorption** — Taking in blocks around the player or the item in their hand with an `ascension:absorption_cultivation` skill, to cultivate a path or to evolve a physique or bloodline.

**Action** — One ordered unit of active behaviour: damage, movement, projectile, visual, resource change, etc.

**Active skill** — A castable `ascension:active` skill. Instant, charge, channel, combat, movement, and cultivation all use this type.

**Anchor** — The point an fx shape is built around: the middle of the subject's body, or the position of a `position` subject.

**Aura** — A timed session started by `ascension:aura` that owns variables, hooks, and orbiting followers, and outlives the cast.

**Render effect** — A client-side visual (ring, disc, column, dome, wave, block outlines) started by `ascension:render` and drawn by the single UniversalRenderer.

**Block list** — The blocks an `ascension:active_advanced` skill can highlight, each with an outline colour, unlocked rank by rank by mastery.

**Cap** — The highest mastery rank or passive level currently accessible.

**Cast progress** — A `0.0..1.0` value used by charge/channel casts and `charge` scaling.

**Classification** — Semantic damage metadata used by combat filters and modifiers.

**Condition** — A runtime test used by conditional actions, passive triggers, or state enable checks.

**Definition** — Reusable gameplay data such as an effect, projectile, field, barrier, construct, network, or stagger profile.

**Definition reference** — An inline object, local `#name`, or global `namespace:path`.

**Frame** — The orientation of a shape or area: `world`, `yaw` (facing), or `look`.

**FxNum** — A number in an fx action: a plain number, any ScaledValue, or a scaling object with realm and mastery terms.

**Mastery** — Active progression: Initiate → Minor Mastery → Major Mastery → Perfection → Transcendence.

**Modifier** — Persistent/queried passive behaviour such as defense, stats, resources, projectiles, or weapon damage.

**Orbital** — A follower of an aura drawn with particles that orbits, trails, or surrounds the caster and can attack on its own.

**Passive level** — Numeric progression used by `ascension:passive`.

**Resource definition** — A datapack-defined resource with maximum, starting amount, and optional regeneration.

**Runtime object** — A longer-lived projectile, field, barrier, network, construct, beam, or visual created by a skill.

**ScaledValue** — A number derived from a base and optional mastery, level, charge, stats, affinity, realms, context, or effects.

**Runtime variable** — An ID/value stored in the current skill execution and readable by conditions or ScaledValues.

**Shape** — A generator of points (ring, arc, sphere, helix, profile...) used for particles and beams.

**State group** — An ID used to make toggleable passives mutually exclusive while enabled.

**Subject** — What an action operates on: `caster`, `target`, `origin`, or `position`.

**Technique** — A generic source that grants skills, stats, and path bonuses through its `on_added` actions.

**Trigger** — A passive event hook that executes ordinary skill actions.

**Visual definition** — Registry-backed asset-driven presentation spawned by `ascension:visual`.

## Compact ID reference
```text
Mastery: initiate, minor_mastery, major_mastery, perfection, transcendence
Skill types: ascension:active, ascension:active_advanced, ascension:passive, ascension:absorption_cultivation
Fx actions: ascension:particle_shape, ascension:area_effect, ascension:block_break, ascension:aura, ascension:screen_fx, ascension:tremor_sense, ascension:render, ascension:render_clear, ascension:particle_stream, ascension:slash_wave, ascension:blink_chain
Conditions added: ascension:holding_item (hand: main_hand, off_hand, either)
Render kinds: ring, disc, column, dome, wave
Stream flow: to_subject, from_subject
Shapes: point, ring, disc, arc, line, helix, spiral, sphere, sphere_volume, cylinder, cone, profile, box
Placement: precise, jittered, random
Frames: world, yaw, look
Particle motion: none, radial_out, radial_in, tangent, up, down, direction, random, toward_center
Area types: sphere, cylinder, box, cone, sector
Selection: all, nearest, farthest, random, lowest_health, highest_health, last_hurt_by_owner
Aura stacking: refresh, replace, ignore, toggle
Orbital layouts: ring, wheel, figure_eight, trail, behind
Block pacing: instant, ripple
Knockback modes: away, toward, look, up
Screen targets: caster, target, tracking, radius
Targets: ascension:self, ascension:ray, ascension:cone, ascension:radial, ascension:look_position
Subjects: caster, target, origin, position
Relations: self, ally, neutral, hostile
Particle fields: rising, inward_flow, spiral, meridian_flow, gathering_ring, breath_flow
Absorption shapes: sphere, cube
```