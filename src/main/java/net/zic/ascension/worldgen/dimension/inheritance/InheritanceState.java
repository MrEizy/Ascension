package net.zic.ascension.worldgen.dimension.inheritance;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.zic.ascension.AscConsole;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class InheritanceState {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> READY = new HashSet<>();
    private static final Set<String> CLAIMED = new HashSet<>();
    private static final Map<String, Set<UUID>> MARKS = new HashMap<>();

    private InheritanceState() {
    }

    public static boolean isReady(String structure) {
        return READY.contains(structure);
    }

    public static void ready(String structure) {
        READY.add(structure);
        CLAIMED.remove(structure);
    }

    public static void unready(String structure) {
        READY.remove(structure);
    }

    public static boolean isClaimed(String structure) {
        return CLAIMED.contains(structure);
    }

    public static void claim(String structure) {
        CLAIMED.add(structure);
    }

    public static void addMark(String structure, UUID player) {
        MARKS.computeIfAbsent(structure, key -> new HashSet<>()).add(player);
    }

    public static boolean hasMark(String structure, UUID player) {
        Set<UUID> marked = MARKS.get(structure);
        return marked != null && marked.contains(player);
    }

    public static void clearMarks(String structure) {
        MARKS.remove(structure);
    }

    public static void clearAll() {
        READY.clear();
        CLAIMED.clear();
        MARKS.clear();
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("ascension_inheritance_state.json");
    }

    public static void save(MinecraftServer server) {
        JsonObject root = new JsonObject();
        JsonArray ready = new JsonArray();
        READY.forEach(ready::add);
        JsonArray claimed = new JsonArray();
        CLAIMED.forEach(claimed::add);
        JsonObject marks = new JsonObject();
        MARKS.forEach((structure, players) -> {
            JsonArray array = new JsonArray();
            players.forEach(uuid -> array.add(uuid.toString()));
            marks.add(structure, array);
        });
        root.add("ready", ready);
        root.add("claimed", claimed);
        root.add("marks", marks);
        try {
            Files.writeString(file(server), GSON.toJson(root));
        } catch (IOException exception) {
            AscConsole.log("Inheritance: could not save state: {}", exception.toString());
        }
    }

    public static void load(MinecraftServer server) {
        clearAll();
        Path file = file(server);
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (JsonElement element : root.getAsJsonArray("ready")) {
                READY.add(element.getAsString());
            }
            for (JsonElement element : root.getAsJsonArray("claimed")) {
                CLAIMED.add(element.getAsString());
            }
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("marks").entrySet()) {
                Set<UUID> players = new HashSet<>();
                for (JsonElement element : entry.getValue().getAsJsonArray()) {
                    players.add(UUID.fromString(element.getAsString()));
                }
                MARKS.put(entry.getKey(), players);
            }
        } catch (Exception exception) {
            AscConsole.log("Inheritance: could not load state: {}", exception.toString());
        }
    }
}