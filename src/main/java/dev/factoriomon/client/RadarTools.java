package dev.factoriomon.client;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.compat.NotifierCompat;
import dev.factoriomon.radar.RadarData.Spawns;
import dev.factoriomon.radar.RadarSpawns;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.Stream;

/** The spyglass on the map: who can appear around the player. Its panel has a switch for each rare kind and a button to look. */
final class RadarTools {
    private static final ResourceLocation PLATE = FactorioMon.id("radar/plate"), CARD = FactorioMon.id("radar/card");
    static final int BUTTON = 16;
    private static final int WIDTH = 154, HEAD = 19, KIND = 15, LOOK = 16, COST = 14, ROW = 18, ROWS = 6, FOOT = 14, LINE = 10;
    private static final int[] COLORS = {0xffffaa00, 0xffff55ff, 0xff55ffff, 0xff55ff55};
    private static final List<ItemStack> BALLS = Stream.of("master_ball", "cherish_ball", "beast_ball", "timer_ball")
            .map(id -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", id)))).toList();
    private static final ItemStack GLASS = new ItemStack(Items.SPYGLASS);

    private record Row(ResourceLocation id, Component name, String chance, int color) {}

    private final IntConsumer check;
    private final Font font = Minecraft.getInstance().font;
    private final RadarPortraits portraits = new RadarPortraits();
    private List<Row> rows = List.of();
    private Component note;
    private boolean open, waiting;
    private int left, top, bottom, width, step, scroll;

    /** @param check asks the server about the kinds of a mask */
    RadarTools(IntConsumer check) { this.check = check; }

    void place(int left, int top, int right, int bottom) {
        this.left = left;
        this.top = top;
        this.bottom = bottom;
        width = Math.min(WIDTH, right - left - BUTTON - 6);
        scrollBy(0);
    }

    void receive(Spawns answer) {
        step = answer.step();
        if (step >= 0 && step < RadarSpawns.CHUNKS) return;
        waiting = false;
        scroll = 0;
        if (step < 0) {
            rows = List.of();
            note = Component.translatable(switch (step) {
                case Spawns.LOW -> "factoriomon.radar.spawns_low";
                case Spawns.NEVER -> "factoriomon.radar.spawns_never";
                default -> "factoriomon.radar.spawns_off";
            });
            click(0.65f);
            return;
        }
        var list = new ArrayList<Row>();
        for (var spawn : answer.found()) {
            var species = PokemonSpecies.getByIdentifier(spawn.species());
            if (species != null) list.add(new Row(spawn.species(), species.getTranslatedName(), percent(spawn.percent()),
                    0xff000000 | NotifierCompat.outlineColor(spawn.species(), new HashSet<>(species.getLabels()))));
        }
        rows = list;
        note = rows.isEmpty() ? Component.translatable("factoriomon.radar.spawns_none") : null;
        click(rows.isEmpty() ? 0.8f : 1.5f);
    }

    /** 12%, 1.2%, 0.12%, and for the rarest 0.0012%, or all of them would look the same. */
    private static String percent(float value) {
        if (value < 0.0001f) return "<" + percent(0.0001f);
        return String.format(Minecraft.getInstance().getLanguageManager().getJavaLocale(), value >= 10 ? "%.0f%%" : value >= 1 ? "%.1f%%" : value >= 0.01f ? "%.2f%%" : "%.4f%%", value);
    }

    private int panelX() { return left + BUTTON + 2; }
    private int lookY() { return top + HEAD + 4 * KIND + 3; }
    private int resultY() { return lookY() + LOOK + COST; }
    private int visible() { return Math.clamp((bottom - FOOT - resultY()) / ROW, 1, ROWS); }
    private List<FormattedCharSequence> lines() { return font.split(note, width - 14); }

    private int panelBottom() {
        if (waiting) return resultY() + 14;
        if (!rows.isEmpty()) return resultY() + Math.min(rows.size(), visible()) * ROW + FOOT;
        return note == null ? resultY() : resultY() + lines().size() * LINE + 4;
    }

    private boolean onButton(double mx, double my) { return mx >= left && mx < left + BUTTON && my >= top && my < top + BUTTON; }

    private boolean onPanel(double mx, double my) {
        return open && mx >= panelX() && mx < panelX() + width && my >= top && my < panelBottom();
    }

    /** The kind under the pointer, or -1. */
    private int kind(double mx, double my) {
        int y = (int) Math.floor(my) - top - HEAD;
        return onPanel(mx, my) && y >= 0 && y < 4 * KIND ? y / KIND : -1;
    }

    private boolean onLook(double mx, double my) {
        return onPanel(mx, my) && mx >= panelX() + 6 && mx < panelX() + width - 6 && my >= lookY() && my < lookY() + LOOK;
    }

    boolean covers(double mx, double my) { return onButton(mx, my) || onPanel(mx, my); }

    private static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.2f));
    }

    private void scrollBy(int by) { scroll = Math.clamp(scroll + by, 0, Math.max(0, rows.size() - visible())); }

    boolean mouseClicked(double mx, double my, int button) {
        if (!covers(mx, my)) return false;
        if (button != 0) return true;
        int kind = kind(mx, my);
        if (onButton(mx, my)) {
            open = !open;
            click(open ? 1.2f : 0.9f);
        } else if (kind >= 0) {
            RadarKinds.toggle(1 << kind);
            click((RadarKinds.mask() & 1 << kind) != 0 ? 1.4f : 0.8f);
        } else if (onLook(mx, my) && !waiting) {
            rows = List.of();
            step = 0;
            if (RadarKinds.mask() == 0) {
                note = Component.translatable("factoriomon.radar.spawns_kinds");
                click(0.65f);
            } else {
                note = null;
                waiting = true;
                click(1.15f);
                check.accept(RadarKinds.mask());
            }
        }
        return true;
    }

    boolean mouseScrolled(double mx, double my, double by) {
        if (!onPanel(mx, my)) return false;
        scrollBy(by > 0 ? -1 : 1);
        return true;
    }

    /** Esc closes the panel before the map. */
    boolean close() {
        boolean was = open;
        open = false;
        return was;
    }

    void render(GuiGraphics g, int mx, int my) {
        g.blitSprite(PLATE, left, top, BUTTON, BUTTON);
        icon(g, GLASS, left + 2, top + 2);
        if (onButton(mx, my) || open) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200); // above the item
            g.renderOutline(left, top, BUTTON, BUTTON, onButton(mx, my) ? 0xfffff6ca : 0xff64ffd1);
            g.pose().popPose();
        }
        if (open) drawPanel(g, mx, my);
    }

    private static void icon(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private void drawPanel(GuiGraphics g, int mx, int my) {
        int x = panelX(), end = x + width, mask = RadarKinds.mask(), over = kind(mx, my);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.blitSprite(CARD, x, top, width, panelBottom() - top);
        text(g, Component.translatable("factoriomon.radar.spawns_ask"), x + 7, top + 7, 0xffffdf83);
        for (int i = 0; i < 4; i++) {
            int y = top + HEAD + i * KIND;
            boolean on = (mask & 1 << i) != 0;
            if (over == i) g.fill(x + 4, y, end - 4, y + KIND, 0x3064ffd1);
            icon(g, BALLS.get(i), x + 7, y + 1);
            text(g, Component.translatable("factoriomon.radar.kind." + RadarKinds.NAMES.get(i)), x + 23, y + 4, on ? COLORS[i] : 0xff6f8f98);
            // The switch: a track with a knob, bright when on.
            g.fill(end - 28, y + 3, end - 8, y + 12, on ? 0xff2c8f78 : 0xff17303a);
            g.renderOutline(end - 28, y + 3, 20, 9, on ? 0xff64ffd1 : 0xff2a4a52);
            g.fill(on ? end - 17 : end - 26, y + 5, on ? end - 10 : end - 19, y + 10, on ? 0xfffff6ca : 0xff6f8f98);
        }
        boolean ready = !waiting && mask != 0, hot = ready && onLook(mx, my);
        g.fill(x + 6, lookY(), end - 6, lookY() + LOOK, !ready ? 0xff17303a : hot ? 0xff37a98e : 0xff2c8f78);
        g.renderOutline(x + 6, lookY(), width - 12, LOOK, hot ? 0xfffff6ca : ready ? 0xff64ffd1 : 0xff2a4a52);
        centered(g, "factoriomon.radar.spawns_look", lookY() + 4, ready ? 0xfffff6ca : 0xff6f8f98);
        centered(g, "factoriomon.radar.spawns_cost", lookY() + LOOK + 3, 0xff6f8f98);
        drawResult(g, x, end);
        g.pose().popPose();
    }

    private void drawResult(GuiGraphics g, int x, int end) {
        int y = resultY();
        if (waiting) {
            int bars = (width - 14) / 4, lit = bars * step / RadarSpawns.CHUNKS;
            for (int i = 0; i < bars; i++) g.fill(x + 7 + i * 4, y + 1, x + 10 + i * 4, y + 8, i < lit ? 0xff64ffd1 : 0xff17303a);
        } else if (rows.isEmpty()) {
            if (note != null) for (var line : lines()) {
                g.drawString(font, line, x + 7, y, 0xffffc36b, false);
                y += LINE;
            }
        } else {
            for (int i = 0; i < visible() && scroll + i < rows.size(); i++) {
                var row = rows.get(scroll + i);
                portraits.draw(g, row.id, x + 6, y + i * ROW);
                g.fill(x + 4, y + i * ROW + 1, x + 5, y + i * ROW + ROW - 2, row.color);
                int side = end - 9 - font.width(row.chance);
                g.drawString(font, row.chance, side, y + i * ROW + 5, 0xfffff6ca, false);
                text(g, row.name, x + 26, y + i * ROW + 5, side - 4, row.color);
            }
            if (rows.size() > visible()) {
                int track = visible() * ROW, bar = Math.max(8, track * visible() / rows.size());
                int at = y + (track - bar) * scroll / (rows.size() - visible());
                g.fill(end - 5, at, end - 3, at + bar, 0xff64ffd1);
            }
            centered(g, "factoriomon.radar.spawns_now", panelBottom() - 12, 0xff6f8f98);
        }
    }

    private void centered(GuiGraphics g, String key, int y, int color) {
        var line = Component.translatable(key);
        text(g, line, panelX() + Math.max(7, (width - font.width(line)) / 2), y, color);
    }

    /** Narrower letters when the line is longer than the panel. */
    private void text(GuiGraphics g, Component text, int x, int y, int color) { text(g, text, x, y, panelX() + width - 7, color); }

    private void text(GuiGraphics g, Component text, int x, int y, int end, int color) {
        float scale = Math.min(1, (end - x) / (float) font.width(text));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** What the button is for, while its panel is closed. */
    Component tooltip(double mx, double my) {
        return !open && onButton(mx, my) ? Component.translatable("factoriomon.radar.spawns_ask") : null;
    }
}
