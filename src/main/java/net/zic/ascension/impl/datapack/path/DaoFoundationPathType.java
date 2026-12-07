package net.zic.ascension.impl.datapack.path;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.zic.ascension.api.ascension.core.path.Path;
import net.zic.ascension.api.ascension.datapack.path.PathType;
import net.zic.ascension.impl.core.path.dao_foundation.DaoFoundationPath;
import net.zic.ascension.impl.core.path.realms.MajorRealmDefinition;

/**
 * The {@code ascension:dao_foundation_path} type. Fields:
 * {@code name}, {@code description}, {@code parent} (the parent path), {@code migration_tier} (optional, default 2, Normal:
 * the tier players who had the parent before foundations existed get for every major realm they hold) and {@code realms}
 * (one tier ladder per parent major realm; the last one is reused for later major realms). Each tier is a normal minor
 * realm plus {@code stat_scale} and {@code requires}.
 */
public class DaoFoundationPathType extends PathType {
    @Override
    public MapCodec<? extends Path<?>> codec() {
        return RecordCodecBuilder.<DaoFoundationPath>mapCodec(instance ->
                instance.group(
                        ComponentSerialization.CODEC.fieldOf("name").forGetter(path -> path.getName(null)),
                        ComponentSerialization.CODEC.fieldOf("description").forGetter(path -> path.getDescription(null)),
                        Identifier.CODEC.fieldOf("parent").forGetter(DaoFoundationPath::parent),
                        Codec.INT.optionalFieldOf("migration_tier", 2).forGetter(DaoFoundationPath::migrationTier),
                        MajorRealmDefinition.CODEC.listOf().fieldOf("realms").forGetter(DaoFoundationPath::getMajorRealmDefinitions)
                ).apply(instance, DaoFoundationPath::new)
        );
    }
}
