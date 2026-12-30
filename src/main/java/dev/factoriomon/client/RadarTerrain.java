package dev.factoriomon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.opengl.GL30;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import org.joml.Matrix4f;

import java.util.*;

/**
 * Retained terrain and cutout meshes per loaded chunk. Camera movement never resamples blocks. Only chunks the game
 * already has are read; the server is not asked for more. The meshes outlive the screen for a while, so the next look
 * at the map does not build them again.
 */
final class RadarTerrain implements AutoCloseable {
    private static final Direction[] SIDES = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
    private final Map<ChunkPos, Tile> tiles = new LinkedHashMap<>();
    private final RadarCaves caves = new RadarCaves();
    private final Survey survey = new Survey();
    private final LinkedHashSet<ChunkPos> dirty = new LinkedHashSet<>();
    private final LinkedHashSet<ChunkPos> pending = new LinkedHashSet<>();
    /** Built chunks whose neighbour came later. They wait until every chunk is there, so each is closed only once. */
    private final LinkedHashSet<ChunkPos> seams = new LinkedHashSet<>();
    private final LinkedHashSet<ChunkPos> recheck = new LinkedHashSet<>();
    private final List<Tile> visible = new ArrayList<>();
    private final ByteBufferBuilder scratch = new ByteBufferBuilder(128 * 1024);
    private final ByteBufferBuilder cutoutScratch = new ByteBufferBuilder(64 * 1024);
    private final RandomSource random = RandomSource.create();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private TextureTarget backdrop;
    private final Matrix4f lastCamera = new Matrix4f();
    private int redraw;
    private long revision;

    long revision() {
        return revision;
    }
    private ChunkPos center;
    private int tick, radius, inspected, arrived;
    /** Whether these meshes were on the screen before. */
    private boolean known;
    /** Whether the server never sent a part of the land. The next look does not wait for it that long again. */
    private boolean gaps;
    private int counted = -1, wanted, missing;
    private boolean fresh = true, stale;
    private TextureAtlasSprite water;
    final BlockPos origin;

    RadarTerrain(BlockPos origin) {
        this.origin = origin.immutable();
    }

    /** How long the meshes are kept after the map closes. */
    private static final int REST_TICKS = 20 * 120;
    private static RadarTerrain resting;
    private static int rest;

    /** The terrain of the last map when it still fits, or a new one. */
    static RadarTerrain open(ClientLevel level, BlockPos pos) {
        RadarTerrain last = resting;
        resting = null;
        if (last != null && last.survey.level == level && last.origin.distManhattan(pos) < 2000) {
            last.wake();
            return last;
        }
        if (last != null) last.close();
        return new RadarTerrain(pos);
    }

    void rest() {
        drop();
        if (backdrop != null) backdrop.destroyBuffers();
        backdrop = null;
        resting = this;
        rest = REST_TICKS;
    }

    private void wake() {
        caves.reset();
        fresh = true;
        picked = underground = false;
        pendingMode = redraw = 0;
        fadeStart = switched = 0;
        arrived = tick;
        known = true;
        counted = -1;
    }

    static RadarTerrain resting() { return resting; }

    static void tickResting() {
        if (resting != null && (--rest <= 0 || resting.survey.level != Minecraft.getInstance().level)) drop();
    }

    static void drop() {
        if (resting != null) resting.close();
        resting = null;
    }

    private static LevelChunk loaded(ClientLevel level, ChunkPos p) {
        return level.getChunkSource().getChunk(p.x, p.z, ChunkStatus.FULL, false);
    }

    static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(ResourceLocation.withDefaultNamespace("block/" + name));
    }

    private static final class Tile {
        final short[] top = new short[256];
        final short[] floor = new short[256];
        final float[] surface = new float[256];
        final BlockState[] states = new BlockState[256];
        final int[] borders = new int[64];
        int checked, low, high;
        VertexBuffer mesh, cutouts;

        void release() {
            if (mesh != null) mesh.close();
            if (cutouts != null) cutouts.close();
            mesh = null;
            cutouts = null;
        }
    }

    private static final class Survey implements RadarCaves.World {
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private ClientLevel level;
        private BlockState sample;

        public int material() {
            if (sample.is(Tags.Blocks.ORES)) return Block.getId(Blocks.STONE.defaultBlockState());
            if (sample.getFluidState().is(FluidTags.LAVA)) return Block.getId(Blocks.LAVA.defaultBlockState());
            if (!sample.canOcclude()) return Block.getId(Blocks.SMOOTH_STONE.defaultBlockState());
            return Block.getId(sample);
        }

        private LevelChunk chunk(int x, int z) {
            return level.getChunkSource().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false);
        }

        public int sky(int x, int y, int z) {
            if (chunk(x, z) == null) return -1;
            if (level.dimension() == Level.NETHER && y >= level.dimensionType().logicalHeight() && y > top(x, z)) return 15;
            return level.getBrightness(LightLayer.SKY, cursor.set(x, y, z));
        }

        public int top(int x, int z) {
            LevelChunk chunk = chunk(x, z);
            return chunk == null ? Integer.MIN_VALUE : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
        }

        public RadarCaves.Block block(int x, int y, int z) {
            LevelChunk chunk = chunk(x, z);
            if (chunk == null || level.isOutsideBuildHeight(y)) return RadarCaves.Block.MISSING;
            BlockState state = chunk.getBlockState(cursor.set(x, y, z));
            sample = state;
            if (state.isAir()) return RadarCaves.Block.AIR;
            if (state.is(BlockTags.DOORS)) return RadarCaves.Block.DOOR;
            if (state.is(BlockTags.TRAPDOORS)) return RadarCaves.Block.TRAPDOOR;
            if (state.is(BlockTags.FENCE_GATES)) return RadarCaves.Block.GATE;
            if (state.is(BlockTags.CLIMBABLE)) return RadarCaves.Block.PLANT;
            if (state.is(BlockTags.LEAVES)) return RadarCaves.Block.LEAVES;
            if (state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES)) return RadarCaves.Block.GLASS;
            if (state.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) return RadarCaves.Block.BARS;
            if (state.is(BlockTags.SLABS)) return RadarCaves.Block.SLAB;
            if (state.is(BlockTags.STAIRS)) return RadarCaves.Block.STEP;
            if (!state.getCollisionShape(chunk, cursor).isEmpty()) return RadarCaves.Block.SOLID;
            if (state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) return RadarCaves.Block.WATER;
            return state.getFluidState().isEmpty() ? RadarCaves.Block.PLANT : RadarCaves.Block.SOLID;
        }
    }

    void changed(BlockPos pos) {
        caves.changed(pos.getX(), pos.getY(), pos.getZ());
        ChunkPos p = new ChunkPos(pos);
        if (center == null || p.getChessboardDistance(center) > radius + 1) return;
        Tile cached = tiles.get(p);
        if (cached != null && pos.getY() < cached.low - 1) return;
        dirty.add(p);
        for (Direction side : SIDES) {
            BlockPos neighbor = pos.relative(side);
            if ((neighbor.getX() >> 4) != p.x || (neighbor.getZ() >> 4) != p.z) {
                dirty.add(new ChunkPos(neighbor));
            }
        }
    }

    void chunkChanged(ChunkPos p, boolean unload) {
        caves.chunkChanged(p.getMinBlockX(), p.getMinBlockZ());
        if (unload) {
            release(p);
            pending.remove(p);
            dirty.remove(p);
        } else if (center != null && p.getChessboardDistance(center) <= radius) {
            arrived = tick;
            if (tiles.containsKey(p)) dirty.add(p);
            else pending.add(p);
        }
        for (Direction side : SIDES) {
            ChunkPos neighbor = new ChunkPos(p.x + side.getStepX(), p.z + side.getStepZ());
            if (tiles.containsKey(neighbor)) seams.add(neighbor);
        }
    }

    private void release(ChunkPos p) {
        Tile tile = tiles.remove(p);
        if (tile != null) {
            redraw = 0;
            revision++;
            tile.release();
        }
        recheck.remove(p);
        seams.remove(p);
    }

    private final RadarSlice slice = new RadarSlice();
    private boolean underground;
    private int pendingMode;
    private long fadeStart, switched;

    boolean underground() { return underground; }

    private BlockPos feet = BlockPos.ZERO;
    private boolean picked, above, below;
    private int chosen;

    /** Height of the shown level over the player; 0 while the map follows the player. */
    int level() { return underground ? caves.level : 0; }

    boolean hasLevel(int direction) { return underground && (direction > 0 ? above : below); }

    /** Shows the next level above (1) or below (-1). It stays at its height while the player walks. */
    boolean shift(int direction) {
        int to = underground ? caves.next(direction) : RadarCaves.EMPTY;
        if (to == RadarCaves.EMPTY) return false;
        cut(to);
        return true;
    }

    void follow() {
        if (level() != 0) cut(0);
    }

    private void cut(int level) {
        picked = level != 0;
        chosen = caves.seedY() + level;
        caves.level = level;
        slice.update(caves, feet.above(level).subtract(origin), scratch);
        above = caves.next(1) != RadarCaves.EMPTY;
        below = caves.next(-1) != RadarCaves.EMPTY;
        switched = System.nanoTime();
        redraw = 0;
        revision++;
    }

    // The chosen height is a place in the world: climbing towards it brings the cut back to the player.
    private void holdLevel(int y) {
        int level = picked && underground ? chosen - y : 0;
        if (Math.abs(level) > RadarCaves.VERTICAL) level = 0;
        picked = level != 0;
        if (caves.level != level) {
            caves.level = level;
            redraw = 0;
        }
    }

    boolean onLayer(BlockPos pos) {
        return slice.floorAt(pos, origin) != RadarCaves.EMPTY && caves.onLayer(pos.getX(), pos.getY(), pos.getZ());
    }

    float transition() {
        long now = System.nanoTime();
        float out = fadeStart == 0 ? 0 : Math.min(1, (now - fadeStart) / 200_000_000f);
        float in = switched == 0 ? 0 : Math.max(0, 1 - (now - switched) / 200_000_000f);
        float t = Math.max(out, in);
        return t * t * (3 - 2 * t);
    }

    void update(ClientLevel level, BlockPos player, int view) {
        if (survey.level != level) {
            survey.level = level;
            caves.reset();
            clearTiles();
            center = null;
            tick = pendingMode = redraw = arrived = 0;
            counted = -1;
            known = gaps = underground = false;
        }
        player = player.atY(RadarCaves.feet(survey, player.getX(), player.getY(), player.getZ()));
        caves.update(survey, player.getX(), player.getY(), player.getZ(), underground);
        feet = player;
        holdLevel(player.getY());
        tick++;
        if (stale) {
            stale = false;
            revision++;
        }
        // Ignore short threshold crossings. Fade through the background, never blend two layers.
        if (underground == caves.indoors()) {
            pendingMode = 0;
            if (fadeStart != 0) {
                long now = System.nanoTime();
                switched = now - Math.max(0L, 200_000_000L - (now - fadeStart));
                fadeStart = 0;
            }
        } else if (fresh || ++pendingMode >= 7) {
            fadeStart = 0;
            underground = caves.indoors();
            pendingMode = redraw = 0;
            if (!fresh) switched = System.nanoTime();
            revision++;
        } else if (pendingMode == 3) {
            fadeStart = System.nanoTime();
        }
        fresh = false;
        if (water != sprite("water_still")) {
            clearTiles();
            water = sprite("water_still");
            center = null;
            redraw = 0;
        }
        if (underground && (caves.revised || redraw == 0)) {
            if (slice.update(caves, player.above(caves.level).subtract(origin), scratch)) {
                redraw = 0;
                revision++;
            }
        }
        if (underground && tick % 5 == 0) {
            above = caves.next(1) != RadarCaves.EMPTY;
            below = caves.next(-1) != RadarCaves.EMPTY;
        }
        if (underground && pendingMode == 0) return;
        ChunkPos now = new ChunkPos(player);
        view = Math.clamp(view, 2, 32);
        if (!now.equals(center) || radius != view) {
            center = now;
            radius = view;
            for (ChunkPos p : List.copyOf(tiles.keySet())) {
                if (p.getChessboardDistance(center) > radius) release(p);
            }
            // Again from the nearest one.
            pending.clear();
            ChunkPos.rangeClosed(center, view).filter(p -> !tiles.containsKey(p))
                    .sorted(Comparator.comparingInt(center::distanceSquared)).forEach(pending::add);
        }
    }

    /** When the server stops sending chunks for that long, the map opens without the missing ones. New land takes
        a big modpack many seconds before the first chunk, so it waits less only for the last few of them. */
    private static final int PATIENCE = 20 * 20, LAST_FEW = 20 * 3;

    /** Whether all the land around the player is there and built. */
    boolean ready() {
        return underground || center != null && pending.isEmpty() && seams.isEmpty() && !arriving();
    }

    private boolean arriving() {
        int silent = tick - arrived;
        if (silent >= PATIENCE) {
            gaps = true;
            return false;
        }
        count();
        if (missing * 10 > wanted) return !gaps || silent < LAST_FEW;
        // A map seen a moment ago opens at once when only its edge is new.
        return !known && missing > 0 && silent < LAST_FEW;
    }

    /** Compares the built chunks with the circle the server sends. */
    private void count() {
        if (counted == tick) return;
        counted = tick;
        wanted = missing = 0;
        int sent = Minecraft.getInstance().options.getEffectiveRenderDistance();
        for (int x = center.x - radius; x <= center.x + radius; x++) {
            for (int z = center.z - radius; z <= center.z + radius; z++) {
                if (!ChunkTrackingView.isWithinDistance(center.x, center.z, sent, x, z, false)) continue;
                wanted++;
                if (!tiles.containsKey(new ChunkPos(x, z))) missing++;
            }
        }
    }

    /** How much of the land is built, from 0 to 1. */
    float progress() {
        if (ready()) return 1;
        if (center == null) return 0;
        count();
        int built = wanted - missing - seams.size();
        return wanted == 0 ? 0 : Math.clamp(built / (float) wanted, 0, 1);
    }

    void reveal() { switched = System.nanoTime(); }

    /** Builds waiting chunks for about that long, once per frame. */
    void work(ClientLevel level, long nanos) {
        if (center == null || survey.level != level || underground && pendingMode == 0) return;
        long end = System.nanoTime() + nanos;
        int budget = inspected == tick ? 0 : Math.max(4, (tiles.size() + 119) / 120);
        inspected = tick;
        do {
            // Local edits take priority even during the first sweep. Rebuild them unconditionally:
            // a block below a canopy can change without altering either height map.
            boolean force = !dirty.isEmpty();
            boolean periodic = !force && pending.isEmpty() && seams.isEmpty();
            ChunkPos p;
            if (force) {
                p = dirty.removeFirst();
                pending.remove(p);
                seams.remove(p);
            } else if (!pending.isEmpty()) {
                p = pending.removeFirst();
                seams.remove(p);
            } else if (!seams.isEmpty()) {
                p = seams.removeFirst();
            } else {
                if (budget-- <= 0 || recheck.isEmpty() || tick - tiles.get(recheck.getFirst()).checked < 100) return;
                p = recheck.removeFirst();
            }
            if (p.getChessboardDistance(center) > radius) continue;
            LevelChunk chunk = loaded(level, p);
            if (chunk == null) {
                release(p);
                continue;
            }
            Tile tile = tiles.computeIfAbsent(p, ignored -> new Tile());
            boolean inspect = !periodic || surfaceChanged(chunk, tile);
            if (inspect && (sample(level, chunk, tile) || force)) {
                build(level, chunk, tile);
                stale = true;
                if (force) redraw = 0;
            }
            tile.checked = tick;
            recheck.addLast(p);
        } while (System.nanoTime() < end);
    }

    private static int height(LevelChunk chunk, int x, int z) {
        return chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
    }

    // Thin overhangs and branches can hide the ground from the height map.
    private int floor(LevelChunk chunk, int x, int z, int top) {
        int run = 0, surface = top;
        for (int y = top; y >= chunk.getMinBuildHeight(); y--) {
            BlockState s = chunk.getBlockState(pos.set(x, y, z));
            if (!s.getFluidState().isEmpty()) return y;
            if (s.isSolidRender(chunk, pos)) {
                if (run++ == 0) surface = y;
                if (run == 3) return surface;
            } else {
                run = 0;
            }
        }
        return surface;
    }

    // The fallback checks height and surface materials. Block events cover edits below them.
    private boolean surfaceChanged(LevelChunk chunk, Tile tile) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4), y = height(chunk, x, z);
            if (y != tile.top[i] || tile.states[i] != chunk.getBlockState(pos.set(x, y, z))) return true;
        }
        return false;
    }

    private boolean sample(ClientLevel level, LevelChunk chunk, Tile tile) {
        boolean changed = false;
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4), y = height(chunk, x, z);
            BlockState state = chunk.getBlockState(pos.set(x, y, z));
            int floor = floor(chunk, x, z, y);
            changed |= tile.top[i] != y || tile.states[i] != state || tile.floor[i] != floor;
            tile.floor[i] = (short) floor;
            tile.top[i] = (short) y;
            tile.states[i] = state;
        }
        for (int d = 0; d < 4; d++) {
            Direction side = SIDES[d];
            LevelChunk other = loaded(level, new ChunkPos(chunk.getPos().x + side.getStepX(),
                    chunk.getPos().z + side.getStepZ()));
            for (int k = 0; k < 16; k++) {
                int x = x0 + (d < 2 ? (d == 0 ? -1 : 16) : k);
                int z = z0 + (d < 2 ? k : (d == 2 ? -1 : 16));
                int h = other == null ? Integer.MAX_VALUE : floor(other, x, z, height(other, x, z));
                changed |= tile.borders[16 * d + k] != h;
                tile.borders[16 * d + k] = h;
            }
        }
        return changed;
    }

    private void build(ClientLevel level, LevelChunk chunk, Tile tile) {
        var ground = new BufferBuilder(scratch, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        var cutouts = new BufferBuilder(cutoutScratch, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        tile.low = level.getMaxBuildHeight();
        tile.high = level.getMinBuildHeight();
        int[] adjacent = new int[4];
        for (int i = 0; i < 256; i++) {
            int x = i & 15, z = i >> 4, top = tile.top[i];
            tile.surface[i] = top + 1;
            if (top < level.getMinBuildHeight()) continue;
            adjacent[0] = x == 0 ? tile.borders[z] : tile.floor[i - 1];
            adjacent[1] = x == 15 ? tile.borders[16 + z] : tile.floor[i + 1];
            adjacent[2] = z == 0 ? tile.borders[32 + x] : tile.floor[i - 16];
            adjacent[3] = z == 15 ? tile.borders[48 + x] : tile.floor[i + 16];
            int bottom = tile.floor[i];
            for (int d = 0; d < 4; d++) {
                if (adjacent[d] == Integer.MAX_VALUE) adjacent[d] = top - 2;
                bottom = Math.min(bottom, adjacent[d] + 1);
            }
            tile.low = Math.min(tile.low, bottom);
            tile.high = Math.max(tile.high, top + 1);
            int bx = chunk.getPos().getMinBlockX() + x, bz = chunk.getPos().getMinBlockZ() + z;

            // Close the vertical cut at the edge of a deep cavity. Use the local
            // wall material only below the sampled floor, never above it or in unloaded chunks.
            BlockState wall = chunk.getBlockState(pos.set(bx, tile.floor[i], bz));
            for (int y = Math.max(level.getMinBuildHeight(), bottom); y <= top; y++) {
                pos.set(bx, y, bz);
                BlockState state = chunk.getBlockState(pos);
                boolean exposed = y >= tile.floor[i];
                if (!exposed) {
                    if (state.isSolidRender(chunk, pos) || !state.getFluidState().isEmpty()) wall = state;
                    else state = wall;
                }
                if (state.isAir()) continue;
                float px = bx - origin.getX(), py = origin.getY() - y, pz = bz - origin.getZ();
                if (state.getRenderShape() == RenderShape.MODEL) {
                    var builder = state.isSolidRender(chunk, pos) ? ground : cutouts;
                    var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
                    long seed = state.getSeed(pos);
                    if (exposed) {
                        random.setSeed(seed);
                        for (var face : model.getQuads(state, Direction.UP, random)) quad(builder, level, face, state, px, py, pz);
                    }
                    for (int d = 0; d < 4; d++) {
                        if (y <= adjacent[d] && (y != top || state.canOcclude())) continue;
                        random.setSeed(seed);
                        for (var face : model.getQuads(state, SIDES[d], random)) quad(builder, level, face, state, px, py, pz);
                    }
                    random.setSeed(seed);
                    for (var face : model.getQuads(state, null, random)) quad(builder, level, face, state, px, py, pz);
                }
                // Waterlogged plants need a water surface behind their transparent pixels.
                if (!state.getFluidState().isEmpty()) {
                    var builder = ground;
                    boolean wet = state.getFluidState().is(FluidTags.WATER);
                    var texture = wet ? water : sprite("lava_still");
                    int color = wet ? 0xff000000 | BiomeColors.getAverageWaterColor(level, pos) : -1;
                    // Floors are compared in whole blocks, including the waterline.
                    float sy = py - 1;
                    if (exposed) {
                        builder.addVertex(px, sy, pz).setUv(texture.getU0(), texture.getV0()).setColor(color);
                        builder.addVertex(px + 1, sy, pz).setUv(texture.getU1(), texture.getV0()).setColor(color);
                        builder.addVertex(px + 1, sy, pz + 1).setUv(texture.getU1(), texture.getV1()).setColor(color);
                        builder.addVertex(px, sy, pz + 1).setUv(texture.getU0(), texture.getV1()).setColor(color);
                    }
                    for (int d = 0; d < 4; d++) {
                        if (y <= adjacent[d]) continue;
                        float x0 = px + (d == 1 ? 1 : 0), z0 = pz + (d == 3 ? 1 : 0);
                        float x1 = x0 + (d < 2 ? 0 : 1), z1 = z0 + (d < 2 ? 1 : 0);
                        builder.addVertex(x0, sy, z0).setUv(texture.getU0(), texture.getV0()).setColor(color);
                        builder.addVertex(x1, sy, z1).setUv(texture.getU1(), texture.getV0()).setColor(color);
                        builder.addVertex(x1, py, z1).setUv(texture.getU1(), texture.getV1()).setColor(color);
                        builder.addVertex(x0, py, z0).setUv(texture.getU0(), texture.getV1()).setColor(color);
                    }
                }
                if (exposed) {
                    var shape = state.getCollisionShape(chunk, pos);
                    boolean fluid = !state.getFluidState().isEmpty();
                    if (!shape.isEmpty() || fluid) {
                        tile.surface[i] = y + (float) (fluid ? state.getFluidState().getOwnHeight() : shape.max(Direction.Axis.Y));
                    }

                }
            }
        }
        tile.mesh = upload(tile.mesh, ground.build());
        tile.cutouts = upload(tile.cutouts, cutouts.build());
    }

    static VertexBuffer upload(VertexBuffer buffer, MeshData mesh) {
        if (mesh == null) {
            if (buffer != null) buffer.close();
            return null;
        }
        if (buffer == null) buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        try {
            buffer.upload(mesh);
            return buffer;
        } finally {
            VertexBuffer.unbind();
        }
    }

    private void quad(BufferBuilder builder, ClientLevel level, BakedQuad face, BlockState state, float x, float y, float z) {
        int tint = face.isTinted() ? Minecraft.getInstance().getBlockColors().getColor(state, level, pos, face.getTintIndex()) : -1;
        float light = face.isShade() ? level.getShade(face.getDirection(), true) : 1f;
        int[] data = face.getVertices();
        for (int i = 0; i < 4; i++) {
            int start = i * IQuadTransformer.STRIDE;
            int p = start + IQuadTransformer.POSITION, uv = start + IQuadTransformer.UV0;
            int abgr = data[start + IQuadTransformer.COLOR];
            builder.addVertex(x + Float.intBitsToFloat(data[p]), y - Float.intBitsToFloat(data[p + 1]),
                            z + Float.intBitsToFloat(data[p + 2]))
                    .setUv(Float.intBitsToFloat(data[uv]), Float.intBitsToFloat(data[uv + 1]))
                    .setColor((int) ((tint >> 16 & 255) * light * (abgr & 255) / 255),
                            (int) ((tint >> 8 & 255) * light * (abgr >> 8 & 255) / 255),
                            (int) ((tint & 255) * light * (abgr >> 16 & 255) / 255), 255);
        }
    }

    float surface(BlockPos p) {
        if (underground) return slice.ground(p, origin);
        Tile tile = tiles.get(new ChunkPos(p));
        return tile == null ? Float.NaN : tile.surface[(p.getZ() & 15) * 16 + (p.getX() & 15)];
    }

    // Test the line from the actual target to the isometric camera, independent of marker enlargement.
    boolean covered(ClientLevel level, BlockPos target, float yaw, float tilt) {
        double dx = Math.sin(yaw) * Math.cos(tilt) * 0.5;
        double dz = Math.cos(yaw) * Math.cos(tilt) * 0.5;
        double dy = Math.sin(tilt) * 0.5;
        double x = target.getX() + 0.5, y = target.getY() + 0.75, z = target.getZ() + 0.5;
        while (y < level.getMaxBuildHeight()) {
            x += dx;
            y += dy;
            z += dz;
            pos.set(x, y, z);
            ChunkPos p = new ChunkPos(pos);
            Tile tile = tiles.get(p);
            if (tile == null) break;
            int column = (pos.getX() & 15) + (pos.getZ() & 15) * 16;
            if (pos.getY() > tile.top[column]) {
                // Step to the next chunk boundary while above this tile's highest point.
                if (y > tile.high) {
                    double tx = dx == 0 ? Double.MAX_VALUE : ((dx > 0 ? p.getMaxBlockX() + 1 : p.getMinBlockX()) - x) / dx;
                    double tz = dz == 0 ? Double.MAX_VALUE : ((dz > 0 ? p.getMaxBlockZ() + 1 : p.getMinBlockZ()) - z) / dz;
                    double skip = Math.floor(Math.min(tx, tz));
                    x += skip * dx;
                    y += skip * dy;
                    z += skip * dz;
                }
                continue;
            }
            LevelChunk chunk = loaded(level, p);
            if (chunk == null) break;
            BlockState block = chunk.getBlockState(pos);
            if (block.isSolidRender(chunk, pos) || block.is(net.minecraft.tags.BlockTags.LEAVES)) return true;
        }
        return false;
    }

    // Reuse the terrain while the camera is stationary. Animated textures still refresh.
    void draw(GuiGraphics g, Matrix4f camera, int width, int height) {
        var main = Minecraft.getInstance().getMainRenderTarget();
        if (backdrop == null || backdrop.width != main.width || backdrop.height != main.height) {
            if (backdrop != null) backdrop.destroyBuffers();
            backdrop = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            redraw = 0;
        }
        try {
            if (tick >= redraw || !camera.equals(lastCamera)) {
                backdrop.clear(Minecraft.ON_OSX);
                backdrop.bindWrite(true);
                g.fillGradient(0, 0, width, height, 0xff0d1d24, 0xff091118);
                g.enableScissor(RadarScreen.SIDE, RadarScreen.TOP, width - RadarScreen.SIDE, height - RadarScreen.BOTTOM);
                g.flush();
                drawMeshes(camera, width, height);
                g.disableScissor();
                lastCamera.set(camera);
                redraw = tick + 5;
            }
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, backdrop.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                    GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
        } finally {
            main.bindWrite(true);
        }
    }

    private void drawMeshes(Matrix4f camera, int width, int height) {
        // Project the whole chunk box conservatively, including overhangs and plants.
        visible.clear();
        if (!underground) for (var entry : tiles.entrySet()) {
            ChunkPos p = entry.getKey();
            Tile t = entry.getValue();
            float x = p.getMinBlockX() + 8 - origin.getX(), z = p.getMinBlockZ() + 8 - origin.getZ();
            float y = origin.getY() - (t.low + t.high) * 0.5f;
            float h = (t.high - t.low) * 0.5f + 2;
            float cx = camera.m00() * x + camera.m10() * y + camera.m20() * z + camera.m30();
            float cy = camera.m01() * x + camera.m11() * y + camera.m21() * z + camera.m31();
            float dx = 10 * (Math.abs(camera.m00()) + Math.abs(camera.m20())) + h * Math.abs(camera.m10());
            float dy = 10 * (Math.abs(camera.m01()) + Math.abs(camera.m21())) + h * Math.abs(camera.m11());
            if (cx + dx >= 0 && cx - dx <= width && cy + dy >= 0 && cy - dy <= height) visible.add(t);
        }
        var shader = GameRenderer.getPositionTexColorShader();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var atlas = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
        atlas.setBlurMipmap(false, true);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        BufferUploader.reset();
        try {
            shader.setDefaultUniforms(VertexFormat.Mode.QUADS, new Matrix4f(RenderSystem.getModelViewMatrix()).mul(camera),
                    RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
            shader.apply();
            if (underground) slice.draw();
            for (Tile tile : visible) {
                if (tile.mesh == null) continue;
                tile.mesh.bind();
                tile.mesh.draw();
            }
            // A blended grass pixel writes depth even when nearly transparent.
            // Finish the backdrop across all chunk boundaries first.
            for (Tile tile : visible) {
                if (tile.cutouts == null) continue;
                tile.cutouts.bind();
                tile.cutouts.draw();
            }
        } finally {
            VertexBuffer.unbind();
            shader.clear();
            atlas.restoreLastBlurMipmap();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
        }
    }

    private void clearTiles() {
        tiles.values().forEach(Tile::release);
        tiles.clear();
        recheck.clear();
        pending.clear();
        seams.clear();
        dirty.clear();
        visible.clear();
    }

    public void close() {
        clearTiles();
        if (backdrop != null) backdrop.destroyBuffers();
        slice.close();
        scratch.close();
        cutoutScratch.close();
    }
}
