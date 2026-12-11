package dev.factoriomon.registry;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.automation.FeBuffer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** Data attachments (0.9.0): the energy buffers of Cobblemon blocks that take Forge Energy. */
public final class FmAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, FactorioMon.ID);

    /** {@code factoriomon:fe_buffer}: saved with the block entity of the Healing Machine (and later the Restoration Tank). */
    public static final Supplier<AttachmentType<FeBuffer>> FE_BUFFER = ATTACHMENTS.register("fe_buffer",
            () -> AttachmentType.builder(() -> FeBuffer.EMPTY).serialize(FeBuffer.CODEC).build());

    private FmAttachments() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
