package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Enum codec helper: serialized name is the lower-case enum name (e.g. RADIAL_OUT -> "radial_out"). */
public interface FxEnum extends StringRepresentable {
    @Override
    default String getSerializedName() {
        return ((Enum<?>) this).name().toLowerCase(Locale.ROOT);
    }

    static <E extends Enum<E> & FxEnum> Codec<E> codec(Class<E> type) {
        return StringRepresentable.fromEnum(type::getEnumConstants);
    }
}