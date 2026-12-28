package net.zic.ascension.datagen.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.core.Direction;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.blocks.ModBlocks;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;

import java.util.List;

public final class AscSteleModels {
    private static final Identifier BASE_TEXTURE = AscensionCraft.prefix("block/inheritance_stele");
    private static final Identifier GLOW_TEXTURE = AscensionCraft.prefix("block/inheritance_stele_glow");
    private static final Identifier ITEM_MODEL = AscensionCraft.prefix("item/inheritance_stele");
    private static final String[] FACES = {"north", "east", "south", "west", "up", "down"};
    private static final double GLOW_GROW = 0.01D;

    private static final double[][] LOWER = {
            {0, 0, 5, 16, 1, 11, 1.5, 15.75, 5.5, 16, 0, 15.75, 1.5, 16, 7, 15.75, 11, 16, 5.5, 15.75, 7, 16, 5.5, 15.75, 1.5, 14.25, 9.5, 14.25, 5.5, 15.75},
            {1, 0, 6, 15, 11, 10, 1.25, 1, 4.75, 3.75, 0.25, 1, 1.25, 3.75, 5.75, 1, 9.25, 3.75, 4.75, 1, 5.75, 3.75, 4.75, 1, 1.25, 0, 8.25, 0, 4.75, 1},
            {1.5, 11, 6, 14.5, 15, 10, 1.25, 5.5, 4.5, 6.5, 0.25, 5.5, 1.25, 6.5, 5.5, 5.5, 8.75, 6.5, 4.5, 5.5, 5.5, 6.5, 4.5, 5.5, 1.25, 4.5, 7.75, 4.5, 4.5, 5.5}
    };

    private static final double[][] UPPER = {
            {1.5, 0, 6, 14.5, 3, 10, 1.25, 1, 4.5, 1.75, 0.25, 1, 1.25, 1.75, 5.5, 1, 8.75, 1.75, 4.5, 1, 5.5, 1.75, 4.5, 1, 1.25, 0, 7.75, 0, 4.5, 1},
            {2.5, 3, 6, 13.5, 10, 10, 1.25, 7.5, 4, 9.25, 0.25, 7.5, 1.25, 9.25, 5, 7.5, 7.75, 9.25, 4, 7.5, 5, 9.25, 4, 7.5, 1.25, 6.5, 6.75, 6.5, 4, 7.5},
            {3.5, 10, 6, 12.5, 16, 10, 1.25, 10, 3.5, 11.5, 0.25, 10, 1.25, 11.5, 4.5, 10, 6.75, 11.5, 3.5, 10, 4.5, 11.5, 3.5, 10, 1.25, 9, 5.75, 9, 3.5, 10}
    };

    private AscSteleModels() {
    }

    public static void register(BlockModelGenerators blockModels) {
        blockModels.modelOutput.accept(modelId(DoubleBlockHalf.LOWER, false), () -> block(LOWER, 0.0D, false));
        blockModels.modelOutput.accept(modelId(DoubleBlockHalf.LOWER, true), () -> block(LOWER, 0.0D, true));
        blockModels.modelOutput.accept(modelId(DoubleBlockHalf.UPPER, false), () -> block(UPPER, -1.0D, false));
        blockModels.modelOutput.accept(modelId(DoubleBlockHalf.UPPER, true), () -> block(UPPER, -1.0D, true));
        blockModels.modelOutput.accept(ITEM_MODEL, AscSteleModels::item);

        for (Block block : List.of(ModBlocks.TECHNIQUE_STELE.get(), ModBlocks.PHYSIQUE_STELE.get(), ModBlocks.BLOODLINE_STELE.get())) {
            blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                    .with(PropertyDispatch.initial(InheritanceSteleBlock.FACING, InheritanceSteleBlock.HALF, InheritanceSteleBlock.ACTIVE)
                            .generate((facing, half, active) -> rotate(BlockModelGenerators.plainVariant(modelId(half, active)), facing))));
            blockModels.registerSimpleItemModel(block, ITEM_MODEL);
        }
    }

    private static Identifier modelId(DoubleBlockHalf half, boolean active) {
        return AscensionCraft.prefix("block/inheritance_stele_" + (half == DoubleBlockHalf.LOWER ? "bottom" : "top")
                + (active ? "_active" : "_inactive"));
    }

    private static MultiVariant rotate(MultiVariant variant, Direction facing) {
        return switch (facing) {
            case EAST -> variant.with(BlockModelGenerators.Y_ROT_90);
            case SOUTH -> variant.with(BlockModelGenerators.Y_ROT_180);
            case WEST -> variant.with(BlockModelGenerators.Y_ROT_270);
            default -> variant;
        };
    }

    private static JsonObject block(double[][] parts, double shift, boolean glow) {
        JsonObject model = new JsonObject();
        model.add("textures", textures(glow));
        JsonArray elements = new JsonArray();
        for (double[] part : parts) {
            elements.add(element(part, shift, "#0", 0.0D, false));
        }
        if (glow) {
            for (double[] part : parts) {
                elements.add(element(part, shift, "#1", GLOW_GROW, true));
            }
        }
        model.add("elements", elements);
        return model;
    }

    private static JsonObject item() {
        JsonObject model = new JsonObject();
        model.add("textures", textures(true));
        JsonArray elements = new JsonArray();
        for (double[] part : LOWER) {
            elements.add(element(part, 0.0D, "#0", 0.0D, false));
        }
        for (double[] part : UPPER) {
            elements.add(element(part, 15.0D, "#0", 0.0D, false));
        }
        model.add("elements", elements);

        JsonObject display = new JsonObject();
        display.add("gui", transform(30, 225, 0, 0, -4, 0, 0.32));
        display.add("ground", transform(0, 0, 0, 0, 3, 0, 0.25));
        display.add("fixed", transform(0, 180, 0, 0, -4, 0, 0.3));
        display.add("thirdperson_righthand", transform(0, 0, 0, 0, 2, 0, 0.28));
        display.add("thirdperson_lefthand", transform(0, 0, 0, 0, 2, 0, 0.28));
        display.add("firstperson_righthand", transform(0, 0, 0, 0, 0, 0, 0.3));
        display.add("firstperson_lefthand", transform(0, 0, 0, 0, 0, 0, 0.3));
        model.add("display", display);
        return model;
    }

    private static JsonObject textures(boolean glow) {
        JsonObject textures = new JsonObject();
        textures.addProperty("0", BASE_TEXTURE.toString());
        textures.addProperty("particle", BASE_TEXTURE.toString());
        if (glow) {
            textures.addProperty("1", GLOW_TEXTURE.toString());
        }
        return textures;
    }

    private static JsonObject transform(double rx, double ry, double rz, double tx, double ty, double tz, double scale) {
        JsonObject transform = new JsonObject();
        transform.add("rotation", array(rx, ry, rz));
        transform.add("translation", array(tx, ty, tz));
        transform.add("scale", array(scale, scale, scale));
        return transform;
    }

    private static JsonObject element(double[] part, double shift, String texture, double grow, boolean emissive) {
        JsonObject element = new JsonObject();
        element.add("from", array(part[0] - grow, part[1] + shift - grow, part[2] - grow));
        element.add("to", array(part[3] + grow, part[4] + shift + grow, part[5] + grow));
        JsonObject faces = new JsonObject();
        for (int i = 0; i < FACES.length; i++) {
            JsonObject face = new JsonObject();
            int base = 6 + i * 4;
            face.add("uv", array(part[base], part[base + 1], part[base + 2], part[base + 3]));
            face.addProperty("texture", texture);
            faces.add(FACES[i], face);
        }
        element.add("faces", faces);
        if (emissive) {
            element.addProperty("light_emission", 15);
            element.addProperty("shade", false);
        }
        return element;
    }

    private static JsonArray array(double... values) {
        JsonArray array = new JsonArray();
        for (double value : values) {
            array.add(value);
        }
        return array;
    }
}
