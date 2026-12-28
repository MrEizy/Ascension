**ZIC Team**

# Ascension Changelog


---

## Ascension Version 0.2.4 Snapshot 26.1.2

### Added
* One new Technique
* Four new physiques
* Added Stone Monkey Physique to Jungle Temple chest loot [TEMP]
* Added the ascension:evolution_technique technique type, supporting technique replacement, configurable evolution requirements and mapped skill mastery inheritance
* Added the reusable ascension:launch skill action with configurable horizontal and vertical velocity scaling and optional player animations
* Added synchronised one-shot player animation capability
* Added the ascension:realm_refinement_technique type, supporting configurable minor realm extensions across multiple major realms

### Removed
*

### Changes
* Reworked Martial Transcendence Volumes I–III and made them evolvable
* Reworked the Stone Monkey Physique with intrinsic skills and two different evolutionary paths
* Copper golems now have a 1/3 chance of dropping the scripture item when struck by lightning, effective once
* Yield in alchemy techniques actually work, allowing batches of up to three pills being created at once, with diminishing potency
* Reworked Nine Paths of Truth to allow additional minor realm breakthroughs across its first three major realms
* Reworked Pale Moon Scripture, Sustained Spirit Art and Stillwinter Mirror Visualization
* Reworked three Heaven-ranked Soul cultivation techniques
* Improved damage scaling and mastery progression across various Soul skills

### Fixes
* Storm Scripture item is now lightning resistant
* Added a check to stamina upkeep drain for when dual wielding skill is toggled but inactive
* Decreased excess weapon cultivation progress gain from authority based damage scaling

### Technical Changes
* Technique evolution can replace an existing technique even when all technique slots are occupied, preserving cultivation progress and transferring applicable skill mastery and tempering
* Bloodline and physique evolution definitions now support multiple evolutionary destinations, alternative catalysts and general requirement types
* Moved Damage Tracing into Ascension Logging File
* Updated EasyGui to 3.0.0
* Updated technique tooltips to read correct max realms from techniques, including new realm_refinement_technique type limits
* Added reusable, datapack-configurable item manifestation actions and conditions, supporting conditional item variants, scaled attributes and enchantments
* Extended owner-bound constructs with configurable following, interception movement and recall behaviour
* Added the reusable ascension:apply_cooldown skill action
* Added support for checking enabled skills through datapack conditions
* Extended scaling support to use the cultivation path associated with a manifested item

---

## Ascension Version 0.2.3 Snapshot 26.1.2

### Added
* Command to remove Bloodline, Technique and Total Reset for admins
* Command to remove Bloodline, Technique and Total Rest for players selves
* Talismans are brought back
* Atmospheric Qi to Nether, End, and Floating Realm
* Atmospheric Qi affinities to various biomes
* Cultivation (Weapon excluded) skills drain atmopsheric Qi
* Raised atmospheric qi count (will be adjusted over future updates)
* Added A Qi compass to locate chunks with the most available Qi
* Added an Advanced Qi Compass with a higher range
* Added Cultivation Authority, representing the difference in power between cultivation realms (not viewable for player)
* Added natural armour scaling through Strength and Vitality
* Added health recovery upon successfully sleeping through the night, restoring 25% of missing health
* Added Existential Protection, granting passive defensive benefits across foundation paths (not viewable for player)
* Added new bloodline; Spiritual Dryad (Heaven)
  * Added Passive Modifier; Pill Effectiveness
  * Added Active Action; Accelerate Growth
* Added new technique; Storm God's Dance (Heaven)
  * Body Cultivation Skills can now give progress for multiple paths
* Added a World Skill Protection Engine, allowing terrain destroyed by combat skills to progressively regenerate with custom particle and sound effects.
* Added server-side configuration for terrain restoration, block protection and regeneration delays, with safeguards against resource duplication.
* Added administrative commands for inspecting, managing and recovering damaged terrain (`/wspe`).
* Added Dao Foundations: each Body, Essence and Soul major realm now has a foundation with tiers Weak, Flawed, Normal, Strong and Peerless. A higher tier gives that realm more stats and more authority. Peerless can only be finished at the low stage of a realm
* Added a mode wheel to cultivation manuals (Shift + skill wheel key while the manual is selected) with four modes: Cultivation (Tempering for body manuals), Breakthrough, Dao Foundation and Meditation
* Added Breakthrough mode: hold for 30 seconds with a full bar to break through. Letting go or taking damage cancels it, and nothing is lost
* Added Meditation mode: hold to sit cross-legged. Qi and health regen are doubled, but you can't move
* Added Dao Foundation mode: switches foundation building on or off. While it's on, cultivation fills the foundation instead of the realm
* Added a Dao Foundation bar in the Paths menu showing the tier and the progress to the next tier
* Added Authority bonuses from Profound-and-up techniques, physiques and bloodlines, and from Dao Foundation tiers
* Body cultivation manuals can now go on the hotbar

### Removed
* Armor cap
* Health Regen, Qi Regen and Stamina Regen Caps

### Changes
* Eating Pill Residue now kills the player
* Pill texture changes colour based on effect
* Overhauled power scaling across foundation paths, bloodlines, physiques and techniques
* Major realm stat growth is now exponential, while minor realm stat growth is linear
* Elemental and Weapon Dao comprehension now increases respective damage
* Rebalanced Strength, Vitality, Agility and Spirit attribute contributions
* Overhauled health, Qi and stamina regeneration to better accommodate higher cultivation realms
* Uncapped weapon cultivation progress gain per hit (still capped naturally by health of damaged entity)
* Changed path progress bar display tooltip in GUI to be clearer at lower percentages
* Players no longer break through automatically. Progress waits at full until Breakthrough is used. Mobs still break through on their own
* The introspection foundation toggle now only shows the state. Switching it is done from a manual's Dao Foundation mode
* Players who already had cultivation get Normal foundations for the realms they hold


### Fixes
* Fixed **Boundless Qi Scripture** not spawning in End Cities (Missing ```consumer.accept``` call in the loot table registration).
* Internal code for atmospheric qi regeneration and calls
* Skill Wheel keeps the same size regardless of GUI scale
* Fixed natural health regeneration not scaling appropriately with increased maximum health


### Technical Changes
* Introduced reusable, datapack-configurable scaling formulas
* Improved combat damage tracing
* Toggleable passives can have a `duration`
* New `ascension:attributes` passive modifier for plain attribute modifiers
* Held casts can keep a toggleable `passive` on while they run
* New `ascension:breakthrough` and `ascension:set_cultivation_suppressed` skill actions
* New `ascension:dao_foundation_path` path type and `give_scaled_realm_stats_using_dao_foundation` progress action
* The shared mode sets are in `skill_system/cultivation_modes/`

---


## Ascension Version 0.2.2 Snapshot 26.1.2

### Added
* Added 2 new Technique, Bloodline and Physique Type (Connected Type, Evolution Type)
* Added a new Technique and Physique using the Connected Types
* Added a new Skill Type
* Mastery related changes to many skills
* Added cultivation path assignment and management commands
* Added Cloth Fist Wraps, the first fist weapon. They're crafted from wool and string and can be dyed.
* Added 2 new fist weapon enchantments:
  * Impact adds bonus melee damage (up to level 5).
  * Penetrating Strike ignores part of the target's armor, 15% per level (up to level 3).
* Chakrams can now carry External Qi Coating. Thrown chakrams show the sword qi look in flight and apply the element's on-hit effect to whatever they hit.
* Added an animation for sitting on cushions and cultivating on cushions
* Techniques now give stats, and have enforced max realms etc
* Added new Skill; Sword Control and Twin Sword Control
* Added weapon cultivation passives to the weapon paths (Techniques will be used to grant stronger ones and special effect ones hopefully)
* Added Scythe Path and related cultivation skill
* Added Scythe weapons from copper to spirit stone tier (Sephesta)
* Added a second furnace tier with a pill prediction feature
* Server Configs for alchemy to restrict effectiveness of cultivation pills
* Mobs can naturally cultivate over time
* Mobs can cast skills very rarely

### Removed
* Removed all divine senses
* Temporarily disabled all Spherical Devestation Skills
* Removed obsolete testing commands

### Changes
* Auction max and min time changed: 1 min to 1440 min
* Auction Items show proper tooltip on hover now
* Turned all Divine senses into 3 different types. Soul, Essence and Body only.
* Skills can actually gain Mastery now
* Passive Skills have Levels, Active Skills have Ranks for master
* Buffed the effect of focus steering
* Cultivation Pill Tooltips now show percentage of gain
* Mob Cultivation expanded
  * randomized cultivation paths, skills, rarity traits, and species-specific configurations for 26 mobs

### Fixes
* Projection Skills actually project, deal some damage and break blocks
* Claiming Button in Auction Inbox actually functions now
* Fixed so Phasing Recall can spawn on the top of pagoda
* Fixed premature stat-sync dirty flag clearing by separating entity stat updates from network patch tracking in OriginSource
* Plum Blossom Sword Technique now cultivates sword and essence

### Technical Changes
* Unified RGB and ARGB colour handling across most skill visuals, particles, and Qi Coatings
* Refactored and consolidated commands

---

## Ascension Version 0.2.1 Snapshot 26.1.2

### Added
* Added Dual Wielding Skill (Fist, Blade Dao gets it at second major realm)
* Added 8 New Weapons (Chakrams)
* Added 4 New Enchantments (Chakram Enchantments)
* Added Missing Peach Blocks
* Added More Recipes
* Added custom divine sense to all techniques
* Added Concealment skill type
* Added a data-driven Player Visual System supporting custom models, textures, and GeckoLib animations
* Added semi-animated demo model Fox Ears and Tails for the Moonveil Fox Bloodline, with 1–3 tails based on bloodline purity
* New structure; Large Pagoda
* Sect Elders and Sect Leaders spawning has been moved to the large Pagoda
* Added more ways to get techniques

### Removed
* Disabled Spherical Devestation
* Sect Elders and Sect Masters no longer spawn in villages

### Changes
* Updated the Alchemy Reaction phase to require player Qi contribution, with consumption rates determined by the selected Alchemy Technique
* Updated the Alchemy Stabilization phase with an interactive minigame, where player performance influences the final pill quality
* Moved Spawn Eggs into Spawn Egg Tab
* Tweaked the progression between realms
* Decreased chance for Young Master to spawn in villages
* Older herbs gain a +45% increase in properties per growth-stage :)

### Fixes
* Fixed Peach Planks not having a Recipe.
* Fixed Body Cultivation skills by making them toggleable
* Auction House and Bidder not opening GUIs
* NPC Guidance now actual gives randomly selected techniques from their respective pools
* Jade Bottle Tooltip now shows pill and pill expiry instead of placeholder values

### Technical Changes
* Moved nested ToggleablePassiveSkill class out of PassiveSkill for reusability

---

## Ascension Version 0.2.0 Snapshot 26.1.2

### Added
* Added 47 new Paths - Foundation Paths (3) Elemental Paths (29) Weapon Paths (15)
* Added 56 new Physiques
* Added 39 new bloodlines
* Added 43 new techniques
* Added 12 new Herb
* Added 5 new Artifacts
* [**W.I.P**] [**Extremely Bugged**] Added New World Type -> Jianghu with overhauled terrain generation and increased world height (416)
* [**W.I.P**] [Needs Decoration] Added 8 new biomes; Heavenreach Peak, Graystone Foothills, Azure Cloud Range, Ancient Grove, Jadebloom Forest, Misty Woods, Verdant Moor, Golden Steppe
* Added 3 new Tool sets + Weapons Black Iron, Frost Silver, Spiritual Stone
* Added Inner World with JSon compatibility for special biomes etc...
* Ported Most blocks from 1.21.1
* Added Datapack support for Paths, Bloodlines, Physiques, Techniques, Skills, Tribulations and Atmospheric Qi Density.
* [**W.I.P**] [**Extremely Bugged**] Added New World Type -> Jianghu with overhauled terrain generation and increased world height (max y = 416)
* [**W.I.P**] [Needs Decoration] Added 8 new biomes; Heavenreach Peaks, Greystone Foothills, Azure Cloud Range, Ancient Grove, Jadebloom Forest, Misty Woods, Verdant Moor, Golden Steppe
* Added 3 new Tool sets + Weapons: Black Iron, Frost Silver, Spiritual Stone
* Ported Most blocks from 1.21.1 (Marble and variants moved into [Builders Zenith](https://www.curseforge.com/minecraft/mc-mods/builders-zenith))
* Added Datapack support for Paths, Bloodlines, Physiques, Techniques, Skills, Tribulations and Atmospheric Qi Density.
* Starter Bloodline and Physique Selection on first world/server join
* [**W.I.P**] A Cultivation System for Mobs who actually grow over time and wield skills and valuable loot
* Added a Stamina system for movement and physical actions
* Added Mastery to active skills
* Added tons of new skills and skill types
* [**W.I.P**] Added in Alchemy (Herbs + Pill Creation)
* [**W.I.P**] Added in Formations
* Added five cultivator NPCs: Male Cultivator, Female Cultivator, Young Master, Sect Elder, and Sect Master, with individual names, skins, and cultivation realms.
* Ported the Treasure Rat

### Removed
* Vanilla Health overlay

### Changes
* Expanded Main Paths to 12 major realms.
* Elemental paths (Daos) have 9 major realms.
* Weapon paths (Daos) have 6 major realms.
* Functional GUI Port
* Updated cultivation rates so secondary Path affinities provide a smaller bonus instead of another full base cultivation rate
* Sprinting, swimming, climbing, crawling, jumping, attacking and elytra movement can now consume Stamina
* Stamina regeneration is slower while hungry and stops at zero hunger
* Can possess multiple techniques per path
* Moved Marble into Builders-Zenith

### Fixes
* Fixed mob cultivation source initialisation and realm changes across world reloads.


### Technical Changes
* Merged all active skills into one active_skill type
* Unified all current passive skills into one passive_skill type
* Added data-driven NPC personality, gift preference, and village spawning configurations.
* Added entity-type affiliation tags for Orthodox, Unorthodox, and Demonic mobs.

---