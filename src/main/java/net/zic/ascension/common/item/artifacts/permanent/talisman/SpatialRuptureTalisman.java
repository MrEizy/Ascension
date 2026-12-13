package net.zic.ascension.common.item.artifacts.permanent.talisman;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.zic.ascension.common.item.artifacts.base_templates.BaseTeleportTalisman;
import net.zic.zenithlib.api.SpatialRuptureAPI;

import java.util.concurrent.CompletableFuture;

public class SpatialRuptureTalisman extends BaseTeleportTalisman {

    public enum Tier {
        T1(2500, 60 * 60 * 20, 300.0D, Rarity.UNCOMMON),
        T2(5000, 40 * 60 * 20, 600.0D, Rarity.RARE),
        T3(7500, 20 * 60 * 20, 1000.0D, Rarity.EPIC);

        final int radius;
        final int cooldownTicks;
        final double qiCost;
        final Rarity rarity;

        Tier(int radius, int cooldownTicks, double qiCost, Rarity rarity) {
            this.radius = radius;
            this.cooldownTicks = cooldownTicks;
            this.qiCost = qiCost;
            this.rarity = rarity;
        }
    }

    private final Tier tier;

    public SpatialRuptureTalisman(Properties properties, Tier tier) {
        super(properties.rarity(tier.rarity));
        this.tier = tier;
    }

    @Override public double getQiCost() { return tier.qiCost; }
    @Override public int getCooldownTicks() { return tier.cooldownTicks; }
    @Override protected String getSuccessMessageKey() { return "ascension.teleport.success.random"; }

    @Override
    public CompletableFuture<Boolean> teleport(ServerPlayer player, ItemStack stack) {
        return SpatialRuptureAPI.randomTeleport(player, (ServerLevel) player.level(), tier.radius);
    }
}
