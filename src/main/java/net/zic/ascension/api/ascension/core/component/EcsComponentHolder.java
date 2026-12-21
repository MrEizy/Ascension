package net.zic.ascension.api.ascension.core.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.zic.zenithlib.network.ByteBufHelpers;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class EcsComponentHolder {
    private final Identifier parentId;
    private final Map<Identifier, EcsComponentInstance<?>> components = new HashMap<>();

    // sync state, only the dirty and removed components are sent in a partial patch
    private final Set<Identifier> dirtyComponents = new HashSet<>();
    private final Set<Identifier> removedComponents = new HashSet<>();

    public EcsComponentHolder(Identifier parentId) {
        this.parentId = parentId;
    }

    public boolean addComponent(EcsComponentInstance<?> instance) {
        if (instance == null || hasComponent(instance.getComponentId())) {
            return false;
        }
        Identifier component = instance.getComponentId();
        components.put(component, instance);
        removedComponents.remove(component);
        dirtyComponents.add(component);
        return true;
    }

    public boolean replaceComponents(Set<Identifier> previous, EcsComponentInstance<?> replacement) {
        if (replacement == null || previous.isEmpty() || hasComponent(replacement.getComponentId())
                || !components.keySet().containsAll(previous)) {
            return false;
        }
        previous.forEach(this::removeComponent);
        return addComponent(replacement);
    }

    public boolean removeComponent(Identifier component) {
        if (!hasComponent(component)) {
            return false;
        }
        components.remove(component);
        dirtyComponents.remove(component);
        removedComponents.add(component);
        return true;
    }

    public Identifier parentId() {
        return parentId;
    }

    public boolean hasComponent(Identifier component) {
        return components.containsKey(component);
    }

    public @Nullable EcsComponentInstance<?> getComponent(Identifier component) {
        return components.get(component);
    }

    public Collection<Identifier> getComponents() {
        return components.keySet();
    }

    public Collection<EcsComponentInstance<?>> getComponentInstances() {
        return components.values();
    }

    // should be used if you changed a components ComponentData
    public void markComponentDirty(Identifier component) {
        if (hasComponent(component)) {
            dirtyComponents.add(component);
        }
    }

    // ──Raw Manipulation────────────────────────────────────────────────────────
    public Map<Identifier, EcsComponentInstance<?>> getComponentSnapshot() {
        return Map.copyOf(components);
    }

    // restores components without running any component logic
    public void restore(Map<Identifier, EcsComponentInstance<?>> rawComponents) {
        components.clear();
        components.putAll(rawComponents);
        dirtyComponents.addAll(rawComponents.keySet());
    }

    public void clearContainer() {
        components.clear();
        dirtyComponents.clear();
        removedComponents.clear();
    }

    // ──Sync────────────────────────────────────────────────────────

    void encodeFull(ByteBuf buf, RegistryAccess access) {
        buf.writeInt(components.size());
        for (EcsComponentInstance<?> instance : components.values()) {
            instance.encode(buf, access);
        }
        clearSyncState();
    }

    void encodePartial(ByteBuf buf, RegistryAccess access) {
        buf.writeInt(dirtyComponents.size());
        for (Identifier component : dirtyComponents) {
            components.get(component).encode(buf, access);
        }
        ByteBufHelpers.encodeCollection(removedComponents, buf, ByteBufHelpers::encodeIdentifier);
        clearSyncState();
    }

    void decodeFull(ByteBuf buf, RegistryAccess access) {
        components.clear();
        decodeInstances(buf, access);
        clearSyncState();
    }

    void decodePartial(ByteBuf buf, RegistryAccess access) {
        decodeInstances(buf, access);
        ByteBufHelpers.decodeArray(buf, ByteBufHelpers::decodeIdentifier).forEach(components::remove);
        clearSyncState();
    }

    private void decodeInstances(ByteBuf buf, RegistryAccess access) {
        int size = buf.readInt();
        for (int i = 0; i < size; i++) {
            EcsComponentInstance<?> instance = EcsComponentInstance.decode(buf, access);
            if (instance != null)
                components.put(instance.getComponentId(), instance);
        }
    }

    void clearSyncState() {
        dirtyComponents.clear();
        removedComponents.clear();
    }
}
