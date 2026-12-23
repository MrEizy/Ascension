package net.zic.ascension.api.rpg_engine;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.rpg_engine.damage.RPGEngineDamageSource;
import net.zic.ascension.api.rpg_engine.damage.RPGEngineEntityDamagedEvent;
import net.zic.ascension.api.rpg_engine.damage.RPGEngineGatherDamageTypesEvent;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public class RPGEngineEventHandler {

    private static final ThreadLocal<Map<LivingEntity, Deque<PendingAuthority>>> PENDING_AUTHORITY =
            new ThreadLocal<>();

    private record PendingAuthority(WeakReference<DamageSource> source, double multiplier) {}

    @SubscribeEvent
    public static void onPreDamage(LivingDamageEvent.Pre event) {
        RPGEngineDamageSource source = resolveSource(event.getSource());
        NeoForge.EVENT_BUS.post(new RPGEngineGatherDamageTypesEvent(event.getEntity(), source));

        RPGEngineEntityDamagedEvent.Pre pre = new RPGEngineEntityDamagedEvent.Pre(event.getEntity(), event.getContainer(), source);
        NeoForge.EVENT_BUS.post(pre);

        double resolved = pre.getDamage();
        event.setNewDamage(Double.isFinite(resolved) ? (float) Math.clamp(resolved, 0.0D, Float.MAX_VALUE) : 0.0F);
        if (!event.getEntity().level().isClientSide()) {
            Map<LivingEntity, Deque<PendingAuthority>> pending = PENDING_AUTHORITY.get();
            if (pending == null) {
                pending = new WeakHashMap<>();
                PENDING_AUTHORITY.set(pending);
            }
            pending.computeIfAbsent(event.getEntity(), ignored -> new ArrayDeque<>())
                    .push(new PendingAuthority(new WeakReference<>(event.getSource()), pre.getAuthorityMultiplier()));
        }
    }

    @SubscribeEvent
    public static void onPostDamage(LivingDamageEvent.Post event) {
        double multiplier = takeAuthorityMultiplier(event);
        RPGEngineDamageSource source = resolveSource(event.getSource());
        NeoForge.EVENT_BUS.post(new RPGEngineGatherDamageTypesEvent(event.getEntity(), source));
        NeoForge.EVENT_BUS.post(new RPGEngineEntityDamagedEvent.Post(event, source, multiplier));
    }

    private static double takeAuthorityMultiplier(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) return Double.NaN;
        Map<LivingEntity, Deque<PendingAuthority>> pending = PENDING_AUTHORITY.get();
        if (pending == null) return Double.NaN;

        Deque<PendingAuthority> stack = pending.get(event.getEntity());
        PendingAuthority entry = stack == null ? null : stack.peek();
        boolean matches = entry != null && entry.source().get() == event.getSource();
        if (matches) {
            stack.pop();
            if (stack.isEmpty()) pending.remove(event.getEntity());
        } else {
            pending.remove(event.getEntity());
        }
        if (pending.isEmpty()) PENDING_AUTHORITY.remove();
        return matches ? entry.multiplier() : Double.NaN;
    }

    @SubscribeEvent
    public static void onServerTickEnd(ServerTickEvent.Post event) {
        PENDING_AUTHORITY.remove();
    }

    private static RPGEngineDamageSource resolveSource(net.minecraft.world.damagesource.DamageSource source) {
        return source instanceof RPGEngineDamageSource rpgSource ? rpgSource : new RPGEngineDamageSource(source);
    }
}
