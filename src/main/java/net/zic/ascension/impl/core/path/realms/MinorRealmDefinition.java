package net.zic.ascension.impl.core.path.realms;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.zic.ascension.api.ascension.core.path.realm.RealmDefinition;
import net.zic.ascension.api.ascension.core.path.realm.TribulationMode;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * One minor realm of a major realm in a path JSON ({@code minor_realms}). For a Dao Foundation path a minor realm is a tier.
 *
 * @param name                  the minor realm name
 * @param tribulation           the tribulation that guards breaking through out of it, if any
 * @param tribulationMode       whether that tribulation starts on its own or is triggered
 * @param breakthroughBehaviour how breaking through happens once the bar is full
 * @param maxProgress           the progress needed to fill the bar ({@code progress})
 * @param statScale             Dao Foundation paths only: while this tier is held, the parent's foundation scaled stats for this
 *                              major realm are multiplied by {@code 1 + stat_scale}
 * @param authority             Dao Foundation paths only: authority stages (minor realms) the parent's channel gains while this
 *                              tier is held in the parent's current major realm, negative for a weak foundation (default 0)
 * @param requires              Dao Foundation paths only: what must hold to break through into this tier
 */
public record MinorRealmDefinition(
        Component name,
        Identifier tribulation,
        TribulationMode tribulationMode,
        BreakthroughBehaviour breakthroughBehaviour,
        double maxProgress,
        double statScale,
        double authority,
        Optional<DaoFoundationRequirement> requires) implements RealmDefinition {
    @Override
    public Component getName() {
        return name;
    }

    @Override
    public @Nullable Identifier getTribulationId() {
        return tribulation;
    }

    @Override
    public TribulationMode getTribulationMode() {
        return tribulationMode;
    }

    @Override
    public double getMaxProgression() {
        return maxProgress;
    }

    public static Codec<MinorRealmDefinition> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                            ComponentSerialization.CODEC.fieldOf("name").forGetter(MinorRealmDefinition::name),
                            Codec.DOUBLE.fieldOf("progress").forGetter(MinorRealmDefinition::maxProgress),
                            Identifier.CODEC.optionalFieldOf("tribulation").forGetter(
                                    obj-> Optional.ofNullable(obj.tribulation)),
                            TribulationMode.CODEC.optionalFieldOf("tribulation_mode", TribulationMode.AUTO).forGetter(MinorRealmDefinition::tribulationMode),
                            Codec.either(Codec.INT,Codec.STRING).optionalFieldOf("breakthrough_behaviour", Either.right("instant")).forGetter(
                                    obj->{
                                        if(obj.breakthroughBehaviour == BreakthroughBehaviour.INSTANT) return Either.right("instant");
                                        else if(obj.breakthroughBehaviour == BreakthroughBehaviour.NONE) return Either.right("none");
                                        return Either.left(obj.breakthroughBehaviour.delayTicks());
                                    }
                            ),
                            Codec.DOUBLE.optionalFieldOf("stat_scale", 0.0D).forGetter(MinorRealmDefinition::statScale),
                            Codec.DOUBLE.optionalFieldOf("authority", 0.0D).forGetter(MinorRealmDefinition::authority),
                            DaoFoundationRequirement.CODEC.optionalFieldOf("requires").forGetter(MinorRealmDefinition::requires)
                    ).apply(instance, (name,progress,reference,tribulationMode,behaviour,statScale,authority,requires)->
                            new
                                    MinorRealmDefinition(
                                    name,
                                    reference.orElse(null),
                                    tribulationMode,
                                    behaviour.map(BreakthroughBehaviour::new,type->type.equals("instant") ? BreakthroughBehaviour.INSTANT:BreakthroughBehaviour.NONE),
                                    progress,
                                    statScale,
                                    authority,
                                    requires
                            )
                    )

            );
}
