package dev.factoriomon.compat.jei;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates of the «Калибровка» JEI category ({@link CalibratingCategory}). Plain Java so that a unit test can check
 * that nothing overlaps. Every text line has a row of its own: Minecraft's font is {@link #FONT_HEIGHT} px high and
 * rows are {@link #PITCH} px apart, so two lines never touch; a line wider than {@link #TEXT_W} is scaled down to fit
 * (see {@link #fitScale}), so it never runs out of the background either.
 */
public final class CalibratingLayout {
    public static final int WIDTH = 178;

    /** Minecraft's {@code Font.lineHeight}. */
    public static final int FONT_HEIGHT = 9;
    /** JEI's slot background is 18×18 around a 16×16 slot placed at (x, y): it covers x - 1 .. x + 16. */
    public static final int SLOT_BG = 18;

    // Row 1: input → arrow → balls, scrap
    public static final int SLOT_ROW = 8;
    public static final int INPUT_X = 8;
    public static final int ARROW_X = 46;
    public static final int ARROW_Y = 9;
    public static final int ARROW_W = 24;
    public static final int ARROW_H = 17;
    public static final int OUTPUT_X = 84;
    public static final int SCRAP_X = 110;

    // Row 2: the three levers — die, boiled enamel (fluid slot, 16×16), Rotation Speed Controller
    public static final int LEVER_ROW = 32;
    public static final int DIE_X = 8;
    public static final int ENAMEL_X = 28;
    public static final int CONTROLLER_X = 48;
    /** The fluid slot is drawn full: its capacity is the amount shown. */
    public static final int FLUID_W = 16;
    public static final int FLUID_H = 16;

    // Text rows
    public static final int TEXT_X = 8;
    public static final int TEXT_W = WIDTH - 2 * TEXT_X;
    public static final int TEXT_Y = 56;
    public static final int PITCH = 11;
    public static final int ROW_WINDOW = 0;
    public static final int ROW_EXACT = 1;
    public static final int ROW_SCRAP = 2;
    public static final int ROW_STRESS = 3;
    public static final int ROW_TIME = 4;
    public static final int ROW_OVERSPEED = 5;
    public static final int ROWS = 6;

    // RPM bar 0..256
    public static final int BAR_X = 8;
    public static final int BAR_Y = TEXT_Y + ROWS * PITCH + 4;
    public static final int BAR_W = WIDTH - 2 * BAR_X;
    public static final int BAR_H = 6;

    public static final int HEIGHT = BAR_Y + BAR_H + 6;

    private CalibratingLayout() {
    }

    public static int rowY(int row) {
        return TEXT_Y + row * PITCH;
    }

    /** Scale for a line {@code width} px wide: 1 if it fits, otherwise the factor that makes it {@link #TEXT_W}. */
    public static float fitScale(int width) {
        return width <= TEXT_W ? 1f : (float) TEXT_W / width;
    }

    /** A named rectangle, {@code x, y} inclusive, {@code w × h}. */
    public record Box(String name, int x, int y, int w, int h) {
        public boolean overlaps(Box o) {
            return x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h;
        }

        public boolean inside(int width, int height) {
            return x >= 0 && y >= 0 && x + w <= width && y + h <= height;
        }
    }

    /** Every element at its largest: slot backgrounds, the arrow, each text row at full width, the bar with its frame. */
    public static List<Box> boxes() {
        List<Box> b = new ArrayList<>();
        b.add(slot("input", INPUT_X, SLOT_ROW));
        b.add(new Box("arrow", ARROW_X, ARROW_Y, ARROW_W, ARROW_H));
        b.add(slot("output", OUTPUT_X, SLOT_ROW));
        b.add(slot("scrap", SCRAP_X, SLOT_ROW));
        b.add(slot("die", DIE_X, LEVER_ROW));
        b.add(slot("enamel", ENAMEL_X, LEVER_ROW));
        b.add(slot("controller", CONTROLLER_X, LEVER_ROW));
        String[] rows = {"window", "exact", "scrap line", "stress", "time", "overspeed"};
        for (int i = 0; i < ROWS; i++) {
            b.add(new Box(rows[i], TEXT_X, rowY(i), TEXT_W, FONT_HEIGHT));
        }
        b.add(new Box("bar", BAR_X - 1, BAR_Y - 1, BAR_W + 2, BAR_H + 2));
        return b;
    }

    private static Box slot(String name, int x, int y) {
        return new Box(name, x - 1, y - 1, SLOT_BG, SLOT_BG);
    }
}
