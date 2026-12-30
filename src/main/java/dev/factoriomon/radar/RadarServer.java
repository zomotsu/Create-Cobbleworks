package dev.factoriomon.radar;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.automation.RadarEnergyStorage;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.registry.FmItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.world.phys.AABB;
import dev.factoriomon.radar.RadarData.*;
import java.util.function.Consumer;

public final class RadarServer {
    private static final Map<UUID, Session> sessions = new HashMap<>();
    public static Consumer<Window> client = ignored -> {};
    public static Consumer<Batch> models = ignored -> {};
    public static Consumer<Beam> beam = ignored -> {};
    public static Consumer<Spawns> spawns = ignored -> {};
    private record Tracking(UUID target, ItemStack radar, net.minecraft.server.level.ServerLevel level) {}
    private static final Map<UUID, Tracking> beams = new HashMap<>();

    public record Window(int token, boolean offhand) implements CustomPacketPayload {
        public Window(int token) { this(token, false); }
        static final Type<Window> TYPE = new Type<>(FactorioMon.id("radar_window"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Window> CODEC = StreamCodec.of(
                (b, p) -> b.writeInt(p.token).writeBoolean(p.offhand), b -> new Window(b.readInt(), b.readBoolean()));
        public Type<Window> type() { return TYPE; }
    }

    private static final class Session {
        final InteractionHand hand;
        final ItemStack stack;
        final net.minecraft.server.level.ServerLevel level;
        final int token;
        /** The client reports every second. A slow computer may fall silent for long while the land loads. */
        static final int SILENCE = 20 * 20;
        int remaining = SILENCE;
        /** Free ticks while the map loads. They end by themselves if the client never says it is ready. */
        int loading = 20 * 62;
        Select filter;
        int nextScan;
        int scanned;
        int cooldown;
        final Set<UUID> visible = new HashSet<>();
        RadarSpawns search;

        Session(ServerPlayer player, InteractionHand hand) {
            this.hand = hand;
            stack = player.getItemInHand(hand);
            level = player.serverLevel();
            token = player.getRandom().nextInt(Integer.MAX_VALUE - 1) + 1;
        }

        boolean valid(ServerPlayer player) {
            return player.isAlive() && !player.isSpectator() && player.level() == level
                    && player.getItemInHand(hand) == stack && stack.is(FmItems.RADAR.get())
                    && FmConfig.SERVER.radarEnabled.get();
        }
    }

    public static void register(IEventBus bus) {
        bus.addListener(RegisterPayloadHandlersEvent.class, event -> {
            var registrar = event.registrar("3");
            registrar.playToClient(Beam.TYPE, Beam.CODEC, (packet, context) -> beam.accept(packet));
            registrar.playToServer(Mark.TYPE, Mark.CODEC, (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) mark(player, packet);
            });
            registrar.playToServer(Ready.TYPE, Ready.CODEC, (packet, context) -> {
                if (!(context.player() instanceof ServerPlayer player)) return;
                Session s = sessions.get(player.getUUID());
                if (s != null && s.token == packet.token()) s.loading = 0;
            });
            registrar.playToServer(Check.TYPE, Check.CODEC, (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) check(player, packet);
            });
            registrar.playToClient(Spawns.TYPE, Spawns.CODEC, (packet, context) -> spawns.accept(packet));
            registrar.playToClient(Batch.TYPE, Batch.CODEC, (packet, context) -> models.accept(packet));
            registrar.playToServer(Select.TYPE, Select.CODEC, (packet, context) -> {
                if (!(context.player() instanceof ServerPlayer player)) return;
                Session s = sessions.get(player.getUUID());
                if (s != null && s.valid(player) && s.token == packet.token() && packet.mask() <= 63) {
                    // The player may change the list while the map is open. Never scan more often than every 5 ticks.
                    if (s.filter != null) s.nextScan = Math.min(s.nextScan, Math.max(1, s.scanned + 5 - player.tickCount));
                    s.filter = packet;
                }
            });
            registrar.playBidirectional(Window.TYPE, Window.CODEC, (packet, context) -> {
                if (context.player() instanceof ServerPlayer player) {
                    Session s = sessions.get(player.getUUID());
                    if (s == null) return;
                    if (packet.token == -s.token) sessions.remove(player.getUUID());
                    if (packet.token == s.token) s.remaining = Session.SILENCE;
                } else client.accept(packet);
            });
        });
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) tick(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer p) {
                sessions.remove(p.getUUID());
                beams.remove(p.getUUID());
            }
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.server.ServerStoppedEvent.class,
                event -> {
                    sessions.clear();
                    beams.clear();
                });
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        Session s = new Session(player, hand);
        if (!FmConfig.SERVER.radarEnabled.get()) message(player, "disabled");
        else if (new RadarEnergyStorage(s.stack).getEnergyStored() < RadarEnergyStorage.MAP_TICK) message(player, "empty");
        else if (s.valid(player)) {
            sessions.put(player.getUUID(), s);
            PacketDistributor.sendToPlayer(player, new Window(s.token, hand == InteractionHand.OFF_HAND));
        }
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("factoriomon.radar." + key), true);
    }

    private static void tick(ServerPlayer player) {
        track(player);
        Session s = sessions.get(player.getUUID());
        if (s == null) return;
        if (--s.remaining > 0 && s.valid(player)) {
            if (s.cooldown > 0) s.cooldown--;
            if (s.loading > 0) s.loading--;
            if (s.loading > 0 || new RadarEnergyStorage(s.stack).spend(RadarEnergyStorage.MAP_TICK)) {
                if (s.filter != null && --s.nextScan <= 0) {
                    scan(player, s);
                    s.nextScan = 20;
                    s.scanned = player.tickCount;
                }
                if (s.search != null) search(player, s);
                return;
            }
            message(player, "empty");
        }
        sessions.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new Window(-s.token));
    }

    private static void check(ServerPlayer player, Check request) {
        Session s = sessions.get(player.getUUID());
        if (s == null || request.token() != s.token || s.search != null || !s.valid(player) || (request.mask() & RadarRules.RARE) == 0) return;
        if (!RadarSpawns.possible(player)) answer(player, s, Spawns.OFF, java.util.List.of());
        else if (new RadarEnergyStorage(s.stack).getEnergyStored() < RadarEnergyStorage.SPAWNS) answer(player, s, Spawns.LOW, java.util.List.of());
        else {
            var search = new RadarSpawns(player, request.mask());
            if (search.anybody()) s.search = search;
            else answer(player, s, Spawns.NEVER, java.util.List.of());
        }
    }

    /** The energy goes with the answer: a map closed halfway costs nothing. */
    private static void search(ServerPlayer player, Session s) {
        int step = s.search.step();
        // Several small pieces per tick, or one big one.
        long end = System.nanoTime() + 3_000_000;
        boolean done;
        do done = s.search.advance(); while (!done && System.nanoTime() < end);
        if (!done) {
            if (s.search.step() != step) answer(player, s, s.search.step(), java.util.List.of());
            return;
        }
        var found = s.search.found();
        s.search = null;
        if (new RadarEnergyStorage(s.stack).spend(RadarEnergyStorage.SPAWNS)) answer(player, s, RadarSpawns.CHUNKS, found);
        else answer(player, s, Spawns.LOW, java.util.List.of());
    }

    private static void answer(ServerPlayer player, Session s, int step, java.util.List<Spawn> found) {
        PacketDistributor.sendToPlayer(player, new Spawns(s.token, step, found));
    }

    private static int distance(ServerPlayer player) {
        return Math.min(Math.max(2, player.requestedViewDistance()), player.server.getPlayerList().getViewDistance());
    }

    private static boolean eligible(ServerPlayer player, PokemonEntity entity) {
        return entity.getBattleId() == null && !entity.isUncatchable() && trackable(player, entity);
    }

    // Battle participation blocks a new selection, but does not end a paid beam.
    private static boolean trackable(ServerPlayer player, PokemonEntity entity) {
        var pos = entity.chunkPosition();
        return entity.level() == player.level() && entity.isAlive() && !entity.isRemoved()
                && entity.getPokemon().isWild() && entity.getOwnerUUID() == null && !entity.isBattleClone()
                && RadarRules.inRange(player.chunkPosition().getChessboardDistance(pos), player.requestedViewDistance(),
                        player.server.getPlayerList().getViewDistance(), player.getChunkTrackingView().contains(pos),
                        player.serverLevel().getChunkSource().getChunkNow(pos.x, pos.z) != null);
    }

    private static int rarity(PokemonEntity entity) {
        var pokemon = entity.getPokemon();
        var id = pokemon.getSpecies().getResourceIdentifier();
        Set<String> labels = new HashSet<>(pokemon.getSpecies().getLabels());
        labels.addAll(pokemon.getForm().getLabels());
        return RadarRules.rarity(id.getPath(), labels, pokemon.getShiny());
    }

    private static boolean matches(Select filter, PokemonEntity entity, int rarity) {
        return RadarRules.matches(filter.mask(), rarity, filter.ids().contains(entity.getPokemon().getSpecies().getResourceIdentifier()));
    }

    private static void scan(ServerPlayer player, Session s) {
        int r = (distance(player) + 1) * 16;
        AABB box = new AABB(player.getX() - r, s.level.getMinBuildHeight(), player.getZ() - r,
                player.getX() + r, s.level.getMaxBuildHeight(), player.getZ() + r);
        s.visible.clear();
        var batch = new ArrayList<Target>();
        boolean first = true;
        for (PokemonEntity entity : s.level.getEntitiesOfClass(PokemonEntity.class, box)) {
            if (!eligible(player, entity)) continue;
            int rarity = rarity(entity);
            if (!matches(s.filter, entity, rarity)) continue;
            var pokemon = entity.getPokemon();
            if (batch.size() == 12) {
                PacketDistributor.sendToPlayer(player, new Batch(s.token, first, java.util.List.copyOf(batch)));
                first = false;
                batch.clear();
            }
            s.visible.add(entity.getUUID());
            batch.add(new Target(entity.getUUID(), entity.blockPosition(), pokemon.getSpecies().getResourceIdentifier(),
                    pokemon.getLevel(), rarity, pokemon.getAspects().stream().filter(a -> a.length() <= 128).limit(32).collect(java.util.stream.Collectors.toSet())));
        }
        PacketDistributor.sendToPlayer(player, new Batch(s.token, first, batch));
    }

    private static void mark(ServerPlayer player, Mark request) {
        Session s = sessions.get(player.getUUID());
        if (s == null || request.token() != s.token || s.cooldown > 0 || !s.valid(player)
                || s.filter == null || !s.visible.contains(request.id())) return;
        s.cooldown = 10;
        if (!(s.level.getEntity(request.id()) instanceof PokemonEntity target)
                || !eligible(player, target) || !matches(s.filter, target, rarity(target))) return;
        if (!activate(player, target, s.stack)) {
            player.playNotifySound(SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.PLAYERS, 0.22f, 0.65f);
            message(player, "low_beam");
            return;
        }
        sessions.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new Window(-s.token));
    }

    private static boolean activate(ServerPlayer player, PokemonEntity target, ItemStack radar) {
        var tracking = new Tracking(target.getUUID(), radar, player.serverLevel());
        if (!tracking.equals(beams.get(player.getUUID()))) {
            if (!new RadarEnergyStorage(radar).spend(RadarEnergyStorage.BEAM)) return false;
            beams.put(player.getUUID(), tracking);
            player.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.5f, 1.55f);
        }
        sendBeam(player, target);
        return true;
    }

    private static void sendBeam(ServerPlayer player, PokemonEntity target) {
        PacketDistributor.sendToPlayer(player, new Beam(target.getId(), target.getUUID(),
                target.blockPosition(), target.level().dimension().location()));
    }

    private static void track(ServerPlayer player) {
        Tracking t = beams.get(player.getUUID());
        if (t == null) return;
        boolean active = player.level() == t.level && player.isAlive() && !player.isSpectator()
                && FmConfig.SERVER.radarEnabled.get() && t.radar.is(FmItems.RADAR.get())
                && (player.getMainHandItem() == t.radar || player.getOffhandItem() == t.radar
                    || player.getInventory().items.stream().anyMatch(item -> item == t.radar));
        if (active && t.level.getEntity(t.target) instanceof PokemonEntity target && trackable(player, target)) {
            if (player.tickCount % 10 == 0) sendBeam(player, target);
            return;
        }
        beams.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new Beam(active ? Beam.LOST : Beam.CLEAR, t.target,
                player.blockPosition(), t.level.dimension().location()));
    }

    private RadarServer() {
    }
}
