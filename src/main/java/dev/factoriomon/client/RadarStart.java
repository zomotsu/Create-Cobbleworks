package dev.factoriomon.client;

import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** A turning Poké Ball while the map is being built. */
final class RadarStart {
    /** When chunks never stop coming, in flight for example, the map opens unfinished. The server waits as long. */
    private static final float LONGEST = 60;
    private final long began = System.nanoTime();
    private final EmptyPokeBallEntity ball;
    private float shown;

    RadarStart(Level level) {
        ball = new EmptyPokeBallEntity(level);
        // In the first state it flies, lying on its back.
        ball.setCaptureState(EmptyPokeBallEntity.CaptureState.SHAKE);
    }

    private float seconds() { return (System.nanoTime() - began) / 1e9f; }

    boolean done(RadarTerrain terrain) {
        return terrain.ready() || seconds() >= LONGEST;
    }

    void draw(GuiGraphics g, float progress, int cx, int cy, int room) {
        shown = Math.max(shown, progress);
        var mc = Minecraft.getInstance();
        float size = Math.clamp(room * 0.9f, 60, 170);
        g.flush();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy + size * 0.05f - Math.abs((float) Math.sin(seconds() * 3)) * 4, 200);
        pose.scale(size, size, -size);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.XP.rotationDegrees(-18));
        pose.mulPose(Axis.YP.rotation(seconds() * 5));
        Lighting.setupForEntityInInventory();
        var dispatcher = mc.getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        try {
            dispatcher.render(ball, 0, 0, 0, 0, 0, pose, g.bufferSource(), 0xf000f0);
            g.flush();
        } finally {
            dispatcher.setRenderShadow(true);
            pose.popPose();
            Lighting.setupFor3DItems();
        }
        int y = cy + Math.round(size * 0.2f) + 12, bars = 24, x = cx - bars * 2;
        g.drawCenteredString(mc.font, Component.translatable("factoriomon.radar.starting"), cx, y, 0xffffdf83);
        for (int i = 0; i < bars; i++) g.fill(x + i * 4, y + 14, x + 3 + i * 4, y + 20, i < Math.round(bars * shown) ? 0xff64ffd1 : 0xff17303a);
    }
}
