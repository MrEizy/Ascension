package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.ChatFormatting;
import net.minecraft.world.BossEvent;
import net.zic.ascension.AscCommonConfig;

import java.util.List;

public enum InheritanceTier {
    ORDINARY("ordinary", "Ordinary", 30.0D, 50, ChatFormatting.WHITE, BossEvent.BossBarColor.WHITE),
    PROFOUND("profound", "Profound", 60.0D, 30, ChatFormatting.GREEN, BossEvent.BossBarColor.GREEN),
    HEAVEN("heaven", "Heaven", 120.0D, 12, ChatFormatting.AQUA, BossEvent.BossBarColor.BLUE),
    SAINT("saint", "Saint", 240.0D, 5, ChatFormatting.LIGHT_PURPLE, BossEvent.BossBarColor.PURPLE),
    GOD("god", "God", 480.0D, 2, ChatFormatting.GOLD, BossEvent.BossBarColor.YELLOW),
    HEAVENS_PATH("heavens_path", "Heaven's Path", 720.0D, 1, ChatFormatting.RED, BossEvent.BossBarColor.RED);

    public final String id;
    public final String label;
    public final double defaultOpenMinutes;
    public final int defaultWeight;
    public final ChatFormatting textColor;
    public final BossEvent.BossBarColor barColor;

    InheritanceTier(String id, String label, double defaultOpenMinutes, int defaultWeight, ChatFormatting textColor,
                    BossEvent.BossBarColor barColor) {
        this.id = id;
        this.label = label;
        this.defaultOpenMinutes = defaultOpenMinutes;
        this.defaultWeight = defaultWeight;
        this.textColor = textColor;
        this.barColor = barColor;
    }

    public double openMinutes() {
        return AscCommonConfig.openMinutes(this);
    }

    public double stayOpenMinutes() {
        return AscCommonConfig.stayOpenMinutes(this);
    }

    public int weight() {
        return AscCommonConfig.weight(this);
    }

    public List<String> structureIds() {
        return AscCommonConfig.structureIds(this);
    }

    public String lootTablePath() {
        return "inheritance/" + id;
    }

    public static InheritanceTier parse(String name, InheritanceTier fallback) {
        if (name == null) {
            return fallback;
        }
        String key = name.trim().toLowerCase().replace(' ', '_').replace("'", "");
        for (InheritanceTier tier : values()) {
            if (tier.id.equals(key)) {
                return tier;
            }
        }
        return fallback;
    }
}
