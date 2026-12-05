package net.zic.ascension.api.ascension.core;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.path.bonus.EntityPathBonusHolder;
import net.zic.ascension.api.ascension.core.qi_coating.QiCoatingSelection;
import net.zic.ascension.api.ascension.core.skill.mode.ManualModeSelection;
import net.zic.ascension.api.ascension.core.resource.DatapackResourceData;

import java.util.function.Supplier;

public class CoreAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AscensionCraft.MOD_ID);

    public static final Supplier<AttachmentType<DatapackResourceData>> DATAPACK_RESOURCES = ATTACHMENT_TYPES.register(
            "datapack_resources", () -> AttachmentType.builder(holder -> new DatapackResourceData())
                    .serialize(DatapackResourceData.CODEC.fieldOf("data"))
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<EntityPathBonusHolder>> PATH_BONUS_HOLDER = ATTACHMENT_TYPES.register(
            "path_bonus_holder",()-> AttachmentType.builder(
                            (holder)-> new EntityPathBonusHolder((LivingEntity) holder)
                    )
                    .sync(new EntityPathBonusHolder.SyncHandler())
                    .build()
    );

    //the mode picked on each cultivation manual's mode wheel
    public static final Supplier<AttachmentType<ManualModeSelection>> MANUAL_MODE_SELECTION = ATTACHMENT_TYPES.register(
            "manual_mode_selection", () -> AttachmentType.builder(holder -> new ManualModeSelection())
                    .serialize(ManualModeSelection.CODEC.fieldOf("selected"))
                    .sync(new ManualModeSelection.SyncHandler())
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<QiCoatingSelection>> QI_COATING_SELECTION = ATTACHMENT_TYPES.register(
            "qi_coating_selection", () -> AttachmentType.builder(holder -> new QiCoatingSelection())
                    .serialize(QiCoatingSelection.CODEC.fieldOf("selected"))
                    .sync(new QiCoatingSelection.SyncHandler())
                    .copyOnDeath()
                    .build()
    );

    public static void register(IEventBus bus){
        ATTACHMENT_TYPES.register(bus);
    }
}
