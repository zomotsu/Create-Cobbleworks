package dev.factoriomon.client;

import dev.factoriomon.radar.RadarData.Beam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** No world block or global particle. Only the addressed client receives the target. */
final class RadarBeam {
    private static Beam current;
    private static final int FADE_TICKS = 10;
    // The server reports a lost target itself. This only covers a missing report, so allow for lag.
    private static final int SILENCE_TICKS = 100;
    private static int silence, fading;
    private static Vec3 point;
    private static float width = 1;
    private static ClientLevel world;
    private static LostSignal sound;

    static void clear() {
        if (sound != null) Minecraft.getInstance().getSoundManager().stop(sound);
        sound = null;
        current = null;
        point = null;
        world = null;
        silence = fading = 0;
    }

    static void receive(Beam packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        if (packet.entity() < 0) {
            if (current == null || !current.id().equals(packet.id())) return;
            if (packet.entity() == Beam.LOST && world == level) lose();
            else clear();
            return;
        }
        if (fading > 0 || world != level) clear();
        world = level;
        current = packet;
        point = packet.pos().getBottomCenter();
        silence = 0;
    }

    static void tick() {
        // The integrated server is silent while the game is paused. That is not a lost target.
        if (current == null || Minecraft.getInstance().isPaused()) return;
        if (world != Minecraft.getInstance().level) clear();
        else if (fading > 0) {
            if (--fading == 0) clear();
        } else if (++silence > SILENCE_TICKS) lose();
    }

    private static void lose() {
        if (fading > 0) return;
        fading = FADE_TICKS;
        sound = new LostSignal();
        Minecraft.getInstance().getSoundManager().play(sound);
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3;
            world.addParticle(ParticleTypes.ELECTRIC_SPARK, point.x, point.y + 0.12, point.z,
                    0.06 * Math.cos(angle), 0.05, 0.06 * Math.sin(angle));
        }
    }

    private static final class LostSignal extends AbstractTickableSoundInstance {
        LostSignal() {
            super(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, RandomSource.create());
            relative = true;
            volume = 0.4f;
            pitch = 0.95f;
        }

        @Override
        public void tick() {
            if (this != RadarBeam.sound || fading == 0 || Minecraft.getInstance().level != world) {
                stop();
                return;
            }
            float remaining = fading / (float) FADE_TICKS;
            volume = 0.4f * remaining;
            pitch = 0.55f + 0.4f * remaining;
        }
    }

    static void render(RenderLevelStageEvent event) {
        if (current == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level != world) {
            clear();
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (fading == 0) {
            var entity = level.getEntity(current.entity());
            if (entity != null && current.id().equals(entity.getUUID())) {
                point = entity.getPosition(partial);
                width = entity.getBbWidth();
            }
        }
        var relative = point.subtract(event.getCamera().getPosition());
        var pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        try {
            float opacity = fading == 0 ? 1f : Math.clamp((fading - partial) / FADE_TICKS, 0f, 1f);
            pose.translate(relative.x, relative.y, relative.z);
            // Up to the top of the world, so that the light of a Pokémon in a cave comes out of the ground.
            float height = (float) Math.max(64, level.getMaxBuildHeight() - point.y + 64);
            RadarBeamArt.draw(pose.last().pose(), buffers, relative.x, relative.z, width, height, level.getGameTime() % 72000 + partial, opacity);
        } finally {
            pose.popPose();
        }
    }

    private RadarBeam() {
    }
}
