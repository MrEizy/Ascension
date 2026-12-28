package net.zic.ascension.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.zic.ascension.AscensionCraft;

public class AscLangProvider extends LanguageProvider {
    public AscLangProvider(PackOutput output) {
        super(output, AscensionCraft.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        addInheritance();

        // World preset
        add("generator.ascension.ascension", "Jianghu");

        // Biomes
        add("biome.ascension.greystone_foothills", "Greystone Foothills");
        add("biome.ascension.azure_cloud_range", "Azure Cloud Range");
        add("biome.ascension.heavenreach_peaks", "Heavenreach Peaks");
        add("biome.ascension.ancient_grove", "Ancient Grove");
        add("biome.ascension.jadebloom_forest", "Jadebloom Forest");
        add("biome.ascension.misty_woods", "Misty Woods");
        add("biome.ascension.verdant_moor", "Verdant Moor");
        add("biome.ascension.golden_steppe", "Golden Steppe");



        // Configs
        add("ascension.config.hud", "HUD Settings");
        add("ascension.config.showExactValues", "Show Values");

        add("ascension.configuration.section.ascension.ascension.world.protection.toml", "World Skill Protection");
        add("ascension.configuration.section.ascension.ascension.world.protection.toml.title", "World Skill Protection Engine");
        add("ascension.configuration.general", "General");
        add("ascension.configuration.general.button", "Configure");
        add("ascension.configuration.general.tooltip", "General engine settings.");
        add("ascension.configuration.enabled", "Enabled");
        add("ascension.configuration.enabled.tooltip", "Whether this feature is enabled.");
        add("ascension.configuration.restoration", "Restoration");
        add("ascension.configuration.restoration.button", "Configure");
        add("ascension.configuration.restoration.tooltip", "Controls how and when modified blocks are restored.");
        add("ascension.configuration.delay_ticks", "Restoration Delay");
        add("ascension.configuration.delay_ticks.tooltip", "Default delay before a modified block becomes eligible for restoration, measured in server ticks. 20 ticks equals one second at normal server speed.");
        add("ascension.configuration.allow_custom_delay", "Allow Custom Restoration Delays");
        add("ascension.configuration.allow_custom_delay.tooltip", "Allows skills and other systems to specify their own restoration delays instead of using the server default.");
        add("ascension.configuration.extend_on_repeated_damage", "Extend on Repeated Damage");
        add("ascension.configuration.extend_on_repeated_damage.tooltip", "Extends the restoration timer when a pending block is modified again.");
        add("ascension.configuration.progressive_restoration", "Progressive Restoration");
        add("ascension.configuration.progressive_restoration.tooltip", "Restores eligible blocks in bottom-up, twenty-tick waves within each chunk. Takes full effect after restarting the server. Gravity support checks remain active when disabled.");
        add("ascension.configuration.restoration_layer_interval_ticks", "Restoration Layer Interval");
        add("ascension.configuration.restoration_layer_interval_ticks.tooltip", "Minimum delay in server ticks between four-block-high layers of the same restoration wave. Set to 0 for no additional visual pacing. Only applies to progressive restoration.");
        add("ascension.configuration.effects", "Restoration Effects");
        add("ascension.configuration.effects.button", "Configure");
        add("ascension.configuration.effects.tooltip", "Controls visual and audio effects for restored terrain.");
        add("ascension.configuration.restoration_visuals", "Restoration Visuals");
        add("ascension.configuration.restoration_visuals.tooltip", "Shows animated material fragments converging on restored blocks. Density adjusts automatically to client performance.");
        add("ascension.configuration.restoration_sounds", "Restoration Sounds");
        add("ascension.configuration.restoration_sounds.tooltip", "Plays occasional local material-specific reconstruction sounds.");
        add("ascension.configuration.protection", "Block Protection");
        add("ascension.configuration.protection.button", "Configure");
        add("ascension.configuration.protection.tooltip", "Controls which blocks may be temporarily modified.");
        add("ascension.configuration.protect_inventories", "Protect Inventories");
        add("ascension.configuration.protect_inventories.tooltip", "Prevents temporary modification of blocks exposing an item inventory. Block entities remain protected independently of this setting.");
        add("ascension.configuration.protect_unbreakable", "Protect Unbreakable Blocks");
        add("ascension.configuration.protect_unbreakable.tooltip", "Prevents temporary modification of blocks with negative destruction hardness.");
        add("ascension.configuration.protect_fluids", "Protect Fluids");
        add("ascension.configuration.protect_fluids.tooltip", "Prevents temporary modification of blocks containing fluids, including waterlogged blocks.");
        add("ascension.configuration.whitelist_only", "Whitelist Only");
        add("ascension.configuration.whitelist_only.tooltip", "Restricts temporary modifications to blocks included in the whitelist. Other protection rules still apply.");
        add("ascension.configuration.whitelist", "Block Whitelist");
        add("ascension.configuration.whitelist.button", "Edit List");
        add("ascension.configuration.whitelist.tooltip", "Blocks permitted when whitelist-only mode is enabled. Supports block identifiers and tags prefixed with #.");
        add("ascension.configuration.blacklist", "Block Blacklist");
        add("ascension.configuration.blacklist.button", "Edit List");
        add("ascension.configuration.blacklist.tooltip", "Blocks that cannot be temporarily modified. Supports block identifiers and tags prefixed with #. Takes precedence over the whitelist.");
        add("ascension.configuration.anti_exploit", "Anti-Exploit Protection");
        add("ascension.configuration.anti_exploit.button", "Configure");
        add("ascension.configuration.anti_exploit.tooltip", "Safeguards against item duplication and conflicting block modifications.");
        add("ascension.configuration.protect_pending_blocks", "Protect Pending Blocks");
        add("ascension.configuration.protect_pending_blocks.tooltip", "Protects positions awaiting restoration against supported external block modifications, helping prevent item duplication and restoration conflicts.");

        // Attributes
        add("attributes.ascension.max_qi", "Maximum Qi");
        add("attributes.ascension.qi_regen_rate", "Qi Regeneration");
        add("attributes.ascension.health_regen_rate", "Health Regeneration");
        add("attributes.ascension.max_stamina", "Maximum Stamina");
        add("attributes.ascension.stamina_regen_rate", "Stamina Regeneration");
        add("attributes.ascension.stamina_regen_delay", "Stamina Regeneration Delay");


        // Creative Tabs
        add("creativetab.ascension.items", "Ascension Items");
        add("creativetab.ascension.blocks", "Ascension Blocks");
        add("creativetab.ascension.alchemy", "Ascension Alchemy");
        add("creativetab.ascension.physique_transfers", "Physiques");
        add("creativetab.ascension.bloodline_transfers", "Bloodlines");
        add("creativetab.ascension.technique_transfers", "Techniques");
        add("creativetab.ascension.technique_pages", "Technique Pages");


        // Creative Tab Sections
        add("creative_section.ascension.artifacts", "Ascension Artifacts");
        add("creative_section.ascension.materials", "Ascension Materials");







        // NPC Things
        add("entity.ascension.male_cultivator", "Male Cultivator");
        add("entity.ascension.female_cultivator", "Female Cultivator");
        add("entity.ascension.sect_elder", "Sect Elder");
        add("entity.ascension.sect_master", "Sect Master");
        add("entity.ascension.young_master", "Young Master");

        add("item.ascension.male_cultivator_spawn_egg", "Male Cultivator Spawn Egg");
        add("item.ascension.female_cultivator_spawn_egg", "Female Cultivator Spawn Egg");
        add("item.ascension.sect_elder_spawn_egg", "Sect Elder Spawn Egg");
        add("item.ascension.sect_master_spawn_egg", "Sect Master Spawn Egg");
        add("item.ascension.young_master_spawn_egg", "Young Master Spawn Egg");

        add("gui.ascension.npc.talk", "Speak");
        add("gui.ascension.npc.challenge", "Challenge");
        add("gui.ascension.npc.leave", "Leave");
        add("gui.ascension.npc.aggressive", "You have already challenged this cultivator.");
        add("gui.ascension.npc.challenge_started", "Very well. Defend yourself!");
        add("gui.ascension.npc.withdraw", "Forfeit Challenge");
        add("gui.ascension.npc.challenge_ended", "The challenge has ended.");
        add("gui.ascension.npc.survival_required", "Switch to Survival or Adventure mode before challenging a cultivator.");
        add("gui.ascension.npc.too_far", "You must approach the cultivator.");
        add("gui.ascension.npc.guidance", "Request Guidance / Check Trial");
        add("gui.ascension.npc.enlightened", "Guidance Completed");
        add("gui.ascension.npc.reinforcement", "The Young Master calls a Sect Elder to his defence!");

        add("entity.ascension.treasure_rat", "Treasure Rat");
        add("item.ascension.treasure_rat_spawn_egg", "Treasure Rat Spawn Egg");

        // Items
        add("item.ascension.tablet_of_destruction_human", "Tablet of Destruction - Human");
        add("item.ascension.tablet_of_destruction_earth", "Tablet of Destruction - Earth");
        add("item.ascension.tablet_of_destruction_heaven", "Tablet of Destruction - Heaven");
        add("item.ascension.tablet_of_destruction_ascendant", "Tablet of Destruction - Ascendant");

        add("item.ascension.tablet_of_destruction_human.cooldown", "§cTablet is on cooldown.");
        add("item.ascension.tablet_of_destruction_earth.cooldown", "§cTablet is on cooldown.");
        add("item.ascension.tablet_of_destruction_heaven.cooldown", "§cTablet is on cooldown.");
        add("item.ascension.tablet_of_destruction_ascendant.cooldown", "§cTablet is on cooldown.");

        add("item.ascension.tablet_of_destruction_earth.hint", "§Press [V] to cycle block drop mode.");
        add("item.ascension.tablet_of_destruction_heaven.link_info", "Shift + Right-click a container to link it.");
        add("item.ascension.tablet_of_destruction_heaven.linked_to", "Linked: %s @ %d, %d, %d");

        add("ascension.tablet.ascendant.shape", "Shape: ");
        add("ascension.tablet.ascendant.shape.shapeless", "Shapeless");
        add("ascension.tablet.ascendant.shape.tunnel", "Mining Tunnel");
        add("ascension.tablet.ascendant.shape.escape", "Escape Tunnel");
        add("ascension.tablet.ascendant.shape.dome", "Dome");
        add("ascension.tablet.ascendant.shape_info", "Hold SHIFT + [Scroll] to cycle shape.");

        add("item.ascension.tablet.link_invalid", "§cThat block cannot be linked.");
        add("item.ascension.tablet.link_success", "§aLinked to %s @ %d, %d, %d");
        add("item.ascension.tablet.unlink_success", "§eContainer unlinked.");

        add("ascension.tablet.cooldown", "§cTablet is on cooldown.");
        add("ascension.tablet.drop_mode", "Drop Mode: ");
        add("ascension.tablet.drop_mode.off", "Off");
        add("ascension.tablet.drop_mode.on", "On");
        add("ascension.tablet.cycle_mode_info", "Press [V] to cycle drop mode.");

        add("item.ascension.qi_compass", "Qi Compass");
        add("item.ascension.advanced_qi_compass", "Advanced Qi Compass");

        add("item.ascension.spatial_rupture_talisman_t1", "Spatial Rupture Talisman I");
        add("item.ascension.spatial_rupture_talisman_t2", "Spatial Rupture Talisman II");
        add("item.ascension.spatial_rupture_talisman_t3", "Spatial Rupture Talisman III");
        add("item.ascension.world_axis_talisman", "World Axis Talisman");
        add("item.ascension.soulstead_return_talisman", "Soulstead Return Talisman");
        add("item.ascension.void_marking_talisman", "Void Marking Talisman");
        add("item.ascension.soul_anchor_talisman", "Soul Anchor Talisman");
        add("item.ascension.soulbound_pact_talisman", "Soulbound Pact Talisman");

        add("ascension.talisman.tooltip.qi_cost", "Qi Cost: %s");
        add("ascension.talisman.tooltip.cooldown", "Cooldown: %s");
        add("ascension.talisman.not_enough_qi", "§cNot enough Qi (%s required).");
        add("ascension.talisman.rift_already_open", "§cA rift is already open.");
        add("ascension.talisman.rift_expired", "§eThe rift collapsed. Your Qi returns to you.");
        add("ascension.talisman.rift_lost", "§eThe rift was lost. Your Qi returns to you.");
        add("ascension.talisman.teleport_failed", "§cThe rift failed to hold. Your Qi returns to you.");
        add("ascension.talisman.teleported", "§aYou step through the rift.");
        add("ascension.talisman.returned", "§aYou step back through the rift.");
        add("ascension.talisman.followed", "§aYou follow the rift.");
        add("ascension.talisman.rift_not_settled", "§eThe rift hasn't settled yet - its owner must step through first.");


        add("ascension.teleport.success.random", "§aYou step through the rift into the unknown.");
        add("ascension.worldaxis.teleported", "§aYou return to the world's axis.");
        add("ascension.soulsteadreturn.teleported", "§aYou return to your soulstead.");

        add("ascension.voidmarking.location_saved", "§aLocation marked.");
        add("ascension.voidmarking.no_location", "§cNo location marked. Shift + Right-click to mark one.");
        add("ascension.voidmarking.dimension_invalid", "§cThe marked dimension no longer exists.");
        add("ascension.voidmarking.teleported", "§aYou return to your mark.");
        add("ascension.voidmarking.tooltip.saved", "§aMarked location:");
        add("ascension.voidmarking.tooltip.coords", "§7X: %s, Y: %s, Z: %s");
        add("ascension.voidmarking.tooltip.dimension", "§7Dimension: %s");

        add("ascension.soulboundpact.no_linked_players", "§cNo linked players. Shift + Right-click near a player to link them.");
        add("ascension.soulboundpact.target_offline", "§c%s is not online.");
        add("ascension.soulboundpact.request_pending", "§eYou already have a request waiting.");
        add("ascension.soulboundpact.target_no_talisman", "§c%s needs a Soulbound Pact talisman to accept.");
        add("ascension.soulboundpact.target_busy", "§e%s is already answering another request.");
        add("ascension.soulboundpact.request_sent", "§bRequest sent to %s. They have %s seconds to accept.");
        add("ascension.soulboundpact.request_received", "§6%s wants to step through to you. Right-click your Soulbound Pact within %s seconds to accept.");
        add("ascension.soulboundpact.request_accepted", "§a%s accepted. A rift opens - step through it.");
        add("ascension.soulboundpact.accepted", "§aYou accepted %s's request.");
        add("ascension.soulboundpact.request_timed_out", "§cYour request timed out.");
        add("ascension.soulboundpact.request_expired", "§cThat request has expired.");
        add("ascension.soulboundpact.no_request", "§cYou have no pending request.");
        add("ascension.soulboundpact.requester_left", "§cThe requester is no longer online.");
        add("ascension.soulboundpact.requester_no_item", "§cThe requester no longer carries a Soulbound Pact.");
        add("ascension.soulboundpact.requester_on_cooldown", "§c%s's talisman is still recharging.");
        add("ascension.soulboundpact.requester_busy", "§c%s already has a rift open.");
        add("ascension.soulboundpact.requester_no_qi", "§c%s doesn't have enough Qi.");
        add("ascension.soulboundpact.target_offline_during_tp", "§cYour partner left. The rift collapses.");
        add("ascension.soulboundpact.teleported", "§aYou arrive at your partner's side.");
        add("ascension.soulboundpact.arrival_notice", "§e%s steps out of a rift beside you.");
        add("ascension.soulboundpact.link_full", "§cYou can only link %s players. Shift + Right-click a linked player to unlink them.");
        add("ascension.soulboundpact.no_player_nearby", "§cNo player within %s blocks.");
        add("ascension.soulboundpact.linked", "§aLinked with %s.");
        add("ascension.soulboundpact.unlinked", "§eUnlinked %s.");
        add("ascension.soulboundpact.selected", "§bTarget: %s");
        add("ascension.soulboundpact.tooltip.empty", "No linked players");
        add("ascension.soulboundpact.tooltip.linked_header", "Linked players:");
        add("ascension.soulboundpact.tooltip.hint_link", "Shift + Right-click a player to link or unlink them.");
        add("ascension.soulboundpact.tooltip.hint_cycle", "Shift + Right-click with nobody near to switch target.");


        add("item.ascension.storm_wind_scripture", "Storm God’s Dance: Wind Scripture");
        add("item.ascension.storm_lightning_scripture", "Storm God’s Dance: Lightning Scripture");



        // Pills and Pill Things
        add("item.ascension.jade_bottle", "Jade Bottle");
        add("item.ascension.procedural_pill", "Refined Medicinal Pill");

        // Can't even lie, completely randomized names...
        add("ascension.alchemy.pill.name.body_reinforcement.0", "Iron Bone Pill");
        add("ascension.alchemy.pill.name.body_reinforcement.1", "Jade Tendon Pill");
        add("ascension.alchemy.pill.name.body_reinforcement.2", "Mountain Marrow Pill");
        add("ascension.alchemy.pill.name.health_restoration.0", "Spring Renewal Pill");
        add("ascension.alchemy.pill.name.health_restoration.1", "Bloodleaf Restoration Pill");
        add("ascension.alchemy.pill.name.health_restoration.2", "Living Dew Pill");
        add("ascension.alchemy.pill.name.medicinal_cleansing.0", "Clear Meridian Pill");
        add("ascension.alchemy.pill.name.medicinal_cleansing.1", "Purifying Dew Pill");
        add("ascension.alchemy.pill.name.medicinal_cleansing.2", "Pristine Lotus Pill");
        add("ascension.alchemy.pill.name.medicinal_toxicity.0", "Venom Heart Pill");
        add("ascension.alchemy.pill.name.medicinal_toxicity.1", "Tainted Blood Pill");
        add("ascension.alchemy.pill.name.meridian_burn.0", "Scorching Meridian Pill");
        add("ascension.alchemy.pill.name.meridian_burn.1", "Searing Qi Pill");
        add("ascension.alchemy.pill.name.meridian_corruption.0", "Corrupted Essence Pill");
        add("ascension.alchemy.pill.name.meridian_corruption.1", "Withering Soul Pill");
        add("ascension.alchemy.pill.name.qi_circulation.0", "Flowing Meridian Pill");
        add("ascension.alchemy.pill.name.qi_circulation.1", "Wandering Cloud Pill");
        add("ascension.alchemy.pill.name.qi_circulation.2", "Azure Channel Pill");
        add("ascension.alchemy.pill.name.qi_restoration.0", "Spirit Replenishing Pill");
        add("ascension.alchemy.pill.name.qi_restoration.1", "Gathered Qi Pill");
        add("ascension.alchemy.pill.name.qi_restoration.2", "Deep Spring Pill");

        add("ascension.alchemy.herb.raw_effects", "Raw medicinal effects (estimated)");
        add("ascension.alchemy.herb.details", "Alchemy Details");
        add("ascension.alchemy.herb.purity", "Material purity");
        add("ascension.alchemy.herb.instability", "Material instability");
        add("ascension.alchemy.effect.vitality_renewal", "Vitality Renewal");
        add("ascension.alchemy.effect.stamina_vigor", "Stamina Vigor");
        add("ascension.alchemy.pill.name.stamina_vigor.0", "Enduring Marrow Pill");
        add("ascension.alchemy.pill.name.stamina_vigor.1", "Steadfast Pulse Pill");
        add("ascension.alchemy.pill.name.vitality_renewal.0", "Vitality Renewal Pill");
        add("ascension.alchemy.pill.name.vitality_renewal.1", "Living Spring Pill");
        add("ascension.alchemy.feedback.health", "Restored %s health");
        add("ascension.alchemy.feedback.qi", "Restored %s Qi");
        add("ascension.alchemy.feedback.stamina", "Restored %s stamina");
        add("ascension.alchemy.feedback.food", "Restored %s hunger");
        add("ascension.alchemy.feedback.reinforcement", "Body reinforced: increased damage resistance");
        add("ascension.alchemy.feedback.reinforcement_shield", "Body reinforced: damage resistance and shielding");
        add("ascension.alchemy.feedback.qi_flow", "Qi circulation enhanced: faster natural regeneration");
        add("ascension.alchemy.feedback.stamina_flow", "Physical vigor enhanced: faster stamina regeneration");
        add("ascension.alchemy.feedback.cleansed", "Harmful conditions cleansed");
        add("ascension.alchemy.pill.inert", "No medicinal composition is stored.");
        add("ascension.alchemy.pill.composition", "Purity: %s%%");
        add("ascension.alchemy.pill.impurities", "Impurities: +%s%%");
        add("gui.ascension.introspection.medicinal_impurities", "Medicinal impurities: %s%%");
        add("gui.ascension.introspection.medicinal_impurities_tooltip", "Cultivation efficiency: %s%% (−%s%%)");
        add("ascension.alchemy.pill.raw_warning", "Raw herbs absorb poorly and may overload weak cultivators.");
        add("ascension.alchemy.effect.body_reinforcement", "Body Reinforcement");
        add("ascension.alchemy.effect.health_restoration", "Health Restoration");
        add("ascension.alchemy.effect.medicinal_cleansing", "Medicinal Cleansing");
        add("ascension.alchemy.effect.deep_purification", "Deep Purification");
        add("ascension.alchemy.pill.name.deep_purification.0", "Pure Meridian Cleansing Pill");
        add("ascension.alchemy.pill.name.deep_purification.1", "Frost-Moon Purification Pill");
        add("ascension.alchemy.feedback.impurities_purified", "Purified %s medicinal impurities");
        add("ascension.alchemy.impurities.display", "Impurities: %s%%");
        add("ascension.alchemy.efficiency.display", "Cultivation: %s%% efficiency");

        add("ascension.alchemy.effect.medicinal_toxicity", "Medicinal Toxicity");
        add("ascension.alchemy.effect.meridian_burn", "Meridian Burn");
        add("ascension.alchemy.effect.meridian_corruption", "Meridian Corruption");
        add("ascension.alchemy.effect.qi_circulation", "Qi Circulation");
        add("ascension.alchemy.effect.qi_restoration", "Qi Restoration");
        add("ascension.alchemy.pill.name.qi_restoration.3", "Qi Replenishing Pill");
        add("ascension.alchemy.pill.name.health_restoration.3", "Regeneration Pill");
        add("ascension.alchemy.effect.stamina_restoration", "Stamina Restoration");
        add("ascension.alchemy.effect.sustenance", "Sustenance");
        add("ascension.alchemy.effect.body_cultivation", "Body Cultivation");
        add("ascension.alchemy.effect.soul_cultivation", "Soul Cultivation");
        add("ascension.alchemy.effect.essence_cultivation", "Essence Cultivation");
        add("ascension.alchemy.pill.name.stamina_restoration.0", "Stamina Replenishing Pill");
        add("ascension.alchemy.pill.name.stamina_restoration.1", "Vigorous Marrow Pill");
        add("ascension.alchemy.pill.name.sustenance.0", "Fasting Pill");
        add("ascension.alchemy.pill.name.sustenance.1", "Nourishing Grain Pill");
        add("ascension.alchemy.pill.name.body_cultivation.0", "Body Cultivation Pill");
        add("ascension.alchemy.pill.name.body_cultivation.1", "Iron Vessel Cultivation Pill");
        add("ascension.alchemy.pill.name.soul_cultivation.0", "Soul Cultivation Pill");
        add("ascension.alchemy.pill.name.soul_cultivation.1", "Moonlit Spirit Pill");
        add("ascension.alchemy.pill.name.essence_cultivation.0", "Essence Cultivation Pill");
        add("ascension.alchemy.pill.name.essence_cultivation.1", "Thunder Essence Pill");
        add("ascension.alchemy.pill.rank", "Rank: %s | Grade: %s");
        add("ascension.alchemy.pill.purity", "Purity: %s%%");
        add("ascension.alchemy.pill.toxicity", "Toxicity: %s");
        add("item.ascension.pill_residue", "Pill Residue");

        // Pill Tooltip
        add("ascension.pill.tooltip.type", "Pill");
        add("ascension.pill.tooltip.grade", "Grade");
        add("ascension.pill.tooltip.rank_badge", "%s Rank");
        add("ascension.pill.tooltip.effect", "Effect");
        add("ascension.alchemy.pill.vitality", "Medicinal vitality: %s%% | Time remaining: %s");
        add("ascension.alchemy.pill.expired", "Expired · medicinal essence dissipated");
        add("ascension.alchemy.pill.realm_adjusted", " (base %s%% before realm penalty)");
        add("ascension.alchemy.pill.preserved", "preserved indefinitely");
        add("ascension.pill.grade.low", "Low-grade");
        add("ascension.pill.grade.mid", "Mid-grade");
        add("ascension.pill.grade.high", "High-grade");
        add("ascension.pill.grade.peak", "Peak-grade");
        add("ascension.pill.grade.supreme", "Supreme-grade");
        add("ascension.alchemy_material.tooltip.type", "Alchemical Material");
        add("ascension.alchemy_material.tooltip.note", "Usable as a material in alchemy.");

        add("block.ascension.alchemy_furnace", "Alchemy Furnace");
        add("block.ascension.insight_alchemy_furnace", "Insight Alchemy Furnace");

        add("block.ascension.cushion_white", "White Cushion");
        add("block.ascension.cushion_light_gray", "Light Gray Cushion");
        add("block.ascension.cushion_gray", "Gray Cushion");
        add("block.ascension.cushion_black", "Black Cushion");
        add("block.ascension.cushion_brown", "Brown Cushion");
        add("block.ascension.cushion_red", "Red Cushion");
        add("block.ascension.cushion_orange", "Orange Cushion");
        add("block.ascension.cushion_yellow", "Yellow Cushion");
        add("block.ascension.cushion_lime", "Lime Cushion");
        add("block.ascension.cushion_green", "Green Cushion");
        add("block.ascension.cushion_cyan", "Cyan Cushion");
        add("block.ascension.cushion_light_blue", "Light Blue Cushion");
        add("block.ascension.cushion_blue", "Blue Cushion");
        add("block.ascension.cushion_purple", "Purple Cushion");
        add("block.ascension.cushion_magenta", "Magenta Cushion");
        add("block.ascension.cushion_pink", "Pink Cushion");
        add("entity.ascension.cushion_entity", "Cushion");

        add("ascension.alchemy_furnace.inserted", "Material added (%s/%s)");
        add("ascension.alchemy_furnace.unstable", "The batch is unstable (%s/%s materials).");
        add("ascension.alchemy_furnace.catastrophic", "The batch destabilized and collapsed.");
        add("ascension.alchemy_furnace.full", "The alchemy furnace cannot hold any more materials.");
        add("ascension.alchemy_furnace.condensed", "Condensed %s");
        add("ascension.alchemy_furnace.residue", "The batch failed to form a pill and collapsed into residue.");
        add("ascension.alchemy_furnace.status", "Alchemy furnace: %s/%s materials");
        add("ascension.alchemy_furnace.cleared", "Alchemy batch cleared.");
        add("ascension.alchemy_furnace.empty", "The alchemy furnace is empty.");


        //Item Ores
        add("item.ascension.raw_black_iron", "Raw Black Iron");
        add("item.ascension.black_iron_ingot", "Black Iron Ingot");
        add("item.ascension.black_iron_nugget", "Black Iron Nugget");
        add("item.ascension.raw_frost_silver", "Raw Frost Silver");
        add("item.ascension.frost_silver_ingot", "Frost Silver Ingot");
        add("item.ascension.frost_silver_nugget", "Frost Silver Nugget");
        add("item.ascension.jade", "Jade");
        add("item.ascension.spiritual_stone", "Spiritual Stone");
        add("item.ascension.spiritual_stone_upgrade_smithing_template", "Spiritual Stone Upgrade");



        //Item Tools & Weapons
        add("item.ascension.black_iron_sword", "Black Iron Sword");
        add("item.ascension.black_iron_blade", "Black Iron Blade");
        add("item.ascension.black_iron_pickaxe", "Black Iron Pickaxe");
        add("item.ascension.black_iron_shovel", "Black Iron Shovel");
        add("item.ascension.black_iron_axe", "Black Iron Axe");
        add("item.ascension.black_iron_hoe", "Black Iron Hoe");
        add("item.ascension.black_iron_spear", "Black Iron Spear");

        add("item.ascension.frost_silver_sword", "Frost Silver Sword");
        add("item.ascension.frost_silver_blade", "Frost Silver Blade");
        add("item.ascension.frost_silver_pickaxe", "Frost Silver Pickaxe");
        add("item.ascension.frost_silver_shovel", "Frost Silver Shovel");
        add("item.ascension.frost_silver_axe", "Frost Silver Axe");
        add("item.ascension.frost_silver_hoe", "Frost Silver Hoe");
        add("item.ascension.frost_silver_spear", "Frost Silver Spear");

        add("item.ascension.spiritual_stone_sword", "Spiritual Stone Sword");
        add("item.ascension.spiritual_stone_blade", "Spiritual Stone Blade");
        add("item.ascension.spiritual_stone_pickaxe", "Spiritual Stone Pickaxe");
        add("item.ascension.spiritual_stone_shovel", "Spiritual Stone Shovel");
        add("item.ascension.spiritual_stone_axe", "Spiritual Stone Axe");
        add("item.ascension.spiritual_stone_hoe", "Spiritual Stone Hoe");
        add("item.ascension.spiritual_stone_spear", "Spiritual Stone Spear");

        add("item.ascension.wooden_blade", "Wooden Blade");
        add("item.ascension.stone_blade", "Stone Blade");
        add("item.ascension.copper_blade", "Copper Blade");
        add("item.ascension.iron_blade", "Iron Blade");
        add("item.ascension.cloth_fist_wraps", "Wraps");
        add("item.ascension.gold_blade", "Gold Blade");
        add("item.ascension.diamond_blade", "Diamond Blade");
        add("item.ascension.netherite_blade", "Netherite Blade");

        add("item.ascension.copper_scythe", "Copper Scythe");
        add("item.ascension.iron_scythe", "Iron Scythe");
        add("item.ascension.golden_scythe", "Golden Scythe");
        add("item.ascension.diamond_scythe", "Diamond Scythe");
        add("item.ascension.netherite_scythe", "Netherite Scythe");
        add("item.ascension.black_iron_scythe", "Black Iron Scythe");
        add("item.ascension.frost_silver_scythe", "Frost Silver Scythe");
        add("item.ascension.jade_scythe", "Jade Scythe");
        add("item.ascension.spiritual_stone_scythe", "Spiritual Stone Scythe");

        add("item.ascension.copper_chakram", "Copper Chakram");
        add("item.ascension.iron_chakram", "Iron Chakram");
        add("item.ascension.golden_chakram", "Golden Chakram");
        add("item.ascension.diamond_chakram", "Diamond Chakram");
        add("item.ascension.netherite_chakram", "Netherite Chakram");
        add("item.ascension.black_iron_chakram", "Black Iron Chakram");
        add("item.ascension.frost_silver_chakram", "Frost Silver Chakram");
        add("item.ascension.spiritual_stone_chakram", "Spiritual Stone Chakram");

        add("ascension.item.soul_implement.sword", "Soul Sword");
        add("ascension.item.soul_implement.blade", "Soul Blade");
        add("ascension.item.soul_implement.spear", "Soul Spear");
        add("ascension.item.soul_implement.axe", "Soul Axe");
        add("ascension.item.soul_implement.mace", "Soul Mace");
        add("ascension.item.soul_implement.fist", "Soul Gauntlet");
        add("ascension.item.soul_implement.scythe", "Soul Scythe");
        add("ascension.item.soul_implement.bow", "Soul Bow");



        //Enchantments
        add("enchantment.ascension.ricochet", "Ricochet");
        add("enchantment.ascension.razor_edge", "Razor Edge");
        add("enchantment.ascension.swift_return", "Swift Return");
        add("enchantment.ascension.phasing_recall", "Phasing Recall");
        add("enchantment.ascension.penetrating_strike", "Penetrating Strike");
        add("enchantment.ascension.impact", "Impact");



        //Sounds
        add("subtitles.ascension.chakram.throw", "Chakram whooshes");
        add("subtitles.ascension.chakram.ricochet", "Chakram ricochets");
        add("subtitles.ascension.chakram.hit", "Chakram slices");
        add("subtitles.ascension.chakram.return", "Chakram returns");
        add("subtitles.ascension.chakram.catch", "Chakram caught");
        add("subtitles.ascension.chakram.thud", "Chakram thuds");




        //Herb Items
        add("item.ascension.jade_dew_grass", "Jade Dew Grass");
        add("item.ascension.jade_dew_grass_seeds", "Jade Dew Grass Seed");
        add("item.ascension.ginseng", "Ginseng");
        add("item.ascension.fire_ginseng", "Fire Ginseng");
        add("item.ascension.snow_ginseng", "Snow Ginseng");
        add("item.ascension.nine_sun_fire_root", "Nine-Sun Fire Root");
        add("item.ascension.moonwell_jade_lotus", "Moonwell Jade Lotus");
        add("item.ascension.frostglass_lotus", "Frostglass Lotus");
        add("item.ascension.heavenly_thunder_peach", "Heavenly Thunder Peach");
        add("item.ascension.lingzhi_mushroom", "Lingzhi");
        add("item.ascension.blood_lingzhi_mushroom", "Blood Lingzhi");
        add("item.ascension.white_jade_orchid", "White Jade Orchid");
        add("item.ascension.peach", "Peach");

        // Herb Tooltips
        add("ascension.herb.tooltip.aged_name", "%s-Year %s");
        add("ascension.herb.tooltip.type", "Herb");
        add("ascension.herb.tooltip.age", "Age");
        add("ascension.herb.tooltip.age_value", "%s Years");
        add("ascension.herb.tooltip.quality", "Quality");
        add("ascension.herb.tooltip.origin", "Origin");
        add("ascension.herb.origin.wild", "Wild");
        add("ascension.herb.origin.cultivated", "Cultivated");
        add("ascension.herb.quality.poor", "Poor");
        add("ascension.herb.quality.common", "Common");
        add("ascension.herb.quality.good", "Good");
        add("ascension.herb.quality.superior", "Superior");
        add("ascension.herb.quality.perfect", "Perfect");
        add("ascension.herb.related.type.seed", "Herb Seed");
        add("ascension.herb.related.type.plant", "Herb Plant");
        add("ascension.herb.related.seed.description", "Used to grow %s.");
        add("ascension.herb.related.plant.description", "A placeable specimen of %s.");
        add("ascension.herb.related.seed.target", "Grows Into");
        add("ascension.herb.related.plant.target", "Produces");


        // Herb descriptions for Tooltips
        add("ascension.herb.jade_dew_grass.description", "A delicate herb whose leaves gather cool beads of dew.");
        add("ascension.herb.ginseng.description", "A medicinal root prized for the strength it gathers with age.");
        add("ascension.herb.fire_ginseng.description", "A blazing ginseng root that carries a distinct fiery nature.");
        add("ascension.herb.snow_ginseng.description", "A frozen ginseng root adapted to cold and snowy lands.");
        add("ascension.herb.nine_sun_fire_root.description", "A sun-fed root that thrives in scorching lands and holds heat within its flesh.");
        add("ascension.herb.moonwell_jade_lotus.description", "A pale jade lotus nourished by water Qi, rain, and the cold radiance of the night sky.");
        add("ascension.herb.frostglass_lotus.description", "A Moonwell Lotus transformed into translucent frostglass by an exceptionally rare convergence of moonlight and spiritual Qi.");
        add("ascension.herb.heavenly_thunder_peach.description", "A rare peach whose flesh ripens slowly until storms and thunder drive its spiritual nature awake.");
        add("ascension.herb.lingzhi_mushroom.description", "A medicinal fungus that grows from old wood.");
        add("ascension.herb.blood_lingzhi_mushroom.description", "A crimson Lingzhi that devoured the blood from dead Ghast rending it nothing but bones.");
        add("ascension.herb.peach.description", "W.I.P");
        add("ascension.herb.white_jade_orchid.description", "W.I.P");


        //Block Ores
        add("block.ascension.black_iron_ore", "Black Iron Ore");
        add("block.ascension.black_iron_block", "Black Iron Block");
        add("block.ascension.frost_silver_ore", "Frost Silver Ore");
        add("block.ascension.frost_silver_block", "Frost Silver Block");

        add("block.ascension.jade_ore", "Jade Ore");
        add("block.ascension.jade_block", "Jade Block");
        add("block.ascension.auction_house_core", "Auction House Core");
        add("block.ascension.auction_bidder", "Auction Bidder");

        add("block.ascension.spirit_vein", "Spirit Vein");
        add("block.ascension.spiritual_stone_cluster", "Spiritual Stone Cluster");


        //Fluids
        add("item.ascension.liquified_spiritual_qi_bucket", "Liquified Spiritual Qi Bucket");
        add("block.ascension.liquified_spiritual_qi_block", "Liquified Spiritual Qi");


        //Wood Blocks
        add("block.ascension.peach_log", "Peach Log");
        add("block.ascension.peach_wood", "Peach Wood");
        add("block.ascension.stripped_peach_log", "Stripped Peach Log");
        add("block.ascension.stripped_peach_wood", "Stripped Peach Wood");
        add("block.ascension.peach_planks", "Peach Planks");
        add("block.ascension.peach_stairs", "Peach Stairs");
        add("block.ascension.peach_slab", "Peach Slab");
        add("block.ascension.peach_fence", "Peach Fence");
        add("block.ascension.peach_fence_gate", "Peach Fence Gate");
        add("block.ascension.peach_door", "Peach Door");
        add("block.ascension.peach_trapdoor", "Peach Trapdoor");
        add("block.ascension.peach_pressure_plate", "Peach Pressure Plate");
        add("block.ascension.peach_button", "Peach Button");
        add("block.ascension.peach_leaves", "Peach Leaves");
        add("block.ascension.peach_sapling", "Peach Sapling");
        add("block.ascension.potted_peach_sapling", "Potted Peach Sapling");

        add("block.ascension.ironwood_log", "Ironwood Log");
        add("block.ascension.ironwood_wood", "Ironwood Wood");
        add("block.ascension.stripped_ironwood_log", "Stripped Ironwood Log");
        add("block.ascension.stripped_ironwood_wood", "Stripped Ironwood Wood");
        add("block.ascension.ironwood_planks", "Ironwood Planks");
        add("block.ascension.ironwood_stairs", "Ironwood Stairs");
        add("block.ascension.ironwood_slab", "Ironwood Slab");
        add("block.ascension.ironwood_fence", "Ironwood Fence");
        add("block.ascension.ironwood_fence_gate", "Ironwood Fence Gate");
        add("block.ascension.ironwood_door", "Ironwood Door");
        add("block.ascension.ironwood_trapdoor", "Ironwood Trapdoor");
        add("block.ascension.ironwood_pressure_plate", "Ironwood Pressure Plate");
        add("block.ascension.ironwood_button", "Ironwood Button");
        add("block.ascension.ironwood_leaves", "Ironwood Leaves");
        add("block.ascension.ironwood_sapling", "Ironwood Sapling");

        //Block Entity
        add("block.ascension.fermenting_barrel", "Fermenting Barrel");


        //Herb Blocks
        add("block.ascension.cultivation_soil", "Cultivation Soil");
        add("block.ascension.jade_dew_grass_crop", "Jade Dew Grass");
        add("block.ascension.ginseng_crop", "Ginseng");
        add("block.ascension.fire_ginseng_crop", "Fire Ginseng");
        add("block.ascension.snow_ginseng_crop", "Snow Ginseng");
        add("block.ascension.nine_sun_fire_root_crop", "Nine-Sun Fire Root");
        add("block.ascension.moonwell_jade_lotus_crop", "Moonwell Jade Lotus");
        add("block.ascension.heavenly_thunder_peach_pod", "Heavenly Thunder Peach Pod");
        add("block.ascension.lingzhi_mushroom_b", "Lingzhi Mushroom");
        add("block.ascension.blood_lingzhi_mushroom_b", "Blood Lingzhi Mushroom");
        add("block.ascension.peach_pod", "Peach Pod");
        add("block.ascension.white_jade_orchid_crop", "White Jade Orchid");



        // Auction GUI / messages
        add("gui.ascension.auction.title", "Auction House");
        add("gui.ascension.auction.owner", "%s's Auction House");
        add("gui.ascension.auction.create", "Create Auction");
        add("gui.ascension.auction.inbox", "Auction Inbox");
        add("gui.ascension.auction.bidder", "Nearby Auction Houses");
        add("gui.ascension.auction.no_houses", "No active auction houses are in range.");
        add("gui.ascension.auction.no_auctions", "No active auctions.");
        add("gui.ascension.auction.current_bid", "Current: %s Spiritual Stones");
        add("gui.ascension.auction.starting_bid", "Starting: %s Spiritual Stones");
        add("gui.ascension.auction.highest_bidder", "Highest bidder: %s");
        add("gui.ascension.auction.time_left", "Time left: %s");
        add("gui.ascension.auction.quantity", "Quantity: %s");
        add("gui.ascension.auction.bid", "Bid: %s");
        add("gui.ascension.auction.duration", "Duration: %s");
        add("gui.ascension.auction.confirm", "Confirm");
        add("gui.ascension.auction.back", "Back");
        add("gui.ascension.auction.open_inbox", "Inbox (%s)");
        add("gui.ascension.auction.claim_stones", "Claim %s Spiritual Stones");
        add("gui.ascension.auction.inbox_hint", "Click an item to claim it.");
        add("gui.ascension.auction.select_item", "Select an inventory stack below.");
        add("gui.ascension.auction.auctions_count", "%s active auctions");
        add("gui.ascension.auction.bid_now", "Place Bid");
        add("gui.ascension.auction.minimum_bid", "Minimum bid: %s");
        add("gui.ascension.auction.current_bids", "Current Bids");
        add("gui.ascension.auction.no_current_bids", "You have no active bids.");
        add("gui.ascension.auction.bid_winning", "Winning");
        add("gui.ascension.auction.bid_outbid", "Outbid");
        add("gui.ascension.auction.inbox_empty", "Inbox empty");
        add("gui.ascension.auction.my_auctions", "My Auctions");
        add("gui.ascension.auction.cancel", "Cancel Auction");
        add("gui.ascension.auction.cancel_hint", "You can cancel this auction until the first bid is placed.");
        add("gui.ascension.auction.cancel_locked", "This auction is locked because a bid has been placed.");
        add("gui.ascension.auction.notifications_on", "Notify: ON");
        add("gui.ascension.auction.notifications_off", "Notify: OFF");

        add("auction.ascension.not_owner", "This Auction House belongs to %s.");
        add("auction.ascension.create_success", "Auction created.");
        add("auction.ascension.invalid_access", "That auction terminal is no longer valid or in range.");
        add("auction.ascension.invalid_item", "That item stack is no longer available.");
        add("auction.ascension.invalid_values", "Those auction values are invalid.");
        add("auction.ascension.bid_success", "Bid placed.");
        add("auction.ascension.auction_ended", "That auction has already ended.");
        add("auction.ascension.seller_cannot_bid", "You cannot bid on your own auction.");
        add("auction.ascension.bid_too_low", "Your bid is too low.");
        add("auction.ascension.not_enough_stones", "You do not have enough Spiritual Stones.");
        add("auction.ascension.currency_unavailable", "Spiritual Stones are not registered on this server.");
        add("auction.ascension.outbid", "You were outbid on %s.");
        add("auction.ascension.ended_no_bid", "%s received no bids and was returned to your Auction Inbox.");
        add("auction.ascension.won", "You won %s. It is waiting in your Auction Inbox.");
        add("auction.ascension.sold", "%s sold for %s Spiritual Stones. Your payment is waiting in your Auction Inbox.");
        add("auction.ascension.inbox_waiting", "You have unclaimed auction contents. Use /auction inbox to collect them.");
        add("auction.ascension.core_has_active", "This Auction House Core cannot be broken while it has active auctions.");
        add("auction.ascension.claimed_stones", "Claimed %s Spiritual Stones.");
        add("auction.ascension.cancel_success", "Auction cancelled. The item was returned to your Auction Inbox.");
        add("auction.ascension.cancel_has_bids", "You cannot cancel an auction after a bid has been placed.");
        add("auction.ascension.notifications_enabled", "Auction notifications enabled.");
        add("auction.ascension.notifications_disabled", "Auction notifications disabled.");
        add("auction.ascension.five_minutes", "%s ends in 5 minutes or less.");
        add("auction.ascension.lost", "You lost the auction for %s. Your %s Spiritual Stones were returned to your Auction Inbox.");
        add("auction.ascension.ended_watching", "The auction for %s has ended.");
        add("auction.ascension.cancelled_watching", "The auction for %s was cancelled.");
        add("auction.ascension.admin_cancelled_bidder", "An administrator cancelled the auction for %s. Your %s Spiritual Stones were returned to your Auction Inbox.");
        add("auction.ascension.admin_cancelled_seller", "An administrator cancelled your auction for %s. The item was returned to your Auction Inbox.");


        // GUI
        add("gui.ascension.introspection.title", "Introspection");
        add("gui.ascension.introspection.main", "Main");
        add("gui.ascension.introspection.stats", "Stats");
        add("gui.ascension.introspection.skills", "Skills");
        add("gui.ascension.introspection.cultivation", "Cultivation");
        add("gui.ascension.introspection.paths", "Paths");
        add("gui.ascension.introspection.techniques", "Techniques");
        add("gui.ascension.introspection.physique", "Physique");
        add("gui.ascension.introspection.bloodlines", "Bloodlines");
        add("gui.ascension.introspection.bloodline_count", "Bloodlines (%s)");
        add("gui.ascension.introspection.bloodline_multiple", "%s +%s");
        add("gui.ascension.introspection.bloodline_purity", "Purity: %s%%");
        add("gui.ascension.introspection.technique", "Technique");
        add("gui.ascension.introspection.cultivation_technique", "Cultivation Technique");
        add("gui.ascension.introspection.battle_style", "Battle Style");
        add("gui.ascension.introspection.none", "None");
        add("gui.ascension.introspection.no_physique", "No physique");
        add("gui.ascension.introspection.no_bloodlines", "No bloodlines");
        add("gui.ascension.introspection.no_paths", "No cultivation paths");
        add("gui.ascension.introspection.no_paths_description", "This character has not acquired a cultivation path.");
        add("gui.ascension.introspection.no_techniques", "No techniques");
        add("gui.ascension.introspection.no_techniques_description", "This character has not acquired any techniques.");
        add("gui.ascension.introspection.no_skills", "No skills");
        add("gui.ascension.introspection.no_skills_description", "This character has not acquired any skills.");
        add("gui.ascension.introspection.no_matching_skills", "No matching skills");
        add("gui.ascension.introspection.no_matching_skills_description", "None of your skills match the search.");
        add("gui.ascension.introspection.manual_effects", "Manual Effects");
        add("gui.ascension.introspection.manual_modes_hint", "Hold Shift + %s to open the manual modes");
        add("gui.ascension.introspection.search_skills", "Search skills...");
        add("gui.ascension.introspection.no_stats", "No Ascension stats are currently available.");
        add("gui.ascension.introspection.data_unavailable", "Synchronized Ascension data is temporarily unavailable.");
        add("gui.ascension.introspection.missing_registry_entry", "The synchronized identifier is not present in the client registry.");
        add("gui.ascension.introspection.empty_slot", "Empty");
        add("gui.ascension.introspection.castable_skill", "Castable skill. Select it, then click a hotbar slot below to assign or remove it.");
        add("gui.ascension.introspection.toggle_passive.enable", "Enable passive");
        add("gui.ascension.introspection.toggle_passive.disable", "Disable passive");
        add("gui.ascension.introspection.back", "Back");
        add("gui.ascension.introspection.skill_mastery", "Mastery: %s");
        add("gui.ascension.introspection.skill_mastery_progress", "Mastery: %s | %s/%s");
        add("gui.ascension.introspection.skill_mastery_capped", "Mastery: %s (cap: %s)");
        add("gui.ascension.introspection.skill_mastery_maxed", "Mastery: %s (maximum)");
        add("gui.ascension.introspection.skill_mastery_unavailable", "Mastery: %s (progression unavailable)");
        add("gui.ascension.introspection.path_progress", "Path: %s%%");
        add("gui.ascension.introspection.dao_foundation", "Dao Foundation: %s (%s%% to %s)");
        add("gui.ascension.introspection.dao_foundation.complete", "Dao Foundation: %s");
        add("gui.ascension.introspection.skill_slots.open", "Show skill slots");
        add("gui.ascension.introspection.skill_slots.close", "Hide skill slots");
        add("gui.ascension.introspection.cultivation_suppression.enable", "Enable Dao Foundation growth");
        add("gui.ascension.introspection.cultivation_suppression.disable", "Disable Dao Foundation growth");
        add("gui.ascension.starter.confirm", "Confirm selection");
        add("gui.ascension.starter.cancel", "Clear selection");
        add("gui.ascension.introspection.attribute.health", "Health");
        add("gui.ascension.introspection.attribute.damage", "Damage");
        add("gui.ascension.introspection.attribute.armor", "Armor");
        add("gui.ascension.introspection.attribute.toughness", "Toughness");
        add("gui.ascension.introspection.attribute.attack_speed", "Attack Speed");
        add("gui.ascension.introspection.attribute.speed", "Speed");
        add("gui.ascension.introspection.attribute.jump", "Jump");
        add("gui.ascension.introspection.attribute.step_height", "Step Height");
        add("gui.ascension.introspection.attribute.mining", "Mining");
        add("gui.ascension.introspection.recovery", "Recovery");
        add("gui.ascension.introspection.recovery.health", "Health");
        add("gui.ascension.introspection.recovery.qi", "Qi");
        add("gui.ascension.introspection.recovery.stamina", "Stamina");
        add("gui.ascension.introspection.recovery.per_second", "%s/s");
        add("gui.ascension.introspection.stat_tooltip.raw", "Raw: %s");
        add("gui.ascension.introspection.stat_tooltip.realm_effectiveness", "Realm Effectiveness: ×%s");
        add("gui.ascension.introspection.stat_tooltip.effective", "Effective: %s");



        // Toasts
        add("toast.ascension.physique_changed", "Physique Changed");
        add("toast.ascension.bloodline_gained", "Bloodline Gained");
        add("toast.ascension.technique_learned", "Technique Learned");
        add("toast.ascension.skill_mastery_advanced", "Skill Mastery Advanced");
        add("toast.ascension.skill_mastery_message", "%s: %s");
        add("toast.ascension.realm_advanced", "Realm Advanced");
        add("toast.ascension.realm_regressed", "Realm Regressed");
        add("toast.ascension.realm_change_message", "%s: %s");

        add("ascension.connection.requires.physique", "Requires the physique: %s");
        add("ascension.connection.requires.technique", "Requires the technique: %s");
        add("ascension.connection.requires.bloodline", "Requires the bloodline: %s");
        add("ascension.connection.requires.path", "Requires the path: %s");

        add("ascension.evolution.requires.purity", "Requires %s purity to ascend (current %s)");
        add("ascension.evolution.requires.realm", "Requires %s at realm %s, stage %s");
        add("ascension.evolution.success", "Ascended into %s");
        add("ascension.evolution.fail.unknown_target", "The ascension target does not exist");
        add("ascension.evolution.fail.cannot_add", "The ascension could not be applied");
        add("ascension.evolution.requires.additional", "The inheritance has not met its additional evolution requirements");
        add("ascension.evolution.requires.path", "Requires the path: %s");



        // Starter Screen Lang
        add("gui.ascension.starter.title", "Starting Selection");
        add("gui.ascension.starter.choose_bloodline", "Choose Your Bloodline");
        add("gui.ascension.starter.choose_physique", "Choose Your Physique");
        add("gui.ascension.starter.physique_paths", "Paths: %s");
        add("gui.ascension.starter.incomplete_notice", "Starter selection incomplete. It will reopen when you rejoin or respawn.");
        add("gui.ascension.path_progress.tooltip", "%s (%s%%)");



        // Stats
        add("stat.ascension.vitality", "Vitality");
        add("stat.ascension.agility", "Agility");
        add("stat.ascension.strength", "Strength");
        add("stat.ascension.spirit", "Spirit");

        add("effect.ascension.rejection", "Rejection");
        add("effect.ascension.oppression", "Oppression");
        add("effect.ascension.suppression", "Suppression");

        add("biome.ascension.floating_realm.ice_spikes", "Floating Ice Spikes");
        add("biome.ascension.floating_realm.snowy_plains", "Floating Snowy Plains");
        add("biome.ascension.floating_realm.snowy_taiga", "Floating Snowy Taiga");
        add("biome.ascension.floating_realm.grove", "Floating Grove");
        add("biome.ascension.floating_realm.taiga", "Floating Taiga");
        add("biome.ascension.floating_realm.pale_garden", "Floating Pale Garden");
        add("biome.ascension.floating_realm.birch_forest", "Floating Birch Forest");
        add("biome.ascension.floating_realm.cherry_grove", "Floating Cherry Grove");
        add("biome.ascension.floating_realm.dark_forest", "Floating Dark Forest");
        add("biome.ascension.floating_realm.meadow", "Floating Meadow");
        add("biome.ascension.floating_realm.forest", "Floating Forest");
        add("biome.ascension.floating_realm.mangrove_swamp", "Floating Mangrove Swamp");
        add("biome.ascension.floating_realm.desert", "Floating Desert");
        add("biome.ascension.floating_realm.savanna", "Floating Savanna");
        add("biome.ascension.floating_realm.jungle", "Floating Jungle");
        add("biome.ascension.floating_realm.bamboo_grove", "Floating Bamboo Grove");



        //Key Items
        add("item.ascension.physique_essence", "Physique Essence");
        add("item.ascension.physique_essence.named", "Physique Essence: %s");
        add("item.ascension.bloodline_essence", "Bloodline Essence");
        add("item.ascension.bloodline_essence.named", "Bloodline Essence: %s");
        add("item.ascension.technique_manual", "Technique Manual");
        add("item.ascension.technique_manual.named", "Technique Manual: %s");
        add("item.ascension.technique_manual.battle_style", "Battle Style");
        add("item.ascension.technique_manual.cultivation_technique", "Cultivation Technique");
        add("item.ascension.technique_manual.alchemy_technique", "Alchemy Technique");


        add("item.ascension.desolate_bones", "Desolate Bones");

        add("ascension.alchemy.technique.stage", "Stage");
        add("ascension.alchemy.technique.access", "Acquisition");
        add("ascension.alchemy.technique.basic", "Basic technique");
        add("ascension.alchemy.technique.specialized", "Requires manual");
        add("ascension.alchemy.technique.known_limit", "Specialized technique limit");
        add("ascension.alchemy.technique.limit_reached", "You can only learn %s specialized alchemy techniques.");

        // Transfer Item Tooltips
        add("ascension.tooltip.bloodline.purity", "Purity");
        add("ascension.tooltip.bloodline.purity_growth", "Purity Growth");
        add("ascension.tooltip.physique.stats_affinities", "Stats & Affinities");
        add("ascension.tooltip.physique.stats", "Stats");
        add("ascension.tooltip.physique.affinities", "Affinities");
        add("ascension.tooltip.technique.gains", "Gains");
        add("ascension.tooltip.technique.paths", "Cultivates");
        add("ascension.tooltip.technique.maximum_realm", "Maximum Realm");
        add("ascension.tooltip.technique.refinements", "Realm Refinements");
        add("ascension.tooltip.technique.refinement_stages", "%s stages");
        add("ascension.tooltip.technique.realm_limit", "Major %s, Minor %s");
        add("ascension.tooltip.technique.stat_path", "%s (%s)");

        // Progression Descriptions
        add("ascension.tooltip.progression.affinity", "%s Affinity");
        add("ascension.tooltip.progression.path_bonus", "%s %s");
        add("ascension.tooltip.progression.unlock", "Unlock");
        add("ascension.tooltip.value.percent", "%s%%");
        add("ascension.tooltip.progression.condition.conditional", "Conditional");
        add("ascension.tooltip.progression.condition.on_acquisition", "On Acquisition");
        add("ascension.tooltip.progression.condition.at_purity", "At %s%% Purity");
        add("ascension.tooltip.progression.condition.each_purity", "On Acquisition + Each %s%% Purity");
        add("ascension.tooltip.progression.condition.purity_range", "Each %s%% Purity (%s-%s%%)");
        add("ascension.tooltip.progression.condition.each_realm", "On Learning + Each Realm");
        add("ascension.tooltip.progression.condition.each_minor_realm", "Each Minor Realm");
        add("ascension.tooltip.progression.condition.each_major_realm", "Each Major Realm");
        add("ascension.tooltip.progression.condition.on_learn", "On Learning");
        add("ascension.tooltip.progression.condition.technique_realm", "%s: Major Realm %s, Minor Realm %s");
        add("ascension.tooltip.progression.condition.major_realm", "Major Realm %s");
        add("ascension.tooltip.progression.condition.major_realms", "Major Realms %s");
        add("ascension.tooltip.progression.condition.minor_realm", "Minor Realm %s");
        add("ascension.tooltip.progression.condition.minor_realms", "Minor Realms %s");
        add("ascension.tooltip.progression.condition.selected_realms", "Selected Realms");

        //Artifacts Tooltips
        add("ascension.tooltip.jade_bottle.page", "Jade Bottle");
        add("ascension.tooltip.jade_bottle", "Jade Bottle");
        add("ascension.tooltip.jade_bottle.contained", "Contained");
        add("ascension.tooltip.jade_bottle.contained_pill", "Contained Pill");
        add("ascension.tooltip.jade_bottle.expiration", "Time Remaining");
        add("ascension.tooltip.jade_bottle.empty", "Empty");
        add("ascension.tooltip.jade_bottle.expired", "Expired");
        add("ascension.tooltip.jade_bottle.not_applicable", "X");



        //Keybinds
        add("key.category.minecraft.ascension", "Ascension");
        add("key.ascension.cycle_mode", "Cycle Modes");
        add("key.ascension.open_introspection", "Open Introspection");
        add("key.ascension.open_skill_wheel", "Open Skill Wheel");
        add("key.ascension.skill.skill_cast", "Cast Skill");



        //Classifications
        add("zenith.ascension.category.bloodline", "Bloodline");
        add("zenith.ascension.category.physique", "Physique");
        add("zenith.ascension.category.technique", "Technique");
        add("zenith.ascension.category.artifacts", "Artifacts");
        add("zenith.ascension.category.herbs", "Herbs");
        add("zenith.ascension.category.pill", "Pill");

        add("zenith.ascension.tier.ordinary", "Ordinary");
        add("zenith.ascension.tier.profound", "Profound");
        add("zenith.ascension.tier.heaven", "Heaven");
        add("zenith.ascension.tier.saint", "Saint");
        add("zenith.ascension.tier.god", "God");
        add("zenith.ascension.tier.heavens_path", "Heaven's Path");



        // DATAPACK LANG STUFF

        // Paths

        //Paths - Foundation
        add("ascension.path.foundation.essence.name", "Essence");
        add("ascension.path.foundation.essence.desc", "cultivate the essence that permeates existence");
        add("ascension.path.foundation.body.name", "Body");
        add("ascension.path.foundation.body.desc", "temper the flesh until it rivals iron and stone");
        add("ascension.path.foundation.soul.name", "Soul");
        add("ascension.path.foundation.soul.desc", "awaken the spirit within and forge it into an unyielding will");

        //Paths - Elemental
        add("ascension.path.elemental.water.name", "Water");
        add("ascension.path.elemental.water.desc", "cultivate the essence of life");
        add("ascension.path.elemental.ice.name", "Ice");
        add("ascension.path.elemental.ice.desc", "cultivate the cold");
        add("ascension.path.elemental.fire.name", "Fire");
        add("ascension.path.elemental.fire.desc", "cultivate the flame that consumes and purifies");
        add("ascension.path.elemental.earth.name", "Earth");
        add("ascension.path.elemental.earth.desc", "cultivate the weight and permanence of stone");
        add("ascension.path.elemental.metal.name", "Metal");
        add("ascension.path.elemental.metal.desc", "cultivate the edge and hardness of forged ore");
        add("ascension.path.elemental.wood.name", "Wood");
        add("ascension.path.elemental.wood.desc", "cultivate the growth and resilience of living green");
        add("ascension.path.elemental.wind.name", "Wind");
        add("ascension.path.elemental.wind.desc", "cultivate the freedom of the ceaseless sky");
        add("ascension.path.elemental.lightning.name", "Lightning");
        add("ascension.path.elemental.lightning.desc", "cultivate the wrath of the heavens made manifest");
        add("ascension.path.elemental.blood.name", "Blood");
        add("ascension.path.elemental.blood.desc", "cultivate the vital fluid that fuels rage and life alike");
        add("ascension.path.elemental.life.name", "Life");
        add("ascension.path.elemental.life.desc", "cultivate the force that grows, heals, and endures");
        add("ascension.path.elemental.death.name", "Death");
        add("ascension.path.elemental.death.desc", "cultivate the silence that follows all things");
        add("ascension.path.elemental.light.name", "Light");
        add("ascension.path.elemental.light.desc", "cultivate the radiance that drives back the dark");
        add("ascension.path.elemental.dark.name", "Dark");
        add("ascension.path.elemental.dark.desc", "cultivate the shadow that swallows all light");
        add("ascension.path.elemental.poison.name", "Poison");
        add("ascension.path.elemental.poison.desc", "cultivate the blight that corrupts from within");
        add("ascension.path.elemental.yin.name", "Yin");
        add("ascension.path.elemental.yin.desc", "cultivate the receptive, cold, and hidden half of existence");
        add("ascension.path.elemental.yang.name", "Yang");
        add("ascension.path.elemental.yang.desc", "cultivate the active, radiant, and assertive half of existence");
        add("ascension.path.elemental.space.name", "Space");
        add("ascension.path.elemental.space.desc", "cultivate mastery over distance and dimension");
        add("ascension.path.elemental.time.name", "Time");
        add("ascension.path.elemental.time.desc", "cultivate mastery over the flow of moments");
        add("ascension.path.elemental.gravity.name", "Gravity");
        add("ascension.path.elemental.gravity.desc", "cultivate the pull that binds all things down");
        add("ascension.path.elemental.sound.name", "Sound");
        add("ascension.path.elemental.sound.desc", "cultivate the vibration that carries through all things");
        add("ascension.path.elemental.illusion.name", "Illusion");
        add("ascension.path.elemental.illusion.desc", "cultivate the veil that bends perception and truth");
        add("ascension.path.elemental.karma.name", "Karma");
        add("ascension.path.elemental.karma.desc", "cultivate the threads of cause and consequence");
        add("ascension.path.elemental.fate.name", "Fate");
        add("ascension.path.elemental.fate.desc", "cultivate the destiny woven for all living things");
        add("ascension.path.elemental.star.name", "Star");
        add("ascension.path.elemental.star.desc", "cultivate the light and fire of the distant heavens");
        add("ascension.path.elemental.moon.name", "Moon");
        add("ascension.path.elemental.moon.desc", "cultivate the quiet tide-pulling light of the night sky");
        add("ascension.path.elemental.sun.name", "Sun");
        add("ascension.path.elemental.sun.desc", "cultivate the searing, life-giving light of day");
        add("ascension.path.elemental.chaos.name", "Chaos");
        add("ascension.path.elemental.chaos.desc", "cultivate the untamed disorder that existed before creation");
        add("ascension.path.elemental.order.name", "Order");
        add("ascension.path.elemental.order.desc", "cultivate the immutable law that binds the cosmos together");
        add("ascension.path.elemental.reincarnation.name", "Reincarnation");
        add("ascension.path.elemental.reincarnation.desc", "cultivate the endless wheel of death and rebirth");

        //Paths - Weapon
        add("ascension.path.weapon.sword.name", "Sword");
        add("ascension.path.weapon.sword.desc", "Slice the heavens");
        add("ascension.path.weapon.blade.name", "Blade");
        add("ascension.path.weapon.blade.desc", "cultivate the swift, cleaving edge of the single-edged blade");
        add("ascension.path.weapon.spear.name", "Spear");
        add("ascension.path.weapon.spear.desc", "cultivate the reach and precision of the thrusting spear");
        add("ascension.path.weapon.knife.name", "Knife");
        add("ascension.path.weapon.knife.desc", "cultivate the speed and precision of close-quarter steel");
        add("ascension.path.weapon.bow.name", "Bow");
        add("ascension.path.weapon.bow.desc", "cultivate the patience and precision of the drawn string");
        add("ascension.path.weapon.fist.name", "Fist");
        add("ascension.path.weapon.fist.desc", "cultivate the body and will behind an unarmed strike");
        add("ascension.path.weapon.shield.name", "Shield");
        add("ascension.path.weapon.shield.desc", "cultivate the unmoving resolve of one who stands between");
        add("ascension.path.weapon.mace.name", "Mace");
        add("ascension.path.weapon.mace.desc", "cultivate the raw crushing weight of blunt force");
        add("ascension.path.weapon.staff.name", "Staff");
        add("ascension.path.weapon.staff.desc", "cultivate the flowing, versatile forms of the long staff");
        add("ascension.path.weapon.axe.name", "Axe");
        add("ascension.path.weapon.axe.desc", "cultivate the heavy, splitting momentum of the axe");
        add("ascension.path.weapon.hammer.name", "Hammer");
        add("ascension.path.weapon.hammer.desc", "cultivate the earth-shaking force of the war hammer");
        add("ascension.path.weapon.whip.name", "Whip");
        add("ascension.path.weapon.whip.desc", "cultivate the flexible, coiling strikes of the whip");
        add("ascension.path.weapon.halberd.name", "Halberd");
        add("ascension.path.weapon.halberd.desc", "cultivate the sweeping reach of blade and pole combined");
        add("ascension.path.weapon.fan.name", "Fan");
        add("ascension.path.weapon.fan.desc", "cultivate the elegant, deceptive art of the folding fan");
        add("ascension.path.weapon.umbrella.name", "Umbrella");
        add("ascension.path.weapon.umbrella.desc", "cultivate the deceptive grace of the warding canopy, sheltering blow and blade alike");

        add("ascension.skill.sword_cultivation.name", "Sword Cultivation");
        add("ascension.skill.sword_cultivation.desc", "Practice with sword weapons to cultivate the Sword Path.");
        add("ascension.skill.blade_cultivation.name", "Blade Cultivation");
        add("ascension.skill.blade_cultivation.desc", "Practice with blade weapons to cultivate the Blade Path.");
        add("ascension.skill.spear_cultivation.name", "Spear Cultivation");
        add("ascension.skill.spear_cultivation.desc", "Practice with spear weapons to cultivate the Spear Path.");
        add("ascension.skill.axe_cultivation.name", "Axe Cultivation");
        add("ascension.skill.axe_cultivation.desc", "Practice with axe weapons to cultivate the Axe Path.");
        add("ascension.skill.scythe_cultivation.name", "Scythe Cultivation");
        add("ascension.skill.scythe_cultivation.desc", "Practice with scythe weapons to cultivate the Scythe Path.");
        add("ascension.skill.bow_cultivation.name", "Bow Cultivation");
        add("ascension.skill.bow_cultivation.desc", "Practice with bow weapons to cultivate the Bow Path.");
        add("ascension.skill.mace_cultivation.name", "Mace Cultivation");
        add("ascension.skill.mace_cultivation.desc", "Practice with mace weapons to cultivate the Mace Path.");
        add("ascension.skill.fist_cultivation.name", "Fist Cultivation");
        add("ascension.skill.fist_cultivation.desc", "Practice unarmed strikes or fist weapons to cultivate the Fist Path.");

        //Golden Cores
        add("ascension.golden_core.test_core.name", "Test Golden Core");
        add("ascension.golden_core.test_core.desc", "A plain golden core used for testing. It strengthens the body, and grows stronger with every realm its path reaches.");
        add("ascension.skill.test_golden_core_forming.name", "Test Golden Core Forming");
        add("ascension.skill.test_golden_core_forming.desc", "Condense your essence into a golden core, calling down the tribulation that tempers it.");
        add("ascension.skill.golden_core_forming.fail.no_path", "You do not cultivate the required path");
        add("ascension.skill.golden_core_forming.fail.wrong_realm", "You are not at the required realm");
        add("ascension.skill.golden_core_forming.fail.no_tribulation", "This realm has no golden core tribulation");
        add("ascension.skill.golden_core_forming.fail.not_ready", "You are not ready to form a golden core");



        //Physiques

        //Ordinary Physiques
        add("ascension.physique.test.name", "Test Physique");
        add("ascension.physique.test.desc", "Flip property for testing things easily.");
        add("ascension.physique.five_elements_imbalance.name", "Five Elements Imbalance");
        add("ascension.physique.five_elements_imbalance.desc", "The five elements within the body are in chaos, causing cultivation instability and frequent qi deviations. Those who persevere with this may be surprised.");
        add("ascension.physique.brittle_bone_body.name", "Brittle Bone Body");
        add("ascension.physique.brittle_bone_body.desc", "Bones are fragile and prone to breaking under stress, severely limiting physical combat and body cultivation. Those born with this physique can only cultivate Soul.");
        add("ascension.physique.heavy_bone_physique.name", "Heavy Bone Physique");
        add("ascension.physique.heavy_bone_physique.desc", "Bones are abnormally heavy, making the user slow and lumbering, though slightly resistant to physical force. Those who cultivate Body with this physique will achieve success.");
        add("ascension.physique.iron_blossom_body.name", "Iron Blossom Body");
        add("ascension.physique.iron_blossom_body.desc", "A body as unyielding as stone yet still capable of growth, standing firm behind a shield like a flower rooted in bedrock.");
        add("ascension.physique.cursed_body_physique.name", "Cursed Body Physique");
        add("ascension.physique.cursed_body_physique.desc", "A body afflicted by a powerful curse that weakens normal cultivation and attracts misfortune. The Curse may only be mitigated with Demonic Techniques.");
        add("ascension.physique.dampened_fire_body_physique.name", "Dampened Fire Body");
        add("ascension.physique.dampened_fire_body_physique.desc", "A body with a natural dampness that extinguishes fire, making fire techniques unusable.");
        add("ascension.physique.sword_body_flawed_physique.name", "Sword Body (Flawed)");
        add("ascension.physique.sword_body_flawed_physique.desc", "Natural affinity for swords but with a flaw that causes instability in the user's qi and sword intent.");
        add("ascension.physique.ice_soul_body_flawed_physique.name", "Ice Soul Body (Flawed)");
        add("ascension.physique.ice_soul_body_flawed_physique.desc", "Strong ice affinity but the cold energy damages the body over time, causing frostbite and organ decay.");
        add("ascension.physique.fire_spirit_body_unstable_physique.name", "Fire Spirit Body (Unstable)");
        add("ascension.physique.fire_spirit_body_unstable_physique.desc", "Strong fire affinity but the fire energy is volatile and hard to control, often burning the user from within.");
        add("ascension.physique.thunder_body_unstable_physique.name", "Thunder Body (Unstable)");
        add("ascension.physique.thunder_body_unstable_physique.desc", "Lightning affinity but the electricity damages the body's meridians and nerves with each use.");
        add("ascension.physique.trembling_earth_body_unstable_physique.name", "Trembling Earth Body (Unstable)");
        add("ascension.physique.trembling_earth_body_unstable_physique.desc", "Earth affinity but the user's body trembles uncontrollably, making fine movements and precise techniques difficult. The tremors also destabilize the ground around them.");
        add("ascension.physique.shallow_core_body_physique.name", "Shallow Core Body");
        add("ascension.physique.shallow_core_body_physique.desc", "The dantian is shallow and cannot hold much qi, severely limiting combat endurance.");
        add("ascension.physique.frostbitten_vein_body_physique.name", "Frostbitten Vein Body");
        add("ascension.physique.frostbitten_vein_body_physique.desc", "Veins are permanently frostbitten, causing pain when qi circulates and reducing overall flow.");
        add("ascension.physique.miasma_lungs_body_physique.name", "Miasma Lungs Body");
        add("ascension.physique.miasma_lungs_body_physique.desc", "Lungs are filled with miasma, making breathing difficult and qi circulation weak and tainted.");
        add("ascension.physique.weak_spirit_body_physique.name", "Weak Spirit Body");
        add("ascension.physique.weak_spirit_body_physique.desc", "A body with weak spiritual roots, making it difficult to absorb and cultivate qi. Progress is excruciatingly slow.");
        add("ascension.physique.sword_bone.name", "Sword Bone");
        add("ascension.physique.sword_bone.desc", "Your bones are forged into blades, letting out a hum as they resonate with your blade");
        add("ascension.physique.starlit_meridians.name", "Starlit Meridians");
        add("ascension.physique.starlit_meridians.desc", "Fine meridians branch close to the skin, gathering faint star qi more readily than ordinary channels.");
        add("ascension.physique.iron_ant_bones.name", "Iron Ant Bones");
        add("ascension.physique.iron_ant_bones.desc", "The bones are compact and dark, bearing weight with ease and lending the limbs significant force.");
        add("ascension.physique.tiger_marrow.name", "Tiger Marrow");
        add("ascension.physique.tiger_marrow.desc", "The marrow is dense and vigorous, continually nourishing the bones and lending the body a tiger's force.");
        add("ascension.physique.ember_touched_meridians.name", "Ember-Touched Meridians");
        add("ascension.physique.ember_touched_meridians.desc", "The meridians remain naturally warm, allowing fire qi to circulate with less strain and making lesser flame spirits easier to accommodate.");

        //Profound Physiques
        add("ascension.physique.jade_furnace.name", "Jade Furnace Physique");
        add("ascension.physique.jade_furnace.desc", "The flesh tempers qi like a living furnace, drawing fire through the body and tempering them like volcanic channels.");
        add("ascension.physique.thousand_edge_meridians.name", "Thousand Edge Meridians");
        add("ascension.physique.thousand_edge_meridians.desc", "Meridians branch through the limbs like sharpened blades, carrying metal qi cleanly into swords, sabres, and knives.");
        add("ascension.physique.moonjade_marrow.name", "Moonjade Marrow");
        add("ascension.physique.moonjade_marrow.desc", "The marrow carries a cool jade lustre.");
        add("ascension.physique.golden_sun_heart.name", "Golden Sun Heart");
        add("ascension.physique.golden_sun_heart.desc", "A dense knot of yang qi rests around the heart, emblazing your blood.");
        add("ascension.physique.firefly_spirit_eyes.name", "Firefly Spirit Eyes");
        add("ascension.physique.firefly_spirit_eyes.desc", "Faint lights gather behind the pupils, making wandering spiritual qi easier to perceive and follow.");
        add("ascension.physique.hundred_venom_dantian.name", "Hundred Venom Dantian");
        add("ascension.physique.hundred_venom_dantian.desc", "The dantian tolerates poisonous and impure qi that would cripple ordinary cultivators, refining it without easily fouling the meridians.");
        add("ascension.physique.gale_cheetah_meridians.name", "Gale Cheetah Meridians");
        add("ascension.physique.gale_cheetah_meridians.desc", "Broad, springing meridians carry qi cleanly through the legs and hips.");
        add("ascension.physique.lion_roar_chest.name", "Lion-Roar Chest");
        add("ascension.physique.lion_roar_chest.desc", "The chest and lungs form a deep resonant chamber. Breath carries qi with force, giving sound cultivation a firm foundation.");
        add("ascension.physique.cold_spring_dantian.name", "Cold Spring Dantian");
        add("ascension.physique.cold_spring_dantian.desc", "The dantian resembles a clear, cold spring. Water qi settles easily within it, while colder currents can condense without disrupting circulation.");
        add("ascension.physique.thunder_spirit_veins.name", "Thunder Spirit Veins");
        add("ascension.physique.thunder_spirit_veins.desc", "Fine channels run through the limbs like branching lightning, letting violent thunder qi pass through flesh with unusual speed.");

        add("ascension.physique.god_envied_physique.name", "God Envied Physique");
        add("ascension.physique.god_envied_physique.desc", "A body the heavens themselves begrudge. It's Qi Refining Stage has no ceiling, boasting god-slaying capabilities and immortality from the extremely pure and dense Qi!");

        //Heaven Physiques
        add("ascension.physique.lunar_dream_eyes.name", "Lunar Dream Eyes");
        add("ascension.physique.lunar_dream_eyes.desc", "Eyes born beneath an unachievable moon perceive the seam between waking thought and dream.");
        add("ascension.physique.seven_star_bones.name", "Seven-Star Bones");
        add("ascension.physique.seven_star_bones.desc", "Seven points of star qi are sealed within the skeleton, tempering the bones over time.");
        add("ascension.physique.heavenly_river_dantian.name", "Heavenly River Dantian");
        add("ascension.physique.heavenly_river_dantian.desc", "The dantian forms a broad, tranquil sea where star qi drifts in a slow current.");
        add("ascension.physique.mantis_blade.name", "Mantis Blade Physique");
        add("ascension.physique.mantis_blade.desc", "The tendons and forearms naturally align with short cutting motions, making blade arts unnervingly quick and precise.");
        add("ascension.physique.jade_cocoon_body.name", "Jade Cocoon Body");
        add("ascension.physique.jade_cocoon_body.desc", "When qi is circulated inward, the flesh settles into a cocoon-like state that promotes recovery.");
        add("ascension.physique.nine_life_demon_cat_body.name", "Nine-Life Demon Cat Body");
        add("ascension.physique.nine_life_demon_cat_body.desc", "A rare demon-cat constitution whose souls clings stubbornly to life.");
        add("ascension.physique.shadow_leopard_veins.name", "Shadow Leopard Veins");
        add("ascension.physique.shadow_leopard_veins.desc", "Dark qi settles naturally within meridians running through the limbs.");
        add("ascension.physique.five_element_spirit_vessel.name", "Five-Element Spirit Vessel");
        add("ascension.physique.five_element_spirit_vessel.desc", "An unusually balanced vessel whose essence can nourish spirits of wood, fire, earth, metal, and water without strongly rejecting any one of them.");
        add("ascension.physique.spirit_furnace_dantian.name", "Spirit Furnace Dantian");
        add("ascension.physique.spirit_furnace_dantian.desc", "A furnace-like chamber forms within the dantian, giving living flame qi a place to settle and be nurtured without scorching its host.");

        // Saint Physiques
        add("ascension.physique.great_sun_sacred_body.name", "Great Sun Sacred Body");
        add("ascension.physique.great_sun_sacred_body.desc", "A constitution whose blood, marrow, and meridians carry the heat of a rising sun. Yang qi gathers without urging, cold struggle to take root, and every circulation tempers the body as though beneath blistering light.");

        // God Physiques
        add("ascension.physique.primordial_chaos_dao_body.name", "Primordial Chaos Dao Body");
        add("ascension.physique.primordial_chaos_dao_body.desc", "A constitution born with an essence sea that accepts both chaos and order. Opposing forces settle within the same circulation without immediate collapse, while space, time, and fate find unusually little resistance within its meridians.");
        add("ascension.physique.ethereal_grandmist_connate_physique.name", "Ethereal Grandmist Connate Physique");
        add("ascension.physique.ethereal_grandmist_connate_physique.desc", "A connate soul constitution filled with pale grandmist. Starlight sinks into the mist while gravity gathers around the spirit like a tide, making vast and weighty soul arts simple to cultivate.");
        add("ascension.physique.azure_ashura_divine_general_form.name", "Azure Ashura Divine General Form");
        add("ascension.physique.azure_ashura_divine_general_form.desc", "A divine war-form whose blood moves like an azure tide through a resilient frame. Water qi tempers its violence, blood qi feeds its recovery, and every fist carries the momentum of a general.");

        // Heavens Path Physiques
        add("ascension.physique.nine_heavens_myriad_worlds_dao_body.name", "Nine Heavens Myriad Worlds Dao Body");
        add("ascension.physique.nine_heavens_myriad_worlds_dao_body.desc", "An unimaginable physique said to mirror the structure of the heavens themselves. Qi turns through flesh, marrow, and acupoints in eonic cycles, as though every point of the body holds the shadow of a world. Spatio-temporal rivers nourish the body, flooding the hidden shadows and letting them flourish. Laws and Daos seek out the worlds within the folds of this body, fighting for acceptance.");
        add("ascension.physique.soul_sovereignty_revolution_throne_trinity.name", "Threefold Soul Sovereignty Throne");
        add("ascension.physique.soul_sovereignty_revolution_throne_trinity.desc", "Three sovereign thrones revolve within the soul, each presiding over thought, dreams, and the pull of fate. The body is merely their heavenly court; the spirit is the divine kingdom, and lesser souls struggle to shake its rule.");
        add("ascension.physique.thirty_three_divines_chaotic_vessel_meridians.name", "Thirty Three Divines Chaotic Vessel Meridians");
        add("ascension.physique.thirty_three_divines_chaotic_vessel_meridians.desc", "Thirty-three impossible vessel meridians overlap the ordinary channels, each carrying a different current through the essence sea. Chaos rushes between them without tearing the body apart, while divine light threads the disorder into patterns of sheer purity.");



        //Bloodlines
        add("ascension.bloodline.human.name", "Human");
        add("ascension.bloodline.human.desc", "The most common and adaptable of mortal bloodlines, balanced in body and spirit");
        add("ascension.bloodline.barbarian.name", "Barbarian");
        add("ascension.bloodline.barbarian.desc", "Descendants of the untamed tribes beyond the sect lands, their bodies honed by hardship into raw, unyielding power");
        add("ascension.bloodline.beastkin.name", "Beastkin");
        add("ascension.bloodline.beastkin.desc", "Mortals born with a trace of ancient spirit beast blood in their veins, granting fierce vitality and primal instinct");
        add("ascension.bloodline.scalekin.name", "Scalekin");
        add("ascension.bloodline.scalekin.desc", "Descendants of the deep-water jiao, their skin bears faint scales and their bodies endure where lesser mortals would drown");
        add("ascension.bloodline.frostkin.name", "Frostkin");
        add("ascension.bloodline.frostkin.desc", "Descendants of the tribes that endured the frozen wastes for generations, their blood carries an innate resistance to the cold and a body built to endure");
        add("ascension.bloodline.verdantblood.name", "Verdantblood");
        add("ascension.bloodline.verdantblood.desc", "A mortal lineage steeped in old forest qi, whose blood recovers stubbornly and takes to wood cultivation with ease.");
        add("ascension.bloodline.moonveil_fox.name", "Moonveil Fox Bloodline");
        add("ascension.bloodline.moonveil_fox.desc", "A spirit-beast lineage carrying the blood of moon foxes.");
        add("ascension.bloodline.azure_thunder_dragon.name", "Azure Thunder Dragon Bloodline");
        add("ascension.bloodline.azure_thunder_dragon.desc", "A rare draconic inheritance in which storm and deep water mingle in the blood.");
        add("ascension.bloodline.falling_star.name", "Falling Star Bloodline");
        add("ascension.bloodline.falling_star.desc", "A mortal lineage born of those living within meteor fields.");
        add("ascension.bloodline.moon_white_crane.name", "Moon-White Crane Bloodline");
        add("ascension.bloodline.moon_white_crane.desc", "A spirit-beast lineage descended from glimmering cranes that nest above moonlit cloud seas.");
        add("ascension.bloodline.purple_star_qilin.name", "Purple Star Qilin Bloodline");
        add("ascension.bloodline.purple_star_qilin.desc", "An auspicious qilin lineage tied to the purple sovereign star.");
        add("ascension.bloodline.black_iron_ant.name", "Black-Iron Ant Bloodline");
        add("ascension.bloodline.black_iron_ant.desc", "A low-grade demonic insect lineage descended from black-iron ants, prized for dense flesh and strength far beyond their size.");
        add("ascension.bloodline.jade_cicada.name", "Jade Cicada Bloodline");
        add("ascension.bloodline.jade_cicada.desc", "A spirit-insect lineage known for shedding its shell as it matures.");
        add("ascension.bloodline.golden_silkworm.name", "Golden Silkworm Bloodline");
        add("ascension.bloodline.golden_silkworm.desc", "A rare gu lineage descended from golden silkworms raised on medicinal poisons. Its qi is dense and venomous, and its threads harden like metal.");
        add("ascension.bloodline.wind_chasing_leopard.name", "Wind-Chasing Leopard Bloodline");
        add("ascension.bloodline.wind_chasing_leopard.desc", "A minor spirit-beast lineage descended from mountain leopards that hunt along windy ridges.");
        add("ascension.bloodline.golden_maned_lion.name", "Golden-Maned Lion Bloodline");
        add("ascension.bloodline.golden_maned_lion.desc", "A proud spirit-beast lineage whose warm yang blood strengthens the body and gives the voice a natural resonance with qi.");
        add("ascension.bloodline.white_tiger.name", "White Tiger Bloodline");
        add("ascension.bloodline.white_tiger.desc", "A rare lineage carrying a trace of the White Tiger, sacred beast of the western heavens.");
        add("ascension.bloodline.ember_spirit.name", "Ember Spirit Bloodline");
        add("ascension.bloodline.ember_spirit.desc", "A minor lineage altered by generations spent beside small fire spirits. Its qi runs warm and answers readily to flame.");
        add("ascension.bloodline.qi_coatings_dev.name", "Qi Coatings Dev Bloodline");
        add("ascension.bloodline.qi_coatings_dev.desc", "Flip property for testing things easily.");
        add("ascension.bloodline.deep_spring_spirit.name", "Deep Spring Spirit Bloodline");
        add("ascension.bloodline.deep_spring_spirit.desc", "A spirit-blooded lineage descended from beings born in old mountain springs. Its qi is cool, patient, and difficult to exhaust.");
        add("ascension.bloodline.spiritual_dryad.name", "Spiritual Dryad Bloodline");
        add("ascension.bloodline.spiritual_dryad.desc", "A lineage of ancient woodland spirits whose vital essence nourishes life and resonates with spiritual flora.");
        add("ascension.bloodline.verdant_flame_spirit.name", "Verdant Flame Spirit Bloodline");
        add("ascension.bloodline.verdant_flame_spirit.desc", "A rare lineage carrying the nature of a living green flame that feeds upon spiritual herbs. Its fire burns cleanly and is highly prized by refiners.");
        add("ascension.bloodline.sun_crowned_phoenix.name", "Sun-Crowned Phoenix Bloodline");
        add("ascension.bloodline.sun_crowned_phoenix.desc", "A phoenix lineage whose blood burns with a clear solar flame. Wounds close beneath its heat, exhausted qi rekindles readily, and each rise in purity strengthens the faint cycle of death and renewal hidden within the blood.");
        add("ascension.bloodline.void_devouring_kunpeng.name", "Void-Devouring Kunpeng Bloodline");
        add("ascension.bloodline.void_devouring_kunpeng.desc", "A lineage carrying a trace of the Kunpeng, the vast spirit beast said to cross sea and sky in a single transformation. Its blood hungers for distance itself, causing storms of wind and space with every beat.");
        add("ascension.bloodline.eternal_tribulation_ancestral_dragon.name", "Eternal Tribulation Ancestral Dragon Bloodline");
        add("ascension.bloodline.eternal_tribulation_ancestral_dragon.desc", "An impossible draconic inheritance said to descend from an ancestral dragon that tempered itself beneath heavenly tribulation before the laws of the world had fully settled. Lightning strengthened its blood, chaos fed its marrow, and every drop contains an immeasurable tyranny.");
        add("ascension.bloodline.celestial_war_tiger.name", "Celestial War Tiger Bloodline");
        add("ascension.bloodline.celestial_war_tiger.desc", "A tiger lineage descended from beasts that prowled ancient celestial battlefields, bringing ruin to all in their way.");
        add("ascension.bloodline.formless_river_dragon.name", "Formless River Dragon Bloodline");
        add("ascension.bloodline.formless_river_dragon.desc", "A river-dragon lineage whose blood refuses a fixed shape.");
        add("ascension.bloodline.dreamless_sovereign_turtle.name", "Dreamless Sovereign Turtle Bloodline");
        add("ascension.bloodline.dreamless_sovereign_turtle.desc", "An ancient sovereign-turtle lineage whose spirit rests in absolute silence.");
        add("ascension.bloodline.wilderness_stalker_dragon_turtle.name", "Wilderness Stalker Dragon Turtle Bloodline");
        add("ascension.bloodline.wilderness_stalker_dragon_turtle.desc", "A divine dragon-turtle lineage born in untamed continents beyond known lands. Its presence sinks into earth and ancient growth, masking immense strength beneath patience, erupting the moment it strikes.");
        add("ascension.bloodline.stargazing_virtuous_roc.name", "Stargazing Virtuous Roc Bloodline");
        add("ascension.bloodline.stargazing_virtuous_roc.desc", "A mythical roc lineage said to navigate by the sovereign stars rather than the horizon. Auspicious winds gather beneath its wings, causing swirls in fate with each beat.");
        add("ascension.bloodline.eighteen_winged_three_legged_glass_crow.name", "Eighteen-Winged Three-Legged Glass Crow Bloodline");
        add("ascension.bloodline.eighteen_winged_three_legged_glass_crow.desc", "An impossible solar-crow lineage bearing eighteen crystalline wings and three radiant legs. Its transparent blood refracts heavenly fire into searing light, as though a fragment of the true sun had learned to fly.");
        add("ascension.bloodline.virtuous_freedom_grand_immortal.name", "Virtuous Freedom Grand Immortal Bloodline");
        add("ascension.bloodline.virtuous_freedom_grand_immortal.desc", "A transcendent immortal lineage said to have cast off every worldly shackle without abandoning virtue.");


        //Techniques
        add("ascension.technique.eagle_claw_palm_technique.name", "Eagle Claw Palm Technique");
        add("ascension.technique.eagle_claw_palm_technique.desc", "A body art modeled on the hooked talons of mountain eagles, conditioning grip, forearms, and striking lines for sudden tearing palms.");
        add("ascension.technique.grasping_sand_technique.name", "Grasping Sand Technique");
        add("ascension.technique.grasping_sand_technique.desc", "An ordinary palm art built around rooted footing and crushing hand control, training the practitioner to seize what would normally slip through the fingers.");
        add("ascension.technique.iron_fist_tempering_manual.name", "Iron Fist Tempering Manual");
        add("ascension.technique.iron_fist_tempering_manual.desc", "A rough body-tempering manual that hardens knuckles, wrists, and forearms through repeated circulation and impact until the hands strike with the weight of iron.");
        add("ascension.technique.lightness_technique.name", "Lightness Technique");
        add("ascension.technique.lightness_technique.desc", "A common body art of weight transfer and explosive footwork, allowing short bursts of speed and daring leaps.");
        add("ascension.technique.martial_transcendence_vol_1.name", "Martial Transcendence, Volume I");
        add("ascension.technique.martial_transcendence_vol_1.desc", "The first volume of a progressive body scripture, stripping weakness from the mortal frame and establishing the foundation required for transcendence. Later volumes replace this one.");
        add("ascension.technique.nine_paths_of_truth.name", "Nine Paths of Truth");
        add("ascension.technique.nine_paths_of_truth.desc", "An eccentric essence scripture that pursues truth through nine stages of Qi Gathering, refining and widening its practitioner's cultivation pathways before advancing to the 27 stages of Foundation Building.");
        add("ascension.technique.shadowless_art.name", "Shadowless Art");
        add("ascension.technique.shadowless_art.desc", "A qigong essence art that threads qi through each step until motion seems to outrun its own shadow.");
        add("ascension.technique.sword_draw_manual.name", "Sword Draw Manual");
        add("ascension.technique.sword_draw_manual.desc", "A plain sword manual devoted to the instant between stillness and steel, cultivating the sword through a single decisive draw.");
        add("ascension.technique.twin_sword_manual.name", "Twin Sword Manual");
        add("ascension.technique.twin_sword_manual.desc", "A sword art that divides the practitioner's attention between two blades, refining coordinated control through disciplined practice.");
        add("ascension.technique.burning_bones_technique.name", "Burning Bones Technique");
        add("ascension.technique.burning_bones_technique.desc", "A profound body technique that kindles fire within the marrow and uses the heat to temper bone from the inside out.");
        add("ascension.technique.martial_transcendence_vol_2.name", "Martial Transcendence, Volume II");
        add("ascension.technique.martial_transcendence_vol_2.desc", "The second volume reforges bone, blood and tendon as one body.");
        add("ascension.technique.rigid_stance_summation_technique.name", "Rigid Stance Summation Technique");
        add("ascension.technique.rigid_stance_summation_technique.desc", "A profound defensive body art that collects dozens of bracing principles into one immovable stance, turning endurance and structure into a shield.");
        add("ascension.technique.martial_transcendence_vol_3.name", "Martial Transcendence, Volume III");
        add("ascension.technique.martial_transcendence_vol_3.desc", "The third volume makes flesh, bone, breath and will a single heaven-defying weapon.");
        add("ascension.technique.evolution.requirements", "You have not met the requirements to evolve this technique.");
        add("ascension.technique.evolution.missing_previous", "You must learn the preceding technique before evolving it.");
        add("ascension.technique.martial_transcendence_vol_4.desc", "The fourth volume tempers an undying martial vessel, capable of breaking the world with sheer physical force.");
        add("ascension.technique.martial_transcendence_vol_4.name", "Martial Transcendence, Volume IV");
        add("ascension.technique.mount_hua_sword_manual.name", "Plum Blossom Sword Manual");
        add("ascension.technique.mount_hua_sword_manual.desc", "A sword manual of Mount Hua that binds breath and sword as one, its gentle, falling-petal forms hiding a killing edge just a heartbeat behind");
        add("ascension.technique.sustained_spirit_art.name", "Sustained Spirit Art");
        add("ascension.technique.sustained_spirit_art.desc", "An ordinary soul art that draws cold spiritual energy inward to preserve nourishment, restore endurance and steady the body through inner stillness.");
        add("ascension.technique.qi_coatings_leftovers.name", "Qi Coatings Leftovers");
        add("ascension.technique.qi_coatings_leftovers.desc", "Leftover and extra skills and coatings with no home yet, kept here until we decide what to do with them.");
        add("ascension.technique.qi_coatings_dev.name", "Qi Coatings Dev");
        add("ascension.technique.qi_coatings_dev.desc", "A test art granting Qi Coating, External Qi Coating and every qi layer. Pair it with the Qi Coatings Dev Bloodline to unlock every element.");
        add("ascension.technique.imperial_seven_stances.name", "Seven Stance Imperial Army Art");
        add("ascension.technique.imperial_seven_stances.desc", "Seven practical sword stances drilled into the mortal armies of the Yonmeng Empire; modest alone, dependable in formation.");
        add("ascension.technique.celestial_constellation_circulation.name", "Celestial Constellation Circulation");
        add("ascension.technique.celestial_constellation_circulation.desc", "A soul inheritance that maps the night sky within the spirit and expresses its constellations through celestial archery");
        add("ascension.technique.guardian_dharma_manual.name", "Guardian Dharma Manual");
        add("ascension.technique.guardian_dharma_manual.desc", "A guardian manual that orders soul, life, and fist into endurance and a projected Dharma");
        add("ascension.technique.reapers_calling.name", "Reaper's Calling");
        add("ascension.technique.reapers_calling.desc", "Walk beside death, understand the burdens of the fallen, and guide each departing soul toward the turning river of samsara");
        add("ascension.technique.locust_bleeding_manual.name", "Locust Bleeding Manual");
        add("ascension.technique.locust_bleeding_manual.desc", "A cruel essence manual that nests blood-feeding locust qi inside a victim and lets the weakening swarm seek nearby flesh.");
        add("ascension.technique.nine_revolutions_slaughter_wheel.name", "Nine Revolutions Slaughter Wheel Technique");
        add("ascension.technique.nine_revolutions_slaughter_wheel.desc", "Carve nine interlocking revolutions into the essence sea, condensing a slaughter wheel that grows with each cycle.");
        add("ascension.technique.slaughter_wheel_battle_manual.name", "Slaughter Wheel Battle Manual");
        add("ascension.technique.slaughter_wheel_battle_manual.desc", "A combat scripture that teaches applications of the Slaughter Wheel.");
        add("ascension.technique.sanguine_abyss_technique.name", "Sanguine Abyss Technique");
        add("ascension.technique.sanguine_abyss_technique.desc", "A forbidden scripture that trades the cultivator's own blood and vitality for a swifter, crueler path through Essence, Blood, and Dark.");

        add("ascension.technique.mountain_root_bone_scripture.name", "Mountain-Root Bone Scripture");
        add("ascension.technique.mountain_root_bone_scripture.desc", "A body scripture that tempers bones through endurance and stable footing.");
        add("ascension.technique.emberblood_dragon_sutra.name", "Emberblood Dragon Sutra");
        add("ascension.technique.emberblood_dragon_sutra.desc", "A body-tempering sutra that burns away weakness through circulation of heated blood.");
        add("ascension.technique.ninefold_thunder_meridian_scripture.name", "Ninefold Thunder Meridian Scripture");
        add("ascension.technique.ninefold_thunder_meridian_scripture.desc", "Nine successive meridian cycles refine lightning qi into a fierce essence foundation.");
        add("ascension.technique.groveheart_endless_spring_art.name", "Groveheart Endless Spring Art");
        add("ascension.technique.groveheart_endless_spring_art.desc", "A wood-elemental essence art that prizes growth and resilience.");
        add("ascension.technique.stillwinter_mirror_visualization.name", "Stillwinter Mirror Visualization");
        add("ascension.technique.stillwinter_mirror_visualization.desc", "An esoteric soul scripture that mirrors a frozen lake within the mind. Spiritual stillness becomes a mirror, and every blow it intercepts sharpens the reflection.");
        add("ascension.technique.inner_cosmos_visualization_scripture.name", "Inner Cosmos Visualization Scripture");
        add("ascension.technique.inner_cosmos_visualization_scripture.desc", "Visualise stars without end and temper the soul through the vastness of the heavens.");
        add("ascension.technique.piercing_dawn_spear_manual.name", "Piercing Dawn Spear Manual");
        add("ascension.technique.piercing_dawn_spear_manual.desc", "A spear school built around reach, thrusts and seizing an opening before it closes.");
        add("ascension.technique.windstring_hunting_canon.name", "Windstring Hunting Canon");
        add("ascension.technique.windstring_hunting_canon.desc", "A bow manual that teaches controlled breathing, swift volleys and the end of distant prey.");
        add("ascension.technique.mountain_splitting_axe_art.name", "Mountain-Splitting Axe Art");
        add("ascension.technique.mountain_splitting_axe_art.desc", "A heavy weapon tradition that cuts the earth with deliberate swings.");
        add("ascension.technique.crescent_severance_blade_canon.name", "Crescent Severance Blade Canon");
        add("ascension.technique.crescent_severance_blade_canon.desc", "A blade canon that joins long sweeping moves into a single decisive crescent strike.");
        add("ascension.technique.cinderveil_flame_battle_art.name", "Cinderveil Flame Battle Art");
        add("ascension.technique.cinderveil_flame_battle_art.desc", "A fire manual that overwhelms opponents with ignition, combustion and blazing qi.");
        add("ascension.technique.moonlit_current_combat_scripture.name", "Moonlit Current Combat Scripture");
        add("ascension.technique.moonlit_current_combat_scripture.desc", "A fluid combat style whose steps and waves change course before an opponents very eyes.");

        add("ascension.technique.boundless_qi_scripture.name", "Boundless Qi Scripture");
        add("ascension.technique.boundless_qi_scripture.desc", "A Qingming Sword Sect breathing technique with no limit and no ceiling. Condense the same breath ten thousand times and the qi within grows without end.");
        add("ascension.technique.storm_gods_dance.name", "Storm God's Dance");
        add("ascension.technique.storm_gods_dance.desc", "Temper the body through swift movement, walking the paths of wind and lightning. Trade resilience for speed, evasion and power.");



        //Technique Items
        add("ascension.technique.page_number", "Page %s");
        add("ascension.technique.technique_page", "Technique Page");
        add("item.ascension.technique_binder", "Technique Binder");
        add("item.ascension.technique_page.named", "%s: %s");
        add("ascension.binder.empty", "Empty. Hold it in your off hand and use a technique page.");
        add("ascension.binder.technique", "Technique: %s");
        add("ascension.binder.progress", "Pages: %s / %s");
        add("ascension.page.invalid", "This page does not belong to a lost technique");
        add("ascension.page.mismatch", "This page is from a different technique than the binder");
        add("ascension.page.duplicate", "The binder already has this page");
        add("ascension.page.added", "%s added (%s/%s)");
        add("ascension.page.complete", "%s manual complete");



        //Pages
        add("ascension.technique.cinderveil_flame_battle_art.page.0", "Page One: Kindling the Cinder");
        add("ascension.technique.cinderveil_flame_battle_art.page.1", "Page Two: Veil of Ash");
        add("ascension.technique.cinderveil_flame_battle_art.page.2", "Page Three: The Burning Touch");
        add("ascension.technique.cinderveil_flame_battle_art.page.3", "Page Four: Cinderburst");



        //Skills
        add("ascension.skill.divine_sense.name", "Divine Sense");
        add("ascension.skill.divine_sense.desc", "Release a pulse of spiritual perception that reveals nearby beings and items through obstacles.");

        add("ascension.skill.skyward_blink.name", "Skyward Blink");
        add("ascension.skill.skyward_blink.desc", "Hold to rise high into the air and hover there. A white wave marks the top, then a light falls slowly ahead of you and you blink to where it lands, again and again, always at the same height and always the way you face. Realm and mastery raise you higher, lengthen each blink and give you more of them. Release to let go.");
        add("ascension.skill.bloodfeast_banquet.name", "Bloodfeast Banquet");
        add("ascension.skill.bloodfeast_banquet.desc", "Hold to drain the life of everything around you and feed it into your cultivation. The red field marks how far your hunger reaches.");
        add("ascension.skill.foxfire_manipulation.name", "Foxfire Manipulation");
        add("ascension.skill.foxfire_manipulation.desc", "Summon foxfire orbs that circle you and burn nearby enemies.");
        add("ascension.skill.indestructible_vajra.name", "Indestructible Vajra");
        add("ascension.skill.indestructible_vajra.desc", "Wrap yourself in a golden bell that absorbs all damage, then shatters and returns it as a shockwave.");
        add("ascension.skill.sword_slash.name", "Heaven and Earth Slash");
        add("ascension.skill.sword_slash.desc", "Cut the air with your sword and send an upright crescent of sword qi flying the way you look, up or down as well as forward. It tears a deep crevasse through everything it meets. Realm and mastery lengthen the cut, widen and deepen the crevasse, and make it hit harder.");

        add("ascension.skill.tremor_sense.name", "Tremor Sense");
        add("ascension.skill.tremor_sense.desc", "Send a tremor through the earth to feel the ores and herbs buried around you. Mastery widens the reach, lengthens the sense, and attunes it to rarer finds.");



        add("ascension.skill.boundless_cultivation.name", "Boundless Cultivation");
        add("ascension.skill.boundless_cultivation.desc", "A breathing skill with no upper limit nor does it have a ceiling.");

        add("ascension.skill.eagle_claw_rending_palm.name", "Eagle-Claw Rending Palm");
        add("ascension.skill.eagle_claw_rending_palm.desc", "Hook the hand like a talon and drive a short tearing palm through the opponent's guard.");
        add("ascension.skill.hooked_talon_grip.name", "Hooked Talon Grip");
        add("ascension.skill.hooked_talon_grip.desc", "Conditioned fingers and wrists lend greater force to empty-hand and fist-weapon strikes.");
        add("ascension.skill.grasping_sand_palm.name", "Grasping Sand Palm");
        add("ascension.skill.grasping_sand_palm.desc", "Drive a compact palm through the space ahead, catching several nearby opponents in the same crushing motion.");
        add("ascension.skill.rooted_grip.name", "Rooted Grip");
        add("ascension.skill.rooted_grip.desc", "A low, settled stance makes the body harder to shift and slightly softens incoming blows.");
        add("ascension.skill.iron_fist_tempering.name", "Iron Fist Tempering");
        add("ascension.skill.iron_fist_tempering.desc", "Circulate body qi through hand, wrist, and forearm, tempering the striking frame through repeated pressure.");
        add("ascension.skill.tempered_knuckles.name", "Tempered Knuckles");
        add("ascension.skill.tempered_knuckles.desc", "Hardened hands transfer more force through unarmed and fist-weapon attacks.");
        add("ascension.skill.iron_breaking_fist.name", "Iron-Breaking Fist");
        add("ascension.skill.iron_breaking_fist.desc", "Commit the tempered arm to a heavy forward punch capable of knocking an opponent off balance.");
        add("ascension.skill.featherstep.name", "Featherstep");
        add("ascension.skill.featherstep.desc", "Shift the body's weight in an instant and skim rapidly across the ground.");
        add("ascension.skill.cloud_leaping_step.name", "Cloud-Leaping Step");
        add("ascension.skill.cloud_leaping_step.desc", "Carry the principles of lightness into the air, bursting along the direction of your gaze.");
        add("ascension.skill.skimming_stride.name", "Skimming Stride");
        add("ascension.skill.skimming_stride.desc", "Habitual lightness training makes every ordinary movement quicker and less burdened.");
        add("ascension.skill.martial_transcendence_vol_1_circulation.name", "First Transcendence Circulation");
        add("ascension.skill.martial_transcendence_vol_1_circulation.desc", "Run body qi through the major muscle groups to refine the mortal frame without wasting motion.");
        add("ascension.skill.refined_mortal_frame.name", "Refined Mortal Frame");
        add("ascension.skill.refined_mortal_frame.desc", "The first stage of transcendence leaves flesh and musculature denser, stronger, and harder to exhaust.");
        add("ascension.skill.transcendent_impact.name", "Transcendent Impact");
        add("ascension.skill.transcendent_impact.desc", "Release the force gathered through the refined frame in one short, direct body strike.");
        add("ascension.skill.nine_paths_circulation.name", "Nine Paths Circulation");
        add("ascension.skill.nine_paths_circulation.desc", "Guide essence through repeated internal routes, polishing the same foundation from a different angle with every cycle.");
        add("ascension.skill.truth_seeking_channels.name", "Truth-Seeking Channels");
        add("ascension.skill.truth_seeking_channels.desc", "Repeated refinement steadies the essence channels, strengthening both spiritual clarity and bodily endurance.");
        add("ascension.skill.shadowless_step.name", "Shadowless Step");
        add("ascension.skill.shadowless_step.desc", "Push essence through the legs in a single pulse and cross the ground before the trailing shadow seems to catch up.");
        add("ascension.skill.unseen_circulation.name", "Unseen Circulation");
        add("ascension.skill.unseen_circulation.desc", "A quiet, economical circulation keeps the body light and the spirit alert even outside deliberate movement.");
        add("ascension.skill.sword_draw_meditation.name", "Sheathed Sword Meditation");
        add("ascension.skill.sword_draw_meditation.desc", "Cultivate the sword while it remains sheathed, binding breath and intent to the moment before the draw.");
        add("ascension.skill.one_breath_draw.name", "One-Breath Draw");
        add("ascension.skill.one_breath_draw.desc", "Release sword, breath, and forward momentum in one clean cut before returning to stillness.");
        add("ascension.skill.sheathed_edge.name", "Sheathed Edge");
        add("ascension.skill.sheathed_edge.desc", "Long practice at the draw sharpens ordinary sword attacks with a small but constant edge.");
        add("ascension.skill.burning_bone_tempering.name", "Burning Bone Tempering");
        add("ascension.skill.burning_bone_tempering.desc", "Draw fire through the marrow and let its heat temper the skeleton while body cultivation advances.");
        add("ascension.skill.cinder_bones.name", "Cinder Bones");
        add("ascension.skill.cinder_bones.desc", "Fire-tempered bones endure impact with greater stubbornness and resist being staggered.");
        add("ascension.skill.marrow_flame_fist.name", "Marrow-Flame Fist");
        add("ascension.skill.marrow_flame_fist.desc", "Drive heat from the marrow into a close-range strike that scorches the target from the point of impact.");
        add("ascension.skill.martial_transcendence_vol_2_circulation.name", "Second Transcendence Circulation");
        add("ascension.skill.martial_transcendence_vol_2_circulation.desc", "Force body qi through bone and tendon in a harsher circuit, reforging the frame established by the first volume.");
        add("ascension.skill.reforged_mortal_frame.name", "Reforged Mortal Frame");
        add("ascension.skill.reforged_mortal_frame.desc", "The second stage of transcendence binds strength, endurance, and speed into a sturdier whole.");
        add("ascension.skill.bone_resonance_strike.name", "Bone-Resonance Strike");
        add("ascension.skill.bone_resonance_strike.desc", "Set the skeleton ringing with gathered body qi and discharge that resonance through a compact blow.");
        add("ascension.skill.rigid_stance_breathing.name", "Rigid Stance Breathing");
        add("ascension.skill.rigid_stance_breathing.desc", "Root the feet, slow the breath, and cultivate while holding the body's structure against imagined pressure.");
        add("ascension.skill.summated_guard.name", "Summated Guard");
        add("ascension.skill.summated_guard.desc", "Layered stance principles reduce incoming force and make the body increasingly difficult to stagger.");
        add("ascension.skill.mountain_receives_strike.name", "Mountain Receives the Strike");
        add("ascension.skill.mountain_receives_strike.desc", "Brace every joint into one structure and raise a short-lived guard whose durability follows your Vitality.");
        add("ascension.skill.martial_transcendence_vol_3_circulation.name", "Third Transcendence Circulation");
        add("ascension.skill.martial_transcendence_vol_3_circulation.desc", "Circulate body qi through the entire frame as one system, refining flesh and spirit toward a genuinely transcendent body.");
        add("ascension.skill.body_beyond_mortal_limits.name", "Body Beyond Mortal Limits");
        add("ascension.skill.body_beyond_mortal_limits.desc", "A transcendent frame multiplies the body's core qualities while hardening it against damage and stagger.");
        add("ascension.skill.transcendent_body_shockwave.name", "Transcendent Body Shockwave");
        add("ascension.skill.transcendent_body_shockwave.desc", "Stamp and release the body's gathered force outward, battering every nearby opponent with a physical shockwave.");
        add("ascension.skill.heaven_breaking_fist.name", "Heaven-Breaking Fist");
        add("ascension.skill.heaven_breaking_fist.desc", "Hold the whole body behind one fist, charge its force, and release a blow whose power rises with the gathered moment.");
        add("ascension.skill.world_shaking_shockwave.desc", "Release a wide pulse of bodily force, damaging and staggering nearby opponents.");
        add("ascension.skill.world_shaking_shockwave.name", "World-Shaking Shockwave");
        add("ascension.skill.world_shattering_fist.desc", "Gather the force of the martial vessel into a single charged strike, battering the target.");
        add("ascension.skill.world_shattering_fist.name", "World-Shattering Fist");
        add("ascension.skill.undying_martial_vessel.desc", "A tempered frame strengthens body and spirit, softens incoming blows and resists stagger.");
        add("ascension.skill.undying_martial_vessel.name", "Undying Martial Vessel");
        add("ascension.skill.martial_transcendence_vol_4_circulation.desc", "Temper the entire martial vessel in a single, unbroken circulation, converting bodily exertion into cultivation more efficiently.");
        add("ascension.skill.martial_transcendence_vol_4_circulation.name", "Fourth Transcendence Circulation");
        add("ascension.skill.plum_blossom_breathing.name", "Plum Blossom Breathing");
        add("ascension.skill.plum_blossom_breathing.desc", "The first breathing method taught at Mount Hua, circulating qi until it flows naturally into the sword, letting sword and essence grow together as one");
        add("ascension.skill.stillfrost_breathing.name", "Stillfrost Breathing");
        add("ascension.skill.stillfrost_breathing.desc", "Breathe slowly and draw frost into the soul, cultivating inner stillness while refining Soul through Ice");
        add("ascension.skill.dual_wield_modifier.name", "Dual Wielding");
        add("ascension.skill.dual_wield_modifier.desc", "Dual wield your goofy Fists or Blades (more to come)");
        add("ascension.skill.sustained_spirit.name", "Sustained Spirit");
        add("ascension.skill.sustained_spirit.desc", "Cold spiritual stillness suppresses wasteful movement, reducing exhaustion and stamina spent through travel");
        add("ascension.skill.stillheart_recovery.name", "Stillheart Recovery");
        add("ascension.skill.stillheart_recovery.desc", "Gather cold soul force before release to restore stamina, ease exhaustion and briefly reduce movement and combat costs.");
        add("ascension.skill.frostbound_stillness.name", "Frostbound Stillness");
        add("ascension.skill.frostbound_stillness.desc", "Gather winter stillness, then release a wave of frost to manifest a spiritual mirror.");
        add("ascension.skill.imperial_first_stance.name", "First Stance: Measured Draw");
        add("ascension.skill.imperial_first_stance.desc", "A disciplined opening cut taught to every recruit; quick, cheap, and deliberately unremarkable.");
        add("ascension.skill.imperial_second_stance.name", "Second Stance: Guarded Advance");
        add("ascension.skill.imperial_second_stance.desc", "Advance behind the blade before releasing a short, cautious cut.");
        add("ascension.skill.imperial_third_stance.name", "Third Stance: Banner Sweep");
        add("ascension.skill.imperial_third_stance.desc", "A broad waist-high sweep intended to clear space around a marching standard.");
        add("ascension.skill.imperial_fourth_stance.name", "Fourth Stance: Spearhead Thrust");
        add("ascension.skill.imperial_fourth_stance.desc", "Compress the sword line into a narrow thrust patterned after an infantry spearhead.");
        add("ascension.skill.imperial_fifth_stance.name", "Fifth Stance: Formation Guard");
        add("ascension.skill.imperial_fifth_stance.desc", "Brace for a moment and form a thin defensive screen barely strong enough to blunt a clean hit.");
        add("ascension.skill.imperial_sixth_stance.name", "Sixth Stance: Encircling Cut");
        add("ascension.skill.imperial_sixth_stance.desc", "Turn through a compact circular cut designed for enemies pressing from several sides.");
        add("ascension.skill.imperial_seventh_stance.name", "Seventh Stance: Imperial Execution");
        add("ascension.skill.imperial_seventh_stance.desc", "Commit to the art's strongest finishing thrust, formidable only by ordinary mortal standards.");
        add("ascension.skill.bleeding_locust_swarm.name", "Bleeding Locust Swarm");
        add("ascension.skill.bleeding_locust_swarm.desc", "Seed a victim with short-lived locust qi that deals light damage and rarely leaps to nearby creatures.");
        add("ascension.skill.celestial_constellation_circulation.name", "Draco's Coiling Star Circulation");
        add("ascension.skill.celestial_constellation_circulation.desc", "Circulate Soul through Star and Bow, drawing seven points of the inner night sky into a single spiritual map");
        add("ascension.skill.orions_celestial_draw.name", "Orion's Celestial Draw");
        add("ascension.skill.orions_celestial_draw.desc", "Strengthen ranged projectiles with Agility and Spirit, guiding them toward targets marked by Hound-Star Pursuit");
        add("ascension.skill.hound_star_pursuit.name", "Canis Major: Hound-Star Pursuit");
        add("ascension.skill.hound_star_pursuit.desc", "Fix a Hound-Star mark upon a quarry; repeated marks make evasive movement increasingly demanding");
        add("ascension.skill.aquila_crossing.name", "Aquila Crossing");
        add("ascension.skill.aquila_crossing.desc", "Hold to ascend briefly and cross the heavens in successive astral steps toward your gaze");
        add("ascension.skill.scorpius_star_nail_formation.name", "Scorpius Star-Nail Formation");
        add("ascension.skill.scorpius_star_nail_formation.desc", "Plant three stellar anchors around a chosen point.");
        add("ascension.skill.sagittarius_heaven_piercing_arc.name", "Sagittarius Heaven-Piercing Arc");
        add("ascension.skill.sagittarius_heaven_piercing_arc.desc", "Condense a homing spectral arrow who grows with charge.");
        add("ascension.skill.sevenfold_celestial_hunt.name", "Ursa Major: Sevenfold Celestial Hunt");
        add("ascension.skill.sevenfold_celestial_hunt.desc", "Project Ursa Major into the battlefield, creating a seven-node domain.");
        add("ascension.skill.fourfold_dharma_circulation.name", "Fourfold Dharma Circulation");
        add("ascension.skill.fourfold_dharma_circulation.desc", "Cycle Soul, Life, Order, and Fist through one disciplined circuit, strengthening the foundation of the guardian path");
        add("ascension.skill.ordered_vajra_body.name", "Ordered Vajra Body");
        add("ascension.skill.ordered_vajra_body.desc", "Forge body and spirit into a disciplined Vajra, increasing Vitality, Spirit, and Strength");
        add("ascension.skill.golden_bell_of_living_law.name", "Golden Bell of Living Law");
        add("ascension.skill.golden_bell_of_living_law.desc", "Manifest a durable Golden Bell that absorbs incoming damage.");
        add("ascension.skill.guardian_dharma_idol.name", "Guardian Dharma Idol");
        add("ascension.skill.guardian_dharma_idol.desc", "Manifest a guardian Dharma that follows you, intercepts incoming damage, and retaliates against attackers until its stability is exhausted.");
        add("ascension.skill.samsaras_witness.name", "Samsara's Witness");
        add("ascension.skill.samsaras_witness.desc", "The burdens witnessed along the six roads settle into an clarity of soul and body");
        add("ascension.skill.soul_reaping.name", "Soul Reaping");
        add("ascension.skill.soul_reaping.desc", "Each life extinguished and absorbed tempers the practiser's Soul, giving them glimpses into the Death Dao itself.");
        add("ascension.skill.soul_absorption_manual.name", "Soul Absorption Manual");
        add("ascension.skill.soul_absorption_manual.desc", "Manual that Guides Reapers along their Path, Reaping souls and Gaining insight into Death.");
        add("ascension.skill.reapers_veil.name", "Reaper's Veil");
        add("ascension.skill.reapers_veil.desc", "Those you reap never knew what was coming; your name is concealed from the world.");
        add("ascension.skill.nine_revolutions_circulation.name", "Nine Revolutions Circulation");
        add("ascension.skill.nine_revolutions_circulation.desc", "Circulates essence through nine meridian routes, grinding into fuel for the forming Slaughter Wheel.");
        add("ascension.skill.unending_revolution.name", "Unending Revolution");
        add("ascension.skill.unending_revolution.desc", "The internal wheel never truly stills.");
        add("ascension.skill.slaughter_wheel_manifestation.name", "Slaughter Wheel Manifestation");
        add("ascension.skill.slaughter_wheel_manifestation.desc", "Launches a spinning essence wheel that bores through multiple enemies.");
        add("ascension.skill.revolving_butchers_guard.name", "Revolving Butcher's Guard");
        add("ascension.skill.revolving_butchers_guard.desc", "Manifests a rotating wheel around the cultivator that protects the cultivator.");
        add("ascension.skill.ninefold_carnage_circuit.name", "Ninefold Carnage Circuit");
        add("ascension.skill.ninefold_carnage_circuit.desc", "Pins a revolving slaughter circuit to the ground, grinding any enemies caught within it.");
        add("ascension.skill.heaven_grinding_slaughter_wheel.name", "Heaven-Grinding Slaughter Wheel");
        add("ascension.skill.heaven_grinding_slaughter_wheel.desc", "Charge the completed wheel and release it through the surrounding space, crushing nearby enemies beneath your revolutions.");
        add("ascension.skill.sanguine_circulation.name", "Sanguine Circulation");
        add("ascension.skill.sanguine_circulation.desc", "Open the veins and let cultivation drink directly from the blood, converting vitality into swift, unstable progress for as long as the wound is held open.");
        add("ascension.skill.malefic_sense.name", "Malefic Sense");
        add("ascension.skill.malefic_sense.desc", "Cast a hungry, crimson-black awareness outward, hunting the heartbeat and fear of every living thing within reach.");
        add("ascension.skill.blood_thirst.name", "Blood Thirst");
        add("ascension.skill.blood_thirst.desc", "Killing and wounding feed a rising thirst, each fresh spill of blood lending the cultivator a fleeting, compounding savagery.");
        add("ascension.skill.blood_frenzy.name", "Blood Frenzy");
        add("ascension.skill.blood_frenzy.desc", "W.I.P");
        add("ascension.skill.abyssal_culling.name", "Abyssal Culling");
        add("ascension.skill.abyssal_culling.desc", "Charge the abyss behind a single blade and release it as one culling stroke, paid for in the cultivator's own held-back blood.");
        add("ascension.skill.sword_control.name", "Sword Control");
        add("ascension.skill.sword_control.desc", "Hold to guide your sword through the air, striking foes as it flies. Release to recall it.");
        add("ascension.skill.sword_control.requires_sword", "Hold a sword to use Sword Control");
        add("ascension.skill.sword_control.returning", "Your sword is still returning");
        add("ascension.skill.twin_sword_control.name", "Twin Sword Control");
        add("ascension.skill.twin_sword_control.desc", "Hold to guide a sword from each hand in parallel. Release to recall both.");
        add("ascension.skill.twin_sword_control.requires_swords", "Hold a controllable sword in each hand to use Twin Sword Control");
        add("ascension.skill.sword_flight.name", "Sword Flight");
        add("ascension.skill.sword_flight.desc", "Bind spirit to steel and ride the blade itself through the sky, steering with nothing but where the eyes fall.");
        add("ascension.skill.spherical_devastation.name", "Spherical Devastation");
        add("ascension.skill.spherical_devastation.desc", "Unleash a rotating sphere of annihilating force, scouring everything caught within it and shaking the ground for all who stand nearby.");
        add("ascension.skill.void_pocket.name", "Void Pocket");
        add("ascension.skill.void_pocket.desc", "Unravel the space before you and reach into the void to carve out a space to store your personal valuables.");
        add("ascension.skill.verdant_physiology.name", "Verdant Physiology");
        add("ascension.skill.verdant_physiology.desc", "Increases maximum health by 20%, health regeneration by 25%, Qi regeneration by 20%, and beneficial pill effectiveness and duration by 15% and 25%, respectively.");
        add("ascension.skill.natures_communion.name", "Nature's Communion");
        add("ascension.skill.natures_communion.desc", "Channel Qi into nearby growing plants to accelerate their natural growth.");
        add("ascension.skill.speed_is_everything.name", "Speed is Everything");
        add("ascension.skill.speed_is_everything.desc", "Accumulate tempering by moving on foot or in flight. Greater speed yields more tempering, which is converted into cultivation across your eligible Body, Wind and Lightning paths.");
        add("ascension.skill.speed_is_everything_damage.name", "Speed is Everything: Momentum");
        add("ascension.skill.speed_is_everything_damage.desc", "Move and fly faster, and deal up to 25% more damage based on your measured movement speed.");
        add("ascension.skill.storms_blessing.name", "Storm's Blessing");
        add("ascension.skill.storms_blessing.desc", "Gain a chance to evade attacks, especially projectiles, at the cost of maximum health and armour.");
        add("ascension.skill.storm_overdrive.name", "Overdrive");
        add("ascension.skill.storm_overdrive.desc", "Toggle a heightened state that increases movement, flight and attack speed and damage.");


        // Dao Foundations: one dao foundation path per base path, its tiers scale what each major realm gave.
        add("ascension.dao_foundation.tier.weak", "Weak");
        add("ascension.dao_foundation.tier.flawed", "Flawed");
        add("ascension.dao_foundation.tier.normal", "Normal");
        add("ascension.dao_foundation.tier.strong", "Strong");
        add("ascension.dao_foundation.tier.peerless", "Peerless");
        add("ascension.path.dao_foundation.body.name", "Body Dao Foundation");
        add("ascension.path.dao_foundation.body.desc", "The Dao Foundation laid under each realm of the body. The firmer it is built before moving on, the more that realm gives.");
        add("ascension.path.dao_foundation.essence.name", "Essence Dao Foundation");
        add("ascension.path.dao_foundation.essence.desc", "The Dao Foundation laid under each realm of essence. The firmer it is built before moving on, the more that realm gives.");
        add("ascension.path.dao_foundation.soul.name", "Soul Dao Foundation");
        add("ascension.path.dao_foundation.soul.desc", "The Dao Foundation laid under each realm of the soul. The firmer it is built before moving on, the more that realm gives.");
        add("ascension.dao_foundation.blocked.realm", "A Peerless Dao Foundation can only be completed at the low stage of a realm");
        add("ascension.dao_foundation.blocked.impurities", "Medicinal impurities stop your Dao Foundation from becoming Peerless");
        add("ascension.progression.realm_stats.total_at_first_low", "%s (total at first Low)");
        add("commands.ascension.cultivation.suppressed", "%s cultivation suppressed: %s");
        add("commands.ascension.authority.stages", "Bonus stages (minor realms): Body %s | Essence %s | Soul %s");
        add("ascension.tooltip.progression.authority", "%s Authority");
        add("ascension.tooltip.progression.bloodline_authority", "%s Bloodline Authority");
        // Cultivation manual modes: picked on the mode wheel (Shift + skill wheel key over a manual).
        add("ascension.mode.cultivation", "Cultivation");
        add("ascension.mode.tempering", "Tempering");
        add("ascension.mode.breakthrough", "Breakthrough");
        add("ascension.mode.dao_foundation", "Dao Foundation");
        add("ascension.mode.meditation", "Meditation");
        add("ascension.mode.unknown", "Unknown Mode");
        add("gui.ascension.mode_wheel.active", "%s (On)");
        add("gui.ascension.mode_wheel.empty", "No modes");
        add("ascension.mode.breakthrough.not_ready", "Your cultivation bar must be full to break through");
        add("ascension.skill.mode.breakthrough.name", "Breakthrough");
        add("ascension.skill.mode.breakthrough.desc", "Hold to gather everything you have cultivated and break through to the next realm. Only works with a full cultivation bar.");
        add("ascension.skill.mode.dao_foundation.name", "Dao Foundation");
        add("ascension.skill.mode.dao_foundation.desc", "Press to turn Dao Foundation building on or off. While on, your cultivation builds your Dao Foundation instead of your realm.");
        add("ascension.skill.mode.meditation.name", "Meditation");
        add("ascension.skill.mode.meditation.desc", "Hold to sit in stillness. While you meditate your qi and health regenerate twice as fast, but you cannot move.");
        add("ascension.skill.mode.meditation_state.name", "Meditating");
        add("ascension.skill.mode.meditation_state.desc", "Qi and health regenerate twice as fast. You cannot move or jump.");
        add("gui.ascension.introspection.cultivation_suppression.on", "[ Toggle Dao Foundation in Manual ]");
        add("gui.ascension.introspection.cultivation_suppression.off", "[ Toggle Dao Foundation in Manual ]");
        // Qi Coating skills: the element is picked in the coating wheel (Shift + skill wheel key).
        add("ascension.skill.qi_coating.name", "Qi Coating");
        add("ascension.skill.qi_coating.desc", "Control innate elemental qi and coat your body. Press Shift + %s to change mode.");
        add("ascension.skill.external_qi_coating.name", "External Qi Coating");
        add("ascension.skill.external_qi_coating.desc", "Control innate elemental qi and coat your weapon. Press Shift + %s to change mode.");
        add("ascension.qi_coating.element.fire.name", "Fire");
        add("ascension.qi_coating.element.earth.name", "Earth");
        add("ascension.qi_coating.element.water.name", "Water");
        add("ascension.qi_coating.element.ice.name", "Ice");
        add("ascension.qi_coating.element.metal.name", "Metal");
        add("ascension.qi_coating.element.wind.name", "Wind");
        add("ascension.qi_coating.element.lightning.name", "Lightning");
        add("ascension.qi_coating.element.space.name", "Space");
        add("ascension.qi_coating.element.pure.name", "Pure Qi");
        add("ascension.qi_coating.element.time.name", "Time");
        add("ascension.qi_coating.element.life.name", "Life");

        // Pill residue damage type
        add("death.attack.pill_residue", "%1$s discovered why pill residue isn't edible");
        add("death.attack.pill_residue.player", "%1$s discovered why pill residue isn't edible");

        // Qi damage types (data/ascension/damage_type), one per elemental path (plus pure qi)
        add("death.attack.ascension.blood_qi", "%1$s was turned into a husk by blood qi");
        add("death.attack.ascension.blood_qi.player", "%1$s was turned into a husk by %2$s's blood qi");
        add("death.attack.ascension.chaos_qi", "%1$s was unmade by chaos qi");
        add("death.attack.ascension.chaos_qi.player", "%1$s was unmade by %2$s's chaos qi");
        add("death.attack.ascension.dark_qi", "%1$s was swallowed by dark qi");
        add("death.attack.ascension.dark_qi.player", "%1$s was swallowed by %2$s's dark qi");
        add("death.attack.ascension.death_qi", "%1$s's life force was corrupted by death qi");
        add("death.attack.ascension.death_qi.player", "%1$s's life force was corrupted by %2$s's death qi");
        add("death.attack.ascension.fate_qi", "%1$s's fate was severed by fate qi");
        add("death.attack.ascension.fate_qi.player", "%1$s's fate was severed by %2$s's fate qi");
        add("death.attack.ascension.gravity_qi", "%1$s was crushed by gravity qi");
        add("death.attack.ascension.gravity_qi.player", "%1$s was crushed by %2$s's gravity qi");
        add("death.attack.ascension.illusion_qi", "%1$s got lost in their own mind to illusion qi");
        add("death.attack.ascension.illusion_qi.player", "%1$s got lost in their own mind to %2$s's illusion qi");
        add("death.attack.ascension.karma_qi", "%1$s paid their karmic debt");
        add("death.attack.ascension.karma_qi.player", "%1$s paid their karmic debt to %2$s");
        add("death.attack.ascension.life_qi", "%1$s's life force was taken as nourishment by life qi");
        add("death.attack.ascension.life_qi.player", "%1$s's life force was taken as nourishment by %2$s's life qi");
        add("death.attack.ascension.light_qi", "%1$s was purified by light qi");
        add("death.attack.ascension.light_qi.player", "%1$s was purified by %2$s's light qi");
        add("death.attack.ascension.moon_qi", "%1$s was chilled to the soul by moon qi");
        add("death.attack.ascension.moon_qi.player", "%1$s was chilled to the soul by %2$s's moon qi");
        add("death.attack.ascension.order_qi", "%1$s was judged by order qi");
        add("death.attack.ascension.order_qi.player", "%1$s was judged by %2$s's order qi");
        add("death.attack.ascension.poison_qi", "%1$s was poisoned by poison qi");
        add("death.attack.ascension.poison_qi.player", "%1$s was poisoned by %2$s's poison qi");
        add("death.attack.ascension.reincarnation_qi", "%1$s was sent to their next life");
        add("death.attack.ascension.reincarnation_qi.player", "%1$s was sent to their next life by %2$s");
        add("death.attack.ascension.sound_qi", "%1$s was shattered by sound qi");
        add("death.attack.ascension.sound_qi.player", "%1$s was shattered by %2$s's sound qi");
        add("death.attack.ascension.star_qi", "%1$s was reduced to stardust by star qi");
        add("death.attack.ascension.star_qi.player", "%1$s was reduced to stardust by %2$s's star qi");
        add("death.attack.ascension.sun_qi", "%1$s was seared to the soul by sun qi");
        add("death.attack.ascension.sun_qi.player", "%1$s was seared to the soul by %2$s's sun qi");
        add("death.attack.ascension.wood_qi", "%1$s was turned to wood by wood qi");
        add("death.attack.ascension.wood_qi.player", "%1$s was turned to wood by %2$s's wood qi");
        add("death.attack.ascension.yang_qi", "%1$s was boiled alive from the inside by yang qi");
        add("death.attack.ascension.yang_qi.player", "%1$s was boiled alive from the inside by %2$s's yang qi");
        add("death.attack.ascension.yin_qi", "%1$s was frozen into an ice sculpture by yin qi");
        add("death.attack.ascension.yin_qi.player", "%1$s was frozen into an ice sculpture by %2$s's yin qi");
        add("death.attack.ascension.pure_qi", "%1$s was overwhelmed by pure qi");
        add("death.attack.ascension.pure_qi.player", "%1$s was overwhelmed by %2$s's pure qi");
        add("death.attack.ascension.fire_qi", "%1$s was burned away by fire qi");
        add("death.attack.ascension.fire_qi.player", "%1$s was burned away by %2$s's fire qi");
        add("death.attack.ascension.earth_qi", "%1$s was crushed by earth qi");
        add("death.attack.ascension.earth_qi.player", "%1$s was crushed by %2$s's earth qi");
        add("death.attack.ascension.metal_qi", "%1$s was cut down by metal qi");
        add("death.attack.ascension.metal_qi.player", "%1$s was cut down by %2$s's metal qi");
        add("death.attack.ascension.water_qi", "%1$s was swept away by water qi");
        add("death.attack.ascension.water_qi.player", "%1$s was swept away by %2$s's water qi");
        add("death.attack.ascension.ice_qi", "%1$s was frozen solid by ice qi");
        add("death.attack.ascension.ice_qi.player", "%1$s was frozen solid by %2$s's ice qi");
        add("death.attack.ascension.lightning_qi", "%1$s was struck down by lightning qi");
        add("death.attack.ascension.lightning_qi.player", "%1$s was struck down by %2$s's lightning qi");
        add("death.attack.ascension.wind_qi", "%1$s was torn apart by wind qi");
        add("death.attack.ascension.wind_qi.player", "%1$s was torn apart by %2$s's wind qi");
        add("death.attack.ascension.spatial_qi", "%1$s was shredded by spatial qi");
        add("death.attack.ascension.spatial_qi.player", "%1$s was shredded by %2$s's spatial qi");
        add("death.attack.ascension.temporal_qi", "%1$s ran out of time to temporal qi");
        add("death.attack.ascension.temporal_qi.player", "%1$s ran out of time to %2$s's temporal qi");
        add("gui.ascension.qi_coating_wheel.empty", "No Dao unlocked");
        add("ascension.skill.qi_step.name", "Qi Steps");
        add("ascension.skill.qi_step.desc", "Use your qi to coat your feet and step on the air to explore beyond the clouds.");
        add("ascension.skill.qi_barrier.name", "Qi Barrier");
        add("ascension.skill.qi_barrier.desc", "Shape qi into a barrier to block damage using the accumulated qi.");
        // Leftover coating skills (Qi Coatings Leftovers test technique).
        add("ascension.skill.water_serpent_qi_layer.name", "Water Qi Layer: Serpent Coil");
        add("ascension.skill.water_serpent_qi_layer.desc", "Shape water qi into a qi coating imitating coiling serpents. Drains 1 qi per second; cast again to release it.");
        add("ascension.skill.ice_mantle_qi_layer.name", "Ice Qi Layer: Glacial Mantle");
        add("ascension.skill.ice_mantle_qi_layer.desc", "Control ice qi to coat yourself in a layer of ice. Drains 1 qi per second; cast again to release it.");
        add("ascension.skill.metal_golden_body_qi_layer.name", "Metal Qi Layer: Golden Body");
        add("ascension.skill.metal_golden_body_qi_layer.desc", "Control metal qi to coat yourself with golden metal, reinforcing yourself and becoming as sturdy as a bronze bell. Drains 1 qi per second; cast again to release it.");
        add("ascension.skill.space_starfield_qi_layer.name", "Space Qi Layer: Starfield");
        add("ascension.skill.space_starfield_qi_layer.desc", "Control spatial qi and weave the void between space into a protective garment. Drains 1 qi per second; cast again to release it.");
        add("ascension.skill.lightning_step_qi_layer.name", "Lightning Qi Layer: Step");
        add("ascension.skill.lightning_step_qi_layer.desc", "Control lightning qi and imbue it into your feet to become faster; hold a spear charge to flash forward in a streak of lightning (3 qi). Drains 1 qi per second; cast again to release it.");
        add("ascension.skill.lightning_limb_arcs_qi_layer.name", "Lightning Qi Layer: Crackling Limbs");
        add("ascension.skill.lightning_limb_arcs_qi_layer.desc", "Control lightning qi to imbue yourself with an electric field. Drains 1 qi per second; cast again to release it.");
        // Shelved coating, kept for later (its JSON is in src/main/resources-disabled). The Echo layer is kept for a whole-body Time coating.
        // add("ascension.skill.void_echo_qi_layer.name", "Void Qi Layer: Echo");
        // add("ascension.skill.void_echo_qi_layer.desc", "Space cannot hold your whole body in one place, leaving flickering echoes. Drains 1 qi per second; cast again to release it.");
        add("ascension.skill.inner_world.name", "Inner World");
        add("ascension.skill.inner_world.desc", "Withdraw into a private inner world, leaving your body behind. If your body is destroyed you are dragged back, badly weakened.");

        add("ascension.skill.lifeforce_perception.name", "Lifeforce Perception");
        add("ascension.skill.lifeforce_perception.desc", "Extend awareness to perceive nearby living beings, beyond ordinary sight.");
        add("ascension.skill.essence_perception.name", "Essence Perception");
        add("ascension.skill.essence_perception.desc", "Project a field of qi to reveal nearby beings and objects through obstacles.");
        add("ascension.skill.thunder_sphere.name", "Thunderfall Sphere");
        add("ascension.skill.thunder_sphere.desc", "Hurl a violet globe of compressed thunder qi that detonates on contact.");
        add("ascension.skill.cinder_sphere.name", "Cinderheart Sphere");
        add("ascension.skill.cinder_sphere.desc", "Launch a searing ember sphere of concentrated qi.");
        add("ascension.skill.tide_sphere.name", "Mooncurrent Sphere");
        add("ascension.skill.tide_sphere.desc", "Release a sphere of condensed water qi that bursts across the impact site.");
        add("ascension.skill.mountain_root_tempering.name", "Mountain-Root Tempering");
        add("ascension.skill.mountain_root_tempering.desc", "Temper the bones through rooted stance.");
        add("ascension.skill.emberblood_tempering.name", "Emberblood Tempering");
        add("ascension.skill.emberblood_tempering.desc", "Temper flesh by mixing exertion with the heat of blood.");
        add("ascension.skill.ninefold_thunder_circulation.name", "Ninefold Thunder Circulation");
        add("ascension.skill.ninefold_thunder_circulation.desc", "Cycle lightning qi through meridian loops to cultivate Essence.");
        add("ascension.skill.groveheart_circulation.name", "Groveheart Circulation");
        add("ascension.skill.groveheart_circulation.desc", "Draw the strength of wood into the essence sea and nurture growth.");
        add("ascension.skill.stillwinter_visualization.name", "Stillwinter Visualization");
        add("ascension.skill.stillwinter_visualization.desc", "Still the spirit like a mirrored winter lake, nourishing Soul through peace and quiet.");
        add("ascension.skill.inner_cosmos_visualization.name", "Inner Cosmos Visualization");
        add("ascension.skill.inner_cosmos_visualization.desc", "Visualize the boundless heavens within the soul to accumulate stellar bodies.");
        add("ascension.skill.mountain_root_foundation.name", "Mountain-Root Foundation");
        add("ascension.skill.mountain_root_foundation.desc", "Rooted bones resist injury and support a steadier physical foundation.");
        add("ascension.skill.emberblood_vigor.name", "Emberblood Vigor");
        add("ascension.skill.emberblood_vigor.desc", "Refined inner blood sharpens the body and lends strength to its blows.");
        add("ascension.skill.thunder_meridians.name", "Thunder Meridians");
        add("ascension.skill.thunder_meridians.desc", "Rapidly cycling qi heightens bodily speed and responsiveness.");
        add("ascension.skill.springwell_reserve.name", "Springwell Reserve");
        add("ascension.skill.springwell_reserve.desc", "Slow circulation reinforces the cultivator's vitality and spirit.");
        add("ascension.skill.winter_mirror_soul.name", "Winter-Mirror Soul");
        add("ascension.skill.winter_mirror_soul.desc", "A quieted mind develops a stronger spiritual foundation.");
        add("ascension.skill.boundless_star_mind.name", "Boundless Star Mind");
        add("ascension.skill.boundless_star_mind.desc", "Visualising innumerable distant lights expands the reach of focus.");
        add("ascension.skill.stoneward_impact.name", "Stoneward Impact");
        add("ascension.skill.stoneward_impact.desc", "Drive a stone fist into the enemy with force.");
        add("ascension.skill.emberfang_strike.name", "Emberfang Strike");
        add("ascension.skill.emberfang_strike.desc", "Strike with a burst of flame that scorches the target.");
        add("ascension.skill.thunder_arc.name", "Thunder Arc");
        add("ascension.skill.thunder_arc.desc", "Discharge a narrow arc of lightning towards a foe.");
        add("ascension.skill.verdant_grasp.name", "Verdant Grasp");
        add("ascension.skill.verdant_grasp.desc", "Send a wood pulse across nearby enemies.");
        add("ascension.skill.mirror_needle.name", "Mirror Needle");
        add("ascension.skill.mirror_needle.desc", "Launch a sliver of frozen spiritual force. Each stack of mirror resonance empowers its damage and frost buildup for a short time.");
        add("ascension.skill.starfield_pulse.name", "Starfield Pulse");
        add("ascension.skill.starfield_pulse.desc", "Release a concentrated thread of stellar spiritual force.");
        add("ascension.skill.dawnline_thrust.name", "Dawnline Thrust");
        add("ascension.skill.dawnline_thrust.desc", "Project a straight spear-line of condensed qi towards a distant target.");
        add("ascension.skill.windstring_volley.name", "Windstring Volley");
        add("ascension.skill.windstring_volley.desc", "Sweep a fan of wind qi through several opponents.");
        add("ascension.skill.faultline_cleave.name", "Faultline Cleave");
        add("ascension.skill.faultline_cleave.desc", "Sweep the axe through the earth, driving a shock of force through enemies.");
        add("ascension.skill.crescent_severance.name", "Crescent Severance");
        add("ascension.skill.crescent_severance.desc", "Cut a wide arc with the blade to strike several enemies in a single move.");
        add("ascension.skill.cinderburst.name", "Cinderburst");
        add("ascension.skill.cinderburst.desc", "Ignite a burst of flame across nearby enemies.");
        add("ascension.skill.mooncurrent_surge.name", "Mooncurrent Surge");
        add("ascension.skill.mooncurrent_surge.desc", "Sweep a broad current of water qi across foes ahead.");
        add("ascension.skill.tidal_retreat.name", "Tidal Retreat");
        add("ascension.skill.tidal_retreat.desc", "Flow rapidly across the ground to reposition out of danger.");
        add("ascension.skill.thunder_skip.name", "Thunder Skip");
        add("ascension.skill.thunder_skip.desc", "Accelerate along the direction of sight in a sudden flash of lightning.");
        add("ascension.skill.stoneward_guard.name", "Stoneward Guard");
        add("ascension.skill.stoneward_guard.desc", "Condense body qi into a temporary barrier that absorbs incoming blows.");
        add("ascension.skill.fourfold_resonance.desc", "Release a spiritual shockwave that damages nearby enemies and disturbs their stance.");
        add("ascension.skill.fourfold_resonance.name", "Fourfold Resonance");
        add("ascension.skill.golden_stone_mantle.desc", "Gather golden martial essence into a temporary mantle that absorbs a portion of incoming damage.");
        add("ascension.skill.golden_stone_mantle.name", "Golden Stone Mantle");
        add("ascension.skill.echoes_of_the_world.desc", "Send out a spiritual echo that reveals nearby living entities, even those concealed by terrain.");
        add("ascension.skill.echoes_of_the_world.name", "Echoes of the World");
        add("ascension.skill.mountain_breaking_palm.desc", "Strike a target with concentrated bodily force and disturb its stance.");
        add("ascension.skill.mountain_breaking_palm.name", "Mountain-Breaking Palm");
        add("ascension.skill.stonebound_leap.desc", "Spring into a forward somersault, travelling farther as your mastery improves.");
        add("ascension.skill.stonebound_leap.name", "Stonebound Somersault");
        add("ascension.skill.stone_skin.desc", "The stone-born body slightly reduces damage and resists stagger.");
        add("ascension.skill.stone_skin.name", "Stone Skin");
        add("ascension.skill.living_canopy.name", "Living Canopy");
        add("ascension.skill.living_canopy.desc", "Raise a veil of wood qi that cushions incoming damage while it remains intact.");

        // Mob Cultivation
        add("ascension.mob_cultivation.presence", "Spiritual Qi shifts through the air Something unnerving is nearby");



        //Inner Worlds
        add("ascension.inner_world.entered", "You withdraw into your inner world.");
        add("ascension.inner_world.exited", "You return to your body.");
        add("ascension.inner_world.forced_return", "Your body was destroyed — you are violently pulled back!");
        add("ascension.inner_world.no_session", "You are not connected to an inner world right now.");
        add("ascension.inner_world.unavailable", "Your inner world is not ready yet.");
        add("ascension.inner_world.border", "An unseen wall holds you within your inner world.");
        add("ascension.inner_world.expanding", "Your inner world begins to expand...");
        add("ascension.inner_world.expanded", "Your inner world has grown to a %s-chunk radius.");

        // LANG THAT NEEDS TO BE SORTED
        add("ascension.bloodline.astral_bloodline.desc", "A mysterious lineage said to resonate with the heavens above, drawing strength from stars and the spaces between them.");
        add("ascension.bloodline.astral_bloodline.name", "Astral Bloodline");
        add("ascension.bloodline.beast_bloodline.desc", "A savage bloodline that grows stronger through conflict and survival.");
        add("ascension.bloodline.beast_bloodline.name", "Beast Bloodline");
        add("ascension.bloodline.crane_bloodline.desc", "A refined bloodline associated with balance, grace, and clear skies.");
        add("ascension.bloodline.crane_bloodline.name", "Crane Bloodline");
        add("ascension.bloodline.dragon_bloodline.desc", "A rare bloodline carrying traces of ancient draconic ancestry, marked by overwhelming physical authority.");
        add("ascension.bloodline.dragon_bloodline.name", "Dragon Bloodline");
        add("ascension.bloodline.greed_demon_bloodline.desc", "A demonic bloodline driven by endless desire and accumulation.");
        add("ascension.bloodline.greed_demon_bloodline.name", "Greed Demon Bloodline");
        add("ascension.bloodline.nine_tailed_fox_bloodline.desc", "A legendary spiritual lineage famed for elegance, cunning, illusion, and overwhelming spiritual charm. WILL BE REDONE IN THE FUTURE, AS IT IS A DONOR BLOODLINE.");
        add("ascension.bloodline.nine_tailed_fox_bloodline.name", "Nine-Tailed Fox Bloodline");
        add("ascension.bloodline.phoenix_bloodline.desc", "A rare bloodline carrying traces of an ancient phoenix, rich with blazing essence and stubborn vitality.");
        add("ascension.bloodline.phoenix_bloodline.name", "Phoenix Bloodline");
        add("ascension.bloodline.raven_bloodline.desc", "A hidden bloodline associated with shadows, cunning, and night.");
        add("ascension.bloodline.raven_bloodline.name", "Raven Bloodline");
        add("ascension.bloodline.wrath_demon_bloodline.desc", "A fierce demonic lineage consumed by endless rage and battle.");
        add("ascension.bloodline.wrath_demon_bloodline.name", "Wrath Demon Bloodline");

        add("ascension.mob_trait.sturdy.name", "Sturdy");

        add("ascension.path.body.desc", "Temper the flesh until it rivals iron and stone");
        add("ascension.path.body.name", "Body");

        add("ascension.path.elemental.blood.realm.0.name", "Blood Drop");
        add("ascension.path.elemental.blood.realm.1.name", "Blood Pulse");
        add("ascension.path.elemental.blood.realm.2.name", "Blood Boil");
        add("ascension.path.elemental.blood.realm.3.name", "Blood Rage");
        add("ascension.path.elemental.blood.realm.4.name", "Blood Sea");
        add("ascension.path.elemental.blood.realm.5.name", "Blood Moon");
        add("ascension.path.elemental.blood.realm.6.name", "Blood Sovereign");
        add("ascension.path.elemental.blood.realm.7.name", "Blood God");
        add("ascension.path.elemental.blood.realm.8.name", "Eternal Blood");

        add("ascension.path.elemental.chaos.realm.0.name", "Chaotic Spark");
        add("ascension.path.elemental.chaos.realm.1.name", "Chaotic Flux");
        add("ascension.path.elemental.chaos.realm.2.name", "Chaotic Storm");
        add("ascension.path.elemental.chaos.realm.3.name", "Chaotic Rift");
        add("ascension.path.elemental.chaos.realm.4.name", "Chaotic Collapse");
        add("ascension.path.elemental.chaos.realm.5.name", "Primordial Chaos");
        add("ascension.path.elemental.chaos.realm.6.name", "Chaos Sovereign");
        add("ascension.path.elemental.chaos.realm.7.name", "World-Ending Chaos");
        add("ascension.path.elemental.chaos.realm.8.name", "Eternal Chaos");

        add("ascension.path.elemental.dark.realm.0.name", "Shadow");
        add("ascension.path.elemental.dark.realm.1.name", "Gloom");
        add("ascension.path.elemental.dark.realm.2.name", "Umbra");
        add("ascension.path.elemental.dark.realm.3.name", "Abyss");
        add("ascension.path.elemental.dark.realm.4.name", "Void");
        add("ascension.path.elemental.dark.realm.5.name", "Nightmare");
        add("ascension.path.elemental.dark.realm.6.name", "Abyssal Dark");
        add("ascension.path.elemental.dark.realm.7.name", "Eternal Night");
        add("ascension.path.elemental.dark.realm.8.name", "Endless Void");

        add("ascension.path.elemental.death.realm.0.name", "Decay");
        add("ascension.path.elemental.death.realm.1.name", "Wither");
        add("ascension.path.elemental.death.realm.2.name", "Rot");
        add("ascension.path.elemental.death.realm.3.name", "Grave");
        add("ascension.path.elemental.death.realm.4.name", "Underworld");
        add("ascension.path.elemental.death.realm.5.name", "Reaper");
        add("ascension.path.elemental.death.realm.6.name", "Soul Harvest");
        add("ascension.path.elemental.death.realm.7.name", "Netherworld");
        add("ascension.path.elemental.death.realm.8.name", "Oblivion");

        add("ascension.path.elemental.earth.realm.0.name", "Pebble");
        add("ascension.path.elemental.earth.realm.1.name", "Stone");
        add("ascension.path.elemental.earth.realm.2.name", "Boulder");
        add("ascension.path.elemental.earth.realm.3.name", "Bedrock");
        add("ascension.path.elemental.earth.realm.4.name", "Mountain");
        add("ascension.path.elemental.earth.realm.5.name", "Tectonic Force");
        add("ascension.path.elemental.earth.realm.6.name", "Continental Core");
        add("ascension.path.elemental.earth.realm.7.name", "Molten Core");
        add("ascension.path.elemental.earth.realm.8.name", "Eternal Mountain");

        add("ascension.path.elemental.fate.realm.0.name", "Fateful Thread");
        add("ascension.path.elemental.fate.realm.1.name", "Fate Weaving");
        add("ascension.path.elemental.fate.realm.2.name", "Fate Binding");
        add("ascension.path.elemental.fate.realm.3.name", "Fate Severance");
        add("ascension.path.elemental.fate.realm.4.name", "Fate Rewriting");
        add("ascension.path.elemental.fate.realm.5.name", "Destiny's Grasp");
        add("ascension.path.elemental.fate.realm.6.name", "Fate Sovereign");
        add("ascension.path.elemental.fate.realm.7.name", "Heaven's Decree");
        add("ascension.path.elemental.fate.realm.8.name", "Eternal Fate");

        add("ascension.path.elemental.fire.realm.0.name", "Ember");
        add("ascension.path.elemental.fire.realm.1.name", "Flame");
        add("ascension.path.elemental.fire.realm.2.name", "Blaze");
        add("ascension.path.elemental.fire.realm.3.name", "Wildfire");
        add("ascension.path.elemental.fire.realm.4.name", "Firestorm");
        add("ascension.path.elemental.fire.realm.5.name", "Conflagration");
        add("ascension.path.elemental.fire.realm.6.name", "Phoenix Flame");
        add("ascension.path.elemental.fire.realm.7.name", "Solar Flare");
        add("ascension.path.elemental.fire.realm.8.name", "Eternal Blaze");

        add("ascension.path.elemental.gravity.realm.0.name", "Gravitic Pull");
        add("ascension.path.elemental.gravity.realm.1.name", "Weighted Field");
        add("ascension.path.elemental.gravity.realm.2.name", "Crushing Force");
        add("ascension.path.elemental.gravity.realm.3.name", "Gravity Well");
        add("ascension.path.elemental.gravity.realm.4.name", "Singular Collapse");
        add("ascension.path.elemental.gravity.realm.5.name", "Event Horizon");
        add("ascension.path.elemental.gravity.realm.6.name", "Gravitational Dominion");
        add("ascension.path.elemental.gravity.realm.7.name", "Celestial Anchor");
        add("ascension.path.elemental.gravity.realm.8.name", "Eternal Gravity");

        add("ascension.path.elemental.ice.realm.0.name", "Frost");
        add("ascension.path.elemental.ice.realm.1.name", "Rime");
        add("ascension.path.elemental.ice.realm.2.name", "Icicle");
        add("ascension.path.elemental.ice.realm.3.name", "Glacier");
        add("ascension.path.elemental.ice.realm.4.name", "Permafrost");
        add("ascension.path.elemental.ice.realm.5.name", "Blizzard");
        add("ascension.path.elemental.ice.realm.6.name", "Absolute Zero");
        add("ascension.path.elemental.ice.realm.7.name", "Everfrost");
        add("ascension.path.elemental.ice.realm.8.name", "Eternal Glacier");

        add("ascension.path.elemental.illusion.realm.0.name", "Mirage");
        add("ascension.path.elemental.illusion.realm.1.name", "Phantom Image");
        add("ascension.path.elemental.illusion.realm.2.name", "Illusive Veil");
        add("ascension.path.elemental.illusion.realm.3.name", "Dreamscape");
        add("ascension.path.elemental.illusion.realm.4.name", "Mind Maze");
        add("ascension.path.elemental.illusion.realm.5.name", "Phantasmal Realm");
        add("ascension.path.elemental.illusion.realm.6.name", "Illusion Sovereign");
        add("ascension.path.elemental.illusion.realm.7.name", "World Within a Dream");
        add("ascension.path.elemental.illusion.realm.8.name", "Eternal Illusion");

        add("ascension.path.elemental.karma.realm.0.name", "Karmic Thread");
        add("ascension.path.elemental.karma.realm.1.name", "Karmic Debt");
        add("ascension.path.elemental.karma.realm.2.name", "Karmic Cycle");
        add("ascension.path.elemental.karma.realm.3.name", "Karmic Retribution");
        add("ascension.path.elemental.karma.realm.4.name", "Karmic Balance");
        add("ascension.path.elemental.karma.realm.5.name", "Karmic Convergence");
        add("ascension.path.elemental.karma.realm.6.name", "Karmic Judgment");
        add("ascension.path.elemental.karma.realm.7.name", "Karmic Sovereign");
        add("ascension.path.elemental.karma.realm.8.name", "Eternal Karma");

        add("ascension.path.elemental.life.realm.0.name", "Vital Spark");
        add("ascension.path.elemental.life.realm.1.name", "Budding Life");
        add("ascension.path.elemental.life.realm.2.name", "Flourishing");
        add("ascension.path.elemental.life.realm.3.name", "Renewal");
        add("ascension.path.elemental.life.realm.4.name", "Regeneration");
        add("ascension.path.elemental.life.realm.5.name", "Rebirth");
        add("ascension.path.elemental.life.realm.6.name", "Vital Ascendance");
        add("ascension.path.elemental.life.realm.7.name", "Genesis");
        add("ascension.path.elemental.life.realm.8.name", "Eternal Life");

        add("ascension.path.elemental.light.realm.0.name", "Glimmer");
        add("ascension.path.elemental.light.realm.1.name", "Glow");
        add("ascension.path.elemental.light.realm.2.name", "Radiance");
        add("ascension.path.elemental.light.realm.3.name", "Luminance");
        add("ascension.path.elemental.light.realm.4.name", "Brilliance");
        add("ascension.path.elemental.light.realm.5.name", "Solar Light");
        add("ascension.path.elemental.light.realm.6.name", "Divine Light");
        add("ascension.path.elemental.light.realm.7.name", "Holy Radiance");
        add("ascension.path.elemental.light.realm.8.name", "Eternal Light");

        add("ascension.path.elemental.lightning.realm.0.name", "Spark");
        add("ascension.path.elemental.lightning.realm.1.name", "Static Charge");
        add("ascension.path.elemental.lightning.realm.2.name", "Arc");
        add("ascension.path.elemental.lightning.realm.3.name", "Bolt");
        add("ascension.path.elemental.lightning.realm.4.name", "Thunderclap");
        add("ascension.path.elemental.lightning.realm.5.name", "Stormcall");
        add("ascension.path.elemental.lightning.realm.6.name", "Voltaic Surge");
        add("ascension.path.elemental.lightning.realm.7.name", "Heaven's Wrath");
        add("ascension.path.elemental.lightning.realm.8.name", "Eternal Thunder");

        add("ascension.path.elemental.metal.realm.0.name", "Ore");
        add("ascension.path.elemental.metal.realm.1.name", "Iron");
        add("ascension.path.elemental.metal.realm.2.name", "Steel");
        add("ascension.path.elemental.metal.realm.3.name", "Alloy");
        add("ascension.path.elemental.metal.realm.4.name", "Mithril");
        add("ascension.path.elemental.metal.realm.5.name", "Adamant");
        add("ascension.path.elemental.metal.realm.6.name", "Meteoric Metal");
        add("ascension.path.elemental.metal.realm.7.name", "Godsteel");
        add("ascension.path.elemental.metal.realm.8.name", "Eternal Metal");

        add("ascension.path.elemental.moon.realm.0.name", "Moonlight");
        add("ascension.path.elemental.moon.realm.1.name", "Lunar Glow");
        add("ascension.path.elemental.moon.realm.2.name", "Lunar Tide");
        add("ascension.path.elemental.moon.realm.3.name", "Lunar Eclipse");
        add("ascension.path.elemental.moon.realm.4.name", "Lunar Phase Mastery");
        add("ascension.path.elemental.moon.realm.5.name", "Lunar Convergence");
        add("ascension.path.elemental.moon.realm.6.name", "Lunar Sovereign");
        add("ascension.path.elemental.moon.realm.7.name", "Celestial Moon");
        add("ascension.path.elemental.moon.realm.8.name", "Eternal Moon");

        add("ascension.path.elemental.order.realm.0.name", "Ordered Pattern");
        add("ascension.path.elemental.order.realm.1.name", "Ordered Flow");
        add("ascension.path.elemental.order.realm.2.name", "Ordered Structure");
        add("ascension.path.elemental.order.realm.3.name", "Law Formation");
        add("ascension.path.elemental.order.realm.4.name", "Law Enforcement");
        add("ascension.path.elemental.order.realm.5.name", "Absolute Law");
        add("ascension.path.elemental.order.realm.6.name", "Order Sovereign");
        add("ascension.path.elemental.order.realm.7.name", "Heaven's Law");
        add("ascension.path.elemental.order.realm.8.name", "Eternal Order");

        add("ascension.path.elemental.poison.realm.0.name", "Toxin");
        add("ascension.path.elemental.poison.realm.1.name", "Venom");
        add("ascension.path.elemental.poison.realm.2.name", "Blight");
        add("ascension.path.elemental.poison.realm.3.name", "Miasma");
        add("ascension.path.elemental.poison.realm.4.name", "Plague");
        add("ascension.path.elemental.poison.realm.5.name", "Corruption");
        add("ascension.path.elemental.poison.realm.6.name", "Pestilence");
        add("ascension.path.elemental.poison.realm.7.name", "Necrotic Poison");
        add("ascension.path.elemental.poison.realm.8.name", "Eternal Poison");

        add("ascension.path.elemental.reincarnation.realm.0.name", "Fading Echo");
        add("ascension.path.elemental.reincarnation.realm.1.name", "Soul Drift");
        add("ascension.path.elemental.reincarnation.realm.2.name", "Cyclic Whisper");
        add("ascension.path.elemental.reincarnation.realm.3.name", "Wheel Binding");
        add("ascension.path.elemental.reincarnation.realm.4.name", "Samsara's Grasp");
        add("ascension.path.elemental.reincarnation.realm.5.name", "Cyclic Convergence");
        add("ascension.path.elemental.reincarnation.realm.6.name", "Reincarnation Sovereign");
        add("ascension.path.elemental.reincarnation.realm.7.name", "Beyond the Wheel");
        add("ascension.path.elemental.reincarnation.realm.8.name", "Eternal Cycle");

        add("ascension.path.elemental.sound.realm.0.name", "Faint Echo");
        add("ascension.path.elemental.sound.realm.1.name", "Resonance");
        add("ascension.path.elemental.sound.realm.2.name", "Reverberation");
        add("ascension.path.elemental.sound.realm.3.name", "Sonic Wave");
        add("ascension.path.elemental.sound.realm.4.name", "Discordant Roar");
        add("ascension.path.elemental.sound.realm.5.name", "Sound Shatter");
        add("ascension.path.elemental.sound.realm.6.name", "Heaven's Roar");
        add("ascension.path.elemental.sound.realm.7.name", "World-Ending Echo");
        add("ascension.path.elemental.sound.realm.8.name", "Eternal Resonance");

        add("ascension.path.elemental.space.realm.0.name", "Spatial Ripple");
        add("ascension.path.elemental.space.realm.1.name", "Spatial Fold");
        add("ascension.path.elemental.space.realm.2.name", "Spatial Rift");
        add("ascension.path.elemental.space.realm.3.name", "Spatial Compression");
        add("ascension.path.elemental.space.realm.4.name", "Spatial Severance");
        add("ascension.path.elemental.space.realm.5.name", "Spatial Collapse");
        add("ascension.path.elemental.space.realm.6.name", "Domain Manifestation");
        add("ascension.path.elemental.space.realm.7.name", "Dimensional Sovereignty");
        add("ascension.path.elemental.space.realm.8.name", "Eternal Space");

        add("ascension.path.elemental.star.realm.0.name", "Starlight");
        add("ascension.path.elemental.star.realm.1.name", "Star Fragment");
        add("ascension.path.elemental.star.realm.2.name", "Stellar Core");
        add("ascension.path.elemental.star.realm.3.name", "Starfall");
        add("ascension.path.elemental.star.realm.4.name", "Supernova");
        add("ascension.path.elemental.star.realm.5.name", "Stellar Collapse");
        add("ascension.path.elemental.star.realm.6.name", "Nebula Formation");
        add("ascension.path.elemental.star.realm.7.name", "Galactic Dominion");
        add("ascension.path.elemental.star.realm.8.name", "Eternal Starlight");

        add("ascension.path.elemental.sun.realm.0.name", "Sunlight");
        add("ascension.path.elemental.sun.realm.1.name", "Solar Glow");
        add("ascension.path.elemental.sun.realm.2.name", "Solar Flame");
        add("ascension.path.elemental.sun.realm.3.name", "Solar Corona");
        add("ascension.path.elemental.sun.realm.4.name", "Solar Eruption");
        add("ascension.path.elemental.sun.realm.5.name", "Solar Storm");
        add("ascension.path.elemental.sun.realm.6.name", "Solar Sovereign");
        add("ascension.path.elemental.sun.realm.7.name", "Celestial Sun");
        add("ascension.path.elemental.sun.realm.8.name", "Eternal Sun");

        add("ascension.path.elemental.time.realm.0.name", "Temporal Flicker");
        add("ascension.path.elemental.time.realm.1.name", "Temporal Flow");
        add("ascension.path.elemental.time.realm.2.name", "Temporal Dilation");
        add("ascension.path.elemental.time.realm.3.name", "Temporal Rewind");
        add("ascension.path.elemental.time.realm.4.name", "Temporal Severance");
        add("ascension.path.elemental.time.realm.5.name", "Temporal Loop");
        add("ascension.path.elemental.time.realm.6.name", "Chronarch Domain");
        add("ascension.path.elemental.time.realm.7.name", "Timeless Sovereignty");
        add("ascension.path.elemental.time.realm.8.name", "Eternal Time");

        add("ascension.path.elemental.water.realm.0.name", "Droplet");
        add("ascension.path.elemental.water.realm.1.name", "Stream");
        add("ascension.path.elemental.water.realm.2.name", "River");
        add("ascension.path.elemental.water.realm.3.name", "Torrent");
        add("ascension.path.elemental.water.realm.4.name", "Tide");
        add("ascension.path.elemental.water.realm.5.name", "Current");
        add("ascension.path.elemental.water.realm.6.name", "Maelstrom");
        add("ascension.path.elemental.water.realm.7.name", "Abyssal Depths");
        add("ascension.path.elemental.water.realm.8.name", "Endless Ocean");

        add("ascension.path.elemental.wind.realm.0.name", "Breeze");
        add("ascension.path.elemental.wind.realm.1.name", "Gust");
        add("ascension.path.elemental.wind.realm.2.name", "Gale");
        add("ascension.path.elemental.wind.realm.3.name", "Squall");
        add("ascension.path.elemental.wind.realm.4.name", "Cyclone");
        add("ascension.path.elemental.wind.realm.5.name", "Hurricane");
        add("ascension.path.elemental.wind.realm.6.name", "Tempest");
        add("ascension.path.elemental.wind.realm.7.name", "Tornado");
        add("ascension.path.elemental.wind.realm.8.name", "Endless Sky");

        add("ascension.path.elemental.wood.realm.0.name", "Sprout");
        add("ascension.path.elemental.wood.realm.1.name", "Sapling");
        add("ascension.path.elemental.wood.realm.2.name", "Bloom");
        add("ascension.path.elemental.wood.realm.3.name", "Root");
        add("ascension.path.elemental.wood.realm.4.name", "Grove");
        add("ascension.path.elemental.wood.realm.5.name", "Forest");
        add("ascension.path.elemental.wood.realm.6.name", "Ancient Tree");
        add("ascension.path.elemental.wood.realm.7.name", "World Tree");
        add("ascension.path.elemental.wood.realm.8.name", "Eternal Verdant");

        add("ascension.path.elemental.yang.realm.0.name", "Yang Spark");
        add("ascension.path.elemental.yang.realm.1.name", "Yang Current");
        add("ascension.path.elemental.yang.realm.2.name", "Yang Blaze");
        add("ascension.path.elemental.yang.realm.3.name", "Yang Tide");
        add("ascension.path.elemental.yang.realm.4.name", "Yang Ascendance");
        add("ascension.path.elemental.yang.realm.5.name", "Yang Convergence");
        add("ascension.path.elemental.yang.realm.6.name", "Yang Dominion");
        add("ascension.path.elemental.yang.realm.7.name", "Primordial Yang");
        add("ascension.path.elemental.yang.realm.8.name", "Eternal Yang");

        add("ascension.path.elemental.yin.realm.0.name", "Yin Whisper");
        add("ascension.path.elemental.yin.realm.1.name", "Yin Current");
        add("ascension.path.elemental.yin.realm.2.name", "Yin Well");
        add("ascension.path.elemental.yin.realm.3.name", "Yin Tide");
        add("ascension.path.elemental.yin.realm.4.name", "Yin Abyss");
        add("ascension.path.elemental.yin.realm.5.name", "Yin Convergence");
        add("ascension.path.elemental.yin.realm.6.name", "Yin Dominion");
        add("ascension.path.elemental.yin.realm.7.name", "Primordial Yin");
        add("ascension.path.elemental.yin.realm.8.name", "Eternal Yin");

        add("ascension.path.foundation.body.realm.0.name", "Body Tempering");
        add("ascension.path.foundation.body.realm.1.name", "Bone Forging");
        add("ascension.path.foundation.body.realm.2.name", "Marrow Refinement");
        add("ascension.path.foundation.body.realm.3.name", "Tendon Strengthening");
        add("ascension.path.foundation.body.realm.4.name", "Blood Refinement");
        add("ascension.path.foundation.body.realm.5.name", "Flesh Sanctification");
        add("ascension.path.foundation.body.realm.6.name", "Iron Body");
        add("ascension.path.foundation.body.realm.7.name", "Diamond Body");
        add("ascension.path.foundation.body.realm.8.name", "Vajra Body");
        add("ascension.path.foundation.body.realm.9.name", "Divine Body");
        add("ascension.path.foundation.body.realm.10.name", "Immortal Body");
        add("ascension.path.foundation.body.realm.11.name", "Eternal Body");

        add("ascension.path.foundation.essence.realm.0.name", "Qi Formation");
        add("ascension.path.foundation.essence.realm.1.name", "Foundation Building");
        add("ascension.path.foundation.essence.realm.2.name", "Core Formation");
        add("ascension.path.foundation.essence.realm.3.name", "Core Tempering");
        add("ascension.path.foundation.essence.realm.4.name", "Core Perfection");
        add("ascension.path.foundation.essence.realm.5.name", "Nascent Core");
        add("ascension.path.foundation.essence.realm.6.name", "Dao Foundation");
        add("ascension.path.foundation.essence.realm.7.name", "Dao Formation");
        add("ascension.path.foundation.essence.realm.8.name", "Dao Ascension");
        add("ascension.path.foundation.essence.realm.9.name", "Heavenly Dao");
        add("ascension.path.foundation.essence.realm.10.name", "Immortal Foundation");
        add("ascension.path.foundation.essence.realm.11.name", "Immortal Ascension");

        add("ascension.path.foundation.soul.realm.0.name", "Soul Awakening");
        add("ascension.path.foundation.soul.realm.1.name", "Spirit Forging");
        add("ascension.path.foundation.soul.realm.2.name", "Soul Fixation");
        add("ascension.path.foundation.soul.realm.3.name", "Spirit Tempering");
        add("ascension.path.foundation.soul.realm.4.name", "Soul Condensation");
        add("ascension.path.foundation.soul.realm.5.name", "Spirit Severing");
        add("ascension.path.foundation.soul.realm.6.name", "Soul Ascension");
        add("ascension.path.foundation.soul.realm.7.name", "Divine Spirit");
        add("ascension.path.foundation.soul.realm.8.name", "Soul Transcendence");
        add("ascension.path.foundation.soul.realm.9.name", "Immortal Soul");
        add("ascension.path.foundation.soul.realm.10.name", "Divine Soul");
        add("ascension.path.foundation.soul.realm.11.name", "Eternal Soul");

        add("ascension.path.soul.desc", "Awaken the spirit within and forge it into an unyielding will");
        add("ascension.path.soul.name", "Soul");

        add("ascension.path.weapon.axe.realm.0.name", "First Chop");
        add("ascension.path.weapon.axe.realm.1.name", "Heavy Chop");
        add("ascension.path.weapon.axe.realm.2.name", "Splitting Blow");
        add("ascension.path.weapon.axe.realm.3.name", "Reaping Swing");
        add("ascension.path.weapon.axe.realm.4.name", "Felling Strike");
        add("ascension.path.weapon.axe.realm.5.name", "Unyielding Axe");

        add("ascension.path.weapon.scythe.realm.0.name", "");
        add("ascension.path.weapon.scythe.realm.1.name", "");
        add("ascension.path.weapon.scythe.realm.2.name", "");
        add("ascension.path.weapon.scythe.realm.3.name", "");
        add("ascension.path.weapon.scythe.realm.4.name", "");
        add("ascension.path.weapon.scythe.realm.5.name", "");

        add("ascension.path.weapon.blade.realm.0.name", "First Edge");
        add("ascension.path.weapon.blade.realm.1.name", "Honed Edge");
        add("ascension.path.weapon.blade.realm.2.name", "Flowing Blade");
        add("ascension.path.weapon.blade.realm.3.name", "Blade Intent");
        add("ascension.path.weapon.blade.realm.4.name", "Cleaving Storm");
        add("ascension.path.weapon.blade.realm.5.name", "Unbroken Edge");

        add("ascension.path.weapon.bow.realm.0.name", "First Draw");
        add("ascension.path.weapon.bow.realm.1.name", "Steady Aim");
        add("ascension.path.weapon.bow.realm.2.name", "Piercing Shot");
        add("ascension.path.weapon.bow.realm.3.name", "Wind Reading");
        add("ascension.path.weapon.bow.realm.4.name", "Thousand Arrows");
        add("ascension.path.weapon.bow.realm.5.name", "Unerring Shot");

        add("ascension.path.weapon.fan.realm.0.name", "First Fold");
        add("ascension.path.weapon.fan.realm.1.name", "Wind Fold");
        add("ascension.path.weapon.fan.realm.2.name", "Flowing Fan");
        add("ascension.path.weapon.fan.realm.3.name", "Hidden Edge");
        add("ascension.path.weapon.fan.realm.4.name", "Dancing Steel");
        add("ascension.path.weapon.fan.realm.5.name", "Unbroken Fan");

        add("ascension.path.weapon.fist.realm.0.name", "First Strike");
        add("ascension.path.weapon.fist.realm.1.name", "Iron Fist");
        add("ascension.path.weapon.fist.realm.2.name", "Flowing Fist");
        add("ascension.path.weapon.fist.realm.3.name", "Crushing Blow");
        add("ascension.path.weapon.fist.realm.4.name", "Hundred Strikes");
        add("ascension.path.weapon.fist.realm.5.name", "Unbreakable Fist");

        add("ascension.path.weapon.halberd.realm.0.name", "First Sweep");
        add("ascension.path.weapon.halberd.realm.1.name", "Steady Sweep");
        add("ascension.path.weapon.halberd.realm.2.name", "Piercing Sweep");
        add("ascension.path.weapon.halberd.realm.3.name", "Cleaving Reach");
        add("ascension.path.weapon.halberd.realm.4.name", "Thousand Arcs");
        add("ascension.path.weapon.halberd.realm.5.name", "Unbroken Halberd");

        add("ascension.path.weapon.hammer.realm.0.name", "First Blow");
        add("ascension.path.weapon.hammer.realm.1.name", "Heavy Blow");
        add("ascension.path.weapon.hammer.realm.2.name", "Crushing Impact");
        add("ascension.path.weapon.hammer.realm.3.name", "Earthbreaker");
        add("ascension.path.weapon.hammer.realm.4.name", "Mountain Splitter");
        add("ascension.path.weapon.hammer.realm.5.name", "Unbreakable Hammer");

        add("ascension.path.weapon.knife.realm.0.name", "First Cut");
        add("ascension.path.weapon.knife.realm.1.name", "Swift Cut");
        add("ascension.path.weapon.knife.realm.2.name", "Hidden Blade");
        add("ascension.path.weapon.knife.realm.3.name", "Silent Strike");
        add("ascension.path.weapon.knife.realm.4.name", "Bleeding Edge");
        add("ascension.path.weapon.knife.realm.5.name", "Unerring Cut");

        add("ascension.path.weapon.mace.realm.0.name", "First Swing");
        add("ascension.path.weapon.mace.realm.1.name", "Heavy Swing");
        add("ascension.path.weapon.mace.realm.2.name", "Crushing Weight");
        add("ascension.path.weapon.mace.realm.3.name", "Bone Breaker");
        add("ascension.path.weapon.mace.realm.4.name", "Earthshaking Blow");
        add("ascension.path.weapon.mace.realm.5.name", "Unstoppable Swing");

        add("ascension.path.weapon.shield.realm.0.name", "First Guard");
        add("ascension.path.weapon.shield.realm.1.name", "Steady Guard");
        add("ascension.path.weapon.shield.realm.2.name", "Unmoving Stance");
        add("ascension.path.weapon.shield.realm.3.name", "Bulwark Intent");
        add("ascension.path.weapon.shield.realm.4.name", "Immovable Wall");
        add("ascension.path.weapon.shield.realm.5.name", "Unbroken Guard");

        add("ascension.path.weapon.spear.realm.0.name", "First Thrust");
        add("ascension.path.weapon.spear.realm.1.name", "Steady Point");
        add("ascension.path.weapon.spear.realm.2.name", "Piercing Intent");
        add("ascension.path.weapon.spear.realm.3.name", "Coiling Serpent");
        add("ascension.path.weapon.spear.realm.4.name", "Thousand Strikes");
        add("ascension.path.weapon.spear.realm.5.name", "Unbroken Point");

        add("ascension.path.weapon.staff.realm.0.name", "First Twirl");
        add("ascension.path.weapon.staff.realm.1.name", "Steady Staff");
        add("ascension.path.weapon.staff.realm.2.name", "Flowing Staff");
        add("ascension.path.weapon.staff.realm.3.name", "Whirlwind Strike");
        add("ascension.path.weapon.staff.realm.4.name", "Thousand Forms");
        add("ascension.path.weapon.staff.realm.5.name", "Unbroken Staff");

        add("ascension.path.weapon.sword.realm.0.name", "First Draw");
        add("ascension.path.weapon.sword.realm.1.name", "Steady Blade");
        add("ascension.path.weapon.sword.realm.2.name", "Flowing Sword");
        add("ascension.path.weapon.sword.realm.3.name", "Sword Intent");
        add("ascension.path.weapon.sword.realm.4.name", "Heart Sword");
        add("ascension.path.weapon.sword.realm.5.name", "Sword Unity");

        add("ascension.path.weapon.umbrella.realm.0.name", "First Unfurl");
        add("ascension.path.weapon.umbrella.realm.1.name", "Steady Canopy");
        add("ascension.path.weapon.umbrella.realm.2.name", "Flowing Umbrella");
        add("ascension.path.weapon.umbrella.realm.3.name", "Hidden Rib");
        add("ascension.path.weapon.umbrella.realm.4.name", "Storm Ward");
        add("ascension.path.weapon.umbrella.realm.5.name", "Unbroken Canopy");

        add("ascension.path.weapon.whip.realm.0.name", "First Lash");
        add("ascension.path.weapon.whip.realm.1.name", "Snapping Lash");
        add("ascension.path.weapon.whip.realm.2.name", "Coiling Whip");
        add("ascension.path.weapon.whip.realm.3.name", "Flowing Lash");
        add("ascension.path.weapon.whip.realm.4.name", "Serpent's Coil");
        add("ascension.path.weapon.whip.realm.5.name", "Unbroken Lash");

        add("ascension.physique.crystal_soul.desc", "A soul of exceptional clarity and purity, crystalline in structure and unusually resistant to spiritual turbulence.");
        add("ascension.physique.crystal_soul.name", "Crystal Soul");
        add("ascension.physique.dreaming_soul.desc", "Your soul drifts close to the border of dream and waking, sensing patterns that conscious minds often miss.");
        add("ascension.physique.dreaming_soul.name", "Dreaming Soul");
        add("ascension.physique.dual_soul.desc", "Two beings were conceived, but only one was born. A spiritual echo entwines with the remaining.");
        add("ascension.physique.dual_soul.name", "Dual Soul");
        add("ascension.physique.myriad_poison_vessel.desc", "A cursed and coveted constitution that hungers for venomous qi, turning poisonous influence into fuel for an increasingly inhuman vessel.");
        add("ascension.physique.myriad_poison_vessel.name", "Myriad Poison Vessel");
        add("ascension.physique.special_essence_bone.desc", "You possess a Special Essence Bone, granting extraordinary sensitivity to Essence and a natural talent for drawing it inward.");
        add("ascension.physique.special_essence_bone.name", "Special Essence Bone");
        add("ascension.physique.stone_monkey.desc", "Born from stone and wild heaven, this physique grants a nimble body and stone-like resilience. Its dormant potential may awaken through martial tempering or spiritual perception.");
        add("ascension.physique.stone_monkey.name", "Stone Monkey");
        add("ascension.physique.four_eared_spirit_macaque.desc", "Four spiritual ears discern the trembling voices of the world. The macaque turns those echoes into a disruptive resonance, a distant reflection of a far greater inheritance.");
        add("ascension.physique.four_eared_spirit_macaque.name", "Four-Eared Spirit Macaque");
        add("ascension.physique.many_eared_macaque.desc", "The stone-born spirit awakens to the echoes of living things. Its senses extend beyond ordinary sight, while its agile frame remains a relic of its origin.");
        add("ascension.physique.many_eared_macaque.name", "Many-Eared Macaque");
        add("ascension.physique.golden_sage_monkey.desc", "Golden essence runs through a body tempered beyond common stone. It can gather its martial will into a protective mantle, but has yet to grasp the inheritance of the Great Sage.");
        add("ascension.physique.golden_sage_monkey.name", "Golden Sage Monkey");
        add("ascension.physique.spirit_sage_monkey.desc", "The stone-born vessel awakens a martial spirit. Its supple limbs and hardened bones answer the will with the force of a mountain.");
        add("ascension.physique.spirit_sage_monkey.name", "Spirit Sage Monkey");
        add("ascension.physique.thunderforged_body.desc", "Lightning courses through every muscle and tendon. Violent currents forge the body instead of tearing it apart.");
        add("ascension.physique.thunderforged_body.name", "Thunderforged Body");
        add("ascension.physique.twisted_vessels.desc", "Meridians born twisted and coiled around themselves. Qi circulates awkwardly, yet the same warped channels seem able to contain startling spiritual pressure.");
        add("ascension.physique.twisted_vessels.name", "Twisted Meridians");
        add("ascension.physique.tyrant_body.desc", "Strong as an ox and domineering as a warlord.");
        add("ascension.physique.tyrant_body.name", "Tyrant Body");

        add("ascension.realm.minor.high", "high");
        add("ascension.realm.minor.low", "low");
        add("ascension.realm.minor.mid", "mid");

        add("ascension.skill.astral_essence.desc", "Circulate Essence along imagined stellar routes, condensing distant celestial resonance into the dantian.");
        add("ascension.skill.astral_essence.name", "Astral Essence Circulation");
        add("ascension.skill.avaricious_hunger.desc", "Every defeated foe becomes another scrap of essence to hoard.");
        add("ascension.skill.avaricious_hunger.name", "Avaricious Hunger");
        add("ascension.skill.axe_mastery.desc", "Turns axe swings into broad, heavy qi arcs.");
        add("ascension.skill.axe_mastery.name", "Axe Mastery");
        add("ascension.skill.axe_projection.desc", "Hurls a broad axe wave ");
        add("ascension.skill.axe_projection.name", "Axe Projection");
        add("ascension.skill.blade_mastery.desc", "Shapes saber and blade intent.");
        add("ascension.skill.blade_mastery.name", "Blade Mastery");
        add("ascension.skill.blade_projection.desc", "Sends a swift red blade crescent forward.");
        add("ascension.skill.blade_projection.name", "Blade Projection");
        add("ascension.skill.body_flash_step.desc", "Explode forward using nothing but tempered flesh, qi, and unreasonable amounts of confidence.");
        add("ascension.skill.body_flash_step.name", "Body Flash Step");
        add("ascension.skill.body_reinforcement.desc", "Briefly braces the body against incoming attacks.");
        add("ascension.skill.body_reinforcement.name", "Body Reinforcement");
        add("ascension.skill.bow_mastery.desc", "Strengthens arrow damage.");
        add("ascension.skill.bow_mastery.name", "Bow Mastery");
        add("ascension.skill.bow_projection.desc", "Releases a long-ranged qi arrow");
        add("ascension.skill.bow_projection.name", "Bow Projection");
        add("ascension.skill.burning_touch.desc", "Ignites a target with an flame that deals burns them well.");
        add("ascension.skill.burning_touch.name", "Burning Touch");
        add("ascension.skill.castable.soul_forged_weapon_manual.soul_shift.desc", "Drag body and soul through a brief discontinuity to reposition before the next strike.");
        add("ascension.skill.charging_strike.desc", "Closes the distance and delivers a cultivated body strike.");
        add("ascension.skill.charging_strike.name", "Charging Strike");
        add("ascension.skill.corpse_resilience.desc", "A cultivated Zombie hardens its dead flesh when badly injured.");
        add("ascension.skill.corpse_resilience.name", "Corpse Resilience");
        add("ascension.skill.crimson_appetite.desc", "Freshly ended life stirs the scripture’s circulation, returning a portion of qi to the cultivator.");
        add("ascension.skill.crimson_appetite.name", "Crimson Appetite");
        add("ascension.skill.crimson_refinement.desc", "A bloody circulation that treats vitality and killing intent as impurities to be burned into usable Essence.");
        add("ascension.skill.crimson_refinement.name", "Crimson Refinement");
        add("ascension.skill.crushing_blow.desc", "A heavy close-range strike that builds stagger.");
        add("ascension.skill.crushing_blow.name", "Crushing Blow");
        add("ascension.skill.dev_cultivate.desc", "breath in the essence, let it settle");
        add("ascension.skill.dev_cultivate.name", "dev_cultivate");
        add("ascension.skill.draconic_frame.desc", "Ancient draconic blood hardens flesh, bone, and resolve.");
        add("ascension.skill.draconic_frame.name", "Draconic Frame");
        add("ascension.skill.drowning_grasp.desc", "Crushes the air from a target's lungs, draining their breath before drowning them from within.");
        add("ascension.skill.drowning_grasp.name", "Drowning Grasp");
        add("ascension.skill.elemental_pulse.desc", "Releases a restrained pulse of essence around the caster.");
        add("ascension.skill.elemental_pulse.name", "Elemental Pulse");
        add("ascension.skill.ember_rebirth.desc", "When brought near death, phoenix embers flare and drag the body back from the brink.");
        add("ascension.skill.ember_rebirth.name", "Ember Rebirth");
        add("ascension.skill.essence_guard.desc", "Condenses essence into a short-lived defensive veil.");
        add("ascension.skill.essence_guard.name", "Essence Guard");
        add("ascension.skill.fang_leap.desc", "A Spider lunges forward and bites with cultivated force.");
        add("ascension.skill.fang_leap.name", "Fang Leap");
        add("ascension.skill.fear_pulse.desc", "Projects a short soul pulse that shakes nearby opponents.");
        add("ascension.skill.fear_pulse.name", "Fear Pulse");
        add("ascension.skill.featherlight_grace.desc", "A tranquil bloodline carries the body with the poise of a crane riding clear air.");
        add("ascension.skill.featherlight_grace.name", "Featherlight Grace");
        add("ascension.skill.fist_mastery.desc", "Projects condensed fist force");
        add("ascension.skill.fist_mastery.name", "Fist Mastery");
        add("ascension.skill.fist_projection.desc", "Fires condensed fist force");
        add("ascension.skill.fist_projection.name", "Fist Projection");
        add("ascension.skill.five_harmony_tempering.desc", "Temper the body as a meeting place for wood, fire, earth, metal, and water, forcing them into one circulating whole.");
        add("ascension.skill.five_harmony_tempering.name", "Five Harmony Tempering");
        add("ascension.skill.fivefold_palm.desc", "Strike with five harmonized currents layered through a single palm.");
        add("ascension.skill.fivefold_palm.name", "Fivefold Palm");
        add("ascension.skill.fivefold_vessel.desc", "Balanced elemental tempering makes the body harder to disturb and easier to reinforce.");
        add("ascension.skill.fivefold_vessel.name", "Fivefold Vessel");
        add("ascension.skill.flame_body_transformation.desc", "A Blaze condenses its spiritual fire into a temporary ward.");
        add("ascension.skill.flame_body_transformation.name", "Flame Body Transformation");
        add("ascension.skill.harmony_guard.desc", "When the five currents settle into balance, force disperses through the whole body instead of one point.");
        add("ascension.skill.harmony_guard.name", "Harmony Guard");
        add("ascension.skill.heavens_breath.desc", "Broad circulation steadies the spirit and makes Essence easier to command.");
        add("ascension.skill.heavens_breath.name", "Heaven’s Breath");
        add("ascension.skill.hellbound_marrow_refinement.desc", "Burn qi through bone and marrow. Pain and combat become the furnace that tempers the body.");
        add("ascension.skill.hellbound_marrow_refinement.name", "Hellbound Marrow Refinement");
        add("ascension.skill.iron_skin.desc", "W.I.P");
        add("ascension.skill.iron_skin.name", "Iron Skin");
        add("ascension.skill.lightning_flash_step.desc", "Flash across the battlefield on a violent burst of white lightning.");
        add("ascension.skill.lightning_flash_step.name", "Lightning Flash Step");
        add("ascension.skill.lightning_nerves.desc", "White lightning shortens the gap between intent and motion.");
        add("ascension.skill.lightning_nerves.name", "Lightning Nerves");
        add("ascension.skill.lunar_spirit.desc", "Quiet lunar circulation steadies the soul and sharpens spiritual control.");
        add("ascension.skill.lunar_spirit.name", "Lunar Spirit");
        add("ascension.skill.mace_mastery.desc", "Projects a crushing mace wave");
        add("ascension.skill.mace_mastery.name", "Mace Mastery");
        add("ascension.skill.mace_projection.desc", "Launches a crushing mace wave");
        add("ascension.skill.mace_projection.name", "Mace Projection");
        add("ascension.skill.mandate_of_the_sage.desc", "Impose a field of spiritual pressure on every hostile mind nearby.");
        add("ascension.skill.mandate_of_the_sage.name", "Mandate of the Sage");
        add("ascension.skill.marrow_furnace.desc", "Tempered marrow turns repeated punishment into a denser, harder skeleton.");
        add("ascension.skill.marrow_furnace.name", "Marrow Furnace");
        add("ascension.skill.nightwing_instinct.desc", "Raven blood sharpens footwork and reaction into quiet, economical motion.");
        add("ascension.skill.nightwing_instinct.name", "Nightwing Instinct");
        add("ascension.skill.ninefold_glamour.desc", "An ancient fox spirit lends supernatural presence, perception, and evasive grace.");
        add("ascension.skill.ninefold_glamour.name", "Ninefold Glamour");
        add("ascension.skill.open_sky_breathing.desc", "Open the meridians and circulate Essence in broad, skyward cycles.");
        add("ascension.skill.open_sky_breathing.name", "Open Sky Breathing");
        add("ascension.skill.pack_howl.desc", "A Wolf fortifies itself and nearby allies with a brief shared ward.");
        add("ascension.skill.pack_howl.name", "Pack Howl");
        add("ascension.skill.pale_moon.desc", "Circulate soul force in moonlit spirals, refining spiritual clarity.");
        add("ascension.skill.pale_moon.name", "Pale Moon Meditation");
        add("ascension.skill.paralyzing_touch.desc", "Disrupts a target's movement for a brief moment using paralysis.");
        add("ascension.skill.paralyzing_touch.name", "Paralyzing Touch");
        add("ascension.skill.plum_blossom_sword_aura.desc", "Circulates sword qi through the limbs, increasing strength and agility while steadily consuming qi.");
        add("ascension.skill.plum_blossom_sword_aura.name", "Plum Blossom Sword Aura");
        add("ascension.skill.predator_instinct.desc", "Violence wakes an old survival instinct.");
        add("ascension.skill.predator_instinct.name", "Predator Instinct");
        add("ascension.skill.qi_body.desc", "W.I.P");
        add("ascension.skill.qi_body.name", "Qi Body");
        add("ascension.skill.qi_infused_shot.desc", "A Skeleton releases a narrow projectile reinforced with qi.");
        add("ascension.skill.qi_infused_shot.name", "Qi-Infused Shot");
        add("ascension.skill.qi_projectile.desc", "Launches a compact bolt of cultivated essence.");
        add("ascension.skill.qi_projectile.name", "Qi Projectile");
        add("ascension.skill.refined_understanding.desc", "Each completed cycle leaves the soul more comprehensive, deliberate, and difficult to shake.");
        add("ascension.skill.refined_understanding.name", "Refined Understanding");
        add("ascension.skill.sages_observation.desc", "Unfurl divine sense in a sweep and read the surrounding world as a page.");
        add("ascension.skill.sages_observation.name", "Sage’s Observation");
        add("ascension.skill.scholarly_soul.desc", "Refine the soul through contemplation, observation, and the repeated reconstruction of truths.");
        add("ascension.skill.scholarly_soul.name", "Scholarly Soul Contemplation");
        add("ascension.skill.skyward_pulse.desc", "Release a sudden ring of heaven-drawn qi to drive nearby enemies away.");
        add("ascension.skill.skyward_pulse.name", "Skyward Pulse");
        add("ascension.skill.soul_forged_meditation.desc", "Temper soul force until intent itself takes on the edge, weight, and permanence of a weapon.");
        add("ascension.skill.soul_forged_meditation.name", "Soul-Forged Meditation");
        add("ascension.skill.soul_implement.desc", "Manifest a spiritual weapon in your empty main hand. Cast again to dismiss it.");
        add("ascension.skill.soul_implement.name", "Soul Implement");
        add("ascension.skill.soul_needle.desc", "Launch a fine needle of soul force that strikes the first creature in its path.");
        add("ascension.skill.soul_needle.name", "Soul Needle");
        add("ascension.skill.soul_shift.desc", "Slip a short distance in the direction of your gaze, leaving a fading lunar trace behind.");
        add("ascension.skill.soul_shift.name", "Soul Shift");
        add("ascension.skill.soul_suppression.desc", "Release a pulse of lunar pressure, damaging nearby souls, draining stamina and briefly hindering movement.");
        add("ascension.skill.soul_suppression.name", "Soul Suppression");
        add("ascension.skill.soul_tempered_edge.desc", "Weapon intent bleeds into each attack, reinforcing your physical force with soul pressure.");
        add("ascension.skill.soul_tempered_edge.name", "Soul-Tempered Edge");
        add("ascension.skill.soul_weapon_immolation.desc", "Sacrifice your manifested Soul Implement to unleash a wave of spiritual force.");
        add("ascension.skill.soul_weapon_immolation.name", "Soul Weapon Immolation");
        add("ascension.skill.spatial_crossing.desc", "An Enderman folds a short distance and strikes its target.");
        add("ascension.skill.spatial_crossing.name", "Spatial Crossing");
        add("ascension.skill.spear_mastery.desc", "Extends spear intent into a narrow piercing line.");
        add("ascension.skill.spear_mastery.name", "Spear Mastery");
        add("ascension.skill.spear_projection.desc", "Projects a narrow spear line");
        add("ascension.skill.spear_projection.name", "Spear Projection");
        add("ascension.skill.spirit_barrier.desc", "Wraps the caster in a brief barrier of spiritual force.");
        add("ascension.skill.spirit_barrier.name", "Spirit Barrier");
        add("ascension.skill.starfall_burst.desc", "Condense astral Essence into a piercing bolt that bursts against the first foe it reaches.");
        add("ascension.skill.starfall_burst.name", "Starfall Burst");
        add("ascension.skill.stellar_channels.desc", "Repeated circulation engraves star-like channels through the meridian network.");
        add("ascension.skill.stellar_channels.name", "Stellar Channels");
        add("ascension.skill.stellar_resonance.desc", "Your channels answer naturally to distant celestial currents.");
        add("ascension.skill.stellar_resonance.name", "Stellar Resonance");
        add("ascension.skill.sword_mastery.desc", "Projects sword qi through each swing.");
        add("ascension.skill.sword_mastery.name", "Sword Mastery");
        add("ascension.skill.sword_projection.desc", "Launches a arc of sword qi");
        add("ascension.skill.sword_projection.name", "Sword Projection");
        add("ascension.skill.target_disruption.desc", "Strikes an opponent's focus with concentrated soul pressure.");
        add("ascension.skill.target_disruption.name", "Target Disruption");
        add("ascension.skill.test_cast.desc", "Developer test cast.");
        add("ascension.skill.test_cast.message", "this was cast");
        add("ascension.skill.test_cast.name", "Test Cast");
        add("ascension.skill.true_breath.desc", "breath in the essence, let it settle");
        add("ascension.skill.true_breath.name", "true_breath");
        add("ascension.skill.white_lightning_cultivation.desc", "Drive martial lightning through nerves, muscles, and marrow until the body itself becomes the circuit.");
        add("ascension.skill.white_lightning_cultivation.name", "White Lightning Ten-Stage Cultivation");
        add("ascension.skill.white_lightning_fist.desc", "Punch a compressed discharge of white martial lightning through the target.");
        add("ascension.skill.white_lightning_fist.name", "White Lightning Fist");
        add("ascension.skill.wrath_incarnate.desc", "Rage turns pain into momentum, making every exchange more dangerous.");
        add("ascension.skill.wrath_incarnate.name", "Wrath Incarnate");

        add("ascension.technique.astral_essence_technique.desc", "A stellar Essence method that maps the meridians onto imagined constellations and circulates qi along their celestial routes.");
        add("ascension.technique.astral_essence_technique.name", "Astral Essence Technique");
        add("ascension.technique.bloodfeast_soul_refining_scripture.desc", "A heretical Essence scripture that refines killing intent and stolen vitality into crimson cultivation force.");
        add("ascension.technique.bloodfeast_soul_refining_scripture.name", "Bloodfeast Soul-Refining Scripture");
        add("ascension.technique.example_technique.desc", "this is an example");
        add("ascension.technique.example_technique.name", "Example Technique");
        add("ascension.technique.five_element_body_technique.desc", "A high body-cultivation method that tempers flesh through the five harmonies of wood, fire, earth, metal, and water until the body becomes their meeting point.");
        add("ascension.technique.five_element_body_technique.name", "Five Harmony Body Method");
        add("ascension.technique.hellbound_marrow_scripture.desc", "A brutal body scripture that burns qi through bone and marrow, treating pain, violence, and survival as fuel for tempering.");
        add("ascension.technique.hellbound_marrow_scripture.name", "Hellbound Marrow Scripture");
        add("ascension.technique.open_sky_breathing_scripture.desc", "A simple Essence scripture that imitates the breadth of the open heavens, drawing qi through steady circulation.");
        add("ascension.technique.open_sky_breathing_scripture.name", "Open Sky Breathing Scripture");
        add("ascension.technique.pale_moon_scripture.desc", "A quiet soul scripture patterned after moon-lit meditation, refining cold spiritual clarity into precise soul arts.");
        add("ascension.technique.pale_moon_scripture.name", "Pale Moon Scripture");
        add("ascension.technique.scholarly_soul_technique.desc", "An academic soul method that advances through observation, contemplation, and the orderly reconstruction of spiritual principles.");
        add("ascension.technique.scholarly_soul_technique.name", "Scholar’s Soul Transcendence");
        add("ascension.technique.soul_forged_weapon_manual.desc", "A soul-forging manual that tempers intent into weapon-like spiritual force.");
        add("ascension.technique.soul_forged_weapon_manual.name", "Soul Forged Weapon Manual");
        add("ascension.technique.white_lightning_ten_stage_technique.desc", "A body method that drives white martial lightning through the nervous system, burning away sluggishness while sharpening unarmed combat.");
        add("ascension.technique.white_lightning_ten_stage_technique.name", "White Lightning Ten Stages");
    }

    private void addInheritance() {
        add("item.ascension.jade_slip", "Jade Slip");
        add("item.ascension.marrow_bone", "Marrow Bone");
        add("item.ascension.blood_essence_vial", "Blood Essence Vial");
        add("ascension.inheritance.record.empty", "Empty. Hold right click on a matching stele to record it.");
        add("ascension.inheritance.record.wrong_stele", "This stele cannot be recorded with that item");
        add("ascension.inheritance.record.interrupted", "Recording interrupted");
        add("ascension.inheritance.record.done", "You have recorded %1$s.");
        add("ascension.inheritance.record.purity", "Purity: %1$s");
        add("block.ascension.technique_stele", "Technique Stele");
        add("block.ascension.physique_stele", "Physique Stele");
        add("block.ascension.bloodline_stele", "Bloodline Stele");
        add("ascension.inheritance.tier.ordinary", "Ordinary");
        add("ascension.inheritance.tier.profound", "Profound");
        add("ascension.inheritance.tier.heaven", "Heaven");
        add("ascension.inheritance.tier.saint", "Saint");
        add("ascension.inheritance.tier.god", "God");
        add("ascension.inheritance.tier.heavens_path", "Heaven's Path");
        add("ascension.inheritance.structure.example_shrine", "Ruined Shrine");
        add("ascension.inheritance.bossbar", "[%1$s] %2$s   %3$s   Opens in %4$s");
        add("ascension.inheritance.gate_appeared", "An Inheritance gate has appeared: [%1$s] %2$s  %3$s %4$s");
        add("ascension.inheritance.gate_opens_in", "(opens in %1$s)");
        add("ascension.inheritance.gate_open", "The gate to %1$s is now open!  %2$s");
        add("ascension.inheritance.gate_collapsed", "The gate to %1$s has collapsed.");
        add("ascension.inheritance.gate_still_opening", "The gate is still opening... %1$s remaining");
        add("ascension.inheritance.gate_leads_nowhere", "This gate leads nowhere.");
        add("ascension.inheritance.gate_sealed", "The dungeon is sealed.");
        add("ascension.inheritance.dimension_full", "The Inheritance dimension is full.");
        add("ascension.inheritance.dungeon_collapses", "The dungeon collapses around you.");
        add("ascension.inheritance.claimant_exited", "The inheritance has been taken. Leave before the dungeon collapses.");
        add("ascension.inheritance.claimant_died", "The inheritor has fallen. The dungeon is collapsing.");
        add("ascension.inheritance.collapse_bar", "Dungeon collapses in %1$s");
        add("ascension.inheritance.blocker.gate_exists", "A gate already exists. Only one Inheritance gate can exist at a time.");
        add("ascension.inheritance.blocker.rebuilding", "That structure is still being rebuilt.");
        add("ascension.inheritance.rule.too_high", "Your cultivation is too high for this dungeon (Major Realm %1$s, limit %2$s)");
        add("ascension.inheritance.rule.too_low", "Your cultivation is too low for this dungeon (Major Realm %1$s, needs %2$s)");
        add("ascension.inheritance.rule.full", "This dungeon is full (%1$s players)");
        add("ascension.inheritance.stele.silent", "The stele is silent.");
        add("ascension.inheritance.stele.dormant", "The stele lies dormant.");
        add("ascension.inheritance.stele.nothing_left", "The stele has nothing left to give you.");
        add("ascension.inheritance.stele.claimed", "%1$s has claimed the inheritance of %2$s. Leave through the exit to seal it.");
        add("ascension.inheritance.stele.received", "You have received %1$s.");
        add("ascension.inheritance.grant.unknown_technique", "Unknown technique %1$s");
        add("ascension.inheritance.grant.already_technique", "You already know this technique");
        add("ascension.inheritance.grant.technique_failed", "The technique could not be learned");
        add("ascension.inheritance.grant.no_data", "No cultivation data");
        add("ascension.inheritance.grant.already_physique", "You already hold this physique");
        add("ascension.inheritance.grant.physique_blocked", "Your physique cannot evolve into this one");
        add("ascension.inheritance.grant.physique_failed", "The physique could not be taken");
        add("ascension.inheritance.grant.unknown_bloodline", "Unknown bloodline %1$s");
        add("ascension.inheritance.grant.bloodline_failed", "The bloodline could not be awakened");
        add("ascension.inheritance.command.unknown_structure", "Unknown structure '%1$s'");
        add("ascension.inheritance.command.none_ready", "No ready structure is listed under any tier");
        add("ascension.inheritance.command.spawned_open", "Gate to %1$s opened: %2$s (open)");
        add("ascension.inheritance.command.spawned_opening", "Gate to %1$s opened: %2$s (opens in %3$s)");
        add("ascension.inheritance.command.no_gate", "No active gate");
        add("ascension.inheritance.command.list_gate_open", "%1$s  %2$s  OPEN");
        add("ascension.inheritance.command.list_gate_opening", "%1$s  %2$s  opens in %3$s");
        add("ascension.inheritance.command.list_structure", "  %1$s [%2$s%3$s] %4$s");
        add("ascension.inheritance.command.unlisted", ", not listed in any tier");
        add("ascension.inheritance.command.state.ready", "ready");
        add("ascension.inheritance.command.state.rebuilding", "rebuilding");
        add("ascension.inheritance.command.state.unprepared", "not prepared");
        add("ascension.inheritance.command.no_opening_gate", "No opening gate");
        add("ascension.inheritance.command.collapsed", "Collapsed %1$s gate(s)");
        add("ascension.inheritance.command.random_failed", "Could not place a gate (one already exists, no eligible player, or no ready structure)");
        add("ascension.inheritance.command.reloaded", "Loaded %1$s structure definition(s)");
        add("ascension.inheritance.command.rebuilding", "Rebuilding %1$s");
        add("ascension.inheritance.command.cannot_enter", "Unknown, unprepared or rebuilding structure");
    }
}