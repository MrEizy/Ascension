package net.zic.ascension.api.ascension.core.ecs_entity;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.api.ascension.core.component.EcsComponentHolder;
import net.zic.ascension.api.ascension.core.component.EcsComponentInstance;
import net.zic.zenithlib.nbt.NbtHelpers;
import net.zic.zenithlib.network.ByteBufHelpers;
import org.jspecify.annotations.Nullable;

/**
 * A ecsEntity held by an origin source.
 * Wraps a EcsEntity and its data, and defers calls to the ecsEntity so it
 * always receives its own typed data.
 */
public final class EcsEntityInstance {
    private final Identifier ecsEntityId;
    private final EcsEntity ecsEntity;
    private final EcsComponentHolder componentHolder;

    EcsEntityInstance(Identifier ecsEntityId, EcsEntity ecsEntity, EcsComponentHolder componentHolder) {
        this.ecsEntityId = ecsEntityId;
        this.ecsEntity = ecsEntity;
        this.componentHolder = componentHolder;
    }

    // TODO: make a way to add/remove components.
    // It needs to update both the componentHolder and the ecsEntity's list

    // creates an instance with fresh data
    public static EcsEntityInstance create(Identifier ecsEntityId, EcsEntity ecsEntity,
            RegistryAccess access) {
        EcsComponentHolder componentHolder = new EcsComponentHolder();
        ecsEntity.getComponents().forEach(component -> componentHolder
                .addComponent(EcsComponentInstance.create(component, access)));
        return new EcsEntityInstance(ecsEntityId, ecsEntity, componentHolder);
    }

    // creates a fresh instance by looking up the ecsEntity, null if it does not
    // exist
    public static @Nullable EcsEntityInstance create(Identifier ecsEntityId, RegistryAccess access) {
        EcsEntity ecsEntity = CoreRegistries.safeAccess(CoreRegistries.ECS_ENTITY_REGISTRY, ecsEntityId, access);
        return ecsEntity == null ? null : create(ecsEntityId, ecsEntity, access);
    }

    // ──Getters────────────────────────────────────────────────────────
    public Identifier getEcsEntityId() {
        return ecsEntityId;
    }

    public EcsEntity getEcsEntity() {
        return ecsEntity;
    }

    // ──Dispatch────────────────────────────────────────────────────────

    public void onAdded(OriginSource source) {
        ecsEntity.onAdded(source, this);
    }

    public void onRemoved(OriginSource source) {
        ecsEntity.onRemoved(source, this);
    }

    public void applyToEntity(LivingEntity entity) {
        ecsEntity.applyToEntity(entity, this);
    }

    public void removeFromEntity(LivingEntity entity) {
        ecsEntity.removeFromEntity(entity, this);
    }

    // ──Serialization────────────────────────────────────────────────────────

    public void write(ValueOutput output, RegistryAccess access) {
        NbtHelpers.writeIdentifier(output, "id", ecsEntityId);
    }

    // loads a saved instance, returns null if the ecsEntity no longer exists
    public static @Nullable EcsEntityInstance read(ValueInput input, RegistryAccess access) {
        Identifier ecsEntityId = NbtHelpers.readIdentifier(input, "id");
        if (ecsEntityId == null)
            return null;
        EcsEntity ecsEntity = CoreRegistries.safeAccess(CoreRegistries.ECS_ENTITY_REGISTRY, ecsEntityId, access);

        return EcsEntityInstance.create(ecsEntityId, ecsEntity, access);
    }

    // ──Sync────────────────────────────────────────────────────────

    // the data is length prefixed so a ecsEntity the client does not know can be
    // skipped
    public void encodeFull(ByteBuf buf, RegistryAccess access) {
        ByteBufHelpers.encodeIdentifier(ecsEntityId, buf);
        ByteBuf dataBuf = Unpooled.buffer();

        // I think this is right, but I'm not 100% sure tbf
        componentHolder.encodeFull(dataBuf, access);
        buf.writeInt(dataBuf.readableBytes());
        buf.writeBytes(dataBuf);
    }

    // the data is length prefixed so a ecsEntity the client does not know can be
    // skipped
    public void encodePartial(ByteBuf buf, RegistryAccess access) {
        ByteBufHelpers.encodeIdentifier(ecsEntityId, buf);
        ByteBuf dataBuf = Unpooled.buffer();

        // I think this is right, but I'm not 100% sure tbf
        componentHolder.encodePartial(dataBuf, access);
        buf.writeInt(dataBuf.readableBytes());
        buf.writeBytes(dataBuf);
    }

    // decodes an instance, returns null if the ecsEntity does not exist on this
    // side
    public static @Nullable EcsEntityInstance decodeFull(ByteBuf buf, RegistryAccess access) {
        Identifier ecsEntityId = ByteBufHelpers.decodeIdentifier(buf);
        int length = buf.readInt();
        ByteBuf dataBuf = buf.readSlice(length);
        EcsEntity ecsEntity = CoreRegistries.safeAccess(CoreRegistries.ECS_ENTITY_REGISTRY, ecsEntityId, access);
        if (ecsEntity == null)
            return null;

        EcsEntityInstance ecsEntityInstance = EcsEntityInstance.create(ecsEntityId, ecsEntity, access);
        ecsEntityInstance.componentHolder.decodeFull(dataBuf, access);
        return ecsEntityInstance;
    }

    // decodes an instance, returns null if the ecsEntity does not exist on this
    // side
    public static @Nullable EcsEntityInstance decodePartial(ByteBuf buf, RegistryAccess access) {
        Identifier ecsEntityId = ByteBufHelpers.decodeIdentifier(buf);
        int length = buf.readInt();
        ByteBuf dataBuf = buf.readSlice(length);
        EcsEntity ecsEntity = CoreRegistries.safeAccess(CoreRegistries.ECS_ENTITY_REGISTRY, ecsEntityId, access);
        if (ecsEntity == null)
            return null;

        EcsEntityInstance ecsEntityInstance = EcsEntityInstance.create(ecsEntityId, ecsEntity, access);
        ecsEntityInstance.componentHolder.decodePartial(dataBuf, access);
        return ecsEntityInstance;
    }
}
