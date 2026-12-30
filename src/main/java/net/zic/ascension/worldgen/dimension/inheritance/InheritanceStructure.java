package net.zic.ascension.worldgen.dimension.inheritance;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;

import java.util.ArrayList;
import java.util.List;

public record InheritanceStructure(String id, String displayName, InheritanceTier tier, boolean listed, int weight,
                                   double openMinutesOverride, BlockPos origin, Vec3i size, Vec3 arrival,
                                   float arrivalYaw, Vec3 exitTear, Vec3 exitNormal, String builtin, String template,
                                   List<Piece> pieces, String jigsawPool, String jigsawTarget, int jigsawDepth,
                                   String worldgenStructure,
                                   String lootTable, InheritanceSteleBlock.Kind steleKind, List<String> techniques,
                                   List<String> physiques, List<String> bloodlines, int bloodlinePurity,
                                   InheritanceRules rules, BlockPos placeOffset, boolean testStele) {

    public Component displayComponent() {
        return Component.translatableWithFallback(displayName, displayName);
    }

    public double openMinutes() {
        return openMinutesOverride >= 0.0D ? openMinutesOverride : tier.openMinutes();
    }

    public double stayOpenMinutes() {
        return rules.stayOpenMinutes() >= 0.0D ? rules.stayOpenMinutes() : tier.stayOpenMinutes();
    }

    public boolean contains(BlockPos pos) {
        return pos.getX() >= origin.getX() && pos.getX() < origin.getX() + size.getX()
                && pos.getY() >= origin.getY() && pos.getY() < origin.getY() + size.getY()
                && pos.getZ() >= origin.getZ() && pos.getZ() < origin.getZ() + size.getZ();
    }

    public List<String> pool(InheritanceSteleBlock.Kind kind) {
        return switch (kind) {
            case TECHNIQUE -> techniques;
            case PHYSIQUE -> physiques;
            case BLOODLINE -> bloodlines;
        };
    }

    public Vec3 arrivalPos() {
        return Vec3.atLowerCornerOf(origin).add(arrival);
    }

    public Vec3 fallbackExitCenter() {
        return Vec3.atLowerCornerOf(origin).add(exitTear);
    }

    public static InheritanceStructure fromJson(String fallbackId, JsonObject json, InheritanceTier tier, boolean listed) {
        String id = json.has("id") ? json.get("id").getAsString() : fallbackId;
        List<String> techniques = strings(json, "techniques");
        List<String> physiques = strings(json, "physiques");
        List<String> bloodlines = strings(json, "bloodlines");
        Vec3 originVec = vec(json, "origin", new Vec3(0.0D, 64.0D, 0.0D));
        Vec3 sizeVec = vec(json, "size", new Vec3(21.0D, 12.0D, 29.0D));
        return new InheritanceStructure(
                id,
                json.has("display_name") ? json.get("display_name").getAsString() : id,
                tier,
                listed,
                json.has("weight") ? json.get("weight").getAsInt() : 10,
                json.has("open_minutes") && !json.get("open_minutes").isJsonNull() ? json.get("open_minutes").getAsDouble() : -1.0D,
                BlockPos.containing(originVec),
                new Vec3i((int) sizeVec.x, (int) sizeVec.y, (int) sizeVec.z),
                vec(json, "arrival", new Vec3(0.5D, 1.0D, 2.5D)),
                json.has("arrival_yaw") ? json.get("arrival_yaw").getAsFloat() : 0.0F,
                vec(json, "exit_tear", new Vec3(0.5D, 2.445D, 4.5D)),
                vec(json, "exit_normal", new Vec3(0.0D, 0.0D, -1.0D)),
                json.has("builtin") ? json.get("builtin").getAsString() : null,
                json.has("template") ? json.get("template").getAsString() : null,
                pieces(json),
                json.has("jigsaw") ? json.getAsJsonObject("jigsaw").get("pool").getAsString() : null,
                json.has("jigsaw") && json.getAsJsonObject("jigsaw").has("target")
                        ? json.getAsJsonObject("jigsaw").get("target").getAsString() : "minecraft:empty",
                json.has("jigsaw") && json.getAsJsonObject("jigsaw").has("depth")
                        ? json.getAsJsonObject("jigsaw").get("depth").getAsInt() : 7,
                json.has("worldgen_structure") ? json.get("worldgen_structure").getAsString() : null,
                json.has("loot_table") ? json.get("loot_table").getAsString() : null,
                InheritanceSteleBlock.Kind.parse(json.has("stele") ? json.get("stele").getAsString() : null),
                techniques,
                physiques,
                bloodlines,
                json.has("bloodline_purity") ? json.get("bloodline_purity").getAsInt() : 1,
                InheritanceRules.fromJson(json.has("rules") ? json.getAsJsonObject("rules") : null),
                BlockPos.containing(vec(json, "place_offset", Vec3.ZERO)),
                json.has("test_stele") && json.get("test_stele").getAsBoolean());
    }

    private static List<Piece> pieces(JsonObject json) {
        List<Piece> result = new ArrayList<>();
        if (json.has("pieces")) {
            for (JsonElement element : json.getAsJsonArray("pieces")) {
                JsonObject piece = element.getAsJsonObject();
                Vec3 offset = piece.has("offset") ? vec(piece, "offset", Vec3.ZERO) : Vec3.ZERO;
                result.add(new Piece(piece.get("template").getAsString(), BlockPos.containing(offset),
                        rotation(piece.has("rotation") ? piece.get("rotation").getAsString() : "none")));
            }
        }
        return List.copyOf(result);
    }

    private static Rotation rotation(String name) {
        return switch (name.trim().toLowerCase()) {
            case "90", "clockwise_90" -> Rotation.CLOCKWISE_90;
            case "180", "clockwise_180" -> Rotation.CLOCKWISE_180;
            case "270", "counterclockwise_90" -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    public record Piece(String template, BlockPos offset, Rotation rotation) {
    }

    private static List<String> strings(JsonObject json, String key) {
        List<String> result = new ArrayList<>();
        if (json.has(key)) {
            for (JsonElement element : json.getAsJsonArray(key)) {
                result.add(element.getAsString());
            }
        }
        return List.copyOf(result);
    }

    private static Vec3 vec(JsonObject json, String key, Vec3 fallback) {
        if (!json.has(key)) {
            return fallback;
        }
        JsonArray array = json.getAsJsonArray(key);
        return new Vec3(array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
    }
}