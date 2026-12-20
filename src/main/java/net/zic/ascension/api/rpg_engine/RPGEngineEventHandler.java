package net.zic.ascension.api.rpg_engine;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.rpg_engine.damage.RPGEngineDamageSource;
import net.zic.ascension.api.rpg_engine.damage.RPGEngineEntityDamagedEvent;
import net.zic.ascension.api.rpg_engine.damage.RPGEngineGatherDamageTypesEvent;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public class RPGEngineEventHandler {

    private static final ThreadLocal<Map<LivingEntity, PendingAuthority>> PENDING_AUTHORITY =
            ThreadLocal.withInitial(WeakHashMap::new);

    private record PendingAuthority(WeakReference<DamageSource> source, double multiplier) {}

    @SubscribeEvent
    public static void onPreDamage(LivingDamageEvent.Pre event) {
        RPGEngineDamageSource source = resolveSource(event.getSource());
        NeoForge.EVENT_BUS.post(new RPGEngineGatherDamageTypesEvent(event.getEntity(), source));

        RPGEngineEntityDamagedEvent.Pre pre = new RPGEngineEntityDamagedEvent.Pre(event.getEntity(), event.getContainer(), source);
        NeoForge.EVENT_BUS.post(pre);

        double resolved = pre.getDamage();
        event.setNewDamage(Double.isFinite(resolved) ? (float) Math.clamp(resolved, 0.0D, Float.MAX_VALUE) : 0.0F);
        PENDING_AUTHORITY.get().put(event.getEntity(),
                new PendingAuthority(new WeakReference<>(event.getSource()), pre.getAuthorityMultiplier()));
    }

    @SubscribeEvent
    public static void onPostDamage(LivingDamageEvent.Post event) {
        PendingAuthority pending = PENDING_AUTHORITY.get().remove(event.getEntity());
        double multiplier = pending != null && pending.source().get() == event.getSource()
                ? pending.multiplier() : 1.0D;
        RPGEngineDamageSource source = resolveSource(event.getSource());
        NeoForge.EVENT_BUS.post(new RPGEngineGatherDamageTypesEvent(event.getEntity(), source));
        NeoForge.EVENT_BUS.post(new RPGEngineEntityDamagedEvent.Post(event, source, multiplier));
    }

    private static RPGEngineDamageSource resolveSource(net.minecraft.world.damagesource.DamageSource source) {
        return source instanceof RPGEngineDamageSource rpgSource ? rpgSource : new RPGEngineDamageSource(source);
    }
}
