package net.zic.ascension.api.ascension.core.skill.mode;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The mode (a ModeEntry id) the player last picked on each cultivation manual's mode wheel, keyed by the manual's skill id.
 * Kept through death and relogging, and synced to the player themselves: the client predicts the same cast as the server
 * from it when the manual's slot key is pressed (SkillCastHandler), and the mode wheel shows the pick.
 */
@NullMarked
public class ManualModeSelection {
    public static final Codec<ManualModeSelection> CODEC = Codec.unboundedMap(Identifier.CODEC, Identifier.CODEC)
            .xmap(ManualModeSelection::new, selection -> selection.selected);

    private final Map<Identifier, Identifier> selected = new HashMap<>();

    public ManualModeSelection() {
    }

    private ManualModeSelection(Map<Identifier, Identifier> selected) {
        this.selected.putAll(selected);
    }

    public Optional<Identifier> get(Identifier manualId) {
        return Optional.ofNullable(selected.get(manualId));
    }

    public void set(Identifier manualId, Identifier modeId) {
        selected.put(manualId, modeId);
    }

    public static class SyncHandler implements AttachmentSyncHandler<ManualModeSelection> {
        @Override
        public void write(@NonNull RegistryFriendlyByteBuf buf, ManualModeSelection attachment, boolean initialSync) {
            buf.writeVarInt(attachment.selected.size());
            for (Map.Entry<Identifier, Identifier> entry : attachment.selected.entrySet()) {
                buf.writeIdentifier(entry.getKey());
                buf.writeIdentifier(entry.getValue());
            }
        }

        @Override
        public @Nullable ManualModeSelection read(@NonNull IAttachmentHolder holder, @NonNull RegistryFriendlyByteBuf buf, @Nullable ManualModeSelection previousValue) {
            ManualModeSelection selection = new ManualModeSelection();
            int size = buf.readVarInt();
            for (int i = 0; i < size; i++) {
                selection.selected.put(buf.readIdentifier(), buf.readIdentifier());
            }
            return selection;
        }

        //only the player themselves needs their picks
        @Override
        public boolean sendToPlayer(@NonNull IAttachmentHolder holder, @NonNull ServerPlayer to) {
            return holder == to;
        }
    }
}
