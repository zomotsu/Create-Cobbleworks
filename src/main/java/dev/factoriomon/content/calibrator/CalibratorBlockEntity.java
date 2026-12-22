package dev.factoriomon.content.calibrator;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.calibrator.CalibrationMath.Action;
import dev.factoriomon.content.calibrator.CalibrationMath.Settings;
import dev.factoriomon.content.calibrator.CalibrationMath.Speed;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ball Calibrator logic (DESIGN.md 3.1–3.5).
 * <ul>
 * <li>Three separate storages: {@link #input} (1 slot, up to 16), {@link #output} (9 slots: balls and scrap) and the
 * die (not reachable by automation). Funnels, chutes, hoppers, belts and the Mechanical Arm see one handler on every
 * side: insertion goes to the input, extraction comes from the output.</li>
 * <li>{@link #tank}: 1000 mB, boiled enamel only, reachable from every side except the shaft.</li>
 * <li>Stress: light mode at {@code stressLight} SU/RPM, heavy mode at {@code stressHeavy} while the ball inside belongs
 * to a fast window. The mode follows the input, never the speed, so an overstressed network stays overstressed
 * instead of flickering; it falls back to light only after {@link #LIGHT_HOLD} ticks without such a ball.</li>
 * </ul>
 */
public class CalibratorBlockEntity extends KineticBlockEntity {
    public static final int INPUT_LIMIT = 16;
    public static final int OUTPUT_SLOTS = 9;
    public static final int TANK_CAPACITY = 1000;
    /** Ticks without a heavy recipe before the stress drops back to light mode. */
    public static final int LIGHT_HOLD = 100;

    final ItemStackHandler input = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return INPUT_LIMIT;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return findRecipe(stack) != null;
        }

        @Override
        protected void onContentsChanged(int slot) {
            contentsChanged();
        }
    };
    final ItemStackHandler output = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            contentsChanged();
        }
    };
    final FluidTank tank = new FluidTank(TANK_CAPACITY, CalibratorBlockEntity::isEnamel) {
        @Override
        protected void onContentsChanged() {
            contentsChanged();
        }
    };
    private ItemStack die = ItemStack.EMPTY;
    private final IItemHandler automation = new AutomationHandler();

    private int timer;
    private int totalTime;
    private boolean running;
    private boolean destroying;
    private boolean heavy;
    private int lightTicks;
    private boolean syncNeeded;
    /** 1.1.0: who placed or last used it, for the advancements. */
    @Nullable
    private java.util.UUID operator;
    @Nullable
    private RecipeHolder<CalibratingRecipe> cached;

    public CalibratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
        super.addBehaviours(behaviours);
    }

    public static boolean isEnamel(FluidStack stack) {
        return stack.getFluid().isSame(FmFluids.BOILED_ENAMEL.getSource());
    }

    public static Fluid enamel() {
        return FmFluids.BOILED_ENAMEL.getSource();
    }

    // Capabilities

    public IItemHandler itemCapability(@Nullable Direction side) {
        return automation;
    }

    @Nullable
    public IFluidHandler fluidCapability(@Nullable Direction side) {
        return side != null && side == CalibratorBlock.shaftSide(getBlockState()) ? null : tank;
    }

    /** Inserts into the input slot; used by items thrown on top and by the player. */
    public ItemStack insertInput(ItemStack stack, boolean simulate) {
        return input.insertItem(0, stack, simulate);
    }

    // Recipes

    @Nullable
    public RecipeHolder<CalibratingRecipe> findRecipe(ItemStack stack) {
        if (stack.isEmpty() || level == null || CalibratingRecipe.isAssembling(stack)) {
            return null;
        }
        SingleRecipeInput in = new SingleRecipeInput(stack);
        if (cached != null && cached.value().matches(in, level)) {
            return cached;
        }
        RecipeHolder<CalibratingRecipe> found = level.getRecipeManager()
                .getRecipeFor(dev.factoriomon.registry.FmRecipes.CALIBRATING.get(), in, level).orElse(null);
        if (found != null) {
            cached = found;
        }
        return found;
    }

    @Nullable
    public RecipeHolder<CalibratingRecipe> currentRecipe() {
        return findRecipe(input.getStackInSlot(0));
    }

    // Tick

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            if (running && getSpeed() != 0 && level.random.nextInt(4) == 0) {
                spawnParticles();
            }
            return;
        }

        Settings settings = FmConfig.calibrator();
        ItemStack in = input.getStackInSlot(0);
        RecipeHolder<CalibratingRecipe> holder = findRecipe(in);
        CalibrationMath.Window window = holder == null ? null : holder.value().window().resolve(settings);
        updateStressMode(window != null && window.heavy(), settings);

        if (holder == null) {
            stop();
        } else {
            process(holder.value(), window, in, settings);
        }
        if (syncNeeded) {
            syncNeeded = false;
            sendData();
            setChanged();
        }
    }

    private void process(CalibratingRecipe recipe, CalibrationMath.Window window, ItemStack in, Settings settings) {
        Speed speed = CalibrationMath.classify(getSpeed(), window);
        Action action = CalibrationMath.action(speed, recipe.overspeed().math);
        if (action == Action.WAIT) {
            return; // paused: the timer keeps its value until the speed is right again
        }
        boolean destroy = action == Action.DESTROY;
        if (running && destroy != destroying) {
            stop(); // the speed crossed the upper edge mid-run: start over in the other mode
        }
        if (!running) {
            if (!outputFits(recipe, destroy, settings)) {
                return;
            }
            running = true;
            destroying = destroy;
            totalTime = destroy ? CalibrationMath.DESTROY_TIME : recipe.ticks(settings, in);
            timer = totalTime;
            syncNeeded = true;
            return;
        }
        if (--timer > 0) {
            if (timer % 10 == 0) {
                syncNeeded = true;
            }
            return;
        }
        finish(recipe, speed, settings);
        stop();
    }

    private void stop() {
        if (running || timer != 0) {
            running = false;
            destroying = false;
            timer = 0;
            totalTime = 0;
            syncNeeded = true;
        }
    }

    private void finish(CalibratingRecipe recipe, Speed speed, Settings settings) {
        ItemStack ball = input.extractItem(0, 1, false);
        if (ball.isEmpty()) {
            return;
        }
        if (destroying) {
            insertOutput(recipe.scrap());
            playSound(true);
            return;
        }
        int per = settings.enamelPerBall();
        boolean enamel = per > 0 ? tank.getFluidAmount() >= per : !tank.isEmpty();
        int levers = CalibrationMath.levers(!die.isEmpty(), enamel, speed);
        if (enamel && per > 0) {
            tank.drain(per, IFluidHandler.FluidAction.EXECUTE);
        }
        double chance = recipe.scrapChanceAt(levers, settings, ball);
        if (!recipe.scrap().isEmpty() && CalibrationMath.isScrap(chance, level.random.nextDouble())) {
            insertOutput(recipe.scrap());
            playSound(true);
            return;
        }
        ItemStack result = recipe.result();
        result.setCount(recipe.yieldAt(levers, settings));
        insertOutput(result);
        playSound(false);
        if (operator != null && level instanceof ServerLevel server
                && server.getServer().getPlayerList().getPlayer(operator) instanceof net.minecraft.server.level.ServerPlayer player) {
            dev.factoriomon.content.FmAdvancements.calibrated(player, result);
        }
    }

    private void insertOutput(ItemStack stack) {
        ItemStack rest = ItemHandlerHelper.insertItemStacked(output, stack, false);
        if (!rest.isEmpty()) {
            ItemHelper.dropContents(level, worldPosition, new ItemStackHandler(net.minecraft.core.NonNullList.of(ItemStack.EMPTY, rest)));
        }
    }

    private boolean outputFits(CalibratingRecipe recipe, boolean destroy, Settings settings) {
        if (destroy) {
            return ItemHandlerHelper.insertItemStacked(output, recipe.scrap(), true).isEmpty();
        }
        ItemStack result = recipe.result();
        result.setCount(recipe.yieldAt(CalibrationMath.LEVERS, settings));
        boolean resultFits = ItemHandlerHelper.insertItemStacked(output, result, true).isEmpty();
        boolean scrapFits = recipe.scrap().isEmpty() || ItemHandlerHelper.insertItemStacked(output, recipe.scrap(), true).isEmpty();
        return resultFits && scrapFits;
    }

    // Stress

    private void updateStressMode(boolean wantHeavy, Settings settings) {
        if (wantHeavy) {
            lightTicks = 0;
            heavy = true;
        } else if (heavy && ++lightTicks >= LIGHT_HOLD) {
            heavy = false;
            lightTicks = 0;
        }
        // Mode change or a changed config value: tell the network once.
        if ((float) settings.stressImpact(heavy) != lastStressApplied && hasNetwork()) {
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            syncNeeded = true;
        }
    }

    @Override
    public float calculateStressApplied() {
        float impact = (float) FmConfig.calibrator().stressImpact(heavy);
        this.lastStressApplied = impact;
        return impact;
    }

    public boolean isHeavy() {
        return heavy;
    }

    // Player interaction

    /** Remembers a real player; Deployers and other fake players do not take the place of one. */
    public void usedBy(@Nullable net.minecraft.world.entity.LivingEntity entity) {
        if (entity instanceof net.minecraft.server.level.ServerPlayer player
                && !(player instanceof net.neoforged.neoforge.common.util.FakePlayer)) {
            operator = player.getUUID();
            setChanged();
        }
    }

    ItemInteractionResult use(Player player, InteractionHand hand, ItemStack held) {
        usedBy(player);
        if (held.is(FmItems.PRECISION_CALIBRATION_DIE.get())) {
            if (!die.isEmpty()) {
                return ItemInteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                die = held.copyWithCount(1);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level.playSound(null, worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.4f, 1.6f);
                notifyUpdate();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (held.isEmpty() && player.isShiftKeyDown() && !die.isEmpty()) {
            if (!level.isClientSide) {
                player.getInventory().placeItemBackInInventory(die);
                die = ItemStack.EMPTY;
                level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8f, 0.8f);
                notifyUpdate();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (FluidUtil.getFluidHandler(held).isPresent()) {
            return FluidUtil.interactWithFluidHandler(player, hand, tank)
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.FAIL;
        }
        if (held.isEmpty()) {
            if (!level.isClientSide) {
                boolean took = false;
                for (int slot = 0; slot < output.getSlots(); slot++) {
                    ItemStack stack = output.getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        took = true;
                        player.getInventory().placeItemBackInInventory(stack.copy());
                        output.setStackInSlot(slot, ItemStack.EMPTY);
                    }
                }
                if (!took && !input.getStackInSlot(0).isEmpty()) {
                    player.getInventory().placeItemBackInInventory(input.getStackInSlot(0).copy());
                    input.setStackInSlot(0, ItemStack.EMPTY);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (findRecipe(held) != null) {
            if (!level.isClientSide) {
                ItemStack rest = insertInput(held.copy(), false);
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, rest);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    // State for tests, rendering and goggles

    public ItemStack getInput() {
        return input.getStackInSlot(0);
    }

    public IItemHandler getOutput() {
        return output;
    }

    /** Direct access to the input slot, bypassing the recipe check (Ponder scenes, tests). */
    public ItemStackHandler inputHandler() {
        return input;
    }

    /** Direct access to the output buffer (Ponder scenes, tests). */
    public ItemStackHandler outputHandler() {
        return output;
    }

    public FluidTank getTank() {
        return tank;
    }

    public ItemStack getDie() {
        return die;
    }

    public boolean hasDie() {
        return !die.isEmpty();
    }

    /** Places or removes the die without a player (Ponder, tests). */
    public void setDie(ItemStack stack) {
        die = stack.copyWithCount(stack.isEmpty() ? 0 : 1);
        notifyUpdate();
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isDestroying() {
        return destroying;
    }

    public float progress() {
        return totalTime <= 0 ? 0 : 1 - timer / (float) totalTime;
    }

    int comparatorSignal() {
        return ItemHelper.calcRedstoneFromInventory(output);
    }

    private void contentsChanged() {
        syncNeeded = true;
        setChanged();
    }

    private void playSound(boolean scrap) {
        if (scrap) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25f, 1.8f);
        } else {
            level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.6f, 1.4f);
        }
        if (level instanceof ServerLevel server) {
            ItemStack shown = scrap ? FmItems.SPLINTERED_ANCIENT_CASING.asStack() : ItemStack.EMPTY;
            if (!shown.isEmpty()) {
                server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, shown),
                        worldPosition.getX() + .5, worldPosition.getY() + .6, worldPosition.getZ() + .5, 8, .2, .2, .2, .05);
            }
        }
    }

    private void spawnParticles() {
        ItemStack stack = input.getStackInSlot(0);
        if (stack.isEmpty()) {
            return;
        }
        level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, stack),
                worldPosition.getX() + .5 + (level.random.nextDouble() - .5) * .4, worldPosition.getY() + .5,
                worldPosition.getZ() + .5 + (level.random.nextDouble() - .5) * .4, 0, .03, 0);
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, input);
        ItemHelper.dropContents(level, worldPosition, output);
        if (!die.isEmpty()) {
            ItemHelper.dropContents(level, worldPosition, new ItemStackHandler(net.minecraft.core.NonNullList.of(ItemStack.EMPTY, die)));
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        invalidateCapabilities();
    }

    // Save and sync

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Input", input.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        if (!die.isEmpty()) {
            tag.put("Die", die.save(registries));
        }
        tag.putInt("Timer", timer);
        tag.putInt("TotalTime", totalTime);
        tag.putBoolean("Running", running);
        tag.putBoolean("Destroying", destroying);
        tag.putBoolean("Heavy", heavy);
        tag.putInt("LightTicks", lightTicks);
        if (operator != null && !clientPacket) {
            tag.putUUID("Operator", operator);
        }
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        input.deserializeNBT(registries, tag.getCompound("Input"));
        output.deserializeNBT(registries, tag.getCompound("Output"));
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        die = tag.contains("Die") ? ItemStack.parseOptional(registries, tag.getCompound("Die")) : ItemStack.EMPTY;
        timer = tag.getInt("Timer");
        totalTime = tag.getInt("TotalTime");
        running = tag.getBoolean("Running");
        destroying = tag.getBoolean("Destroying");
        heavy = tag.getBoolean("Heavy");
        lightTicks = tag.getInt("LightTicks");
        if (!clientPacket) {
            operator = tag.hasUUID("Operator") ? tag.getUUID("Operator") : null;
        }
        super.read(tag, registries, clientPacket);
    }

    // Goggles

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        Settings settings = FmConfig.calibrator();
        lang("title").forGoggles(tooltip);
        lang("speed", Math.round(Math.abs(getSpeed()))).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);

        ItemStack in = input.getStackInSlot(0);
        RecipeHolder<CalibratingRecipe> holder = findRecipe(in);
        if (holder == null) {
            lang(in.isEmpty() ? "idle" : "no_recipe").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        } else {
            CalibratingRecipe recipe = holder.value();
            CalibrationMath.Window w = recipe.window().resolve(settings);
            lang("window", windowName(recipe.window()), w.min(), w.max()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            if (w.hasExact()) {
                lang("exact", w.exactMin(), w.exactMax()).style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 2);
            }
            Speed speed = CalibrationMath.classify(getSpeed(), w);
            String status = switch (speed) {
                case STOPPED -> "stopped";
                case BELOW -> "below";
                case IN_WINDOW -> "in_window";
                case EXACT -> "exact_window";
                case OVERSPEED -> recipe.overspeed() == CalibratingRecipe.OverspeedMode.DESTROY ? "overspeed_destroy" : "overspeed_reject";
            };
            ChatFormatting color = switch (speed) {
                case EXACT -> ChatFormatting.GREEN;
                case IN_WINDOW -> ChatFormatting.DARK_GREEN;
                case OVERSPEED -> recipe.overspeed() == CalibratingRecipe.OverspeedMode.DESTROY ? ChatFormatting.RED : ChatFormatting.GOLD;
                default -> ChatFormatting.GOLD;
            };
            lang("status." + status).style(color).forGoggles(tooltip, 1);

            int per = settings.enamelPerBall();
            boolean enamel = per > 0 ? tank.getFluidAmount() >= per : !tank.isEmpty();
            int levers = CalibrationMath.levers(hasDie(), enamel, speed);
            lang("levers", levers, CalibrationMath.LEVERS).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            lever(tooltip, "lever.die", hasDie());
            lever(tooltip, "lever.enamel", enamel);
            lever(tooltip, "lever.exact", speed == Speed.EXACT);
            double chance = recipe.scrapChanceAt(levers, settings, in);
            lang("scrap", percent(chance)).style(chance > 0 ? ChatFormatting.GOLD : ChatFormatting.GREEN).forGoggles(tooltip, 1);
            lang("yield", recipe.yieldAt(levers, settings)).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
            if (running) {
                lang("progress", Math.round(progress() * 100)).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            }
        }
        lang("enamel", tank.getFluidAmount(), TANK_CAPACITY).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        lang(hasDie() ? "die.installed" : "die.missing").style(hasDie() ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)
                .forGoggles(tooltip, 1);
        lang(heavy ? "mode.heavy" : "mode.light", format(settings.stressImpact(heavy))).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 1);
        tooltip.add(Component.empty());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    private static void lever(List<Component> tooltip, String key, boolean on) {
        new LangBuilder(FactorioMon.ID).text(on ? "✔ " : "✘ ")
                .add(lang(key).component())
                .style(on ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)
                .forGoggles(tooltip, 2);
    }

    static LangBuilder lang(String key, Object... args) {
        return new LangBuilder(FactorioMon.ID).translate("goggles.calibrator." + key, args);
    }

    public static Component windowName(CalibrationWindow window) {
        return Component.translatable(FactorioMon.ID + ".window." + window.id());
    }

    public static String percent(double chance) {
        double p = chance * 100;
        return (Math.abs(p - Math.round(p)) < 1e-6 ? String.valueOf(Math.round(p)) : String.format(java.util.Locale.ROOT, "%.1f", p)) + "%";
    }

    private static String format(double value) {
        return Math.abs(value - Math.round(value)) < 1e-6 ? String.valueOf(Math.round(value)) : String.valueOf(value);
    }

    /** One handler for every side: insert into the input (only calibratable balls), extract from the output. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1 + OUTPUT_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? input.getStackInSlot(0) : output.getStackInSlot(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? input.insertItem(0, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : output.extractItem(slot - 1, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? INPUT_LIMIT : output.getSlotLimit(slot - 1);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && input.isItemValid(0, stack);
        }
    }
}
