package net.zic.ascension.api.ascension.core.ecs_entity;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.rpg_engine.source.data_source.util.SerializerHandler;

public class EcsEntitySerializerHandler implements SerializerHandler<EcsEntityHolder> {
    @Override
    public EcsEntityHolder read(ValueInput input, RegistryAccess access) {
        EcsEntityHolder holder = new EcsEntityHolder();
        ValueInput.ValueInputList ecsEntitysInput = input.childrenListOrEmpty("ecsEntitys");
        for (ValueInput ecsEntityInput : ecsEntitysInput) {
            try {
                EcsEntityInstance instance = EcsEntityInstance.read(ecsEntityInput, access);
                if (instance == null)
                    continue;
                holder.addEcsEntity(instance);
            } catch (Exception exception) {
                AscensionCraft.LOGGER.debug("Error loading ecsEntity");
                AscensionCraft.LOGGER.debug("stacktrace: ", exception);
            }
        }
        return holder;
    }

    @Override
    public void write(EcsEntityHolder writable, ValueOutput output, RegistryAccess access) {
        ValueOutput.ValueOutputList ecsEntityOutputList = output.childrenList("ecsEntitys");
        for (EcsEntityInstance instance : writable.getEcsEntityInstances()) {
            try {
                instance.write(ecsEntityOutputList.addChild(), access);
            } catch (Exception exception) {
                AscensionCraft.LOGGER.error("Error writing ecsEntity {}", instance.getEcsEntityId());
                AscensionCraft.LOGGER.error("stacktrace: ", exception);
            }
        }
    }
}
