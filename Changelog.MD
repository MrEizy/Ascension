**ZIC Team**

# Ascension Changelog

*Newest version first.*

---

## Ascension Version 0.2.3 Snapshot 26.1.2

### Added

**Commands**
* Admin commands to remove a Bloodline, remove a Technique, or perform a Total Reset
* The same commands for players to run on themselves

**Atmospheric Qi**
* Atmospheric Qi now generates in the Nether, the End, and the Floating Realm
* Biome-specific Qi affinities
* Cultivation skills (weapon skills excluded) now drain atmospheric Qi
* Increased overall atmospheric Qi levels (tuning ongoing)

**Items and techniques**
* Qi Compass and Advanced Qi Compass (longer range)
* Lost Technique Type: technique pages and the binder return from 1.21.1

**Skills**
* **Tremor Sense**: send a tremor through the earth to feel the ores and herbs buried around you. Outlines show through walls in a colour per block. Mastery widens the range, lengthens the sense, and unlocks rarer blocks rank by rank
* **Bloodfeast Banquet**: a channelled skill that drains everything around you into your cultivation, shown by a pulsing blood-red field with streams of life flowing to you
* **Sword Slash**: needs a sword in your hand. Sends an upright crescent of sword qi flying the way you look, up and down as well as forward, tipped a little to either side at random. It tears a deep crevasse through everything it meets and hurts what stands in it. Realm and mastery lengthen, widen and deepen the cut and raise the damage
* **Foxfire Manipulation** and **Indestructible Vajra** rebuilt as data-driven skills that scale with realm and mastery
* **Advanced Active Skill Type** (`ascension:active_advanced`): everything an active skill does, plus clean-up of long-lived effects when the skill is removed, cast requirements with their own failure messages (for example holding a sword), and an optional `block_list` of blocks a skill can highlight, unlocked by mastery rank

**Skill effects toolkit (datapack)**
* Particle shapes: rings, slashes and arcs, spheres, helixes, cones, boxes, and revolved profiles such as bells. Placed precisely or randomly, drawn instantly, growing, sweeping, or following the caster
* Hand-drawn particle shapes: place points anywhere, join them with straight lines or smooth curves, and chain parts together, right in the datapack. Optional: the preset shapes still work
* Slash waves: a slash that flies along your look direction and carves a crevasse, wide at the top of its cut and narrowing with depth, damaging everything in it
* Slash blades blend an inner and an outer colour (HEX or ARGB, additive or plain) for gradients such as dark red to even darker red
* Block-breaking skills have two fluid options: `allow_fluid_breaking` (also break source and flowing fluids and waterlogged water) and `fluid_update` (let fluids flow into the cut, or leave them still)
* New `holding_item` condition: any item in a tag or list, in either hand
* Particle streams: lines of particles flowing from every entity in an area to the caster (or from the caster out to them), plus particles drawn on those entities
* Area effects: spheres, cylinders, boxes, cones and sectors, with damage, falloff, knockback, ignite and nested actions
* Block destruction engine for world-destruction skills: instant or rippling, hardness and tag filters, drops, debris, replacement blocks, regrowth, and respect for protection plugins
* Auras: timed sessions on the caster with hurt and hit hooks, damage storage, and orbiting followers that attack on their own
* Screen effects: tint, vignette, camera shake, field-of-view punch, and post-effect shaders
* Every number in these effects can scale with realm, mastery, and attributes

**Universal Renderer**
* One renderer now draws every spell visual that lives in the world: waves, block outlines, ground rings that pulse or expand outward from your feet, glowing discs, columns of mist with light flowing up or down, and domes
* New datapack actions to drive it: `ascension:render` and `ascension:render_clear`

### Changes
* Eating Pill Residue now kills the player
* Pill texture changes colour based on its effect
* Indestructible Vajra's bell now looks like a temple bell, with a flared mouth, studs, a hanging loop and a striking log. It tolls when it absorbs a hit and again as it ends
* Divine Sense now runs entirely in the Universal Renderer: the wave, the outlines on the entities it reveals, and the lighting-up of hidden treasure veins
* Tremor Sense and Divine Sense outlines are now connected lines, like the Tablet of Destruction preview

### Fixes
* Fixed **Boundless Qi Scripture** not spawning in End Cities (a `consumer.accept` call was missing from the loot table registration)
* Skill Wheel now keeps the same size regardless of GUI scale
* Bloodfeast Banquet now grants cultivation from the life it drains, instead of depending on atmospheric Qi

### Technical Changes
* Reworked the internal code for atmospheric Qi regeneration and its calls
* `ActiveSkill` is no longer final, so new skill types can extend it. The shared `ascension:active` codec is exposed through `ActiveSkillCodecs`, following the technique pattern
* Area effects can run actions once after all hits (`on_complete`), with the number of entities hit available as a variable
* Block breaking is now shared `FxBlocks.breakOne` is used by block breaks and slash waves alike
* Consolidated the effect code from 14 classes to 8: all Fx actions are in `FxActions`, shapes and particles in `FxParticles`, targeting and damage in `FxCombat`. Screen effects (shake, field of view, tint, vignette, post-effect) are now render effects drawn by the Universal Renderer, so their separate payload and client class are gone
* Added a render effect packet and flat-colour render pipelines (`FX_SURFACE_*`) for the Universal Renderer
* Removed `DivineSenseRenderer`, `DivineSenseClientState`, `DivineSenseEvents`, the dedicated Divine Sense packet, and the commented-out `BloodfeastAoeRenderer`; their visuals are now render effects

---

## Ascension Version 0.2.2 Snapshot 26.1.2

### Added
* Two new Technique, Bloodline and Physique types: Connected and Evolution
* A new Technique and Physique using the Connected types
* A new skill type
* Mastery-related changes to many skills
* Cultivation path assignment and management commands
* Cloth Fist Wraps, the first fist weapon. They are crafted from wool and string and can be dyed
* Two new fist weapon enchantments:
  * Impact adds bonus melee damage (up to level 5)
  * Penetrating Strike ignores part of the target's armor, 15% per level (up to level 3)
* Chakrams can now carry External Qi Coating. Thrown chakrams show the sword qi look in flight and apply the element's on-hit effect to whatever they hit
* Animations for sitting on cushions and for cultivating on cushions
* Techniques now give stats and enforce maximum realms
* New skills: Sword Control and Twin Sword Control
* Weapon cultivation passives for the weapon paths (techniques will grant stronger and special-effect ones)
* Scythe Path and its related cultivation skill
* Scythe weapons, from copper to spirit stone tier (Sephesta)
* A second furnace tier with a pill prediction feature
* Server configs for alchemy to restrict the effectiveness of cultivation pills
* Mobs can now cultivate naturally over time
* Mobs can very rarely cast skills

### Removed
* All divine senses
* Spherical Devastation skills, temporarily disabled
* Obsolete testing commands

### Changes
* Auction minimum and maximum time changed from 1 minute to 1440 minutes
* Auction items now show the proper tooltip on hover
* All divine senses are now one of three types: Soul, Essence or Body
* Skills can now gain Mastery. Passive skills have Levels, and active skills have Ranks
* Buffed the effect of focus steering
* Cultivation pill tooltips now show the percentage of gain
* Expanded Mob Cultivation with randomized cultivation paths, skills, rarity traits, and species-specific configurations for 26 mobs

### Fixes
* Projection skills now actually project, deal damage, and break blocks
* The Claim button in the Auction Inbox now works
* Phasing Recall can now spawn on top of the pagoda
* Fixed premature stat-sync dirty flag clearing by separating entity stat updates from network patch tracking in OriginSource
* Plum Blossom Sword Technique now cultivates sword and essence

### Technical Changes
* Unified RGB and ARGB colour handling across most skill visuals, particles, and Qi Coatings
* Refactored and consolidated commands

---

## Ascension Version 0.2.1 Snapshot 26.1.2

### Added
* Dual Wielding skill (Fist and Blade Dao get it at their second major realm)
* 8 new weapons: Chakrams
* 4 new enchantments: Chakram enchantments
* Missing Peach blocks
* More recipes
* A custom divine sense for every technique
* Concealment skill type
* A data-driven Player Visual System supporting custom models, textures, and GeckoLib animations
* A semi-animated demo model, Fox Ears and Tails, for the Moonveil Fox Bloodline, with 1 to 3 tails based on bloodline purity
* New structure: Large Pagoda
* More ways to get techniques

### Removed
* Spherical Devastation, disabled
* Sect Elders and Sect Masters no longer spawn in villages

### Changes
* Sect Elders and Sect Leaders now spawn in the Large Pagoda
* The Alchemy Reaction phase now requires player Qi contribution, with consumption rates set by the selected Alchemy Technique
* The Alchemy Stabilization phase now has an interactive minigame, where player performance influences the final pill quality
* Spawn Eggs moved into the Spawn Egg tab
* Tweaked the progression between realms
* Decreased the chance for a Young Master to spawn in villages
* Older herbs gain a +45% increase in properties per growth stage

### Fixes
* Fixed Peach Planks not having a recipe
* Fixed Body Cultivation skills by making them toggleable
* Fixed the Auction House and Bidder not opening their GUIs
* NPC guidance now gives randomly selected techniques from their respective pools
* The Jade Bottle tooltip now shows the pill and its expiry instead of placeholder values

### Technical Changes
* Moved the nested `ToggleablePassiveSkill` class out of `PassiveSkill` for reusability

---

## Ascension Version 0.2.0 Snapshot 26.1.2

### Added

**Content**
* 47 new Paths: Foundation (3), Elemental (29), Weapon (15)
* 56 new Physiques
* 39 new Bloodlines
* 43 new Techniques
* 12 new Herbs
* 5 new Artifacts
* 3 new tool sets and weapons: Black Iron, Frost Silver, Spiritual Stone
* Most blocks ported from 1.21.1 (Marble and its variants moved into [Builders Zenith](https://www.curseforge.com/minecraft/mc-mods/builders-zenith))
* The Treasure Rat, ported
* Five cultivator NPCs: Male Cultivator, Female Cultivator, Young Master, Sect Elder, and Sect Master, each with their own name, skin, and cultivation realm

**World**
* [**W.I.P**] [**Extremely Bugged**] New world type, Jianghu, with overhauled terrain generation and increased world height (max Y = 416)
* [**W.I.P**] [Needs Decoration] 8 new biomes: Heavenreach Peaks, Greystone Foothills, Azure Cloud Range, Ancient Grove, Jadebloom Forest, Misty Woods, Verdant Moor, and Golden Steppe
* Inner World, with JSON support for special biomes

**Systems**
* Datapack support for Paths, Bloodlines, Physiques, Techniques, Skills, Tribulations, and Atmospheric Qi Density
* Starter Bloodline and Physique selection on first world or server join
* A Stamina system for movement and physical actions
* Mastery for active skills
* Many new skills and skill types
* [**W.I.P**] A Cultivation System for mobs, who grow over time and wield skills and valuable loot
* [**W.I.P**] Alchemy (herbs and pill creation)
* [**W.I.P**] Formations

### Removed
* Vanilla Health overlay

### Changes
* Expanded Main Paths to 12 major realms
* Elemental paths (Daos) have 9 major realms
* Weapon paths (Daos) have 6 major realms
* Ported the functional GUI
* Secondary Path affinities now provide a smaller bonus instead of another full base cultivation rate
* Sprinting, swimming, climbing, crawling, jumping, attacking, and elytra movement can now consume Stamina
* Stamina regenerates more slowly while hungry and stops at zero hunger
* Players can possess multiple techniques per path
* Moved Marble into Builders Zenith

### Fixes
* Fixed mob cultivation source initialisation and realm changes across world reloads

### Technical Changes
* Merged all active skills into one `active_skill` type
* Unified all current passive skills into one `passive_skill` type
* Added data-driven NPC personality, gift preference, and village spawning configurations
* Added entity-type affiliation tags for Orthodox, Unorthodox, and Demonic mobs

---