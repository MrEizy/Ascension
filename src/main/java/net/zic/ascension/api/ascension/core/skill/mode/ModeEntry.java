package net.zic.ascension.api.ascension.core.skill.mode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.NullMarked;

import java.util.Optional;

/**
 * One mode on a cultivation manual's mode wheel (Shift + the skill wheel key). Pressing the manual's hotbar slot casts the
 * picked mode's skill, so how the mode runs comes from that skill: a channel active skill is held, an instant
 * {@code toggle_passive} toggles, and toggling a passive with a {@code duration} is timed. Listed in the shared default set
 * ({@code skill_system/cultivation_modes/default.json}) or in a manual's own {@code modes}, where an entry with the id of a
 * default mode overrides only the fields it names. Read by ManualModeService.
 *
 * @param id              the mode's id, which a manual's entry uses to override a default mode
 * @param name            the name shown on the wheel, or the mode skill's name if absent
 * @param skill           the skill cast when the slot key is pressed with this mode picked, or the manual itself if absent
 * @param requiresFullBar the mode can only be picked and used while the manual's path has a full bar (Breakthrough)
 * @param activeWhile     a state that, while it holds, lights the mode up on the wheel to show it is switched on
 *                        ({@code cultivation_suppressed}: Dao Foundation building is on; {@code manual_enabled}: the manual
 *                        skill itself is toggled on, as a body manual's tempering; {@code skill_enabled}: the passive the
 *                        mode's skill toggles is on, as Reaper's Veil)
 */
@NullMarked
public record ModeEntry(
        Identifier id,
        Optional<Component> name,
        Optional<Identifier> skill,
        Optional<Boolean> requiresFullBar,
        Optional<ActiveWhile> activeWhile
) {
    public static final Codec<ModeEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("id").forGetter(ModeEntry::id),
            ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(ModeEntry::name),
            Identifier.CODEC.optionalFieldOf("skill").forGetter(ModeEntry::skill),
            Codec.BOOL.optionalFieldOf("requires_full_bar").forGetter(ModeEntry::requiresFullBar),
            ActiveWhile.CODEC.optionalFieldOf("active_while").forGetter(ModeEntry::activeWhile)
    ).apply(instance, ModeEntry::new));

    /**
     * This entry laid over {@code base}: every field this entry names wins, the rest come from {@code base}.
     */
    public ModeEntry mergedOnto(ModeEntry base) {
        return new ModeEntry(
                id,
                name.isPresent() ? name : base.name,
                skill.isPresent() ? skill : base.skill,
                requiresFullBar.isPresent() ? requiresFullBar : base.requiresFullBar,
                activeWhile.isPresent() ? activeWhile : base.activeWhile
        );
    }

    public boolean needsFullBar() {
        return requiresFullBar.orElse(false);
    }

    /**
     * The states a mode can show as switched on ({@code active_while}). ManualModeService.isActive checks them.
     */
    public enum ActiveWhile implements StringRepresentable {
        CULTIVATION_SUPPRESSED("cultivation_suppressed"),
        MANUAL_ENABLED("manual_enabled"),
        SKILL_ENABLED("skill_enabled");

        public static final Codec<ActiveWhile> CODEC = StringRepresentable.fromEnum(ActiveWhile::values);

        private final String name;

        ActiveWhile(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
