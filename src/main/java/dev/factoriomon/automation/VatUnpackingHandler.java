package dev.factoriomon.automation;

import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Create 6's Packager and the Apothecary Vat (0.9.0, PLAN_090 6.1). Create's default handler pushes every stack in and always says yes,
 * so an order with the ingredients of two recipes would reach the vat whole and leave it in {@code MIXTURE} for good. This one agrees
 * only to a package the vat can hold (every item taken, all of them fit the 9 slots) and that, with the contents, belongs to one recipe
 * ({@link dev.factoriomon.content.vat.VatUnpackingDecision}); otherwise it says no before anything is inserted, so the package stays
 * at the packager and no item is lost.
 */
public final class VatUnpackingHandler implements UnpackingHandler {
    public static final VatUnpackingHandler INSTANCE = new VatUnpackingHandler();

    private VatUnpackingHandler() {
    }

    @Override
    public boolean unpack(Level level, BlockPos pos, BlockState state, Direction side, List<ItemStack> items,
                          @Nullable PackageOrderWithCrafts orderContext, boolean simulate) {
        if (!(level.getBlockEntity(pos) instanceof ApothecaryVatBlockEntity vat) || !vat.acceptsPackage(items)) {
            return false;
        }
        if (!simulate) {
            for (ItemStack stack : items) {
                vat.insertInput(stack.copy(), false);
            }
        }
        return true;
    }
}
