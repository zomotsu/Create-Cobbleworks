package dev.factoriomon.client;

import dev.factoriomon.compat.NotifierCompat;
import dev.factoriomon.automation.RadarEnergyStorage;
import net.minecraft.world.InteractionHand;
import dev.factoriomon.radar.RadarSearch;
import dev.factoriomon.radar.RadarServer;
import dev.factoriomon.radar.RadarData.*;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.gui.PokemonGuiUtilsKt;
import com.cobblemon.mod.common.client.gui.ProfileTransformType;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.pokemon.RenderablePokemon;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import com.mojang.blaze3d.pipeline.TextureTarget;
import java.util.HashSet;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import dev.factoriomon.config.FmConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import dev.factoriomon.FactorioMon;
import net.neoforged.neoforge.network.PacketDistributor;

public final class RadarScreen extends Screen {
    private final int token;
    private final InteractionHand hand;
    final RadarTerrain terrain = RadarTerrain.open(Minecraft.getInstance().level, Minecraft.getInstance().player.blockPosition());
    /** Not null while the first map is being built. */
    private RadarStart start;
    private static final long STARTING_WORK = 12_000_000, WORK = 2_000_000;
    private int ticks;
    private static final float INITIAL_YAW = (float) Math.toRadians(45);
    private static final float INITIAL_TILT = (float) Math.toRadians(32);
    // Session only. Reopening the screen retains the view, restarting the client resets it.
    private static float yaw = INITIAL_YAW, tilt = INITIAL_TILT, zoom = 1;
    private double startX, startY;
    private boolean pressed, dragging;
    private UUID selected;
    private final Map<UUID, Model> targets = new HashMap<>();
    private final List<Marker> markers = new ArrayList<>();
    private int revision;
    private int frame;
    private static final int MASKS_PER_FRAME = 6;
    /** The brass frame round the map; tools/radar_frame.py draws it with the same numbers. */
    static final int TOP = 24, BOTTOM = 34, SIDE = 9;
    private static final ResourceLocation FRAME = FactorioMon.id("radar/frame"), PLATE = FactorioMon.id("radar/plate"), CARD = FactorioMon.id("radar/card");
    private static final int BARS = 20;

    private TextureTarget capture;
    private static final float MIN_SPAN = 18;
    private final RadarSearchPanel search = new RadarSearchPanel(this::select);
    private final RadarTools tools = new RadarTools(mask -> PacketDistributor.sendToServer(new Check(token(), mask)));

    private record Model(Target target, RenderablePokemon pokemon, FloatingState state, int revision, int color) {}
    private final Map<UUID, RadarSilhouette> masks = new HashMap<>();

    private record Marker(Model model, Vector3f point, RadarSilhouette mask, float factor, boolean covered, int arrow) {
        boolean hit(double x, double y) {
            return mask.hit((int) Math.floor((x - point.x) / factor + RadarSilhouette.X),
                    (int) Math.floor((y - point.y) / factor + RadarSilhouette.Y));
        }

        float cx() { return point.x + ((mask.left + mask.right + 1) * 0.5f - RadarSilhouette.X) * factor; }
        float cy() { return point.y + ((mask.top + mask.bottom + 1) * 0.5f - RadarSilhouette.Y) * factor; }
        float halfWidth() { return (mask.right - mask.left + 1) * factor * 0.5f; }
        float halfHeight() { return (mask.bottom - mask.top + 1) * factor * 0.5f; }
    }

    static void models(Batch batch) {
        if (!(Minecraft.getInstance().screen instanceof RadarScreen screen) || batch.token() != screen.token) return;
        if (batch.first()) {
            screen.targets.values().removeIf(model -> model.revision != screen.revision);
            screen.revision++;
        }
        for (Target t : batch.targets()) {
            var species = PokemonSpecies.getByIdentifier(t.species());
            if (species == null) continue;
            var old = screen.targets.get(t.id());
            boolean same = old != null && old.target.species().equals(t.species()) && old.target.aspects().equals(t.aspects());
            if (same) {
                screen.targets.put(t.id(), new Model(t, old.pokemon, old.state, screen.revision, old.color));
            } else {
                var previous = screen.masks.remove(t.id());
                if (previous != null) previous.close();
                var pokemon = new RenderablePokemon(species, t.aspects(), ItemStack.EMPTY);
                var labels = new HashSet<>(species.getLabels());
                labels.addAll(pokemon.getForm().getLabels());
                int color = NotifierCompat.outlineColor(t.species(), labels);
                screen.targets.put(t.id(), new Model(t, pokemon, new FloatingState(), screen.revision, color));
            }
        }
    }

    private int token() { return token; }

    static void spawns(Spawns packet) {
        if (Minecraft.getInstance().screen instanceof RadarScreen screen && packet.token() == screen.token) screen.tools.receive(packet);
    }

    /** The map hides the whole world, so the game need not draw it. */
    public static boolean coversWorld() { return Minecraft.getInstance().screen instanceof RadarScreen; }

    static void receive(RadarServer.Window packet) {
        Minecraft mc = Minecraft.getInstance();
        if (packet.token() < 0) {
            if (mc.screen instanceof RadarScreen screen && screen.token == -packet.token()) mc.setScreen(null);
            return;
        }
        if (mc.screen instanceof RadarScreen) mc.setScreen(null);
        mc.setScreen(new RadarScreen(packet.token(), packet.offhand()));
        mc.player.playSound(net.minecraft.sounds.SoundEvents.COPPER_BULB_TURN_ON, 0.45f, 1.25f);
        var opened = (RadarScreen) mc.screen;
        opened.select();
        if (opened.start == null) PacketDistributor.sendToServer(new Ready(opened.token));
    }

    /** Tells the server who belongs on the map, now and after every change of the player's list. */
    private void select() {
        var filter = NotifierCompat.filter();
        var own = RadarList.all();
        PacketDistributor.sendToServer(new Select(token, RadarSearch.mask(filter.mask(), own),
                RadarSearch.species(filter.mask(), filter.species(), own)));
    }

    private RadarScreen(int token, boolean offhand) {
        super(Component.translatable("item.factoriomon.pokemon_radar"));
        this.token = token;
        hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        var mc = Minecraft.getInstance();
        terrain.update(mc.level, mc.player.blockPosition(), view());
        if (!terrain.ready()) start = new RadarStart(mc.level);
    }

    protected void init() {
        search.place(SIDE, TOP, width - SIDE, height - BOTTOM);
        tools.place(LEVEL_X, TOP + 3, width - SIDE, height - BOTTOM - 3);
        tick();
    }

    public boolean isPauseScreen() { return false; }

    public void tick() {
        if (minecraft.level == null || minecraft.player == null) return;
        if (++ticks % 20 == 0) PacketDistributor.sendToServer(new RadarServer.Window(token));
        terrain.update(minecraft.level, minecraft.player.blockPosition(), view());
    }

    /** How far the map reaches, in chunks: the part of the render distance chosen in the settings. */
    private int view() { return FmConfig.CLIENT.radarMapRange.get().chunks(Minecraft.getInstance().options.getEffectiveRenderDistance()); }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (start == null) {
            if (search.keyPressed(key, scan, modifiers)) return true;
            if (key == InputConstants.KEY_ESCAPE && tools.close()) return true;
        }
        boolean up = key == InputConstants.KEY_UP || key == InputConstants.KEY_PAGEUP;
        if (up || key == InputConstants.KEY_DOWN || key == InputConstants.KEY_PAGEDOWN) {
            shift(up ? 1 : -1);
            return true;
        }
        if (super.keyPressed(key, scan, modifiers)) return true;
        if (!minecraft.options.keyInventory.matches(key, scan)) return false;
        onClose();
        return true;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return start == null && search.charTyped(c, modifiers) || super.charTyped(c, modifiers);
    }

    private void shift(int direction) {
        if (terrain.shift(direction)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), direction > 0 ? 1.15f : 0.95f, 0.2f));
        }
    }

    private static final int LEVEL_X = SIDE + 3, LEVEL_Y = TOP + 3 + RadarTools.BUTTON + 4, LEVEL = 16;

    private boolean levels() { return terrain.level() != 0 || terrain.hasLevel(1) || terrain.hasLevel(-1); }

    /** Which level button is under the pointer: 1 up, -1 down, 0 none. */
    private int levelButton(double x, double y) {
        if (!levels() || x < LEVEL_X || x >= LEVEL_X + LEVEL || y < LEVEL_Y || y >= LEVEL_Y + 2 * LEVEL) return 0;
        return y < LEVEL_Y + LEVEL ? 1 : -1;
    }

    private void drawLevels(GuiGraphics g, int over) {
        if (!levels()) return;
        for (int direction = 1; direction >= -1; direction -= 2) {
            int y = LEVEL_Y + (direction > 0 ? 0 : LEVEL);
            g.blitSprite(PLATE, LEVEL_X, y, LEVEL, LEVEL);
            int color = !terrain.hasLevel(direction) ? 0xff2a4a52 : over == direction ? 0xfffff6ca : 0xff64ffd1;
            for (int i = 0; i < 4; i++) {
                int row = y + (direction > 0 ? 6 + i : 9 - i);
                g.fill(LEVEL_X + 7 - i, row, LEVEL_X + 9 + i, row + 1, color);
            }
        }
    }

    private Marker pick(double x, double y) {
        if (levelButton(x, y) != 0 || search.covers(x, y) || tools.covers(x, y)) return null;
        if (x < SIDE || x >= width - SIDE || y < TOP || y >= height - BOTTOM) return null;
        for (int i = markers.size() - 1; i >= 0; i--) {
            Marker m = markers.get(i);
            if (m.hit(x, y)) return m;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (start != null || search.mouseClicked(x, y, button) || tools.mouseClicked(x, y, button)) return true;
        if (button == 1) {
            yaw = INITIAL_YAW;
            tilt = INITIAL_TILT;
            zoom = 1;
            terrain.follow();
            return true;
        }
        if (button != 0) return super.mouseClicked(x, y, button);
        if (levelButton(x, y) != 0) {
            shift(levelButton(x, y));
            return true;
        }
        pressed = true;
        dragging = false;
        startX = x;
        startY = y;
        var marker = pick(x, y);
        selected = marker == null ? null : marker.model.target.id();
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!pressed || button != 0) return false;
        if (!dragging && Math.hypot(x - startX, y - startY) < 3) return true;
        dragging = true;
        selected = null;
        yaw = (float) Math.IEEEremainder(yaw + dx * 0.012, Math.PI * 2);
        tilt = (float) Math.clamp(tilt + dy * 0.008, Math.toRadians(18), Math.toRadians(68));
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button != 0 || !pressed) return super.mouseReleased(x, y, button);
        var marker = pick(x, y);
        if (!dragging && selected != null && marker != null && selected.equals(marker.model.target.id())) {
            PacketDistributor.sendToServer(new Mark(token, selected));
        }
        dragging = pressed = false;
        selected = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (start != null || search.mouseScrolled(x, y, vertical) || tools.mouseScrolled(x, y, vertical)) return true;
        zoom = (float) Math.clamp(zoom * Math.pow(1.18, vertical), 0.65, 20.0);
        return true;
    }

    public void removed() {
        masks.values().forEach(RadarSilhouette::close);
        masks.clear();
        if (capture != null) capture.destroyBuffers();
        terrain.rest();
        if (minecraft.getConnection() != null) PacketDistributor.sendToServer(new RadarServer.Window(-token));
    }

    private Vector3f project(Matrix4f camera, BlockPos p, float ground) {
        return camera.transformPosition(new Vector3f(p.getX() - terrain.origin.getX() + 0.5f,
                terrain.origin.getY() - ground, p.getZ() - terrain.origin.getZ() + 0.5f));
    }

    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (minecraft.player == null || minecraft.level == null) return;
        var player = minecraft.player;
        var p = player.blockPosition();
        int view = view();
        terrain.work(minecraft.level, start == null ? WORK : STARTING_WORK);
        if (start != null) {
            if (!start.done(terrain)) {
                g.fillGradient(0, 0, width, height, 0xff0d1d24, 0xff091118);
                start.draw(g, terrain.progress(), width / 2, (int) centerY() - 12, height - TOP - BOTTOM);
                g.pose().pushPose();
                g.pose().translate(0, 0, 300);
                drawFrame(g);
                g.pose().popPose();
                return;
            }
            start = null;
            PacketDistributor.sendToServer(new Ready(token));
            terrain.reveal();
        }
        boolean inside = terrain.underground();
        float extent = (view * 16 + 8) * 1.414214f;
        float unit = zoom * Math.min((width - 2 * SIDE - 8) / 2f, (height - TOP - BOTTOM - 8) * 0.88f) / extent;
        if (inside) unit = (float) Math.pow(zoom, 0.65) * Math.min((width - 2 * SIDE - 8) / 2f, (height - TOP - BOTTOM - 8) * 0.88f)
                / (RadarCaves.RADIUS + 2);
        float depth = 85f / (extent + 150);
        float ground = terrain.surface(p);
        if (!Float.isFinite(ground)) ground = p.getY();
        var camera = new Matrix4f().translate(width * 0.5f, centerY(), 135)
                .scale(unit, unit, depth).rotateX(-tilt).rotateY(-yaw)
                .scale(1, inside ? RadarCaves.verticalScale(tilt) : 1, 1)
                .translate((float) (terrain.origin.getX() - player.getX()), ground - terrain.origin.getY(),
                        (float) (terrain.origin.getZ() - player.getZ()));
        g.flush();
        terrain.draw(g, camera, width, height);
        float fade = terrain.transition();
        if (fade > 0) g.fill(SIDE, TOP, width - SIDE, height - BOTTOM, ((int) (220 * fade) << 24) | 0x091118);
        markers.clear();
        // Reading a mask back stalls the video card. While the camera turns, share the masks between frames.
        int stride = Math.max(1, (targets.size() + MASKS_PER_FRAME - 1) / MASKS_PER_FRAME), turn = frame++;
        Model beyond = null;
        var chunk = new ChunkPos(p);
        boolean onMap = false;
        double nearest = Double.MAX_VALUE;
        for (Model model : targets.values()) {
            if (model.revision != revision) continue;
            BlockPos pos = model.target.pos();
            float floor = terrain.surface(pos);
            if (!Float.isFinite(floor)) {
                // Past the range chosen in the settings.
                if (!inside && chunk.getChessboardDistance(new ChunkPos(pos)) > view && pos.distSqr(p) < nearest) {
                    nearest = pos.distSqr(p);
                    beyond = model;
                }
                continue;
            }
            // Outdoors preserve the server altitude below trees. Inside anchor to the drawn floor.
            int arrow = inside && !terrain.onLayer(pos) ? (pos.getY() > p.getY() + terrain.level() ? -1 : 1) : 0;
            Vector3f point = project(camera, pos, !inside ? pos.getY() : arrow == 0 ? floor : ground);
            // The title and the hints cover the edges, so a target below them is off the map as well.
            if (point.x >= SIDE && point.x <= width - SIDE && point.y >= TOP && point.y <= height - BOTTOM) onMap = true;
            else if (pos.distSqr(p) < nearest) {
                nearest = pos.distSqr(p);
                beyond = model;
            }
            if (point.x < -36 || point.x > width + 36 || point.y < -18 || point.y > height + 9) continue;
            var form = model.pokemon.getForm();
            var dimensions = form.getHitbox();
            float span = Math.max(0.35f, Math.max(dimensions.width(), dimensions.height()));
            var mask = masks.computeIfAbsent(model.target.id(), ignored -> new RadarSilhouette());
            boolean mine = Math.floorMod(turn++, stride) == 0;
            if (mask.stale(yaw, tilt, ticks) && (mine || !mask.measured())) {
                if (capture == null) {
                    capture = new TextureTarget(RadarSilhouette.SIDE, RadarSilhouette.SIDE, true, Minecraft.ON_OSX);
                    capture.setClearColor(0, 0, 0, 0);
                }
                mask.measure(capture, yaw, tilt, ticks, 52 * form.getBaseScale() / span,
                        size -> drawModel(g, model, RadarSilhouette.X, RadarSilhouette.Y, 135, size, 1, 0, false));
            }
            if (mask.span() <= 0) continue;
            float factor = Math.clamp(unit * form.getBaseScale() / mask.scale, MIN_SPAN / mask.span(), 35f / mask.span());
            markers.add(new Marker(model, point, mask, factor, inside ? arrow != 0 : mask.covered(terrain, pos), arrow));
        }
        masks.entrySet().removeIf(entry -> {
            if (targets.containsKey(entry.getKey())) return false;
            entry.getValue().close();
            return true;
        });
        markers.sort(Comparator.comparingDouble(m -> m.point.z));
        if (!inside) separateOverlaps();
        g.enableScissor(SIDE, TOP, width - SIDE, height - BOTTOM);
        var hover = dragging ? null : pick(mx, my);
        var anchor = project(camera, p, ground);
        int cx = inside ? (int) Math.floor(anchor.x) : width / 2;
        int cy = inside ? (int) Math.floor(anchor.y) : (int) centerY();
        if (markers.stream().noneMatch(m -> Math.abs(m.cx() - cx) < m.halfWidth() + 4
                && Math.abs(m.cy() - cy) < m.halfHeight() + 4)) drawPlayer(g, cx, cy, terrain.level() == 0);
        g.flush();
        for (var m : markers) {
            m.mask.nearPointer = !dragging && Math.abs(mx - m.cx()) <= m.halfWidth() + 2
                    && Math.abs(my - m.cy()) <= m.halfHeight() + 2;
            if (m.covered) {
                int color = 0xff000000 | m.model.color;
                m.mask.outline(m.point.x, m.point.y, m.point.z, m.factor, color);
                if (m.arrow != 0) {
                    int x = Math.round(m.cx() + m.halfWidth()) + 5;
                    int y = Math.round(m.cy());
                    for (int i = 0; i <= 3; i++) {
                        int row = y + (3 - i) * m.arrow;
                        g.fill(x - i, row, x + i + 1, row + 1, color);
                    }
                    g.fill(x - 1, Math.min(y, y - 3 * m.arrow), x + 2, Math.max(y, y - 3 * m.arrow) + 1, color);
                }
            } else {
                drawModel(g, m.model, m.point.x, m.point.y, m.point.z, m.factor * m.mask.scale,
                        0.02f, minecraft.getTimer().getGameTimeDeltaTicks(), m == hover);
            }
        }
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300); // above the models
        drawFrame(g);
        int over = dragging ? 0 : levelButton(mx, my);
        drawLevels(g, over);
        search.render(g, mx, my, partial);
        tools.render(g, mx, my);
        if (!onMap && revision > 0) {
            var note = beyond == null ? Component.translatable(RadarList.all().isEmpty() ? "factoriomon.radar.none_choose" : "factoriomon.radar.none")
                    : Component.translatable("factoriomon.radar.beyond", beyond.pokemon.getSpecies().getTranslatedName(),
                            Math.round(Math.sqrt(nearest)));
            g.drawCenteredString(font, note, width / 2, TOP + 6, 0xffffbd56);
        }
        g.pose().popPose();
        if (hover != null) drawCard(g, hover);
        if (!dragging && !search.isOpen() && search.overButton(mx, my)) g.renderTooltip(font, search.tooltip(), mx, my);
        var tip = dragging ? null : tools.tooltip(mx, my);
        if (tip != null) g.renderTooltip(font, tip, mx, my);
        if (over != 0 && terrain.hasLevel(over)) {
            g.renderTooltip(font, Component.translatable(over > 0 ? "factoriomon.radar.level_up" : "factoriomon.radar.level_down"), mx, my);
        }
    }

    private float centerY() { return TOP + (height - TOP - BOTTOM) * 0.5f; }

    private void drawFrame(GuiGraphics g) {
        g.blitSprite(FRAME, 0, 0, width, height);
        int name = font.width(title) + 30;
        int x = (width - name) / 2;
        g.blitSprite(PLATE, x, 4, name, 16);
        g.pose().pushPose();
        g.pose().translate(x + 4, 6, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.renderItem(minecraft.player.getItemInHand(hand), 0, 0);
        g.pose().popPose();
        g.drawString(font, title, x + 21, 8, 0xffffdf83, false);

        int energy = new RadarEnergyStorage(minecraft.player.getItemInHand(hand)).getEnergyStored();
        boolean enough = energy >= RadarEnergyStorage.BEAM;
        int color = !enough ? 0xffff7165 : energy <= RadarEnergyStorage.CAPACITY / 5 ? 0xffffbd56 : 0xff64ffd1;
        drawCharge(g, energy, color, x + name + 6);
        drawCompass(g, x - 6);

        g.blitSprite(PLATE, SIDE + 3, height - BOTTOM + 5, width - 2 * SIDE - 6, BOTTOM - 9);
        hint(g, Component.translatable("factoriomon.radar.controls"), height - BOTTOM + 9, 0xffb7cdd3);
        hint(g, Component.translatable(enough ? "factoriomon.radar.beam_cost" : "factoriomon.radar.low_beam"), height - BOTTOM + 19,
                enough ? 0xffa3e6da : color);
    }

    /** Narrower letters when the window is small. */
    private void hint(GuiGraphics g, Component text, int y, int color) {
        float scale = Math.min(1, (width - 2 * SIDE - 16f) / font.width(text));
        g.pose().pushPose();
        g.pose().translate(width / 2f, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    /** A battery of bars, and the number beside it when there is room. */
    private void drawCharge(GuiGraphics g, int energy, int color, int from) {
        String label = String.format(java.util.Locale.ROOT, "%,d FE", energy).replace(',', ' ');
        int bars = BARS * 3 + 7, right = width - SIDE - 3, number = font.width("1 000 000 FE") + 4;
        boolean wide = right - bars - number >= from;
        if (!wide && right - bars < from) bars = Math.max(13, (right - from - 7) / 3 * 3 + 7);
        int count = (bars - 7) / 3, x = right - bars - (wide ? number : 0);
        g.blitSprite(PLATE, x, 4, right - x, 16);
        int lit = energy <= 0 ? 0 : Math.max(1, Math.round(count * (energy / (float) RadarEnergyStorage.CAPACITY)));
        for (int i = 0; i < count; i++) {
            g.fill(x + 4 + i * 3, 8, x + 6 + i * 3, 16, i < lit ? color : 0xff17303a);
        }
        if (wide) g.drawString(font, label, right - 5 - font.width(label), 8, color, false);
    }

    /** Where north is on the turned map, and what the map shows: the surface or a level inside. */
    private void drawCompass(GuiGraphics g, int to) {
        int left = SIDE + 3, x = left + 10, y = 12;
        int level = terrain.level();
        var layer = level != 0 ? Component.translatable(level > 0 ? "factoriomon.radar.above" : "factoriomon.radar.below", Math.abs(level))
                : Component.translatable(terrain.underground() ? "factoriomon.radar.indoors" : "factoriomon.radar.outdoors");
        boolean wide = left + 24 + font.width(layer) <= to;
        g.blitSprite(PLATE, left, 4, wide ? 24 + font.width(layer) : 21, 16);
        if (wide) g.drawString(font, layer, left + 19, 8, 0xffa3e6da, false);
        float dx = (float) Math.sin(yaw), dy = (float) -Math.cos(yaw);
        for (int i = -5; i <= 5; i++) {
            int px = Math.round(x + dx * i), py = Math.round(y + dy * i), size = Math.abs(i) < 2 ? 1 : 0;
            g.fill(px - size, py - size, px + 1 + size, py + 1 + size, i > 0 ? 0xffdc5350 : 0xffbfd6db);
        }
        g.fill(x, y, x + 1, y + 1, 0xff24212f);
    }

    private void drawCard(GuiGraphics g, Marker marker) {
        var target = marker.model.target;
        var player = minecraft.player;
        int dy = target.pos().getY() - player.getBlockY();
        int distance = Math.round((float) Math.sqrt(target.pos().distSqr(player.blockPosition())));
        int flags = target.rarity();
        String kind = (flags & 2) != 0 ? "mythical" : (flags & 1) != 0 ? "legendary"
                : (flags & 4) != 0 ? "ultra" : (flags & 8) != 0 ? "paradox" : "normal";
        var rarity = Component.translatable("factoriomon.radar." + kind);
        if ((flags & 16) != 0) {
            var shiny = Component.translatable("factoriomon.radar.shiny");
            rarity = kind.equals("normal") ? shiny : rarity.append(" · ").append(shiny);
        }
        var lines = List.of(marker.model.pokemon.getSpecies().getTranslatedName().copy().append("  ")
                        .append(Component.translatable("factoriomon.radar.level", target.level())),
                rarity, Component.translatable("factoriomon.radar.range", distance),
                Component.translatable("factoriomon.radar." + (dy == 0 ? "same_height" : dy > 0 ? "above" : "below"), Math.abs(dy)));
        int w = lines.stream().mapToInt(line -> font.width(line)).max().orElse(0) + 17;
        int h = 4 * (font.lineHeight + 2) + 11;
        int left = (int) (marker.cx() - marker.halfWidth()) - 6;
        int right = (int) Math.ceil(marker.cx() + marker.halfWidth()) + 6;
        boolean onLeft = left > width - right;
        float scale = Math.min(1f, (Math.max(left, width - right) - SIDE - 2f) / w);
        int x = onLeft ? left - (int) Math.ceil(w * scale) : right;
        int y = Math.clamp(Math.round(marker.cy()) - h / 2, TOP + 1, height - BOTTOM - 1 - h);
        int accent = 0xff000000 | marker.model.color;
        g.pose().pushPose();
        g.pose().translate(x, y, 350);
        g.pose().scale(scale, scale, 1);
        g.blitSprite(CARD, 0, 0, w, h);
        g.fill(3, 3, 5, h - 3, accent);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 9, 7 + i * (font.lineHeight + 2),
                    i == 0 ? 0xffffffff : i == 1 ? accent : 0xffbfd6db, false);
        }
        g.pose().popPose();
    }

    // At minimum zoom several targets can project to one pixel. Keep nearby silhouettes selectable.
    private void separateOverlaps() {
        for (int i = 0; i < markers.size(); i++) {
            var a = markers.get(i);
            float original = a.point.x;
            for (int n = 0; n < 6; n++) {
                boolean free = true;
                for (int j = 0; j < i; j++) {
                    var b = markers.get(j);
                    if (Math.abs(a.cy() - b.cy()) < a.halfHeight() + b.halfHeight()
                            && Math.abs(a.cx() - b.cx()) < a.halfWidth() + b.halfWidth() + 1) {
                        free = false;
                        break;
                    }
                }
                if (free) break;
                a.point.x = original + (n % 2 == 0 ? 1 : -1) * (1 + n / 2) * MIN_SPAN;
            }
        }
    }

    /** Hollow while the map shows another level than the player's. */
    private void drawPlayer(GuiGraphics g, int cx, int cy, boolean here) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 240);
        for (int row = -3; row <= 3; row++) {
            int dx = 3 - Math.abs(row);
            if (!here) {
                g.fill(cx - dx, cy + row, cx - dx + 1, cy + row + 1, 0xff76ffdf);
                g.fill(cx + dx, cy + row, cx + dx + 1, cy + row + 1, 0xff76ffdf);
                continue;
            }
            g.fill(cx - dx, cy + row, cx + dx + 1, cy + row + 1, 0xff123e39);
            if (dx > 0) g.fill(cx - dx + 1, cy + row, cx + dx, cy + row + 1, 0xff76ffdf);
        }
        g.pose().popPose();
    }

    private void drawModel(GuiGraphics g, Model model, float x, float y, float z, float size,
                           float zScale, float partial, boolean over) {
        g.pose().pushPose();
        try {
            // Counter the living model's 1.5-block origin and Cobblemon's GUI depth offset.
            g.pose().translate(x, y, z);
            g.pose().scale(1, 1, zScale);
            g.pose().mulPose(new Quaternionf().rotateX(-tilt));
            g.pose().translate(0, 1.5f * size, -4 * size);
            PokemonGuiUtilsKt.drawProfilePokemon(model.pokemon, g.pose(),
                    new Quaternionf().rotateY(yaw - 1.3f), PoseType.STAND, model.state,
                    partial, size, ProfileTransformType.NONE, false, 1, 1, 1, 1, 0, 0, over ? 15 : 13);
        } finally {
            g.pose().popPose();
        }
    }
}
