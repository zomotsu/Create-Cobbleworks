package dev.factoriomon.compat.jade;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.calibrator.CalibratorBlock;
import dev.factoriomon.content.vat.ApothecaryVatBlock;
import dev.factoriomon.content.worker.PokeDynamoBlock;
import dev.factoriomon.content.worker.PokeTreadmillBlock;
import dev.factoriomon.content.worker.WorkerBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Jade (1.1.0): looking at our machines shows what the Engineer's Goggles would. Client only, it reads what the block
 * entities already send for the goggles. Found by Jade through the annotation, never loaded without it.
 */
@WailaPlugin
public class FmJadePlugin implements IWailaPlugin {
    public static final ResourceLocation MACHINES = FactorioMon.id("machines");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        for (var block : List.of(CalibratorBlock.class, ApothecaryVatBlock.class, PokeDynamoBlock.class, PokeTreadmillBlock.class, WorkerBlock.class)) {
            registration.registerBlockComponent(Goggles.INSTANCE, block);
        }
    }

    private enum Goggles implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            // With the goggles on Create shows the same beside the crosshair
            var entity = accessor.getBlock() instanceof PokeTreadmillBlock
                    ? PokeTreadmillBlock.treadmill(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState()) : accessor.getBlockEntity();
            if (!(entity instanceof IHaveGoggleInformation machine) || GogglesItem.isWearingGoggles(accessor.getPlayer())) {
                return;
            }
            List<Component> lines = new ArrayList<>();
            if (machine.addToGoggleTooltip(lines, accessor.getPlayer().isShiftKeyDown()) && lines.size() > 1) {
                // The first line is the name of the block, which Jade has already
                tooltip.addAll(lines.subList(1, lines.size()));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return MACHINES;
        }
    }
}
