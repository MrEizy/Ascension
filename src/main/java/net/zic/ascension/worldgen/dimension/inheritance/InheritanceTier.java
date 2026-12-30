package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.zic.ascension.AscCommonConfig;

import java.util.List;

public enum InheritanceTier {
    ORDINARY("ordinary", "Ordinary", 30.0D, 50, ChatFormatting.WHITE, BossEvent.BossBarColor.WHITE, 60),
    PROFOUND("profound", "Profound", 60.0D, 30, ChatFormatting.GREEN, BossEvent.BossBarColor.GREEN, 50),
    HEAVEN("heaven", "Heaven", 120.0D, 12, ChatFormatting.AQUA, BossEvent.BossBarColor.BLUE, 40),
    SAINT("saint", "Saint", 240.0D, 5, ChatFormatting.LIGHT_PURPLE, BossEvent.BossBarColor.PURPLE, 30),
    GOD("god", "God", 480.0D, 2, ChatFormatting.GOLD, BossEvent.BossBarColor.YELLOW, 20),
    HEAVENS_PATH("heavens_path", "Heaven's Path", 720.0D, 1, ChatFormatting.RED, BossEvent.BossBarColor.RED, 10);

    public final String id;
    public final String label;
    public final double defaultOpenMinutes;
    public final int defaultWeight;
    public final ChatFormatting textColor;
    public final BossEvent.BossBarColor barColor;
    public final int defaultCollapseSeconds;

    InheritanceTier(String id, String label, double defaultOpenMinutes, int defaultWeight, ChatFormatting textColor,
                    BossEvent.BossBarColor barColor, int defaultCollapseSeconds) {
        this.id = id;
        this.label = label;
        this.defaultOpenMinutes = defaultOpenMinutes;
        this.defaultWeight = defaultWeight;
        this.textColor = textColor;
        this.barColor = barColor;
        this.defaultCollapseSeconds = defaultCollapseSeconds;
    }

    public Component displayComponent() {
        return Component.translatableWithFallback("ascension.inheritance.tier." + id, label);
    }

    public int collapseSeconds() {
        return AscCommonConfig.collapseSeconds(this);
    }

    public int recordSeconds() {
        return AscCommonConfig.recordSeconds(this);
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