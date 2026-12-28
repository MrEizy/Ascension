package net.zic.ascension.worldgen.dimension.inheritance;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public record InheritanceRules(int minMajorRealm, int maxMajorRealm, int maxPlayers, double stayOpenMinutes,
                               boolean singleUse) {
    public static final InheritanceRules NONE = new InheritanceRules(0, -1, 0, -1.0D, false);

    public static InheritanceRules fromJson(JsonObject json) {
        if (json == null) {
            return NONE;
        }
        return new InheritanceRules(
                json.has("min_major_realm") ? json.get("min_major_realm").getAsInt() : 0,
                json.has("max_major_realm") ? json.get("max_major_realm").getAsInt() : -1,
                json.has("max_players") ? json.get("max_players").getAsInt() : 0,
                json.has("stay_open_minutes") ? json.get("stay_open_minutes").getAsDouble() : -1.0D,
                json.has("single_use") && json.get("single_use").getAsBoolean());
    }

    public Component check(ServerPlayer player, int playersInside) {
        int realm = InheritanceRealm.highestMajorRealm(player);
        if (maxMajorRealm >= 0 && realm > maxMajorRealm) {
            return Component.literal("Your cultivation is too high for this dungeon (Major Realm " + realm
                    + ", limit " + maxMajorRealm + ")");
        }
        if (minMajorRealm > 0 && realm < minMajorRealm) {
            return Component.literal("Your cultivation is too low for this dungeon (Major Realm " + realm
                    + ", needs " + minMajorRealm + ")");
        }
        if (maxPlayers > 0 && playersInside >= maxPlayers) {
            return Component.literal("This dungeon is full (" + maxPlayers + " players)");
        }
        return null;
    }
}
