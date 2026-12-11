package dev.factoriomon.automation;

import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.block.chest.GildedChestBlock;
import com.cobblemon.mod.common.block.entity.GildedChestBlockEntity;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.contraption.storage.item.simple.SimpleMountedStorage;
import com.simibubi.create.api.contraption.storage.item.simple.SimpleMountedStorageType;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Gilded chests as contraption storage (DESIGN_0_2.md, section 4). Create's ready types do not fit: the fallback type
 * takes only a plain {@code ItemStackHandler}, and the chest type reads {@code ChestBlock.TYPE} when its menu opens.
 * This is Create's simple storage over the chest's {@link Container}, without the Gimmighoul chest, with the gilded
 * chest's sounds. When the contraption is assembled the chest's loot table (if any) is rolled once by reading the
 * slots; when it is placed back every slot is overwritten with what the storage holds.
 */
public final class GildedChestStorage extends SimpleMountedStorage {
    public static final MapCodec<GildedChestStorage> CODEC = SimpleMountedStorage.codec(GildedChestStorage::new);

    public GildedChestStorage(IItemHandler handler) {
        super(FmAutomation.GILDED_CHEST_STORAGE.get(), handler);
    }

    /** Real gilded chests only: the Gimmighoul chest is a Pokémon in disguise and holds nothing. */
    public static boolean isRealChest(BlockState state) {
        return state.getBlock() instanceof GildedChestBlock chest && !chest.isFake();
    }

    @Override
    public void unmount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
        if (be instanceof GildedChestBlockEntity chest && getSlots() == chest.getContainerSize()) {
            for (int i = 0; i < getSlots(); i++) {
                chest.setItem(i, getStackInSlot(i));
            }
            chest.setChanged();
        }
    }

    @Override
    protected void playOpeningSound(ServerLevel level, Vec3 pos) {
        level.playSound(null, pos.x, pos.y, pos.z, CobblemonSounds.GILDED_CHEST_OPEN, SoundSource.BLOCKS, .75f, 1f);
    }

    @Override
    protected void playClosingSound(ServerLevel level, Vec3 pos) {
        level.playSound(null, pos.x, pos.y, pos.z, CobblemonSounds.GILDED_CHEST_CLOSE, SoundSource.BLOCKS, .75f, 1f);
    }

    public static final class Type extends SimpleMountedStorageType<GildedChestStorage> {
        public Type() {
            super(GildedChestStorage.CODEC);
        }

        @Override
        protected IItemHandler getHandler(Level level, BlockEntity be) {
            return FmConfig.on(FmConfig.COMMON.gildedChests) && be instanceof GildedChestBlockEntity chest
                    && isRealChest(chest.getBlockState()) ? new InvWrapper(chest) : null;
        }

        @Override
        protected SimpleMountedStorage createStorage(IItemHandler handler) {
            return new GildedChestStorage(handler);
        }
    }
}
