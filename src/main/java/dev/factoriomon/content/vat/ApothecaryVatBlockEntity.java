package dev.factoriomon.content.vat;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.compat.cobblemon.CobblemonSeasoning;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.VatPowerSource;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmRecipes;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Apothecary Vat logic (0.7.0, DESIGN.md 22).
 * <ul>
 * <li>Storage: {@link #input} (9 slots, only items some vat recipe takes), {@link #output} (4 slots), {@link #tank}
 * (4000 mB of water) and {@link #energy} (64 000 FE, takes up to 8192 FE per tick, gives nothing back).</li>
 * <li>{@link VatMath#SETTLE_TICKS} ticks after the last item came in, the vat looks for the one recipe whose
 * ingredients the contents are exactly k times ({@link VatMatching}); a mixture matches nothing and waits.</li>
 * <li>Power: by {@link VatPowerSource}; with energy the {@link VatMath.Governor} picks the tier from the flow, below a
 * recipe's {@code min_tier} the vat warms up (draws its tier, makes no progress) until the flow carries it higher.</li>
 * </ul>
 */
public class ApothecaryVatBlockEntity extends KineticBlockEntity {
    public enum Status {
        IDLE, SETTLING, MIXTURE, NO_WATER, OUTPUT_FULL, TOO_SLOW, NO_POWER, WARMING, RUNNING;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    final ItemStackHandler input = new ItemStackHandler(VatMath.INPUT_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return takes(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            inputChanged();
        }
    };
    final ItemStackHandler output = new ItemStackHandler(VatMath.OUTPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            contentsChanged();
        }
    };
    final FluidTank tank = new FluidTank(VatMath.TANK, s -> s.getFluid().isSame(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            contentsChanged();
        }
    };
    final Energy energy = new Energy();
    private final VatMath.Governor governor = new VatMath.Governor();
    private final IItemHandler automation = new AutomationHandler();

    private double progress;
    private int settle;
    @Nullable
    private RecipeHolder<ApothecaryBrewingRecipe> current;
    private int batches;
    private boolean recipeDirty = true;
    private boolean syncNeeded;
    private int syncTimer;
    // Shown on clients (goggles, renderer); computed on the server
    private Status status = Status.IDLE;
    private int tier;
    private boolean heated;
    private int average;
    private ItemStack showing = ItemStack.EMPTY;
    private int needTier;
    private int totalTicks;

    public ApothecaryVatBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
        super.addBehaviours(behaviours);
    }

    // Capabilities

    public IItemHandler itemCapability(@Nullable Direction side) {
        return automation;
    }

    @Nullable
    public IFluidHandler fluidCapability(@Nullable Direction side) {
        return side == Direction.UP ? null : tank;
    }

    public IEnergyStorage energyCapability(@Nullable Direction side) {
        return energy;
    }

    /** Puts items in, stacked; used by players, funnels and belts. */
    public ItemStack insertInput(ItemStack stack, boolean simulate) {
        if (!takes(stack)) {
            return stack;
        }
        return ItemHandlerHelper.insertItemStacked(input, stack, simulate);
    }

    /**
     * Whether a Create package of these items may be put in (PLAN_090 6.1): all taken, all fit the nine slots, and with the contents
     * they belong to one recipe ({@link VatUnpackingDecision}).
     */
    public boolean acceptsPackage(List<ItemStack> items) {
        List<ItemStack> incoming = items.stream().filter(s -> !s.isEmpty()).toList();
        if (incoming.isEmpty() || !incoming.stream().allMatch(this::takes)) {
            return false;
        }
        ItemStackHandler copy = new ItemStackHandler(input.getSlots());
        for (int i = 0; i < input.getSlots(); i++) {
            copy.setStackInSlot(i, input.getStackInSlot(i).copy());
        }
        for (ItemStack stack : incoming) {
            if (!ItemHandlerHelper.insertItemStacked(copy, stack.copy(), false).isEmpty()) {
                return false;
            }
        }
        List<List<net.minecraft.world.item.crafting.Ingredient>> recipes = recipes().stream().map(r -> r.value().ingredientList()).toList();
        return VatUnpackingDecision.accepts(recipes, contents().stream().filter(s -> !s.isEmpty()).toList(), incoming,
                (ing, stack) -> ing.test(stack));
    }

    // Recipes

    private List<RecipeHolder<ApothecaryBrewingRecipe>> recipes() {
        return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(FmRecipes.APOTHECARY_BREWING.get());
    }

    /** Whether some vat recipe takes the item. */
    public boolean takes(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<ApothecaryBrewingRecipe> r : recipes()) {
            if (r.value().takes(stack)) {
                return true;
            }
        }
        return false;
    }

    private List<ItemStack> contents() {
        List<ItemStack> list = new ArrayList<>();
        for (int i = 0; i < input.getSlots(); i++) {
            list.add(input.getStackInSlot(i));
        }
        return list;
    }

    /** The recipe the contents are exactly k times, with k; computed again after the input changed. */
    private void findRecipe() {
        recipeDirty = false;
        List<ItemStack> stacks = contents();
        RecipeHolder<ApothecaryBrewingRecipe> found = null;
        int k = 0;
        if (stacks.stream().anyMatch(s -> !s.isEmpty())) {
            for (RecipeHolder<ApothecaryBrewingRecipe> r : recipes()) {
                VatMatching.Match m = r.value().match(stacks);
                if (m.matches()) {
                    found = r;
                    k = m.batches();
                    break;
                }
            }
        }
        if (found == null || current == null || !found.id().equals(current.id())) {
            progress = 0;
        }
        current = found;
        batches = k;
    }

    // Tick

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            if (status == Status.RUNNING && level.random.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.BUBBLE_POP, worldPosition.getX() + .2 + level.random.nextDouble() * .6,
                        worldPosition.getY() + .8, worldPosition.getZ() + .2 + level.random.nextDouble() * .6, 0, .02, 0);
            }
            return;
        }
        FmConfig.VatSettings settings = FmConfig.vat();
        VatPowerSource source = settings.powerSource().resolve(ModList.get().isLoaded("create_new_age"));
        int[] thresholds = settings.thresholds();
        int received = energy.takeReceived();
        if (settle > 0) {
            settle--;
        }
        if (settle == 0 && recipeDirty) {
            findRecipe();
        }

        Status next = check(source);
        boolean canRun = next == null;
        // Fire Pokémon heat the vat with any power source: the Poké Hearth is made for it
        int heatTier = source.usesHeat() || FmBlocks.POKE_HEARTH.has(level.getBlockState(worldPosition.below())) ? heatTier() : 0;
        if (source.usesEnergy()) {
            governor.tick(received, energy.stored, canRun, thresholds);
        }
        boolean useEnergy = source.usesEnergy() && governor.tier() > heatTier;
        int newTier = useEnergy ? governor.tier() : heatTier;
        boolean newHeated = !useEnergy && heatTier > 0;
        int newAverage = (int) Math.round(governor.average());
        ApothecaryBrewingRecipe recipe = current == null ? null : current.value();
        int newNeed = recipe == null ? 0 : recipe.minTier();
        if (canRun) {
            next = run(recipe, newTier, useEnergy, thresholds, settings.timeMultiplier());
        }
        set(next, newTier, newHeated, newAverage, newNeed, recipe);
        if (syncNeeded || (++syncTimer >= 10 && status == Status.RUNNING)) {
            syncTimer = 0;
            syncNeeded = false;
            sendData();
            setChanged();
        }
    }

    /** Why the vat cannot work now, or {@code null} when it can. */
    @Nullable
    private Status check(VatPowerSource source) {
        boolean empty = contents().stream().allMatch(ItemStack::isEmpty);
        if (empty) {
            return Status.IDLE;
        }
        if (settle > 0 || recipeDirty) {
            return Status.SETTLING;
        }
        if (current == null) {
            return Status.MIXTURE;
        }
        ApothecaryBrewingRecipe recipe = current.value();
        if (tank.getFluidAmount() < recipe.water()) {
            return Status.NO_WATER;
        }
        if (!outputFits(recipe)) {
            return Status.OUTPUT_FULL;
        }
        if (VatMath.rpmFactor(getSpeed()) <= 0) {
            return Status.TOO_SLOW;
        }
        return null;
    }

    private Status run(ApothecaryBrewingRecipe recipe, int tier, boolean useEnergy, int[] thresholds, double timeMultiplier) {
        if (tier <= 0) {
            return Status.NO_POWER;
        }
        if (useEnergy) {
            int draw = thresholds[tier - 1];
            if (energy.stored < draw) {
                return Status.NO_POWER;
            }
            energy.stored -= draw;
            setChanged();
        }
        if (tier < recipe.minTier()) {
            return Status.WARMING;
        }
        progress += VatMath.progressPerTick(tier, getSpeed()) / timeMultiplier;
        totalTicks = VatMath.ticks(recipe.processingTime(), tier, getSpeed(), timeMultiplier);
        if (progress + 1e-9 >= recipe.processingTime()) {
            progress = 0;
            finish(recipe);
        }
        return Status.RUNNING;
    }

    private void finish(ApothecaryBrewingRecipe recipe) {
        VatMatching.Match m = recipe.match(contents());
        if (!m.matches()) {
            recipeDirty = true;
            return;
        }
        // 0.9.0 / 1.0.0: the seasonings of a seasoned recipe are the inputs after the first (the base); read them, and the base, before they go
        VatSeasoning seasoning = recipe.seasoning();
        List<ItemStack> seasonings = new ArrayList<>();
        ItemStack base = ItemStack.EMPTY;
        if (seasoning != null) {
            int[] slots = m.oneBatch();
            if (slots.length > 0 && slots[0] >= 0) {
                base = input.getStackInSlot(slots[0]).copyWithCount(1);
            }
            for (int i = 1; i < slots.length; i++) {
                if (slots[i] >= 0) {
                    seasonings.add(input.getStackInSlot(slots[i]).copyWithCount(1));
                }
            }
        }
        for (int slot : m.oneBatch()) {
            input.extractItem(slot, 1, false);
        }
        if (recipe.water() > 0) {
            tank.drain(recipe.water(), IFluidHandler.FluidAction.EXECUTE);
        }
        for (ItemStack result : resultsOf(recipe, base)) {
            if (seasoning != null) {
                CobblemonSeasoning.apply(result, seasonings, seasoning.processors());
            }
            ItemStack rest = ItemHandlerHelper.insertItemStacked(output, result, false);
            if (!rest.isEmpty()) {
                ItemHelper.dropContents(level, worldPosition, new ItemStackHandler(NonNullList.of(ItemStack.EMPTY, rest)));
            }
        }
        // The rest is k - 1 copies of the same recipe: no settling, keep going
        settle = 0;
        findRecipe();
        level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5f, 1.2f);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EFFECT, worldPosition.getX() + .5, worldPosition.getY() + 1.05,
                    worldPosition.getZ() + .5, 6, .25, .05, .25, .02);
        }
    }

    /** The stacks a batch of {@code recipe} makes: its results, or for {@code copy_base} one copy of the base (the first input) with all its components. */
    private static List<ItemStack> resultsOf(ApothecaryBrewingRecipe recipe, ItemStack base) {
        VatSeasoning seasoning = recipe.seasoning();
        if (seasoning != null && seasoning.copyBase() && !base.isEmpty()) {
            return List.of(base.copyWithCount(1));
        }
        return recipe.results();
    }

    /** The base of the batch the vat holds now (the stack the first ingredient took), for a {@code copy_base} recipe. */
    private ItemStack currentBase(ApothecaryBrewingRecipe recipe) {
        if (recipe.seasoning() == null || !recipe.seasoning().copyBase()) {
            return ItemStack.EMPTY;
        }
        VatMatching.Match m = recipe.match(contents());
        int[] slots = m.oneBatch();
        return m.matches() && slots.length > 0 && slots[0] >= 0 ? input.getStackInSlot(slots[0]).copyWithCount(1) : ItemStack.EMPTY;
    }

    private boolean outputFits(ApothecaryBrewingRecipe recipe) {
        ItemStackHandler copy = new ItemStackHandler(output.getSlots());
        for (int i = 0; i < output.getSlots(); i++) {
            copy.setStackInSlot(i, output.getStackInSlot(i).copy());
        }
        for (ItemStack result : resultsOf(recipe, currentBase(recipe))) {
            if (!ItemHandlerHelper.insertItemStacked(copy, result, false).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Tier of the Blaze Burner below: lit II, superheated IV, else 0. */
    public int heatTier() {
        HeatLevel heat = BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(worldPosition.below()));
        if (heat == HeatLevel.SEETHING) {
            return VatMath.SUPERHEAT_TIER;
        }
        return heat.isAtLeast(HeatLevel.FADING) ? VatMath.HEAT_TIER : 0;
    }

    private void set(Status status, int tier, boolean heated, int average, int need, @Nullable ApothecaryBrewingRecipe recipe) {
        ItemStack shown = recipe == null ? ItemStack.EMPTY : recipe.results().get(0);
        if (status != this.status || tier != this.tier || heated != this.heated || need != this.needTier
                || !ItemStack.isSameItemSameComponents(shown, showing) || Math.abs(average - this.average) > 4) {
            syncNeeded = true;
        }
        this.status = status;
        this.tier = tier;
        this.heated = heated;
        this.average = average;
        this.needTier = need;
        this.showing = shown;
        if (status != Status.RUNNING) {
            totalTicks = 0;
        }
    }

    // Player interaction

    ItemInteractionResult use(Player player, InteractionHand hand, ItemStack held) {
        if (FluidUtil.getFluidHandler(held).isPresent()) {
            return FluidUtil.interactWithFluidHandler(player, hand, tank)
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.FAIL;
        }
        if (held.isEmpty()) {
            if (!level.isClientSide) {
                boolean took = false;
                if (!player.isShiftKeyDown()) {
                    for (int slot = 0; slot < output.getSlots(); slot++) {
                        ItemStack stack = output.getStackInSlot(slot);
                        if (!stack.isEmpty()) {
                            took = true;
                            player.getInventory().placeItemBackInInventory(stack.copy());
                            output.setStackInSlot(slot, ItemStack.EMPTY);
                        }
                    }
                }
                if (!took) {
                    // Sneaking, or nothing made yet: the inputs come back (a wrong mixture is undone by hand)
                    for (int slot = 0; slot < input.getSlots(); slot++) {
                        ItemStack stack = input.getStackInSlot(slot);
                        if (!stack.isEmpty()) {
                            player.getInventory().placeItemBackInInventory(stack.copy());
                            input.setStackInSlot(slot, ItemStack.EMPTY);
                        }
                    }
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (takes(held)) {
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

    public ItemStackHandler inputHandler() {
        return input;
    }

    public ItemStackHandler outputHandler() {
        return output;
    }

    public FluidTank getTank() {
        return tank;
    }

    public int energyStored() {
        return energy.stored;
    }

    /** Fills the buffer directly (tests). */
    public void setEnergy(int stored) {
        energy.stored = Math.max(0, Math.min(VatMath.CAPACITY, stored));
    }

    public VatMath.Governor governor() {
        return governor;
    }

    public Status status() {
        return status;
    }

    public int tier() {
        return tier;
    }

    public boolean heated() {
        return heated;
    }

    @Nullable
    public RecipeHolder<ApothecaryBrewingRecipe> currentRecipe() {
        return current;
    }

    public int batches() {
        return batches;
    }

    public double progress() {
        return progress;
    }

    int comparatorSignal() {
        return ItemHelper.calcRedstoneFromInventory(output);
    }

    private void inputChanged() {
        settle = VatMath.SETTLE_TICKS;
        recipeDirty = true;
        contentsChanged();
    }

    private void contentsChanged() {
        syncNeeded = true;
        setChanged();
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, input);
        ItemHelper.dropContents(level, worldPosition, output);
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
        tag.putInt("Energy", energy.stored);
        tag.putDouble("Progress", progress);
        tag.putInt("GovernorTier", governor.tier());
        tag.putInt("Settle", settle);
        if (clientPacket) {
            tag.putString("Status", status.name());
            tag.putInt("Tier", tier);
            tag.putBoolean("Heated", heated);
            tag.putInt("Average", average);
            tag.putInt("NeedTier", needTier);
            tag.putInt("TotalTicks", totalTicks);
            tag.putInt("Batches", batches);
            if (!showing.isEmpty()) {
                tag.put("Showing", showing.save(registries));
            }
        }
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        input.deserializeNBT(registries, tag.getCompound("Input"));
        output.deserializeNBT(registries, tag.getCompound("Output"));
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        energy.stored = Math.max(0, Math.min(VatMath.CAPACITY, tag.getInt("Energy")));
        progress = tag.getDouble("Progress");
        governor.setTier(tag.getInt("GovernorTier"));
        settle = tag.getInt("Settle");
        recipeDirty = true;
        if (clientPacket) {
            try {
                status = Status.valueOf(tag.getString("Status"));
            } catch (IllegalArgumentException e) {
                status = Status.IDLE;
            }
            tier = tag.getInt("Tier");
            heated = tag.getBoolean("Heated");
            average = tag.getInt("Average");
            needTier = tag.getInt("NeedTier");
            totalTicks = tag.getInt("TotalTicks");
            batches = tag.getInt("Batches");
            showing = tag.contains("Showing") ? ItemStack.parseOptional(registries, tag.getCompound("Showing")) : ItemStack.EMPTY;
        }
        super.read(tag, registries, clientPacket);
    }

    // Goggles

    private static final String[] ROMAN = {"0", "I", "II", "III", "IV", "V", "VI"};

    public static String roman(int tier) {
        return ROMAN[Math.max(0, Math.min(VatMath.TIERS, tier))];
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        FmConfig.VatSettings settings = FmConfig.vat();
        VatPowerSource source = settings.powerSource().resolve(ModList.get().isLoaded("create_new_age"));
        lang("title").forGoggles(tooltip);
        ChatFormatting color = switch (status) {
            case RUNNING -> ChatFormatting.GREEN;
            case IDLE, SETTLING -> ChatFormatting.DARK_GRAY;
            case WARMING -> ChatFormatting.YELLOW;
            default -> ChatFormatting.GOLD;
        };
        lang(status == Status.NO_POWER && VatPowerSource.newAgeActive() ? "status.no_power_energy" : "status." + status.key()).style(color).forGoggles(tooltip, 1);
        if (!showing.isEmpty()) {
            lang("recipe", showing.getHoverName(), showing.getCount(), batches).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
            if (needTier > 1) {
                lang("need_tier", roman(needTier)).style(tier >= needTier ? ChatFormatting.DARK_GREEN : ChatFormatting.YELLOW)
                        .forGoggles(tooltip, 2);
            }
        }
        if (status == Status.RUNNING && totalTicks > 0 && totalTicks < Integer.MAX_VALUE) {
            lang("time", String.format(Locale.ROOT, "%.1f", totalTicks / 20.0)).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        }
        lang("source." + source.id()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (tier > 0) {
            if (heated) {
                lang("tier_heat", roman(tier), format(VatMath.multiplier(tier))).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            } else {
                lang("tier", roman(tier), format(VatMath.multiplier(tier)), settings.thresholds()[tier - 1])
                        .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
            }
        } else {
            lang("tier_none").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        }
        if (source.usesEnergy()) {
            lang("buffer", energy.stored, VatMath.CAPACITY).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            lang("intake", average).style(ChatFormatting.GRAY).forGoggles(tooltip, 2);
        }
        lang("water", tank.getFluidAmount(), VatMath.TANK).style(ChatFormatting.BLUE).forGoggles(tooltip, 1);
        lang("speed", Math.round(Math.abs(getSpeed())), format(VatMath.rpmFactor(getSpeed()))).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 1);
        tooltip.add(Component.empty());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    static LangBuilder lang(String key, Object... args) {
        return new LangBuilder(FactorioMon.ID).translate("goggles.apothecary_vat." + key, args);
    }

    private static String format(double value) {
        return Math.abs(value - Math.round(value)) < 1e-6 ? String.valueOf(Math.round(value))
                : String.format(Locale.ROOT, "%.2f", value).replaceAll("0+$", "");
    }

    /** Forge Energy buffer: takes, never gives; counts what came in since the last tick. */
    final class Energy implements IEnergyStorage {
        int stored;
        private int received;

        int takeReceived() {
            int r = received;
            received = 0;
            return r;
        }

        private boolean accepts() {
            return level == null || FmConfig.vat().powerSource().resolve(ModList.get().isLoaded("create_new_age")).usesEnergy();
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            if (amount <= 0 || !accepts()) {
                return 0;
            }
            int room = VatMath.MAX_RECEIVE - received;
            int taken = Math.max(0, Math.min(Math.min(amount, room), VatMath.CAPACITY - stored));
            if (!simulate && taken > 0) {
                stored += taken;
                received += taken;
                setChanged();
            }
            return taken;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return stored;
        }

        @Override
        public int getMaxEnergyStored() {
            return VatMath.CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return accepts();
        }
    }

    /** One handler for every side: insert into the input (stacked, only items of vat recipes), extract from the output. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return VatMath.INPUT_SLOTS + VatMath.OUTPUT_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < VatMath.INPUT_SLOTS ? input.getStackInSlot(slot) : output.getStackInSlot(slot - VatMath.INPUT_SLOTS);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < VatMath.INPUT_SLOTS ? insertInput(stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < VatMath.INPUT_SLOTS ? ItemStack.EMPTY : output.extractItem(slot - VatMath.INPUT_SLOTS, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < VatMath.INPUT_SLOTS && takes(stack);
        }
    }
}
