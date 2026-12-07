package net.zic.ascension.impl.core.skill.mode;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.zic.ascension.api.ascension.core.CoreAttachments;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.qi_coating.QiCoatingChannel;
import net.zic.ascension.api.ascension.core.skill.castable.CastingSkillInstance;
import net.zic.ascension.api.ascension.core.skill.castable.SkillSlot;
import net.zic.ascension.api.ascension.core.skill.Skill;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.mode.ManualSkill;
import net.zic.ascension.api.ascension.core.skill.mode.ModeEntry;
import net.zic.ascension.api.ascension.core.skill.mode.ModeSet;
import net.zic.ascension.api.ascension.core.skill.toggleable.ToggleableSkills;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.common.data_attachements.AscensionAttachments;
import net.zic.ascension.impl.core.skill.castable.ActiveSkill;
import net.zic.ascension.impl.core.skill.castable.QiCoatingSelectionService;
import net.zic.ascension.impl.core.skill.castable.SkillActions;
import net.zic.ascension.skill_casting.SkillCastHandler;
import net.zic.ascension.util.CultivationUtil;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The modes of cultivation manuals: which modes a manual offers (the default set merged with its own), which one the player
 * picked, what pressing the manual's slot casts, and the mode skills a manual grants. Called by ActiveSkill and
 * BodyCultivationSkill (grants), SkillCastHandler (the slot redirect), the Breakthrough action and the mode wheel. The
 * wheel also opens over Qi Coating skills, whose modes are the elements (wheelModes, wheelPick, select).
 */
@NullMarked
public final class ManualModeService {
    private ManualModeService() {
    }

    /**
     * The options on the mode wheel of a hotbar skill: a manual's modes, or a Qi Coating skill's elements (one mode per
     * element the origin can pick, see QiCoatingSelectionService.modes). Empty for a skill without a wheel.
     */
    public static List<ModeEntry> wheelModes(Identifier skillId, @Nullable OriginSource source, RegistryAccess access) {
        ManualSkill manual = manual(skillId, access);
        if (manual != null && manual.isManual()) {
            return modes(manual, access);
        }
        Optional<QiCoatingChannel> channel = QiCoatingSelectionService.channelOfCastable(skillId, access);
        return channel.isEmpty() || source == null ? List.of() : QiCoatingSelectionService.modes(source, channel.get(), access);
    }

    //whether the skill opens a mode wheel (Shift + the skill wheel key): a manual or a Qi Coating skill
    public static boolean hasWheel(Identifier skillId, RegistryAccess access) {
        ManualSkill manual = manual(skillId, access);
        return manual != null && manual.isManual() || QiCoatingSelectionService.channelOfCastable(skillId, access).isPresent();
    }

    /**
     * The id of the wheel option the entity has picked for a skill: the manual's picked mode, or the coating element the
     * channel shows (the stored pick while it is still offered, else the first). Null when there is nothing to pick.
     */
    public static @Nullable Identifier wheelPick(LivingEntity entity, Identifier skillId, List<ModeEntry> modes) {
        RegistryAccess access = entity.registryAccess();
        ManualSkill manual = manual(skillId, access);
        if (manual != null && manual.isManual()) {
            ModeEntry entry = picked(entity, skillId, manual);
            return entry == null ? null : entry.id();
        }
        Optional<QiCoatingChannel> channel = QiCoatingSelectionService.channelOfCastable(skillId, access);
        if (channel.isEmpty() || modes.isEmpty()) {
            return null;
        }
        Optional<Identifier> stored = entity.getData(CoreAttachments.QI_COATING_SELECTION).get(channel.get());
        return stored.isPresent() && find(modes, stored.get()) != null ? stored.get() : modes.getFirst().id();
    }

    /**
     * The modes the manual offers, in wheel order: its shared set ({@code mode_set}, else the manual type's own), each merged
     * with the manual's entry of the same id, then the manual's new modes. Only the manual's own modes when it turns the default set off.
     */
    public static List<ModeEntry> modes(ManualSkill manual, RegistryAccess access) {
        List<ModeEntry> own = manual.manual().modes();
        if (!manual.manual().useDefaultModes()) {
            return own;
        }
        Identifier setId = manual.manual().modeSet().orElse(manual.defaultModeSet());
        ModeSet defaults = CoreRegistries.safeAccess(CoreRegistries.CULTIVATION_MODE_SET_REGISTRY, setId, access);
        if (defaults == null || defaults.modes().isEmpty()) {
            return own;
        }
        List<ModeEntry> result = new ArrayList<>(defaults.modes().size() + own.size());
        for (int i = 0; i < defaults.modes().size(); i++) {
            ModeEntry base = defaults.modes().get(i);
            ModeEntry override = find(own, base.id());
            result.add(override == null ? base : override.mergedOnto(base));
        }
        for (int i = 0; i < own.size(); i++) {
            ModeEntry entry = own.get(i);
            if (find(defaults.modes(), entry.id()) == null) {
                result.add(entry);
            }
        }
        return result;
    }

    public static Optional<ModeEntry> mode(ManualSkill manual, Identifier modeId, RegistryAccess access) {
        return Optional.ofNullable(find(modes(manual, access), modeId));
    }

    /**
     * The name shown on the wheel: the entry's own name, else its skill's name, else the manual's name.
     */
    public static Component displayName(ModeEntry entry, Identifier manualId, RegistryAccess access) {
        if (entry.name().isPresent()) {
            return entry.name().get();
        }
        Skill<?> skill = CoreRegistries.safeAccess(CoreRegistries.SKILL_REGISTRY, entry.skill().orElse(manualId), access);
        return skill == null ? Component.translatable("ascension.mode.unknown") : skill.getName();
    }

    /**
     * Stores the player's pick on a skill's mode wheel, if they own the skill and it offers the option: a manual's mode, or a
     * Qi Coating skill's element (which also switches a coating that is on, QiCoatingSelectionService.select).
     */
    public static void select(ServerPlayer player, Identifier manualId, Identifier modeId) {
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(player);
        if (source == null || !AscensionOriginSourceHelper.hasSkill(source, manualId)) {
            return;
        }
        Optional<QiCoatingChannel> channel = QiCoatingSelectionService.channelOfCastable(manualId, player.registryAccess());
        if (channel.isPresent()) {
            QiCoatingSelectionService.select(player, channel.get(), modeId);
            return;
        }
        ManualSkill manual = manual(manualId, player.registryAccess());
        if (manual == null || mode(manual, modeId, player.registryAccess()).isEmpty()) {
            return;
        }
        player.getData(CoreAttachments.MANUAL_MODE_SELECTION).set(manualId, modeId);
        player.syncData(CoreAttachments.MANUAL_MODE_SELECTION);
    }

    /**
     * Casts a switchable mode (one with {@code active_while}) clicked on the open mode wheel, without changing the picked
     * mode, so the player can switch Dao Foundation or Tempering on and off and see it without closing the wheel. Only those
     * modes, only while the player owns the manual and isn't already casting, and through the normal cast so cooldowns and
     * costs still apply. Called by ServerboundCastManualModePacket.
     */
    public static void castFromWheel(ServerPlayer player, Identifier manualId, Identifier modeId) {
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(player);
        RegistryAccess access = player.registryAccess();
        ManualSkill manual = manual(manualId, access);
        if (source == null || manual == null || !manual.isManual() || !AscensionOriginSourceHelper.hasSkill(source, manualId)) {
            return;
        }
        ModeEntry entry = find(modes(manual, access), modeId);
        if (entry == null || entry.activeWhile().isEmpty() || (entry.needsFullBar() && !barFull(player, manual))) {
            return;
        }
        SkillCastHandler handler = player.getData(AscensionAttachments.ASCENSION_SKILL_CAST_HANDLER);
        if (handler.getCastingSkill() != null) {
            return;
        }
        Identifier target = entry.skill().orElse(manualId);
        if (!AscensionOriginSourceHelper.hasSkill(source, target)) {
            return;
        }
        //the manual itself (Tempering) casts from its slot like a slot press; a mode skill has no slot
        SkillSlot<?, ?> slot = target.equals(manualId) ? handler.findSlot(manualId) : null;
        CastingSkillInstance<?, ?, ?> cast = slot != null ? slot.createCast(access) : CastingSkillInstance.create(player, target, access);
        if (cast != null) {
            handler.getCaster().startCast(cast);
        }
    }

    /**
     * The mode picked for the manual: the stored pick while the manual still offers it, otherwise the first mode
     * (Cultivation in the default set, Tempering in the body set). Null only for a manual with no modes at all.
     */
    public static @Nullable ModeEntry picked(LivingEntity entity, Identifier manualId, ManualSkill manual) {
        List<ModeEntry> modes = modes(manual, entity.registryAccess());
        if (modes.isEmpty()) {
            return null;
        }
        Optional<Identifier> stored = entity.getData(CoreAttachments.MANUAL_MODE_SELECTION).get(manualId);
        if (stored.isPresent()) {
            ModeEntry entry = find(modes, stored.get());
            if (entry != null) {
                return entry;
            }
        }
        return modes.getFirst();
    }

    /**
     * What pressing a hotbar slot casts. The slot's own skill unless it is a manual whose picked mode names another skill.
     * Null when the picked mode needs a full bar and the manual's path doesn't have one, so nothing is cast. Runs on both
     * sides from the synced pick, so the client predicts the same cast as the server.
     */
    public static @Nullable Identifier castTarget(Player player, Identifier slotSkillId) {
        RegistryAccess access = player.registryAccess();
        ManualSkill manual = manual(slotSkillId, access);
        if (manual == null || !manual.isManual()) {
            return slotSkillId;
        }
        ModeEntry entry = picked(player, slotSkillId, manual);
        if (entry == null) {
            return slotSkillId;
        }
        if (entry.needsFullBar() && !barFull(player, manual)) {
            return null;
        }
        return entry.skill().orElse(slotSkillId);
    }

    /**
     * Whether a mode is switched on for the entity right now ({@code active_while}), so the wheel can light it up. Works on
     * the client too: cultivation suppression and skill data are synced.
     *
     * @param source the entity's origin (the client's own on the client), for {@code manual_enabled}
     */
    public static boolean isActive(ModeEntry entry, LivingEntity entity, @Nullable OriginSource source, Identifier manualId) {
        return entry.activeWhile().map(state -> switch (state) {
            case CULTIVATION_SUPPRESSED -> CultivationUtil.isCultivationSuppressed(entity);
            case MANUAL_ENABLED -> source != null && ToggleableSkills.isEnabled(AscensionOriginSourceHelper.getSkill(source, manualId));
            case SKILL_ENABLED -> source != null && toggledPassiveEnabled(entry, source, entity.registryAccess());
        }).orElse(false);
    }

    //checked each frame by the wheel
    private static boolean toggledPassiveEnabled(ModeEntry entry, OriginSource source, RegistryAccess access) {
        Identifier passive = entry.skill().isPresent() ? toggledPassive(entry.skill().get(), access) : null;
        return passive != null && ToggleableSkills.isEnabled(AscensionOriginSourceHelper.getSkill(source, passive));
    }

    /**
     * The passive a mode skill switches with {@code toggle_passive} (Reaper's Veil), or null if it switches none. Also used by
     * ManualAbsorption to keep such a passive out of the skill list while its manual is owned.
     */
    public static @Nullable Identifier toggledPassive(Identifier modeSkill, RegistryAccess access) {
        if (!(CoreRegistries.safeAccess(CoreRegistries.SKILL_REGISTRY, modeSkill, access) instanceof ActiveSkill active)) {
            return null;
        }
        List<SkillAction> actions = active.actions();
        for (int i = 0; i < actions.size(); i++) {
            if (actions.get(i) instanceof SkillActions.TogglePassive toggle) {
                return toggle.skill();
            }
        }
        return null;
    }

    /**
     * Whether the manual's path has a full bar it can break through (Breakthrough's requirement).
     */
    public static boolean barFull(LivingEntity entity, ManualSkill manual) {
        Optional<Identifier> path = manual.manualPath();
        if (path.isEmpty()) {
            return false;
        }
        OriginSource source = AscensionOriginSourceHelper.getEntitySource(entity);
        PathInstance<?> instance = source == null ? null : AscensionOriginSourceHelper.getPathInstance(source, path.get());
        return instance != null && instance.canBreakthrough();
    }

    /**
     * The path of the manual in the caster's selected hotbar slot: the path a Breakthrough cast without its own path breaks
     * through, since Breakthrough is cast from that manual's slot. Empty for mobs and for slots without a manual.
     */
    public static Optional<Identifier> selectedManualPath(LivingEntity caster) {
        if (!(caster instanceof Player player)) {
            return Optional.empty();
        }
        SkillCastHandler handler = player.getExistingDataOrNull(AscensionAttachments.ASCENSION_SKILL_CAST_HANDLER);
        Identifier slotSkill = handler == null ? null : handler.getSkill(handler.getSelectedSlot());
        ManualSkill manual = slotSkill == null ? null : manual(slotSkill, player.registryAccess());
        return manual == null ? Optional.empty() : manual.manualPath();
    }

    public static @Nullable ManualSkill manual(Identifier skillId, RegistryAccess access) {
        return CoreRegistries.safeAccess(CoreRegistries.SKILL_REGISTRY, skillId, access) instanceof ManualSkill manual ? manual : null;
    }

    /**
     * Called when a manual is added to an origin: gives every mode skill the manual offers (owned by the manual, so they go
     * when it goes) and applies its always-on effect.
     */
    public static void onManualAdded(OriginSource source, Identifier manualId, ManualSkill manual) {
        setModeSkills(source, manualId, manual, true);
        manual.manual().applyEffect(source, manualId);
    }

    public static void onManualRemoved(OriginSource source, Identifier manualId, ManualSkill manual) {
        setModeSkills(source, manualId, manual, false);
        manual.manual().removeEffect(source, manualId);
    }

    private static void setModeSkills(OriginSource source, Identifier manualId, ManualSkill manual, boolean granted) {
        List<ModeEntry> modes = modes(manual, source.getRegistryAccess());
        for (int i = 0; i < modes.size(); i++) {
            Optional<Identifier> skill = modes.get(i).skill();
            if (skill.isEmpty() || skill.get().equals(manualId)) {
                continue;
            }
            if (granted) {
                AscensionOriginSourceHelper.addSkill(source, skill.get(), manualId);
            } else {
                AscensionOriginSourceHelper.removeSkill(source, skill.get(), manualId);
            }
        }
    }

    private static @Nullable ModeEntry find(List<ModeEntry> entries, Identifier id) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id().equals(id)) {
                return entries.get(i);
            }
        }
        return null;
    }
}
