package net.zic.ascension.worldgen.dimension.inheritance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import net.zic.ascension.AscConsole;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;
import net.zic.ascension.common.spacetear.SpaceTearService;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class InheritanceStructures {
    public record SteleSite(BlockPos lower, Direction facing) {
    }

    public record ExitTear(Vec3 center, Vec3 normal) {
    }

    private static volatile Map<String, InheritanceStructure> structures = Collections.emptyMap();
    private static final Map<String, SteleSite> SITES = new HashMap<>();
    private static final Set<String> RESETTING = new HashSet<>();

    private InheritanceStructures() {
    }

    public static InheritanceStructure get(String id) {
        return structures.get(id);
    }

    public static Collection<InheritanceStructure> all() {
        return structures.values();
    }

    public static Path directory() {
        return FMLPaths.CONFIGDIR.get().resolve("ascension").resolve("inheritance").resolve("structures");
    }

    public static Identifier parseId(String text) {
        int colon = text.indexOf(':');
        if (colon < 0) {
            return Identifier.fromNamespaceAndPath("ascension", text);
        }
        return Identifier.fromNamespaceAndPath(text.substring(0, colon), text.substring(colon + 1));
    }

    public static boolean isReady(String id) {
        return InheritanceState.isReady(id) && !RESETTING.contains(id);
    }

    public static boolean isResetting(String id) {
        return RESETTING.contains(id);
    }

    public static InheritanceStructure at(BlockPos pos) {
        for (InheritanceStructure structure : structures.values()) {
            if (structure.contains(pos)) {
                return structure;
            }
        }
        return null;
    }

    public static List<InheritanceStructure> candidates(InheritanceTier tier, Set<String> seen) {
        List<InheritanceStructure> result = new ArrayList<>();
        for (String id : tier.structureIds()) {
            InheritanceStructure structure = structures.get(id);
            if (structure != null && structure.weight() > 0 && isReady(id) && !InheritanceState.isClaimed(id) && seen.add(id)) {
                result.add(structure);
            }
        }
        return result;
    }

    public static Vec3 arrival(InheritanceStructure structure) {
        SteleSite site = SITES.get(structure.id());
        if (!structure.testStele() || site == null) {
            return structure.arrivalPos();
        }
        return Vec3.atBottomCenterOf(site.lower().relative(site.facing(), 10));
    }

    public static ExitTear exitTear(InheritanceStructure structure) {
        SteleSite site = SITES.get(structure.id());
        if (site == null) {
            return new ExitTear(structure.fallbackExitCenter(), structure.exitNormal().normalize());
        }
        Direction facing = site.facing();
        Vec3 center = new Vec3(site.lower().getX() + 0.5D - facing.getStepX() * 2.0D,
                site.lower().getY() + SpaceTearService.FLOOR_TO_CENTER,
                site.lower().getZ() + 0.5D - facing.getStepZ() * 2.0D);
        return new ExitTear(center, new Vec3(facing.getStepX(), 0.0D, facing.getStepZ()));
    }

    public static int reload() {
        Path dir = directory();
        try {
            Files.createDirectories(dir);
            boolean empty;
            try (Stream<Path> files = Files.list(dir)) {
                empty = files.noneMatch(path -> path.getFileName().toString().endsWith(".json"));
            }
            if (empty) {
                writeSample(dir);
            }
        } catch (IOException exception) {
            AscConsole.log("Inheritance: could not prepare {}: {}", dir, exception.toString());
        }

        Map<String, InheritanceTier> owners = new HashMap<>();
        for (InheritanceTier tier : InheritanceTier.values()) {
            for (String id : tier.structureIds()) {
                owners.putIfAbsent(id, tier);
            }
        }

        Map<String, InheritanceStructure> loaded = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().forEach(path -> {
                String name = path.getFileName().toString();
                String fallbackId = name.substring(0, name.length() - ".json".length());
                try (Reader reader = Files.newBufferedReader(path)) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    String id = json.has("id") ? json.get("id").getAsString() : fallbackId;
                    InheritanceTier tier = owners.get(id);
                    InheritanceStructure structure = InheritanceStructure.fromJson(fallbackId, json,
                            tier != null ? tier : InheritanceTier.ORDINARY, tier != null);
                    loaded.put(structure.id(), structure);
                } catch (Exception exception) {
                    AscConsole.log("Inheritance: skipping {}: {}", name, exception.toString());
                }
            });
        } catch (IOException exception) {
            AscConsole.log("Inheritance: could not read {}: {}", dir, exception.toString());
        }
        structures = loaded;
        AscConsole.log("Inheritance: loaded {} structure definition(s)", loaded.size());
        return loaded.size();
    }

    public static void prepareAll(MinecraftServer server) {
        ServerLevel level = server.getLevel(InheritanceDimension.KEY);
        if (level == null) {
            return;
        }
        for (InheritanceStructure structure : structures.values()) {
            if (isReady(structure.id()) && !InheritanceState.isClaimed(structure.id())) {
                InheritanceJobs.submit(() -> {
                    SteleSite site = find(level, structure);
                    if (site != null) {
                        SITES.put(structure.id(), site);
                    } else {
                        InheritanceState.unready(structure.id());
                        InheritanceState.save(server);
                        AscConsole.log("Inheritance: no stele found in {}, marked not ready", structure.id());
                    }
                });
            } else {
                refresh(server, structure);
            }
        }
    }

    public static void refresh(MinecraftServer server, InheritanceStructure structure) {
        ServerLevel level = server.getLevel(InheritanceDimension.KEY);
        if (level == null || !RESETTING.add(structure.id())) {
            return;
        }
        InheritanceCollapse.cancel(structure.id());
        SpaceTearService.closeReturnTears(server, structure.id());
        InheritanceState.unready(structure.id());
        SITES.remove(structure.id());
        InheritanceState.save(server);

        int minChunkX = structure.origin().getX() >> 4;
        int maxChunkX = (structure.origin().getX() + structure.size().getX() - 1) >> 4;
        int minChunkZ = structure.origin().getZ() >> 4;
        int maxChunkZ = (structure.origin().getZ() + structure.size().getZ() - 1) >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int chunkX = cx;
                int chunkZ = cz;
                InheritanceJobs.submit(() -> clearChunk(level, structure, chunkX, chunkZ));
            }
        }
        for (Runnable job : placementJobs(level, structure)) {
            InheritanceJobs.submit(job);
        }
        InheritanceJobs.submit(() -> finish(server, level, structure));
    }

    public static void reset() {
        SITES.clear();
        RESETTING.clear();
    }

    private static void clearChunk(ServerLevel level, InheritanceStructure structure, int cx, int cz) {
        LevelChunk chunk = level.getChunk(cx, cz);
        BlockPos origin = structure.origin();
        int minX = Math.max(cx << 4, origin.getX());
        int maxX = Math.min((cx << 4) + 15, origin.getX() + structure.size().getX() - 1);
        int minZ = Math.max(cz << 4, origin.getZ());
        int maxZ = Math.min((cz << 4) + 15, origin.getZ() + structure.size().getZ() - 1);
        int minY = origin.getY();
        int maxY = origin.getY() + structure.size().getY() - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int sectionY = minY >> 4; sectionY <= maxY >> 4; sectionY++) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(sectionY << 4));
            if (section.hasOnlyAir()) {
                continue;
            }
            int fromY = Math.max(minY, sectionY << 4);
            int toY = Math.min(maxY, (sectionY << 4) + 15);
            for (int y = fromY; y <= toY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        if (!section.getBlockState(x & 15, y & 15, z & 15).isAir()) {
                            level.setBlock(pos.set(x, y, z), air, 18);
                        }
                    }
                }
            }
        }
        AABB box = new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            item.discard();
        }
    }

    private static List<Runnable> placementJobs(ServerLevel level, InheritanceStructure structure) {
        List<Runnable> jobs = new ArrayList<>();
        BlockPos origin = structure.origin();
        BlockPos at = origin.offset(structure.placeOffset());
        if (structure.jigsawPool() != null) {
            jobs.add(() -> runPlace(level, structure, "place jigsaw " + structure.jigsawPool() + " " + structure.jigsawTarget() + " "
                    + structure.jigsawDepth() + " " + at.getX() + " " + at.getY() + " " + at.getZ()));
        } else if (structure.worldgenStructure() != null) {
            jobs.add(() -> runPlace(level, structure, "place structure " + structure.worldgenStructure() + " "
                    + at.getX() + " " + at.getY() + " " + at.getZ()));
        } else if (!structure.pieces().isEmpty()) {
            for (InheritanceStructure.Piece piece : structure.pieces()) {
                jobs.add(() -> placeTemplate(level, piece.template(), origin.offset(piece.offset()), piece.rotation()));
            }
        } else if (structure.template() != null) {
            jobs.add(() -> {
                if (!placeTemplate(level, structure.template(), origin, Rotation.NONE)) {
                    InheritanceBuiltin.place(level, structure);
                }
            });
        } else {
            jobs.add(() -> InheritanceBuiltin.place(level, structure));
        }
        return jobs;
    }

    private static boolean placeTemplate(ServerLevel level, String id, BlockPos at, Rotation rotation) {
        Optional<StructureTemplate> template = level.getServer().getStructureManager().get(parseId(id));
        if (template.isEmpty()) {
            AscConsole.log("Inheritance: template {} was not found", id);
            return false;
        }
        template.get().placeInWorld(level, at, at,
                new StructurePlaceSettings().setIgnoreEntities(true).setRotation(rotation), RandomSource.create(), 2);
        return true;
    }

    private static void runPlace(ServerLevel level, InheritanceStructure structure, String command) {
        BlockPos origin = structure.origin();
        for (int cx = origin.getX() >> 4; cx <= (origin.getX() + structure.size().getX() - 1) >> 4; cx++) {
            for (int cz = origin.getZ() >> 4; cz <= (origin.getZ() + structure.size().getZ() - 1) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        MinecraftServer server = level.getServer();
        CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput();
        String full = "execute in " + InheritanceDimension.KEY.identifier() + " run " + command;
        try {
            server.getCommands().getDispatcher().execute(full, source);
        } catch (CommandSyntaxException exception) {
            AscConsole.log("Inheritance: '{}' failed: {}", full, exception.getMessage());
        }
    }

    private static void finish(MinecraftServer server, ServerLevel level, InheritanceStructure structure) {
        SteleSite site = find(level, structure);
        if (site == null && structure.testStele()) {
            InheritanceBuiltin.testStele(level, structure);
            site = find(level, structure);
        }
        RESETTING.remove(structure.id());
        if (site == null) {
            AscConsole.log("Inheritance: build of {} failed, no stele found. It stays not ready; fix it and run /inheritance refresh {}",
                    structure.id(), structure.id());
            return;
        }
        SITES.put(structure.id(), site);
        InheritanceState.ready(structure.id());
        InheritanceState.save(server);
        AscConsole.log("Inheritance: {} is fresh and ready", structure.id());
    }

    public static SteleSite find(ServerLevel level, InheritanceStructure structure) {
        BlockPos origin = structure.origin();
        int minY = origin.getY();
        int maxY = origin.getY() + structure.size().getY() - 1;
        for (int cx = origin.getX() >> 4; cx <= (origin.getX() + structure.size().getX() - 1) >> 4; cx++) {
            for (int cz = origin.getZ() >> 4; cz <= (origin.getZ() + structure.size().getZ() - 1) >> 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int sectionY = minY >> 4; sectionY <= maxY >> 4; sectionY++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(sectionY << 4));
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.getBlock() instanceof InheritanceSteleBlock)) {
                        continue;
                    }
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            for (int z = 0; z < 16; z++) {
                                BlockState state = section.getBlockState(x, y, z);
                                if (state.getBlock() instanceof InheritanceSteleBlock && state.getValue(InheritanceSteleBlock.HALF) == DoubleBlockHalf.LOWER) {
                                    BlockPos pos = new BlockPos((cx << 4) + x, (sectionY << 4) + y, (cz << 4) + z);
                                    if (structure.contains(pos)) {
                                        return new SteleSite(pos, state.getValue(InheritanceSteleBlock.FACING));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private static void writeSample(Path dir) throws IOException {
        Files.writeString(dir.resolve("example_shrine.json"), """
                {
                  "display_name": "ascension.inheritance.structure.example_shrine",
                  "weight": 10,
                  "origin": [0, 64, 0],
                  "size": [21, 12, 29],
                  "arrival": [10.5, 1.0, 2.5],
                  "arrival_yaw": 0,
                  "exit_tear": [10.5, 3.445, 27.5],
                  "exit_normal": [0, 0, -1],
                  "builtin": "example_shrine",
                  "stele": "technique",
                  "techniques": [],
                  "physiques": [],
                  "bloodlines": [],
                  "bloodline_purity": 1,
                  "rules": {
                    "min_major_realm": 0,
                    "max_major_realm": -1,
                    "max_players": 4,
                    "single_use": false
                  }
                }
                """);
    }
}