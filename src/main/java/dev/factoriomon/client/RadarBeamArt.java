package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** The light over a tracked Pokémon. The origin of the pose is its feet, and every size grows with its width. */
final class RadarBeamArt extends RenderType {
    private static final int MINT = 0x37f5bd, PALE = 0xd9fff3;
    private static final RenderType BODY = type("radar_beam_body", TRANSLUCENT_TRANSPARENCY);
    private static final RenderType GLOW = type("radar_beam_glow", LIGHTNING_TRANSPARENCY);

    private static RenderType type(String name, TransparencyStateShard blend) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(blend)
                        .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }

    private final Matrix4f pose;
    private final float sideX, sideZ, height, opacity;
    private VertexConsumer out;

    private RadarBeamArt(Matrix4f pose, float sideX, float sideZ, float height, float opacity) {
        super("radar_beam", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> {}, () -> {});
        this.pose = pose;
        this.sideX = sideX;
        this.sideZ = sideZ;
        this.height = height;
        this.opacity = opacity;
    }

    /** @param x,z from the camera to the target; @param width of the Pokémon; @param height of the light; @param time in ticks */
    static void draw(Matrix4f pose, MultiBufferSource.BufferSource buffers, double x, double z, float width, float height, float time, float opacity) {
        float away = (float) Math.sqrt(x * x + z * z);
        float w = Mth.clamp(width * 0.45f + 0.35f, 0.7f, 2.6f) * Math.max(1f, away / 56f);
        float inv = away < 1e-3f ? 0 : 1 / away;
        var art = new RadarBeamArt(pose, away < 1e-3f ? 1 : (float) -z * inv, (float) x * inv, height, opacity);
        // From inside, the soft column would fill the whole screen.
        float near = Mth.clamp((away - w * 0.6f) / (w * 1.6f), 0.12f, 1f);
        art.out = buffers.getBuffer(BODY);
        art.signal(w, time, near, false);
        buffers.endBatch(BODY);
        art.out = buffers.getBuffer(GLOW);
        art.signal(w, time, near, true);
        buffers.endBatch(GLOW);
    }

    /** A thin core, and rings that run up it like a radar signal. */
    private void signal(float w, float time, float near, boolean glow) {
        float step = 5.5f * Math.max(1, w * 0.7f), run = (time * 0.22f) % step;
        if (!glow) {
            column(w * 0.85f, MINT, 0.8f * near);
            waves(w, time);
        } else column(w * 0.2f, PALE, 0.95f * near);
        for (int i = 0; i < 12; i++) {
            float y = i * step + run, k = y / (12 * step), a = Mth.clamp(y / step, 0, 1) * (1 - k);
            float r = w * (1.05f + 0.55f * k);
            band(r, y, w * 0.42f, glow ? PALE : MINT, (glow ? 0.2f : 1f) * a);
            ring(r - w * 0.3f, r, y + w * 0.17f, MINT, (glow ? 0.1f : 0.6f) * a, (glow ? 0.1f : 0.9f) * a);
        }
    }

    /** Three waves that spread over the ground from the Pokémon. */
    private void waves(float w, float time) {
        for (int i = 0; i < 3; i++) {
            float k = (time / 50f + i / 3f) % 1f, r = w * (0.9f + 3.2f * k);
            ring(Math.max(0, r - w * 0.75f), r, 0.12f + i * 0.01f, MINT, 0, (1 - k) * (1 - k));
        }
    }

    // Faces the camera, brightest in the middle, and fades out at the top.
    private void column(float w, int color, float alpha) {
        int parts = 12;
        for (int i = 0; i < parts; i++) {
            float a = i / (float) parts, b = (i + 1) / (float) parts, ya = a * a * height, yb = b * b * height;
            float fa = alpha * (1 - a * a), fb = alpha * (1 - b * b);
            for (int s = -1; s <= 1; s += 2) {
                side(0, ya, color, fa);
                side(s * w * 0.55f, ya, color, fa * 0.72f);
                side(s * w * 0.55f, yb, color, fb * 0.72f);
                side(0, yb, color, fb);
                side(s * w * 0.55f, ya, color, fa * 0.72f);
                side(s * w, ya, color, 0);
                side(s * w, yb, color, 0);
                side(s * w * 0.55f, yb, color, fb * 0.72f);
            }
        }
    }

    private void band(float r, float y, float tall, int color, float alpha) {
        for (int i = 0; i < 32; i++) {
            float u = i * Mth.TWO_PI / 32, v = (i + 1) * Mth.TWO_PI / 32;
            vertex(Mth.cos(u) * r, y, Mth.sin(u) * r, color, alpha * 0.15f);
            vertex(Mth.cos(v) * r, y, Mth.sin(v) * r, color, alpha * 0.15f);
            vertex(Mth.cos(v) * r, y + tall, Mth.sin(v) * r, color, alpha);
            vertex(Mth.cos(u) * r, y + tall, Mth.sin(u) * r, color, alpha);
        }
    }

    private void ring(float inner, float outer, float y, int color, float in, float outAlpha) {
        for (int i = 0; i < 40; i++) {
            float u = i * Mth.TWO_PI / 40, v = (i + 1) * Mth.TWO_PI / 40;
            vertex(Mth.cos(u) * inner, y, Mth.sin(u) * inner, color, in);
            vertex(Mth.cos(v) * inner, y, Mth.sin(v) * inner, color, in);
            vertex(Mth.cos(v) * outer, y, Mth.sin(v) * outer, color, outAlpha);
            vertex(Mth.cos(u) * outer, y, Mth.sin(u) * outer, color, outAlpha);
        }
    }

    private void side(float at, float y, int color, float alpha) {
        vertex(sideX * at, y, sideZ * at, color, alpha);
    }

    private void vertex(float x, float y, float z, int color, float alpha) {
        out.addVertex(pose, x, y, z).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round(255 * Mth.clamp(alpha * opacity, 0, 1)));
    }
}
