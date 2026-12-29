package dev.factoriomon.client;

import java.util.Arrays;

/** Client-side cave survey. Does not depend on Minecraft classes so the same code runs in JUnit. */
final class RadarCaves {
    static final int BUDGET = 2048;
    static final int RADIUS = 32, VERTICAL = 12, NEAR = 12, OUTSIDE = 8;

    enum Block {
        AIR, PLANT, WATER, DOOR, TRAPDOOR, GATE, LEAVES, SOLID, GLASS, BARS, SLAB, STEP, MISSING;

        boolean passable() {
            return switch (this) {
                case AIR, PLANT, WATER, DOOR, TRAPDOOR, GATE -> true;
                default -> false;
            };
        }

        boolean roof() {
            return this == SOLID || this == GLASS || this == SLAB || this == STEP;
        }
    }

    interface World {
        int sky(int x, int y, int z);
        int top(int x, int z);
        Block block(int x, int y, int z);
        default int material() { return 1; } // Last sample, without another world read.
    }

    private int remaining;
    private int lastX, lastY, lastZ, lastSky;
    private boolean stale = true;
    private boolean indoors;
    private Space space;

    boolean indoors() {
        return indoors;
    }

    void reset() {
        space = null;
        indoors = false;
        stale = true;
        level = 0;
    }

    void changed(int x, int y, int z) {
        if (Math.abs(x - lastX) <= 1 && Math.abs(z - lastZ) <= 1 && y >= lastY + 2) stale = true;
        if (space != null && y >= lastY - VERTICAL) space.invalidate(x - lastX, z - lastZ);
    }

    void chunkChanged(int minX, int minZ) {
        int dx = minX - lastX, dz = minZ - lastZ;
        if (dx <= 1 && dx >= -16 && dz <= 1 && dz >= -16) stale = true;
        if (space == null || dx > RADIUS || dz > RADIUS || dx < -RADIUS - 15 || dz < -RADIUS - 15) return;
        for (int x = dx; x < dx + 16; x++) {
            for (int z = dz; z < dz + 16; z++) space.invalidate(x, z);
        }
    }

    // Both modes use the same component. Selecting a slice must never move the flood seed.
    boolean connected(int x, int y, int z) {
        return space != null && space.connected(x - lastX, y - lastY, z - lastZ);
    }

    /**
     * Height to start the survey from. On a slab, a carpet or farmland the feet are inside that block, and it is not
     * passable. The survey counts such a block as a full one, so the player stands in the cell above.
     */
    static int feet(World world, int x, int y, int z) {
        Block block = world.block(x, y, z);
        return block == Block.MISSING || block.passable() || !world.block(x, y + 1, z).passable() ? y : y + 1;
    }

    static final int EMPTY = Integer.MIN_VALUE, CAP = 2;

    static final int WATER_SURFACE = -1;

    // Keep the entire height range within 0.45 projected blocks, even at grazing angles.
    // The top of a wall then cannot cover a marker anchored at the center of a floor cell.
    static float elevation(int h) {
        return h == CAP ? 1f : h * 0.5f / (2 + Math.abs(h));
    }

    static float verticalScale(float tilt) {
        return 0.30f * (float) Math.tan(tilt);
    }

    static int light(int left) {
        double t = Math.clamp(left / 5.0, 0, 1);
        return (int) Math.round(25 + 230 * t * t * (3 - 2 * t));
    }

    /** Height of the cut over the feet of the player. It moves the cut only, never the seed of the survey. */
    int level;

    private static final int FLOOR_CELLS = 12;
    private final int[] floors = new int[VERTICAL * 2 + 5];

    int seedY() {
        return lastY;
    }

    /**
     * The next level with a floor worth a map, above (1) or below (-1) the cut, or {@link #EMPTY}. A level is a height with
     * more floor than the two heights on either side, so a storey counts and its stairs do not. The player's own always counts.
     */
    int next(int direction) {
        if (space == null || space.changed) return EMPTY;
        space.countFloors(floors);
        int largest = 0;
        for (int n : floors) largest = Math.max(largest, n);
        for (int y = level + direction; Math.abs(y) <= VERTICAL; y += direction) {
            if (y == 0) return 0;
            int i = y + VERTICAL + 2, n = floors[i];
            if (Math.abs(y) > 1 && n >= FLOOR_CELLS && n * 8 >= largest && n > floors[i - 1] && n > floors[i - 2]
                    && n >= floors[i + 1] && n >= floors[i + 2]) return y;
        }
        return EMPTY;
    }

    // Floor height relative to the cut. Never search through a ceiling for a second room.
    int slice(int x, int z) {
        if (space == null || space.changed || !Space.within(x, 0, z)) return EMPTY;
        var data = space.data;
        int i = Space.index(x, level, z);
        if (data.distance[i] != 0) {
            for (int h = 0; h > -VERTICAL && data.distance[i + h] != 0; h--) {
                if (data.material[i + h - 1] == WATER_SURFACE && data.distance[i + h - 1] != 0) return h;
                if (data.cell[i + h - 1] == Space.WALL && data.material[i + h - 1] != 0) return h;
            }
        } else if (data.cell[i] == Space.WALL && data.material[i] != 0) {
            if (data.distance[i + 1] != 0) return 1;
            for (int d = 2; d < Space.OFFSETS.length; d++) {
                int neighbor = i + Space.OFFSETS[d];
                if (data.distance[neighbor] != 0 || data.distance[neighbor + 1] != 0
                        && data.cell[neighbor] == Space.WALL) return CAP;
            }
        } else if (data.cell[i + 1] == Space.WALL && data.material[i + 1] != 0) {
            for (int d = 2; d < Space.OFFSETS.length; d++) {
                int neighbor = i + Space.OFFSETS[d];
                if (data.distance[neighbor + 1] != 0 && data.cell[neighbor] == Space.WALL) return CAP;
            }
        }
        return EMPTY;
    }

    int material(int x, int h, int z) {
        int i = Space.index(x, level + (h == CAP ? 0 : h - 1), z);
        if (h == CAP && space.data.cell[i] != Space.WALL) i++;
        return space.data.material[i];
    }

    // Close only the outline of the cut. Inferred caps have no block type or connectivity.
    static final class Section {
        static final int WIDTH = RADIUS * 2 + 3;
        private static final int[] STEP = {-1, 1, -WIDTH, WIDTH};
        final int[] floor = new int[WIDTH * WIDTH], id = new int[floor.length];
        final int[] brightness = new int[floor.length];
        private final byte[] outside = new byte[floor.length];
        private final int[] queue = new int[floor.length];
        private final boolean[] seen = new boolean[floor.length];

        void read(RadarCaves caves) {
            Arrays.fill(floor, EMPTY);
            Arrays.fill(seen, false);
            int center = floor.length / 2, count = 0;
            boolean shoreline = false;
            for (int z = -RADIUS; z <= RADIUS; z++) {
                for (int x = -RADIUS; x <= RADIUS; x++) {
                    int i = center + x + z * WIDTH;
                    int h = floor[i] = caves.slice(x, z);
                    id[i] = h == EMPTY ? 0 : caves.material(x, h, z);
                    brightness[i] = 255;
                    if (h == CAP || h == EMPTY) continue;
                    outside[i] = (byte) (caves.space.data.distance[Space.index(x, caves.level + h, z)] - 1);
                    shoreline |= outside[i] > 0 && id[i] == WATER_SURFACE;
                }
            }
            if (shoreline) limitShoreline(center);
            for (int i = WIDTH; i < floor.length - WIDTH; i++) {
                if (floor[i] == CAP || floor[i] == EMPTY) continue;
                if (outside[i] > 0) brightness[i] = light(OUTSIDE - outside[i]);
                int x = i % WIDTH - WIDTH / 2, z = i / WIDTH - WIDTH / 2;
                if (x * x + z * z + 2 * Math.max(Math.abs(x), Math.abs(z)) + 1 > RADIUS * RADIUS) {
                    queue[count++] = i;
                    seen[i] = true;
                }
            }
            // Fade inwards from an actual radius cut. Never transmit the fade across a wall.
            int head = 0;
            for (int d = 0; d < 5 && head < count; d++) {
                int end = count;
                while (head < end) {
                    int i = queue[head++];
                    brightness[i] = Math.min(brightness[i], light(d));
                    for (int step : STEP) {
                        int j = i + step;
                        if (seen[j] || floor[j] == EMPTY || floor[j] == CAP) continue;
                        seen[j] = true;
                        queue[count++] = j;
                    }
                }
            }
            // A path through open air above a cliff does not make the far wall a room.
            for (int i = WIDTH + 1; i < floor.length - WIDTH - 1; i++) {
                if (floor[i] != CAP) continue;
                boolean touchesFloor = false;
                for (int step : STEP) {
                    int h = floor[i + step];
                    if (h != CAP && h != EMPTY) touchesFloor = true;
                }
                if (!touchesFloor) {
                    floor[i] = EMPTY;
                    id[i] = 0;
                }
            }
            for (int i = WIDTH + 1; i < floor.length - WIDTH - 1; i++) {
                if (floor[i] != EMPTY || i % WIDTH == 0 || i % WIDTH == WIDTH - 1) continue;
                int x = i % WIDTH - WIDTH / 2, z = i / WIDTH - WIDTH / 2;
                if (!Space.within(x, 0, z)) continue;
                if (corner(i, -1, -WIDTH) || corner(i, -1, WIDTH)
                        || corner(i, 1, -WIDTH) || corner(i, 1, WIDTH)) floor[i] = CAP;
            }
            for (int i = 0; i < floor.length; i++) {
                if (floor[i] != CAP) continue;
                for (int step : STEP) {
                    int j = i + step;
                    if (floor[j] == EMPTY && !seen[j]) seal(j);
                }
            }
        }

        // Water is traversable below the surface. Surfacing in each column must not
        // restart the eight open-sky steps, so measure them along the visible floor.
        private void limitShoreline(int center) {
            int count = 0;
            for (int i = WIDTH; i < floor.length - WIDTH; i++) {
                if (floor[i] == EMPTY || floor[i] == CAP) continue;
                if (outside[i] == 0 || i == center) {
                    outside[i] = 0;
                    queue[count++] = i;
                } else {
                    outside[i] = OUTSIDE + 1;
                }
            }
            for (int head = 0; head < count; head++) {
                int i = queue[head];
                if (outside[i] >= OUTSIDE) continue;
                for (int step : STEP) {
                    int j = i + step;
                    if (floor[j] == EMPTY || floor[j] == CAP || outside[j] <= OUTSIDE) continue;
                    outside[j] = (byte) (outside[i] + 1);
                    queue[count++] = j;
                }
            }
            for (int i = WIDTH; i < floor.length - WIDTH; i++) {
                if (floor[i] != CAP && floor[i] != EMPTY && outside[i] > OUTSIDE) {
                    floor[i] = EMPTY;
                    id[i] = 0;
                }
            }
        }

        private boolean corner(int i, int dx, int dz) {
            int diagonal = floor[i + dx + dz];
            return diagonal != EMPTY && diagonal != CAP && floor[i + dx] == CAP && floor[i + dz] == CAP
                    && id[i + dx] != 0 && id[i + dz] != 0;
        }

        private void seal(int start) {
            int count = 1;
            queue[0] = start;
            seen[start] = true;
            boolean enclosed = true;
            for (int k = 0; k < count; k++) {
                int i = queue[k];
                if (i < WIDTH || i >= floor.length - WIDTH || i % WIDTH == 0 || i % WIDTH == WIDTH - 1) {
                    enclosed = false;
                    continue;
                }
                for (int step : STEP) {
                    int j = i + step;
                    if (floor[j] == CAP) continue;
                    if (floor[j] != EMPTY) enclosed = false;
                    else if (!seen[j]) {
                        seen[j] = true;
                        queue[count++] = j;
                    }
                }
            }
            if (enclosed) for (int k = 0; k < count; k++) floor[queue[k]] = CAP;
        }
    }

    boolean onLayer(int x, int y, int z) {
        // A Pokémon on a slab or a carpet stands in the cell above, as in feet().
        return standsOnLayer(x, y, z) || !connected(x, y, z) && standsOnLayer(x, y + 1, z);
    }

    private boolean standsOnLayer(int x, int y, int z) {
        int floor = slice(x - lastX, z - lastZ);
        return floor != EMPTY && floor != CAP && connected(x, y, z)
                && y >= lastY + level + floor && y <= lastY + level + floor + 1;
    }

    boolean revised;

    int checks() {
        return BUDGET - remaining;
    }

    void update(World world, int x, int y, int z) {
        update(world, x, y, z, false);
    }

    void update(World world, int x, int y, int z, boolean manual) {
        revised = false;
        remaining = BUDGET;
        int sky = world.sky(x, y, z);
        remaining--;
        boolean moved = x != lastX || y != lastY || z != lastZ;
        if (stale || moved || sky != lastSky) {
            indoors = sky == 0 || sky > 0 && hasRoof(world, x, y, z);
            stale = false;
            lastSky = sky;
        }
        if (sky < 0 || !(indoors || manual)) {
            space = null;
        } else {
            if (space == null) space = new Space();
            else {
                revised = moved || space.changed;
                space.applyChanges();
                if (moved) space.move(x - lastX, y - lastY, z - lastZ);
            }
            revised |= space.near.size + space.far.size > 0;
            remaining = space.advance(world, x, y, z, remaining);
        }
        lastX = x;
        lastY = y;
        lastZ = z;
    }

    // One padding cell on every face keeps all six neighbor indices valid, even on the rim.
    private static final class Space {
        private static final int WIDTH = RADIUS * 2 + 3, HEIGHT = VERTICAL * 2 + 3;
        private static final int COLUMNS = WIDTH * WIDTH, SIZE = COLUMNS * HEIGHT;
        private static final int CENTER = SIZE / 2;
        private static final int[] OFFSETS = {1, -1, HEIGHT, -HEIGHT, WIDTH * HEIGHT, -WIDTH * HEIGHT};
        private static final byte UNKNOWN = 0, WALL = 1, INSIDE = 2, OPEN = 3;
        private static final int NO_HEIGHT = Integer.MAX_VALUE;
        private static final byte[] PRIORITY = new byte[SIZE];
        private static final int[] RIM;

        static {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                for (int x = -RADIUS; x <= RADIUS; x++) {
                    if (!within(x, 0, z)) continue;
                    int start = index(x, -VERTICAL, z);
                    Arrays.fill(PRIORITY, start, start + VERTICAL * 2 + 1,
                            (byte) (x * x + z * z <= NEAR * NEAR ? 1 : 2));
                }
            }
            int[] edges = new int[SIZE];
            int count = 0;
            for (int i = 0; i < SIZE; i++) {
                if (PRIORITY[i] == 0) continue;
                for (int offset : OFFSETS) {
                    if (PRIORITY[i + offset] == 0) {
                        edges[count++] = i;
                        break;
                    }
                }
            }
            RIM = Arrays.copyOf(edges, count);
        }

        private static int index(int x, int y, int z) {
            return CENTER + (x + z * WIDTH) * HEIGHT + y;
        }

        private static boolean within(int x, int y, int z) {
            return Math.abs(x) <= RADIUS && Math.abs(z) <= RADIUS && Math.abs(y) <= VERTICAL
                    && x * x + z * z <= RADIUS * RADIUS;
        }

        // Distance zero means unconfirmed. One is indoors, 2..9 encode 1..8 consecutive outdoor steps.
        private static final class Window {
            final byte[] cell = new byte[SIZE], distance = new byte[SIZE], parent = new byte[SIZE];
            final int[] height = new int[COLUMNS], material = new int[SIZE];

            Window() {
                Arrays.fill(height, NO_HEIGHT);
            }
        }

        private Window data = new Window(), spare = new Window();
        private final Queue near = new Queue((NEAR * 2 + 1) * (NEAR * 2 + 1) * (VERTICAL * 2 + 1));
        private final Queue far = new Queue(SIZE);
        private final boolean[] queued = new boolean[SIZE];
        private final boolean[] dirty = new boolean[COLUMNS];
        private final int[] scratch = new int[SIZE];
        private boolean changed;

        Space() {
            offer(CENTER);
        }

        boolean connected(int x, int y, int z) {
            return !changed && within(x, y, z) && data.distance[index(x, y, z)] != 0;
        }

        /** How many indoor cells have a floor and room to stand, per height; two empty entries on both ends. */
        void countFloors(int[] floors) {
            Arrays.fill(floors, 0);
            for (int column = 0; column < COLUMNS; column++) {
                if (data.height[column] == NO_HEIGHT) continue;
                int start = column * HEIGHT + 1;
                for (int k = 0; k <= VERTICAL * 2; k++) {
                    int i = start + k;
                    if (data.distance[i] == 1 && data.distance[i + 1] != 0 && data.material[i - 1] != 0
                            && (data.cell[i - 1] == WALL || data.material[i] != WATER_SURFACE)) floors[k + 2]++;
                }
            }
        }

        private void offer(int i) {
            if (PRIORITY[i] == 0 || queued[i] || data.cell[i] == WALL) return;
            queued[i] = true;
            (PRIORITY[i] == 1 ? near : far).add(i);
        }

        private int take() {
            int i = (near.size > 0 ? near : far).remove();
            queued[i] = false;
            return i;
        }

        private int bestParent(int i) {
            int best = 0, shortest = OUTSIDE + 2;
            for (int d = 0; d < OFFSETS.length; d++) {
                int distance = data.distance[i + OFFSETS[d]];
                if (distance != 0 && distance < shortest) {
                    best = d + 1;
                    shortest = distance;
                    if (shortest == 1) break;
                }
            }
            return best;
        }

        int advance(World world, int x, int y, int z, int remaining) {
            // Reserve room for a cell and its column height. Bound cached work as well as world reads.
            for (int n = 0; remaining >= 2 && n < BUDGET && near.size + far.size > 0; n++) {
                int i = take();
                int parent = i == CENTER ? 0 : bestParent(i);
                if (i != CENTER && parent == 0) continue;
                if (data.cell[i] == UNKNOWN) {
                    int column = i / HEIGHT;
                    int bx = x + column % WIDTH - WIDTH / 2;
                    int bz = z + column / WIDTH - WIDTH / 2;
                    int by = y + i % HEIGHT - HEIGHT / 2;
                    remaining--;
                    Block block = world.block(bx, by, bz);
                    if (!block.passable()) {
                        data.material[i] = block == Block.MISSING ? 0 : world.material();
                        data.cell[i] = WALL;
                        continue;
                    }
                    data.material[i] = block == Block.WATER ? WATER_SURFACE : 0;
                    if (data.height[column] == NO_HEIGHT) {
                        remaining--;
                        data.height[column] = world.top(bx, bz);
                    }
                    data.cell[i] = by > data.height[column] ? OPEN : INSIDE;
                }
                if (data.cell[i] == WALL) continue;
                int distance = 1;
                if (data.cell[i] == OPEN && parent != 0) {
                    distance += data.distance[i + OFFSETS[parent - 1]];
                    if (distance > OUTSIDE + 1) continue;
                }
                if (data.distance[i] != 0 && data.distance[i] <= distance) continue;
                data.distance[i] = (byte) distance;
                data.parent[i] = (byte) parent;
                for (int offset : OFFSETS) {
                    int next = i + offset;
                    if (data.distance[next] == 0 || data.distance[next] > distance + 1) offer(next);
                }
            }
            return remaining;
        }

        void invalidate(int x, int z) {
            if (!within(x, 0, z)) return;
            dirty[index(x, 0, z) / HEIGHT] = true;
            changed = true;
        }

        void applyChanges() {
            if (!changed) return;
            for (int column = 0; column < COLUMNS; column++) {
                if (!dirty[column]) continue;
                dirty[column] = false;
                data.height[column] = NO_HEIGHT;
                for (int i = column * HEIGHT + 1; i < (column + 1) * HEIGHT - 1; i++) {
                    data.cell[i] = UNKNOWN;
                    if (data.distance[i] != 0) detach(i);
                    if (i == CENTER || bestParent(i) != 0) offer(i);
                }
            }
            changed = false;
        }

        // A cell is shown only while it has a proven path to the seed. Disconnect the affected
        // subtree immediately, then let surviving paths reach its edges again through the queues.
        private void detach(int root) {
            scratch[0] = root;
            int count = 1;
            for (int n = 0; n < count; n++) {
                int i = scratch[n];
                data.distance[i] = data.parent[i] = 0;
                for (int d = 0; d < OFFSETS.length; d++) {
                    int next = i + OFFSETS[d];
                    if (data.parent[next] == (d ^ 1) + 1) scratch[count++] = next;
                }
            }
            for (int n = 0; n < count; n++) {
                int i = scratch[n];
                if (i == CENTER || bestParent(i) != 0) offer(i);
            }
        }

        private boolean reroot(int i) {
            if (data.distance[i] == 0) return false;
            // Reverse the confirmed path to the player. Side branches stay attached.
            boolean outdoors = false;
            int reverse = 0;
            while (true) {
                outdoors |= data.cell[i] == OPEN;
                int direction = data.parent[i] - 1;
                data.parent[i] = (byte) reverse;
                if (direction < 0) break;
                reverse = (direction ^ 1) + 1;
                i += OFFSETS[direction];
            }
            if (outdoors) {
                // Only open runs on the reversed path can have a different exit distance.
                while (data.parent[i] != 0) {
                    int parent = i + OFFSETS[data.parent[i] - 1];
                    if (data.cell[i] == OPEN && data.cell[parent] == INSIDE) adjustOutside(i, 2);
                    i = parent;
                }
                if (data.cell[i] == OPEN) adjustOutside(i, 1);
            }
            return true;
        }

        private void adjustOutside(int i, int distance) {
            if (distance > OUTSIDE + 1) {
                detach(i);
                return;
            }
            int previous = data.distance[i];
            data.distance[i] = (byte) distance;
            if (previous < distance) offer(i);
            for (int d = 0; d < OFFSETS.length; d++) {
                int next = i + OFFSETS[d];
                if (data.cell[next] == OPEN && data.parent[next] == (d ^ 1) + 1) {
                    adjustOutside(next, distance + 1);
                } else if (previous > distance && (data.distance[next] == 0 || data.distance[next] > distance + 1)) {
                    offer(next);
                }
            }
        }

        void move(int dx, int dy, int dz) {
            boolean keep = within(dx, dy, dz) && reroot(index(dx, dy, dz));
            int pending = 0;
            while (near.size + far.size > 0) scratch[pending++] = take();
            Arrays.fill(spare.cell, UNKNOWN);
            Arrays.fill(spare.distance, (byte) 0);
            Arrays.fill(spare.parent, (byte) 0);
            Arrays.fill(spare.height, NO_HEIGHT);
            int length = VERTICAL * 2 + 1 - Math.abs(dy);
            int bottom = -VERTICAL + Math.max(0, -dy);
            // Copy only overlapping vertical runs. No world access and no per-cell allocation.
            for (int z = -RADIUS; length > 0 && z <= RADIUS; z++) {
                for (int x = -RADIUS; x <= RADIUS; x++) {
                    if (!within(x, 0, z) || !within(x + dx, 0, z + dz)) continue;
                    int to = index(x, bottom, z), from = index(x + dx, bottom + dy, z + dz);
                    System.arraycopy(data.cell, from, spare.cell, to, length);
                    System.arraycopy(data.material, from, spare.material, to, length);
                    spare.height[to / HEIGHT] = data.height[from / HEIGHT];
                    if (keep) {
                        System.arraycopy(data.distance, from, spare.distance, to, length);
                        System.arraycopy(data.parent, from, spare.parent, to, length);
                    }
                }
            }
            Window old = data;
            data = spare;
            spare = old;
            if (!keep) {
                offer(CENTER);
                return;
            }
            for (int n = 0; n < pending; n++) {
                int i = shifted(scratch[n], dx, dy, dz);
                if (i >= 0) offer(i);
            }
            for (int i : RIM) {
                // A clipped path must cross the new rim.
                if (data.parent[i] != 0 && PRIORITY[i + OFFSETS[data.parent[i] - 1]] == 0) detach(i);
                // Resume the old frontier where the move exposed fresh cells.
                int j = shifted(i, dx, dy, dz);
                if (j < 0 || data.distance[j] == 0) continue;
                for (int offset : OFFSETS) {
                    if (data.cell[j + offset] == UNKNOWN) offer(j + offset);
                }
            }
        }

        private static int shifted(int i, int dx, int dy, int dz) {
            int column = i / HEIGHT;
            int x = column % WIDTH - WIDTH / 2 - dx, z = column / WIDTH - WIDTH / 2 - dz;
            int y = i % HEIGHT - HEIGHT / 2 - dy;
            return within(x, y, z) ? index(x, y, z) : -1;
        }
    }

    private static final class Queue {
        final int[] entries;
        int head, size;

        Queue(int capacity) {
            entries = new int[capacity];
        }

        void add(int i) {
            entries[(head + size++) % entries.length] = i;
        }

        int remove() {
            int i = entries[head];
            head = (head + 1) % entries.length;
            size--;
            return i;
        }
    }

    private boolean hasRoof(World world, int x, int y, int z) {
        int top = world.top(x, z);
        remaining--;
        for (int h = y + 2; h <= top && remaining > 0; h++) {
            remaining--;
            if (!world.block(x, h, z).roof()) continue;
            int columns = 1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    for (int k = Math.max(y + 2, h - 2); k <= h + 2 && remaining > 0; k++) {
                        remaining--;
                        if (world.block(x + dx, k, z + dz).roof()) {
                            if (++columns == 5) return true;
                            break;
                        }
                    }
                }
            }
        }
        return false;
    }
}
