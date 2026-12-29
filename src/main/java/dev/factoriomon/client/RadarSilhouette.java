package dev.factoriomon.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.joml.Matrix4f;

import java.util.BitSet;
import java.util.function.Consumer;

/** A small alpha mask of the actual Cobblemon pose, shared by sizing, picking and the outline. */
final class RadarSilhouette implements AutoCloseable {
    static final int SIDE = 128, X = 64, Y = 84;
    private final BitSet pixels = new BitSet(SIDE * SIDE);
    private final DynamicTexture edge = new DynamicTexture(SIDE, SIDE, true);
    private float yaw, tilt;
    private int refresh;
    private BlockPos targetPos;
    private long revision;
    private boolean covered;
    int left, right, top, bottom;
    float scale;

    boolean nearPointer;

    boolean stale(float yaw, float tilt, int tick) {
        // Only a moving limb under the cursor needs an updated mask while the camera is stationary.
        return scale == 0 || this.yaw != yaw || this.tilt != tilt || nearPointer && !covered && tick >= refresh;
    }

    boolean measured() {
        return scale != 0;
    }

    boolean covered(RadarTerrain terrain, BlockPos pos) {
        if (!pos.equals(targetPos) || revision != terrain.revision()) {
            covered = terrain.covered(Minecraft.getInstance().level, pos, yaw, tilt);
            targetPos = pos;
            revision = terrain.revision();
        }
        return covered;
    }

    void measure(TextureTarget target, float yaw, float tilt, int tick, float size, Consumer<Float> draw) {
        this.yaw = yaw;
        this.tilt = tilt;
        targetPos = null;
        refresh = tick + 2;
        scale = size;
        var mc = Minecraft.getInstance();
        RenderSystem.backupProjectionMatrix();
        try {
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, SIDE, SIDE, 0, 1000,
                    net.neoforged.neoforge.client.ClientHooks.getGuiFarPlane()), VertexSorting.ORTHOGRAPHIC_Z);
            for (int attempt = 0; attempt < 4; attempt++) {
                target.clear(Minecraft.ON_OSX);
                target.bindWrite(true);
                draw.accept(scale);
                target.bindRead();
                edge.getPixels().downloadTexture(0, false);
                target.unbindRead();
                bounds(edge.getPixels());
                if (left > 2 && top > 2 && right < SIDE - 3 && bottom < SIDE - 3) break;
                if (attempt < 3) scale *= 0.6f;
            }
        } finally {
            RenderSystem.restoreProjectionMatrix();
            mc.getMainRenderTarget().bindWrite(true);
        }
        if (pixels.isEmpty()) return;
        var image = edge.getPixels();
        image.fillRect(0, 0, SIDE, SIDE, 0);
        int radius = Math.max(1, Math.round(span() / 42f));
        for (int p = pixels.nextSetBit(0); p >= 0; p = pixels.nextSetBit(p + 1)) {
            int x = p % SIDE, y = p / SIDE;
            if (inside(x - 1, y) && inside(x + 1, y) && inside(x, y - 1) && inside(x, y + 1)) continue;
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (dx * dx + dy * dy > radius * radius || !valid(x + dx, y + dy)) continue;
                    image.setPixelRGBA(x + dx, y + dy, -1);
                }
            }
        }
        edge.upload();
    }

    private void bounds(NativeImage image) {
        pixels.clear();
        left = top = SIDE;
        right = bottom = -1;
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                if ((image.getPixelRGBA(x, SIDE - 1 - y) >>> 24) < 64) continue;
                pixels.set(y * SIDE + x);
                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
            }
        }
    }

    int span() {
        return Math.max(right - left, bottom - top) + 1;
    }

    private static boolean valid(int x, int y) {
        return x >= 0 && x < SIDE && y >= 0 && y < SIDE;
    }

    private boolean inside(int x, int y) {
        return valid(x, y) && pixels.get(y * SIDE + x);
    }

    boolean hit(int x, int y) {
        return inside(x, y) || valid(x, y) && edge.getPixels().getPixelRGBA(x, y) != 0;
    }

    void outline(float x, float y, float z, float factor, int color) {
        float x0 = x - X * factor, y0 = y - Y * factor;
        float x1 = x0 + SIDE * factor, y1 = y0 + SIDE * factor;
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, edge.getId());
        try {
            var b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            b.addVertex(x0, y0, z).setUv(0, 0).setColor(color);
            b.addVertex(x0, y1, z).setUv(0, 1).setColor(color);
            b.addVertex(x1, y1, z).setUv(1, 1).setColor(color);
            b.addVertex(x1, y0, z).setUv(1, 0).setColor(color);
            BufferUploader.drawWithShader(b.buildOrThrow());
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }

    public void close() {
        edge.close();
    }
}
