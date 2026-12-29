package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Arrays;

import static dev.factoriomon.client.RadarCaves.*;

/** Only reads the confirmed survey. The rim is padding for the four side faces. */
final class RadarSlice implements AutoCloseable {
    private static final int WIDTH = RADIUS * 2 + 3, SIDE = 8, TILES = (WIDTH + SIDE - 1) / SIDE;
    private static final int[] STEP = {-1, 1, -WIDTH, WIDTH};
    private final Section section = new Section();
    private final int[] height = new int[WIDTH * WIDTH], material = new int[WIDTH * WIDTH];
    private final int[] light = new int[height.length];
    private final VertexBuffer[] meshes = new VertexBuffer[TILES * TILES];
    private final boolean[] dirty = new boolean[meshes.length];
    private BlockPos center;
    private TextureAtlasSprite cap;

    RadarSlice() {
        Arrays.fill(height, EMPTY);
    }

    private void mark(int i) {
        dirty[i / WIDTH / SIDE * TILES + i % WIDTH / SIDE] = true;
    }

    boolean update(RadarCaves caves, BlockPos offset, ByteBufferBuilder scratch) {
        var white = RadarTerrain.sprite("white_concrete");
        boolean moved = !offset.equals(center) || cap != white;
        center = offset;
        cap = white;
        section.read(caves);
        boolean changed = false;
        for (int z = -RADIUS; z <= RADIUS; z++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                int i = height.length / 2 + x + z * WIDTH;
                int h = section.floor[i], id = section.id[i];
                if (height[i] == h && material[i] == id && light[i] == section.brightness[i] && (!moved || h == EMPTY)) continue;
                height[i] = h;
                material[i] = id;
                light[i] = section.brightness[i];
                mark(i);
                for (int row = -WIDTH; row <= WIDTH; row += WIDTH) {
                    mark(i + row - 1);
                    mark(i + row);
                    mark(i + row + 1);
                }
                changed = true;
            }
        }
        for (int t = 0; t < meshes.length; t++) {
            if (!dirty[t]) continue;
            dirty[t] = false;
            var b = new BufferBuilder(scratch, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            int start = t % TILES * SIDE + t / TILES * SIDE * WIDTH;
            for (int v = 0; v < SIDE && start / WIDTH + v < WIDTH; v++) {
                for (int u = 0; u < SIDE && start % WIDTH + u < WIDTH; u++) {
                    int i = start + v * WIDTH + u;
                    if (height[i] != EMPTY) column(b, i);
                }
            }
            meshes[t] = RadarTerrain.upload(meshes[t], b.build());
        }
        return changed;
    }

    int floorAt(BlockPos p, BlockPos origin) {
        if (center == null) return EMPTY;
        int x = p.getX() - origin.getX() - center.getX();
        int z = p.getZ() - origin.getZ() - center.getZ();
        if (Math.abs(x) > RADIUS || Math.abs(z) > RADIUS) return EMPTY;
        return height[height.length / 2 + x + z * WIDTH];
    }

    float ground(BlockPos p, BlockPos origin) {
        if (center == null) return p.getY();
        int h = floorAt(p, origin);
        return h == EMPTY || h == CAP ? origin.getY() + center.getY() : origin.getY() + center.getY() + elevation(h);
    }

    private static int tint(int rgb, int brightness) {
        return 0xff000000 | ((rgb >> 16 & 255) * brightness / 255 << 16)
                | ((rgb >> 8 & 255) * brightness / 255 << 8) | (rgb & 255) * brightness / 255;
    }

    // Use the same light at a shared vertex on both tiles.
    private int corner(int i, int dx, int dz, int rgb) {
        if (height[i] == CAP && rgb == 0xff394452) return rgb;
        int value = light[i];
        if (height[i + dx] != EMPTY) value = Math.min(value, light[i + dx]);
        if (height[i + dz] != EMPTY) value = Math.min(value, light[i + dz]);
        if (height[i + dx + dz] != EMPTY) value = Math.min(value, light[i + dx + dz]);
        return tint(rgb, value);
    }

    private void column(BufferBuilder b, int i) {
        float x = center.getX() + i % WIDTH - WIDTH / 2;
        float z = center.getZ() + i / WIDTH - WIDTH / 2;
        int h = height[i];
        float y = -center.getY() - elevation(h);
        boolean water = material[i] == WATER_SURFACE;
        var state = material[i] <= 0 ? Blocks.STONE.defaultBlockState() : Block.stateById(material[i]);
        var tex = water ? RadarTerrain.sprite("water_still") : state.is(Blocks.LAVA) ? RadarTerrain.sprite("lava_still")
                : Minecraft.getInstance().getBlockRenderer().getBlockModel(state).getParticleIcon();
        boolean cut = h == CAP;
        var top = cut ? cap : tex;
        float u = top.getU0(), v = top.getV0();
        float endU = cut ? u : top.getU1(), endV = cut ? v : top.getV1();
        int color = cut ? 0xff394452 : water ? 0xff438ed3 : 0xffffffff;
        b.addVertex(x, y, z).setUv(u, v).setColor(corner(i, -1, -WIDTH, color));
        b.addVertex(x + 1, y, z).setUv(endU, v).setColor(corner(i, 1, -WIDTH, color));
        b.addVertex(x + 1, y, z + 1).setUv(endU, endV).setColor(corner(i, 1, WIDTH, color));
        b.addVertex(x, y, z + 1).setUv(u, endV).setColor(corner(i, -1, WIDTH, color));

        for (int d = 0; d < STEP.length; d++) {
            int low = height[i + STEP[d]];
            // No exterior skirts or faces between solid cells.
            if (low == EMPTY || low >= h) continue;
            float ax = x + (d == 1 ? 1 : 0), az = z + (d == 3 ? 1 : 0);
            float bx = ax + (d >= 2 ? 1 : 0), bz = az + (d < 2 ? 1 : 0);
            float bottom = -center.getY() - elevation(low);
            int shade = cut ? (d < 2 ? 0xffa4afbe : 0xffced6da) : color;
            int step = STEP[d], along = d < 2 ? WIDTH : 1;
            int a = corner(i, step, -along, shade), c = corner(i, step, along, shade);
            // Continue the upper edge across shallow steps. Squeezing a whole block
            // texture into a subpixel riser produces a dark stripe at low tilt.
            float u0 = tex.getU0(), u1 = tex.getU1(), v0 = tex.getV0(), v1 = tex.getV1();
            if (!cut && d < 2) {
                float inset = (u1 - u0) * 0.5f / tex.contents().width();
                float edge = d == 0 ? u0 + inset : u1 - inset;
                b.addVertex(ax, y, az).setUv(edge, v0).setColor(a);
                b.addVertex(bx, y, bz).setUv(edge, v1).setColor(c);
                b.addVertex(bx, bottom, bz).setUv(edge, v1).setColor(c);
                b.addVertex(ax, bottom, az).setUv(edge, v0).setColor(a);
            } else {
                if (!cut) {
                    float inset = (v1 - v0) * 0.5f / tex.contents().height();
                    v0 = v1 = d == 2 ? v0 + inset : v1 - inset;
                }
                b.addVertex(ax, y, az).setUv(u0, v0).setColor(a);
                b.addVertex(bx, y, bz).setUv(u1, v0).setColor(c);
                b.addVertex(bx, bottom, bz).setUv(u1, v1).setColor(c);
                b.addVertex(ax, bottom, az).setUv(u0, v1).setColor(a);
            }
        }
    }

    void draw() {
        for (var mesh : meshes) {
            if (mesh == null) continue;
            mesh.bind();
            mesh.draw();
        }
    }

    public void close() {
        for (var mesh : meshes) if (mesh != null) mesh.close();
    }
}
