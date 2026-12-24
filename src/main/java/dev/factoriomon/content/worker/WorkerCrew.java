package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.api.cooking.Flavour;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.tags.CobblemonItemTags;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.item.berry.BerryItem;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.item.ItemHelper;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Candidate;
import dev.factoriomon.content.worker.WorkerMath.Job;
import dev.factoriomon.content.worker.WorkerMath.Settings;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Pokémon that work at one block, and their berries (PLAN_110). Shared by all of them. Reads
 * the Pasture next to the block every two seconds. It only reads the Pokémon and never changes them: berries go into the
 * block's own store, not into the Pokémon's fullness.
 */
public final class WorkerCrew {
    public static final int CHECK_TICKS = 40;
    /** Four slots, so that a mixed berry farm does not block the funnel. */
    public static final int FEED_SLOTS = 4;

    /** The block entity a crew belongs to. */
    public interface Site {
        WorkerCrew crew();

        Job job();

        /** Whether a Pasture at that side counts. */
        boolean touches(Direction side);

        /** Whether redstone gives the crew a break. */
        default boolean isPowered(Level level, BlockPos pos) {
            return level.hasNeighborSignal(pos);
        }

        /** Berries are eaten only while the crew has something to do. */
        boolean isBusy();

        /** How many times faster than usual the crew eats. */
        default int appetite() {
            return 1;
        }

        /** The workers or their strength changed; server only. */
        void onCrewChanged();

        /** Asked every two seconds while the player who placed the block is online. */
        default void checkAdvancements() {
        }
    }

    private final SmartBlockEntity be;
    private final Site site;

    private List<Candidate> workers = List.of();
    /** What was last read of each Pokémon in the Pasture, see {@link #candidates}. Not saved, apart from the crew. */
    private Map<UUID, Candidate> known = new HashMap<>();
    private int ticksUntilCheck;
    /** Worker-ticks left of the berry being eaten. */
    private int foodTicks;
    private boolean fed;
    private static final int UNKNOWN = -2;
    /** The answer of {@link #bestBerry}, asked every tick; forgotten when the berries or the crew change. */
    private int bestSlot = UNKNOWN;
    /** Who placed the block: gets the advancements. */
    @Nullable
    private UUID placer;

    private final ItemStackHandler feed = new ItemStackHandler(FEED_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(CobblemonItemTags.BERRIES);
        }

        @Override
        protected void onContentsChanged(int slot) {
            bestSlot = UNKNOWN;
            be.notifyUpdate();
        }
    };
    /** Funnels, chutes and arms only put berries in. */
    private final IItemHandler automation = new WorkerItems(feed, null);

    public <T extends SmartBlockEntity & Site> WorkerCrew(T be) {
        this.be = be;
        this.site = be;
    }

    public List<Candidate> workers() {
        return workers;
    }

    public int power() {
        return WorkerMath.total(workers, site.job(), fed, FmConfig.workers());
    }

    // Workers

    public void tick() {
        if (--ticksUntilCheck <= 0) {
            ticksUntilCheck = CHECK_TICKS;
            refresh();
        }
        eat();
    }

    public void recheckSoon() {
        ticksUntilCheck = 0;
    }

    /** Keeps the last crew while a neighbour's chunk is not loaded; never loads one. */
    public void refresh() {
        Level level = be.getLevel();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!level.isLoaded(be.getBlockPos().relative(side))) {
                return;
            }
        }
        Settings settings = FmConfig.workers();
        PokemonPastureBlockEntity pasture = isPowered() || !settings.enabled() ? null : pasture();
        List<Candidate> crew = pasture == null ? List.of() : share(pasture, settings);
        if (!crew.equals(workers)) {
            workers = crew;
            bestSlot = UNKNOWN;
            be.setChanged();
            site.onCrewChanged();
        }
        ServerPlayer player = placer();
        if (player != null) {
            WorkerAdvancements.check(player, site.job(), workers, settings);
            site.checkAdvancements();
        }
    }

    /** Who placed the block, if online. */
    @Nullable
    private ServerPlayer placer() {
        return placer == null ? null : be.getLevel().getServer().getPlayerList().getPlayer(placer);
    }

    public void award(String advancement) {
        ServerPlayer player = placer();
        if (player != null) {
            WorkerAdvancements.award(player, advancement);
        }
    }

    /** Whether a crew with that job works at the same Pasture. */
    public boolean worksBeside(Job job) {
        PokemonPastureBlockEntity pasture = pasture();
        if (pasture == null) {
            return false;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = pasture.getBlockPos().relative(side);
            if (be.getLevel().isLoaded(pos) && be.getLevel().getBlockEntity(pos) instanceof Site other && other.job() == job
                    && other.crew().power() > 0 && other.crew().pasture() == pasture) {
                return true;
            }
        }
        return false;
    }

    /**
     * The first of the crew that is out in the world and fits that place. By the entity id of the
     * tether, or by looking around after a restart, when that id is old. Never opens a PC.
     */
    @Nullable
    public PokemonEntity findVisible(Vec3 place) {
        PokemonPastureBlockEntity pasture = pasture();
        if (pasture == null) {
            return null;
        }
        for (Candidate worker : workers) {
            for (PokemonPastureBlockEntity.Tethering tethering : pasture.getTetheredPokemon()) {
                if (tethering.getPokemonId().equals(worker.id())) {
                    PokemonEntity entity = entity(tethering);
                    if (entity != null && WorkStation.canHold(entity, place)) {
                        return entity;
                    }
                }
            }
        }
        return null;
    }

    /** The first of the crew that finds room in front of the block, away from the Pasture first. */
    @Nullable
    public LeaderPost findPost() {
        PokemonPastureBlockEntity pasture = pasture();
        if (pasture == null) {
            return null;
        }
        BlockPos toPasture = pasture.getBlockPos().subtract(be.getBlockPos());
        Direction away = Direction.getNearest(toPasture.getX(), 0, toPasture.getZ()).getOpposite();
        for (Candidate worker : workers) {
            for (PokemonPastureBlockEntity.Tethering tethering : pasture.getTetheredPokemon()) {
                PokemonEntity entity = tethering.getPokemonId().equals(worker.id()) ? entity(tethering) : null;
                LeaderPost post = entity == null ? null : LeaderPost.find(entity, be.getBlockPos(), away);
                if (post != null) {
                    return post;
                }
            }
        }
        return null;
    }

    @Nullable
    private PokemonEntity entity(PokemonPastureBlockEntity.Tethering tethering) {
        if (be.getLevel().getEntity(tethering.getEntityId()) instanceof PokemonEntity entity && isTethered(entity, tethering)) {
            return entity;
        }
        return be.getLevel().getEntitiesOfClass(PokemonEntity.class, tethering.getBox(), entity -> isTethered(entity, tethering))
                .stream().findFirst().orElse(null);
    }

    private static boolean isTethered(PokemonEntity entity, PokemonPastureBlockEntity.Tethering tethering) {
        return entity.getTethering() != null && entity.getTethering().getTetheringId().equals(tethering.getTetheringId());
    }

    private boolean isPowered() {
        return site.isPowered(be.getLevel(), be.getBlockPos());
    }

    /** The first Pasture touching the block. Its block entity is in the bottom half. */
    @Nullable
    private PokemonPastureBlockEntity pasture() {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (site.touches(side) && be.getLevel().getBlockEntity(be.getBlockPos().relative(side)) instanceof PokemonPastureBlockEntity pasture) {
                return pasture;
            }
        }
        return null;
    }

    /** The part of this block among the working blocks around the same Pasture. */
    private List<Candidate> share(PokemonPastureBlockEntity pasture, Settings settings) {
        List<Job> sites = new ArrayList<>();
        int own = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = pasture.getBlockPos().relative(side);
            if (pos.equals(be.getBlockPos())) {
                own = sites.size();
                sites.add(site.job());
            } else if (be.getLevel().isLoaded(pos) && be.getLevel().getBlockEntity(pos) instanceof Site other
                    && !other.crew().isPowered() && other.crew().pasture() == pasture) {
                sites.add(other.job());
            }
        }
        return WorkerMath.assign(sites, candidates(pasture, settings.workWhenOwnerOffline()), settings).get(own);
    }

    /**
     * The PC of an owner who is offline is not opened when the Pokémon is already known: it cannot change without its
     * owner. At logout Cobblemon writes the PC in the background and forgets it at once, so whoever opens it before the
     * file is written gets old data.
     */
    private List<Candidate> candidates(PokemonPastureBlockEntity pasture, boolean offlineToo) {
        List<Candidate> ready = new ArrayList<>();
        Map<UUID, Candidate> read = new HashMap<>();
        for (PokemonPastureBlockEntity.Tethering tethering : pasture.getTetheredPokemon()) {
            Candidate old = known.get(tethering.getPokemonId());
            boolean online = be.getLevel().getServer().getPlayerList().getPlayer(tethering.getPlayerId()) != null;
            Candidate candidate = old != null && !online ? old : candidate(tethering);
            if (candidate != null) {
                read.put(candidate.id(), candidate);
                if (online || offlineToo) {
                    ready.add(candidate);
                }
            }
        }
        known = read;
        return ready;
    }

    /** Null when the Pokémon is gone; it can do no job while fainted. */
    @Nullable
    private static Candidate candidate(PokemonPastureBlockEntity.Tethering tethering) {
        Pokemon pokemon = tethering.getPokemon();
        if (pokemon == null || !tethering.getTetheringId().equals(pokemon.getTetheringId())) {
            return null;
        }
        List<String> types = new ArrayList<>();
        if (!pokemon.isFainted()) {
            pokemon.getTypes().forEach(type -> types.add(type.getShowdownId()));
        }
        var stats = pokemon.getForm().getBaseStats();
        String name = pokemon.getSpecies().getTranslatedName().getContents() instanceof TranslatableContents text
                ? text.getKey() : pokemon.getSpecies().getName();
        Flavour taste = pokemon.getNature().getFavouriteFlavour();
        Map<Job, Double> skills = new EnumMap<>(Job.class);
        for (Job job : Job.values()) {
            if (job == Job.RUNNING && !canRun(pokemon)) {
                continue;
            }
            double skill = WorkerMath.factor(job, types, stats.getOrDefault(switch (job.stat()) {
                case ATTACK -> Stats.ATTACK;
                case SPECIAL_ATTACK -> Stats.SPECIAL_ATTACK;
                case SPEED -> Stats.SPEED;
            }, 0));
            if (skill > 0) {
                skills.put(job, skill);
            }
        }
        return new Candidate(pokemon.getUuid(), name, pokemon.getLevel(),
                taste == null ? "" : taste.getSerializedName().toLowerCase(java.util.Locale.ROOT), skills);
    }

    /** It goes on the ground and is not wider than the treadmill bears. */
    private static boolean canRun(Pokemon pokemon) {
        var form = pokemon.getForm();
        return walksOnLand(pokemon)
                && form.getHitbox().width() * form.getBaseScale() * pokemon.getEffectiveScale() <= FmConfig.workers().treadmillMaxWidth();
    }

    static boolean walksOnLand(Pokemon pokemon) {
        var walk = pokemon.getForm().getBehaviour().getMoving().getWalk();
        return walk.getCanWalk() && !walk.getAvoidsLand(); // fish "can walk" as well
    }

    // Berries

    /**
     * An idle crew that has berries counts as fed: an overstressed dynamo would otherwise stay hungry, and weak, for ever.
     */
    private void eat() {
        if (workers.isEmpty()) {
            return;
        }
        int need = workers.size() * site.appetite();
        boolean enough;
        if (!site.isBusy()) {
            enough = foodTicks >= need || bestBerry() >= 0;
        } else {
            int slot;
            while (foodTicks < need && (slot = bestBerry()) >= 0) {
                double liking = liking(feed.getStackInSlot(slot));
                foodTicks += WorkerMath.berryTicks(liking, FmConfig.workers());
                feed.extractItem(slot, 1, false);
                enjoy(liking);
            }
            enough = foodTicks >= need;
            if (enough) {
                foodTicks -= need;
            }
        }
        if (enough != fed) {
            fed = enough;
            be.setChanged();
            site.onCrewChanged();
        }
    }

    private double liking(ItemStack berry) {
        if (!(berry.getItem() instanceof BerryItem item) || item.berry() == null) {
            return 0;
        }
        Map<String, Integer> flavours = new HashMap<>();
        item.berry().getFlavours().forEach((flavour, value) -> flavours.put(flavour.getSerializedName().toLowerCase(java.util.Locale.ROOT), value));
        return WorkerMath.liking(workers, WorkerMath.leadingTastes(flavours));
    }

    /** The slot whose berry the crew likes most, the first one of equals; -1 when there is none. */
    private int bestBerry() {
        if (bestSlot == UNKNOWN) {
            bestSlot = findBestBerry();
        }
        return bestSlot;
    }

    private int findBestBerry() {
        int best = -1;
        double bestLiking = -1;
        for (int slot = 0; slot < feed.getSlots(); slot++) {
            if (!feed.getStackInSlot(slot).isEmpty()) {
                double liking = liking(feed.getStackInSlot(slot));
                if (liking > bestLiking) {
                    best = slot;
                    bestLiking = liking;
                }
            }
        }
        return best;
    }

    /** A heart when somebody got a favourite, a green spark otherwise. */
    private void enjoy(double liking) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = be.getBlockPos();
        level.sendParticles(liking > 0 ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                liking > 0 ? 1 + (int) Math.round(liking * 3) : 2, 0.3, 0.1, 0.3, 0);
        if (liking > 0) {
            award(WorkerAdvancements.FAVOURITE);
        }
    }

    public boolean isFed() {
        return fed;
    }

    public int berries() {
        int count = 0;
        for (int slot = 0; slot < feed.getSlots(); slot++) {
            count += feed.getStackInSlot(slot).getCount();
        }
        return count;
    }

    public ItemStack insertFeed(ItemStack stack, boolean simulate) {
        return ItemHandlerHelper.insertItemStacked(feed, stack, simulate);
    }

    public IItemHandler automation() {
        return automation;
    }

    public int comparatorSignal() {
        return ItemHandlerHelper.calcRedstoneFromInventory(feed);
    }

    // Called by the block and its entity

    public void placedBy(@Nullable LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            placer = player.getUUID();
            be.setChanged();
        }
    }

    /** Berries in the hand go into the store. */
    public ItemInteractionResult use(ItemStack stack, Player player, InteractionHand hand) {
        Level level = be.getLevel();
        if (!stack.is(CobblemonItemTags.BERRIES)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ItemStack rest = insertFeed(stack, level.isClientSide);
        if (rest.getCount() == stack.getCount()) {
            return ItemInteractionResult.FAIL; // full: the berry must not be planted against the block
        }
        if (!level.isClientSide) {
            if (!player.hasInfiniteMaterials()) {
                player.setItemInHand(hand, rest);
            }
            level.playSound(null, be.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 0.8f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    public void dropFeed() {
        ItemHelper.dropContents(be.getLevel(), be.getBlockPos(), feed);
    }

    /** The crew is saved, so that the block works at once after a restart. */
    public void write(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Candidate worker : workers) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", worker.id());
            entry.putString("Name", worker.name());
            entry.putInt("Level", worker.level());
            entry.putString("Taste", worker.taste());
            CompoundTag skills = new CompoundTag();
            worker.skills().forEach((job, skill) -> skills.putDouble(job.id(), skill));
            entry.put("Skills", skills);
            list.add(entry);
        }
        tag.put("Workers", list);
        tag.put("Feed", feed.serializeNBT(registries));
        tag.putInt("FoodTicks", foodTicks);
        tag.putBoolean("Fed", fed);
        if (placer != null) {
            tag.putUUID("Placer", placer);
        }
    }

    public void read(CompoundTag tag, HolderLookup.Provider registries) {
        List<Candidate> crew = new ArrayList<>();
        for (Tag entry : tag.getList("Workers", Tag.TAG_COMPOUND)) {
            CompoundTag worker = (CompoundTag) entry;
            if (worker.hasUUID("Id")) {
                Map<Job, Double> skills = new EnumMap<>(Job.class);
                for (Job job : Job.values()) {
                    if (worker.getCompound("Skills").contains(job.id())) {
                        skills.put(job, worker.getCompound("Skills").getDouble(job.id()));
                    }
                }
                crew.add(new Candidate(worker.getUUID("Id"), worker.getString("Name"), worker.getInt("Level"), worker.getString("Taste"), skills));
            }
        }
        workers = List.copyOf(crew);
        bestSlot = UNKNOWN;
        crew.forEach(worker -> known.put(worker.id(), worker));
        feed.deserializeNBT(registries, tag.getCompound("Feed"));
        foodTicks = tag.getInt("FoodTicks");
        fed = tag.getBoolean("Fed");
        placer = tag.hasUUID("Placer") ? tag.getUUID("Placer") : null;
    }

    // Goggles

    /** Everything but the title and the result. False when nobody works. */
    public boolean addToTooltip(List<Component> tooltip) {
        Settings settings = FmConfig.workers();
        if (workers.isEmpty()) {
            String reason = !settings.enabled() ? "disabled" : isPowered() ? "powered" : pasture() == null ? site.job() == Job.RUNNING ? "no_pasture.running" : "no_pasture" : "nobody." + site.job().id();
            lang(reason).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            return false;
        }
        for (Candidate worker : workers) {
            lang(site.job().isKinetic() ? "worker" : "worker_power", Component.translatable(worker.name()), worker.level(), worker.power(site.job(), settings))
                    .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            if (!worker.taste().isEmpty()) {
                lang("likes", Component.translatable("cobblemon.seasoning_flavor." + worker.taste())).style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 2);
            }
        }
        if (WorkerMath.teamwork(workers, settings)) {
            lang("teamwork", Math.round((settings.teamworkMultiplier() - 1) * 100)).style(ChatFormatting.LIGHT_PURPLE).forGoggles(tooltip, 1);
        }
        if (fed) {
            lang("fed", berries()).style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        } else {
            lang("hungry", Math.round(settings.hungryMultiplier() * 100)).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        }
        return true;
    }

    static LangBuilder lang(String key, Object... args) {
        return new LangBuilder(FactorioMon.ID).translate("goggles.workers." + key, args);
    }
}
