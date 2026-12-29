package dev.factoriomon.client;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.gui.PokemonGuiUtilsKt;
import com.cobblemon.mod.common.client.gui.ProfileTransformType;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.pokemon.RenderablePokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.mojang.blaze3d.platform.InputConstants;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.radar.RadarSearch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A Poké Ball in the corner of the map. It opens a search field; below it the found Pokémon or the player's own list. */
final class RadarSearchPanel {
    private static final ResourceLocation PLATE = FactorioMon.id("radar/plate"), CARD = FactorioMon.id("radar/card");
    static final int BUTTON = 16;
    private static final int ROW = 18, HEAD = 23, FOOT = 5, ROWS = 7, WIDTH = 146;
    private static final ItemStack BALL = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball")));

    private record Row(ResourceLocation id, Component name) {}
    private record Portrait(RenderablePokemon pokemon, FloatingState state) {}

    private final Runnable changed;
    private final Font font = Minecraft.getInstance().font;
    private final EditBox field = new EditBox(font, 0, 0, 100, 10, Component.translatable("factoriomon.radar.search"));
    private final Map<ResourceLocation, Portrait> portraits = new HashMap<>();
    private List<Row> rows = List.of();
    private boolean open;
    private int right, top, width, visible, scroll;

    RadarSearchPanel(Runnable changed) {
        this.changed = changed;
        field.setBordered(false);
        field.setMaxLength(40);
        field.setTextColor(0xffffff);
        field.setCanLoseFocus(false);
        field.setFocused(true);
        field.setResponder(text -> refresh());
    }

    /** The area of the map inside the frame. */
    void place(int left, int top, int right, int bottom) {
        this.right = right - 3;
        this.top = top + 3;
        width = Math.min(WIDTH, right - left - 6);
        visible = Math.clamp((bottom - 3 - listTop() - FOOT) / ROW, 1, ROWS);
        field.setX(x() + 20);
        field.setY(panelTop() + 8);
        field.setWidth(width - 28);
        scrollBy(0);
    }

    boolean isOpen() { return open; }

    private int x() { return right - width; }
    private int panelTop() { return top + BUTTON + 1; }
    private int listTop() { return panelTop() + HEAD; }
    private int shown() { return Math.clamp(rows.size(), 1, visible); }
    private int bottom() { return listTop() + shown() * ROW + FOOT; }

    boolean overButton(double mx, double my) {
        return mx >= right - BUTTON && mx < right && my >= top && my < top + BUTTON;
    }

    /** Whether the pointer is over the button or the open panel, so the map below must not react. */
    boolean covers(double mx, double my) {
        return overButton(mx, my) || open && mx >= x() && mx < right && my >= panelTop() && my < bottom();
    }

    private Row rowAt(double mx, double my) {
        if (!open || mx < x() + 4 || mx >= right - 4 || my < listTop() || my >= listTop() + visible * ROW) return null;
        int index = scroll + (int) (my - listTop()) / ROW;
        return index < rows.size() ? rows.get(index) : null;
    }

    private void toggleOpen() {
        open = !open;
        field.setValue("");
        refresh();
        click(open ? 1.15f : 0.95f);
    }

    private static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.2f));
    }

    private void refresh() {
        Set<ResourceLocation> own = RadarList.all();
        String query = field.getValue();
        scroll = 0;
        if (query.isBlank()) {
            var list = new ArrayList<Row>();
            for (var id : own) {
                var species = PokemonSpecies.getByIdentifier(id);
                // A species of another server's data pack keeps its place.
                list.add(0, new Row(id, species == null ? Component.literal(id.getPath()) : species.getTranslatedName()));
            }
            rows = list;
            return;
        }
        record Found(int rank, Row row) {}
        var found = new ArrayList<Found>();
        for (Species species : PokemonSpecies.getImplemented()) {
            var name = species.getTranslatedName();
            int rank = RadarSearch.rank(query, name.getString(), species.getName());
            if (rank >= 0) found.add(new Found(rank, new Row(species.getResourceIdentifier(), name)));
        }
        found.sort(Comparator.comparingInt(Found::rank).thenComparing(f -> f.row.name.getString()));
        rows = found.stream().map(Found::row).toList();
    }

    private void toggle(Row row) {
        boolean added = !RadarList.all().contains(row.id);
        if (!RadarList.toggle(row.id)) return;
        click(added ? 1.4f : 0.8f);
        // Back to the own list, where the new one is on top.
        if (added) field.setValue("");
        int keep = scroll;
        refresh();
        scrollBy(added ? 0 : keep);
        changed.run();
    }

    private void scrollBy(int by) {
        scroll = Math.clamp(scroll + by, 0, Math.max(0, rows.size() - visible));
    }

    /** True when the click belongs to the panel. */
    boolean mouseClicked(double mx, double my, int button) {
        if (!covers(mx, my)) return false;
        if (button != 0) return true;
        if (overButton(mx, my)) {
            toggleOpen();
            return true;
        }
        var row = rowAt(mx, my);
        if (row != null) toggle(row);
        else if (my < listTop()) field.onClick(mx, my);
        return true;
    }

    boolean mouseScrolled(double mx, double my, double by) {
        if (!open || !covers(mx, my)) return false;
        scrollBy(by > 0 ? -1 : 1);
        return true;
    }

    /** While the panel is open every key goes to the field. */
    boolean keyPressed(int key, int scan, int modifiers) {
        if (!open) return false;
        if (key == InputConstants.KEY_ESCAPE) toggleOpen();
        else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            if (!field.getValue().isBlank() && !rows.isEmpty()) {
                if (RadarList.all().contains(rows.getFirst().id)) field.setValue("");
                else toggle(rows.getFirst());
            }
        } else if (key == InputConstants.KEY_UP) scrollBy(-1);
        else if (key == InputConstants.KEY_DOWN) scrollBy(1);
        else field.keyPressed(key, scan, modifiers);
        return true;
    }

    boolean charTyped(char c, int modifiers) {
        return open && field.charTyped(c, modifiers);
    }

    void render(GuiGraphics g, int mx, int my, float partial) {
        boolean over = overButton(mx, my);
        g.blitSprite(PLATE, right - BUTTON, top, BUTTON, BUTTON);
        if (open || over) g.renderOutline(right - BUTTON, top, BUTTON, BUTTON, open ? 0xff64ffd1 : 0xfffff6ca);
        g.pose().pushPose();
        g.pose().translate(right - BUTTON + 2, top + 2, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.renderItem(BALL, 0, 0);
        g.pose().popPose();
        if (!open) return;

        int x = x(), y = panelTop();
        g.pose().pushPose();
        g.pose().translate(0, 0, 200); // above the ball
        g.blitSprite(CARD, x, y, width, bottom() - y);
        g.fill(x + 5, y + 5, right - 5, y + 19, 0xff0b1a21);
        drawMagnifier(g, x + 7, y + 7);
        field.render(g, mx, my, partial);
        // The hint of a field hides while it has the focus, and this one always has it.
        if (field.getValue().isEmpty()) g.drawString(font, field.getMessage(), x + 27, y + 8, 0xff6f8f98, false);
        if (rows.isEmpty()) {
            var note = Component.translatable(field.getValue().isBlank() ? "factoriomon.radar.search_empty" : "factoriomon.radar.search_none");
            float scale = Math.min(1, (width - 14f) / font.width(note));
            g.pose().pushPose();
            g.pose().translate(x + 7, listTop() + 5, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, note, 0, 0, 0xffb7cdd3, false);
            g.pose().popPose();
        }
        var hover = rowAt(mx, my);
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            var row = rows.get(scroll + i);
            drawRow(g, row, x + 5, listTop() + i * ROW, row == hover);
        }
        if (rows.size() > visible) {
            int track = visible * ROW, bar = Math.max(8, track * visible / rows.size());
            int at = listTop() + (track - bar) * scroll / (rows.size() - visible);
            g.fill(right - 5, at, right - 3, at + bar, 0xff64ffd1);
        }
        g.pose().popPose();
    }

    private void drawRow(GuiGraphics g, Row row, int x, int y, boolean hover) {
        int end = right - 7;
        boolean own = RadarList.all().contains(row.id);
        if (hover) g.fill(x, y, end, y + ROW - 1, 0x4064ffd1);
        drawPortrait(g, row.id, x + 1, y);
        String name = row.name.getString();
        int room = end - 14 - (x + 20);
        if (font.width(name) > room) name = font.plainSubstrByWidth(name, room - font.width("…")) + "…";
        g.drawString(font, name, x + 20, y + 5, own ? 0xffffdf83 : 0xffffffff, false);
        drawMark(g, end - 11, y + 5, own, hover);
    }

    /** Plus to add, a tick on the list, a cross to take off. */
    private static void drawMark(GuiGraphics g, int x, int y, boolean own, boolean hover) {
        if (!own) {
            int color = hover ? 0xfffff6ca : 0xff64ffd1;
            g.fill(x + 3, y, x + 4, y + 7, color);
            g.fill(x, y + 3, x + 7, y + 4, color);
        } else if (hover) {
            for (int i = 0; i < 7; i++) {
                g.fill(x + i, y + i, x + i + 1, y + i + 1, 0xffff7165);
                g.fill(x + 6 - i, y + i, x + 7 - i, y + i + 1, 0xffff7165);
            }
        } else {
            for (int i = 0; i < 7; i++) {
                int row = y + (i < 3 ? 3 + i : 7 - i);
                g.fill(x + i, row, x + i + 1, row + 2, 0xff64ffd1);
            }
        }
    }

    private static void drawMagnifier(GuiGraphics g, int x, int y) {
        int color = 0xffffdf83;
        g.fill(x + 1, y, x + 5, y + 1, color);
        g.fill(x + 1, y + 5, x + 5, y + 6, color);
        g.fill(x, y + 1, x + 1, y + 5, color);
        g.fill(x + 5, y + 1, x + 6, y + 5, color);
        for (int i = 0; i < 3; i++) g.fill(x + 5 + i, y + 5 + i, x + 7 + i, y + 7 + i, color);
    }

    private void drawPortrait(GuiGraphics g, ResourceLocation id, int x, int y) {
        var portrait = portraits.computeIfAbsent(id, key -> {
            var species = PokemonSpecies.getByIdentifier(key);
            return species == null ? null : new Portrait(new RenderablePokemon(species, Set.of(), ItemStack.EMPTY), new FloatingState());
        });
        if (portrait == null) return;
        g.flush();
        g.enableScissor(x, y, x + 18, y + ROW - 1);
        g.pose().pushPose();
        g.pose().translate(x + 9, y + 1, 0);
        g.pose().scale(2, 2, 1);
        PokemonGuiUtilsKt.drawProfilePokemon(portrait.pokemon, g.pose(),
                new Quaternionf().rotationXYZ((float) Math.toRadians(13), (float) Math.toRadians(35), 0), PoseType.PROFILE, portrait.state,
                0, 4.5f, ProfileTransformType.PROFILE, false, 1, 1, 1, 1, 0, 0, 15);
        g.pose().popPose();
        g.disableScissor();
    }

    Component tooltip() {
        int own = RadarList.all().size();
        return own == 0 ? Component.translatable("factoriomon.radar.add") : Component.translatable("factoriomon.radar.own", own);
    }
}
