package net.zic.ascension.worldgen.dimension.inheritance;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscCommonConfig;
import net.zic.ascension.AscConsole;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.spacetear.SpaceTearService;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class InheritanceGates {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Random RANDOM = new Random();
    private static final Map<UUID, Gate> GATES = new LinkedHashMap<>();
    private static final Map<UUID, String> INSIDE = new HashMap<>();
    private static MinecraftServer current;
    private static long spawnTimer;

    public static final class Gate {
        public final UUID id;
        public final String structureId;
        public final ResourceKey<Level> dimension;
        public final Vec3 center;
        public final Vec3 normal;
        public long startTick;
        public final long openTicks;
        public boolean opened;
        public long openedTick;
        ServerBossEvent bar;

        Gate(UUID id, String structureId, ResourceKey<Level> dimension, Vec3 center, Vec3 normal, long startTick,
             long openTicks) {
            this.id = id;
            this.structureId = structureId;
            this.dimension = dimension;
            this.center = center;
            this.normal = normal;
            this.startTick = startTick;
            this.openTicks = openTicks;
        }
    }

    private InheritanceGates() {
    }

    public static Component spawnBlocker(InheritanceStructure structure) {
        if (!GATES.isEmpty()) {
            return Component.translatable("ascension.inheritance.blocker.gate_exists");
        }
        if (!InheritanceStructures.isReady(structure.id()) || InheritanceState.isClaimed(structure.id())) {
            return Component.translatable("ascension.inheritance.blocker.rebuilding");
        }
        return null;
    }

    public static Gate spawn(ServerLevel level, Vec3 center, Vec3 normal, InheritanceStructure structure,
                             double openMinutesOverride) {
        if (spawnBlocker(structure) != null) {
            return null;
        }
        MinecraftServer server = level.getServer();
        long now = server.overworld().getGameTime();
        double minutes = openMinutesOverride >= 0.0D ? openMinutesOverride : structure.openMinutes();
        long openTicks = Math.round(minutes * 1200.0D);

        Gate gate = new Gate(UUID.randomUUID(), structure.id(), level.dimension(), center, normal, now, openTicks);
        if (openTicks <= 0) {
            gate.opened = true;
            gate.openedTick = now;
        }
        GATES.put(gate.id, gate);
        openTear(level, gate);

        Component opensIn = gate.opened ? Component.empty()
                : Component.translatable("ascension.inheritance.gate_opens_in", format(openTicks)).withStyle(ChatFormatting.GRAY);
        server.getPlayerList().broadcastSystemMessage(Component.translatable("ascension.inheritance.gate_appeared",
                structure.tier().displayComponent().copy().withStyle(structure.tier().textColor),
                structure.displayComponent().copy().withStyle(structure.tier().textColor),
                Component.literal(describe(gate)).withStyle(ChatFormatting.GRAY),
                opensIn), false);
        if (!gate.opened) {
            updateBar(server, gate, structure, 0L);
        }
        saveGates(server);
        AscConsole.log("Inheritance gate {} ({}) spawned at {}", gate.id, structure.id(), describe(gate));
        return gate;
    }

    private static void openTear(ServerLevel level, Gate gate) {
        long total = Math.max(gate.openTicks, 72L);
        long start = gate.opened && gate.openTicks < 72L ? gate.startTick - total : gate.startTick;
        SpaceTearService.openGateTear(level, gate.id, gate.center, gate.normal, start, total, gate.structureId);
    }

    public static boolean trySpawnRandom(MinecraftServer server) {
        if (!GATES.isEmpty() || server.getPlayerList().getPlayerCount() < AscCommonConfig.minPlayersOnline()) {
            return false;
        }
        Set<String> dimensions = AscCommonConfig.spawnDimensions();
        List<ServerPlayer> anchors = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isAlive() && !player.isSpectator()
                    && dimensions.contains(((ServerLevel) player.level()).dimension().identifier().toString())) {
                anchors.add(player);
            }
        }
        InheritanceStructure structure = pickStructure();
        if (anchors.isEmpty() || structure == null) {
            return false;
        }
        ServerPlayer anchor = anchors.get(RANDOM.nextInt(anchors.size()));
        ServerLevel level = (ServerLevel) anchor.level();
        int min = AscCommonConfig.minDistance();
        int max = AscCommonConfig.maxDistance();

        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            double distance = min + RANDOM.nextDouble() * (max - min);
            int x = (int) Math.floor(anchor.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(anchor.getZ() + Math.sin(angle) * distance);
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (!level.getFluidState(top.below()).isEmpty()) {
                continue;
            }
            double facing = RANDOM.nextDouble() * Math.PI * 2.0D;
            return spawn(level, new Vec3(x + 0.5D, top.getY() + SpaceTearService.FLOOR_TO_CENTER, z + 0.5D),
                    new Vec3(Math.cos(facing), 0.0D, Math.sin(facing)), structure, -1.0D) != null;
        }
        return false;
    }

    public static InheritanceStructure pickStructure() {
        Set<String> seen = new HashSet<>();
        Map<InheritanceTier, List<InheritanceStructure>> byTier = new LinkedHashMap<>();
        int total = 0;
        for (InheritanceTier tier : InheritanceTier.values()) {
            List<InheritanceStructure> pool = InheritanceStructures.candidates(tier, seen);
            if (!pool.isEmpty() && tier.weight() > 0) {
                byTier.put(tier, pool);
                total += tier.weight();
            }
        }
        if (total <= 0) {
            return null;
        }
        int roll = RANDOM.nextInt(total);
        for (Map.Entry<InheritanceTier, List<InheritanceStructure>> entry : byTier.entrySet()) {
            roll -= entry.getKey().weight();
            if (roll < 0) {
                List<InheritanceStructure> pool = entry.getValue();
                int weightTotal = pool.stream().mapToInt(InheritanceStructure::weight).sum();
                int pick = RANDOM.nextInt(weightTotal);
                for (InheritanceStructure structure : pool) {
                    pick -= structure.weight();
                    if (pick < 0) {
                        return structure;
                    }
                }
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (AscCommonConfig.enabled() && GATES.isEmpty() && ++spawnTimer >= AscCommonConfig.spawnIntervalTicks()) {
            spawnTimer = 0L;
            trySpawnRandom(server);
        }
        if (GATES.isEmpty() || server.getTickCount() % 20 != 0) {
            return;
        }
        long now = server.overworld().getGameTime();
        for (Gate gate : new ArrayList<>(GATES.values())) {
            InheritanceStructure structure = InheritanceStructures.get(gate.structureId);
            if (!gate.opened) {
                long elapsed = now - gate.startTick;
                if (elapsed >= gate.openTicks) {
                    markOpened(server, gate, structure, now);
                } else {
                    updateBar(server, gate, structure, elapsed);
                }
            } else if (structure != null && structure.stayOpenMinutes() > 0.0D
                    && now - gate.openedTick >= Math.round(structure.stayOpenMinutes() * 1200.0D)) {
                server.getPlayerList().broadcastSystemMessage(Component.translatable("ascension.inheritance.gate_collapsed",
                        structure.displayComponent()).withStyle(ChatFormatting.GRAY), false);
                collapse(server, gate);
            }
        }
    }

    private static void markOpened(MinecraftServer server, Gate gate, InheritanceStructure structure, long now) {
        gate.opened = true;
        gate.openedTick = now;
        removeBar(gate);
        ChatFormatting color = structure != null ? structure.tier().textColor : ChatFormatting.WHITE;
        server.getPlayerList().broadcastSystemMessage(Component.translatable("ascension.inheritance.gate_open",
                nameOf(structure, gate.structureId).copy().withStyle(color), describe(gate)), false);
        saveGates(server);
    }

    private static void updateBar(MinecraftServer server, Gate gate, InheritanceStructure structure, long elapsed) {
        InheritanceTier tier = structure != null ? structure.tier() : InheritanceTier.ORDINARY;
        if (gate.bar == null) {
            gate.bar = new ServerBossEvent(UUID.randomUUID(),  Component.empty(), tier.barColor, BossEvent.BossBarOverlay.PROGRESS);
        }
        long remaining = Math.max(0L, gate.openTicks - elapsed);
        gate.bar.setName(Component.translatable("ascension.inheritance.bossbar", tier.displayComponent(),
                nameOf(structure, gate.structureId), describe(gate), format(remaining)).withStyle(tier.textColor));
        gate.bar.setProgress(gate.openTicks <= 0 ? 1.0F : Math.min(1.0F, Math.max(0.0F, (float) elapsed / gate.openTicks)));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            gate.bar.addPlayer(player);
        }
    }

    private static Component nameOf(InheritanceStructure structure, String id) {
        return structure != null ? structure.displayComponent() : Component.literal(id);
    }

    private static void removeBar(Gate gate) {
        if (gate.bar != null) {
            gate.bar.removeAllPlayers();
            gate.bar.setVisible(false);
            gate.bar = null;
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            for (Gate gate : GATES.values()) {
                if (gate.bar != null) {
                    gate.bar.addPlayer(player);
                }
            }
        }
    }

    public static void enter(MinecraftServer server, ServerPlayer player, UUID gateId, Vec3 tearNormal, double previousSide) {
        Gate gate = GATES.get(gateId);
        if (gate == null) {
            return;
        }
        Vec3 cameFrom = tearNormal.scale(Math.signum(previousSide));
        InheritanceStructure structure = InheritanceStructures.get(gate.structureId);
        if (structure == null) {
            InheritanceCompat.actionBar(player, Component.translatable("ascension.inheritance.gate_leads_nowhere"));
            SpaceTearService.repel(player, cameFrom);
            return;
        }
        if (!gate.opened) {
            long remaining = Math.max(0L, gate.openTicks - (server.overworld().getGameTime() - gate.startTick));
            InheritanceCompat.actionBar(player, Component.translatable("ascension.inheritance.gate_still_opening", format(remaining)));
            SpaceTearService.repel(player, cameFrom);
            return;
        }
        ServerLevel to = server.getLevel(InheritanceDimension.KEY);
        if (to == null || !InheritanceStructures.isReady(structure.id())
                || InheritanceState.isClaimed(structure.id())) {
            InheritanceCompat.actionBar(player, Component.translatable("ascension.inheritance.gate_sealed"));
            SpaceTearService.repel(player, cameFrom);
            return;
        }
        if (to.players().size() >= AscCommonConfig.maxPlayersInDimension()) {
            InheritanceCompat.actionBar(player, Component.translatable("ascension.inheritance.dimension_full").withStyle(ChatFormatting.RED));
            SpaceTearService.repel(player, cameFrom);
            return;
        }
        Component denial = structure.rules().check(player, countInside(structure.id()));
        if (denial != null) {
            InheritanceCompat.actionBar(player, denial.copy().withStyle(ChatFormatting.RED));
            SpaceTearService.repel(player, cameFrom);
            return;
        }
        SpaceTearService.rememberReturn(player, player.position().add(cameFrom.scale(2.0D)));
        INSIDE.put(player.getUUID(), structure.id());
        SpaceTearService.teleport(player, to, InheritanceStructures.arrival(structure), structure.arrivalYaw(), 0.0F);
        AscConsole.log("{} entered Inheritance structure {}", player.getName().getString(), structure.id());
        if (structure.rules().singleUse()) {
            collapse(server, gate);
        }
    }

    public static void exit(MinecraftServer server, ServerPlayer player, String structureId) {
        boolean completed = InheritanceState.hasMark(structureId, player.getUUID());
        if (completed) {
            collapseFor(server, structureId);
        }
        SpaceTearService.leaveInheritance(server, player);
        if (completed) {
            InheritanceStructure structure = InheritanceStructures.get(structureId);
            int seconds = structure != null ? structure.tier().collapseSeconds() : 0;
            InheritanceCollapse.start(server, structureId, seconds, "ascension.inheritance.claimant_exited");
        }
    }

    public static List<ServerPlayer> playersInside(MinecraftServer server, String structureId) {
        List<ServerPlayer> result = new ArrayList<>();
        for (Map.Entry<UUID, String> entry : INSIDE.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null && entry.getValue().equals(structureId) && InheritanceDimension.is(player.level())) {
                result.add(player);
            }
        }
        return result;
    }

    public static String structureOf(UUID player) {
        return INSIDE.get(player);
    }

    private static int countInside(String structureId) {
        if (current == null) {
            return 0;
        }
        int count = 0;
        for (Map.Entry<UUID, String> entry : INSIDE.entrySet()) {
            ServerPlayer other = current.getPlayerList().getPlayer(entry.getKey());
            if (entry.getValue().equals(structureId) && other != null && InheritanceDimension.is(other.level())) {
                count++;
            }
        }
        return count;
    }

    public static void notifyInside(MinecraftServer server, String structureId, Component message) {
        for (Map.Entry<UUID, String> entry : INSIDE.entrySet()) {
            ServerPlayer other = server.getPlayerList().getPlayer(entry.getKey());
            if (other != null && entry.getValue().equals(structureId)) {
                other.sendSystemMessage(message);
            }
        }
    }

    public static void markInside(UUID player, String structureId) {
        INSIDE.put(player, structureId);
    }

    public static void playerLeft(UUID player) {
        String structureId = INSIDE.remove(player);
        if (structureId == null || current == null || countInside(structureId) > 0) {
            return;
        }
        InheritanceCollapse.cancel(structureId);
        InheritanceState.clearMarks(structureId);
        if (InheritanceState.isClaimed(structureId)) {
            InheritanceStructure structure = InheritanceStructures.get(structureId);
            if (structure != null) {
                InheritanceStructures.refresh(current, structure);
            }
        }
        InheritanceState.save(current);
    }

    public static List<Gate> gates() {
        return new ArrayList<>(GATES.values());
    }

    public static void openNow(MinecraftServer server, Gate gate) {
        if (gate.opened) {
            return;
        }
        long now = server.overworld().getGameTime();
        gate.startTick = now - gate.openTicks;
        markOpened(server, gate, InheritanceStructures.get(gate.structureId), now);
        SpaceTearService.refreshGate(server, gate.id, gate.startTick, Math.max(gate.openTicks, 72L));
    }

    public static void collapse(MinecraftServer server, Gate gate) {
        GATES.remove(gate.id);
        removeBar(gate);
        SpaceTearService.closeTear(server, gate.id);
        saveGates(server);
    }

    public static void collapseFor(MinecraftServer server, String structureId) {
        for (Gate gate : gates()) {
            if (gate.structureId.equals(structureId)) {
                collapse(server, gate);
            }
        }
    }

    public static int collapseAll(MinecraftServer server) {
        List<Gate> all = gates();
        for (Gate gate : all) {
            collapse(server, gate);
        }
        return all.size();
    }

    public static void onTearClosed(MinecraftServer server, UUID id) {
        Gate gate = GATES.remove(id);
        if (gate != null) {
            removeBar(gate);
            saveGates(server);
        }
    }

    public static String describe(Gate gate) {
        return String.format("%d, %d, %d (%s)", (int) Math.floor(gate.center.x), (int) Math.floor(gate.center.y),
                (int) Math.floor(gate.center.z), gate.dimension.identifier().getPath());
    }

    public static String format(long ticks) {
        long seconds = Math.max(0L, ticks / 20L);
        return String.format("%d:%02d:%02d", seconds / 3600L, (seconds / 60L) % 60L, seconds % 60L);
    }

    private static Path gatesFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("ascension_inheritance_gates.json");
    }

    private static void saveGates(MinecraftServer server) {
        JsonArray array = new JsonArray();
        for (Gate gate : GATES.values()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", gate.id.toString());
            json.addProperty("structure", gate.structureId);
            json.addProperty("dimension", gate.dimension.identifier().toString());
            json.add("center", vec(gate.center));
            json.add("normal", vec(gate.normal));
            json.addProperty("start_tick", gate.startTick);
            json.addProperty("open_ticks", gate.openTicks);
            json.addProperty("opened", gate.opened);
            json.addProperty("opened_tick", gate.openedTick);
            array.add(json);
        }
        try {
            Files.writeString(gatesFile(server), GSON.toJson(array));
        } catch (IOException exception) {
            AscConsole.log("Inheritance: could not save gates: {}", exception.toString());
        }
    }

    private static JsonArray vec(Vec3 vec) {
        JsonArray array = new JsonArray();
        array.add(vec.x);
        array.add(vec.y);
        array.add(vec.z);
        return array;
    }

    private static Vec3 vec(JsonElement element) {
        JsonArray array = element.getAsJsonArray();
        return new Vec3(array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        current = event.getServer();
        InheritanceStructures.reload();
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        current = server;
        spawnTimer = 0L;
        InheritanceState.load(server);
        loadGates(server);
        InheritanceStructures.prepareAll(server);
    }

    private static void loadGates(MinecraftServer server) {
        Path file = gatesFile(server);
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            for (JsonElement element : JsonParser.parseReader(reader).getAsJsonArray()) {
                JsonObject json = element.getAsJsonObject();
                ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION,
                        InheritanceStructures.parseId(json.get("dimension").getAsString()));
                ServerLevel level = server.getLevel(dimension);
                if (level == null || GATES.size() >= 1) {
                    continue;
                }
                Gate gate = new Gate(UUID.fromString(json.get("id").getAsString()), json.get("structure").getAsString(),
                        dimension, vec(json.get("center")), vec(json.get("normal")), json.get("start_tick").getAsLong(),
                        json.get("open_ticks").getAsLong());
                gate.opened = json.get("opened").getAsBoolean();
                gate.openedTick = json.get("opened_tick").getAsLong();
                GATES.put(gate.id, gate);
                openTear(level, gate);
                if (!gate.opened) {
                    updateBar(server, gate, InheritanceStructures.get(gate.structureId),
                            server.overworld().getGameTime() - gate.startTick);
                }
            }
            AscConsole.log("Inheritance: restored {} gate(s)", GATES.size());
        } catch (Exception exception) {
            AscConsole.log("Inheritance: could not load gates: {}", exception.toString());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        saveGates(event.getServer());
        InheritanceState.save(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        for (Gate gate : GATES.values()) {
            removeBar(gate);
        }
        GATES.clear();
        INSIDE.clear();
        InheritanceJobs.clear();
        InheritanceCollapse.clear();
        InheritanceStructures.reset();
        InheritanceState.clearAll();
        SpaceTearService.reset();
        current = null;
    }
}