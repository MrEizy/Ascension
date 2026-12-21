package net.zic.ascension.api.ascension.core.component;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.zenithlib.nbt.NbtHelpers;
import net.zic.zenithlib.network.ByteBufHelpers;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * A component held by an origin source.
 * Wraps a Component and its data, and defers calls to the component so it
 * always receives its own typed data.
 */
public final class EcsComponentInstance<D extends EcsComponentData> {
    private final Identifier componentId;
    private final EcsComponent<D> component;
    private final D data;

    EcsComponentInstance(Identifier componentId, EcsComponent<D> component, D data) {
        this.componentId = componentId;
        this.component = component;
        this.data = data;
    }

    // creates an instance with fresh data
    public static <D extends EcsComponentData> EcsComponentInstance<D> create(Identifier componentId,
            EcsComponent<D> component,
            RegistryAccess access) {
        return new EcsComponentInstance<>(componentId, component, component.newData(access));
    }

    // creates a fresh instance by looking up the component, null if it does not
    // exist
    public static @Nullable EcsComponentInstance<?> create(Identifier componentId, RegistryAccess access) {
        EcsComponent<?> component = CoreRegistries.safeAccess(CoreRegistries.COMPONENT_REGISTRY, componentId, access);
        return component == null ? null : create(componentId, component, access);
    }

    // ──Getters────────────────────────────────────────────────────────
    public Identifier getComponentId() {
        return componentId;
    }

    public EcsComponent<D> getComponent() {
        return component;
    }

    public D getData() {
        return data;
    }

    /**
     * narrows this instance to a concrete component class, e.g.
     * {@code instance.as(SimpleComponent.class)}.
     * the data is always created by the component, so it always matches the
     * component's data type
     * 
     * @return this instance typed to the component, or null if the component is not
     *         of that class
     */
    @SuppressWarnings("unchecked")
    public <E extends EcsComponentData, T extends EcsComponent<E>> @Nullable EcsComponentInstance<E> as(
            Class<T> componentClass) {
        return componentClass.isInstance(component) ? (EcsComponentInstance<E>) this : null;
    }

    // ──Dispatch────────────────────────────────────────────────────────

    public void onAdded(OriginSource source) {
    }

    public void onRemoved(OriginSource source) {
    }

    public void applyToEntity(LivingEntity entity) {
    }

    public void removeFromEntity(LivingEntity entity) {
    }

    // ──Serialization────────────────────────────────────────────────────────

    public void write(ValueOutput output, RegistryAccess access) {
        NbtHelpers.writeIdentifier(output, "id", componentId);
        component.serializerHandler().write(data, output.child("data"), access);
    }

    // loads a saved instance, returns null if the component no longer exists
    public static @Nullable EcsComponentInstance<?> read(ValueInput input, RegistryAccess access) {
        Identifier componentId = NbtHelpers.readIdentifier(input, "id");
        if (componentId == null)
            return null;
        EcsComponent<?> component = CoreRegistries.safeAccess(CoreRegistries.COMPONENT_REGISTRY, componentId, access);
        if (component == null)
            return null;
        return readTyped(input, componentId, component, access);
    }

    private static <D extends EcsComponentData> EcsComponentInstance<D> readTyped(ValueInput input,
            Identifier componentId,
            EcsComponent<D> component, RegistryAccess access) {
        Optional<ValueInput> dataInput = input.child("data");
        D data = dataInput.map(child -> component.serializerHandler().read(child, access)).orElse(null);
        if (data == null)
            data = component.newData(access);
        return new EcsComponentInstance<>(componentId, component, data);
    }

    // ──Sync────────────────────────────────────────────────────────

    // the data is length prefixed so a component the client does not know can be
    // skipped
    public void encode(ByteBuf buf, RegistryAccess access) {
        ByteBufHelpers.encodeIdentifier(componentId, buf);
        ByteBuf dataBuf = Unpooled.buffer();
        component.syncHandler().encode(data, dataBuf, access);
        buf.writeInt(dataBuf.readableBytes());
        buf.writeBytes(dataBuf);
    }

    // decodes an instance, returns null if the component does not exist on this
    // side
    public static @Nullable EcsComponentInstance<?> decode(ByteBuf buf, RegistryAccess access) {
        Identifier componentId = ByteBufHelpers.decodeIdentifier(buf);
        int length = buf.readInt();
        ByteBuf dataBuf = buf.readSlice(length);
        EcsComponent<?> component = CoreRegistries.safeAccess(CoreRegistries.COMPONENT_REGISTRY, componentId, access);
        if (component == null)
            return null;
        return decodeTyped(dataBuf, componentId, component, access);
    }

    private static <D extends EcsComponentData> EcsComponentInstance<D> decodeTyped(ByteBuf buf, Identifier componentId,
            EcsComponent<D> component, RegistryAccess access) {
        D data = component.newData(access);
        component.syncHandler().decode(data, buf, access);
        return new EcsComponentInstance<>(componentId, component, data);
    }
}
