package dev.factoriomon.compat.jei;

import dev.factoriomon.compat.jei.CalibratingLayout.Box;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dev.factoriomon.compat.jei.CalibratingLayout.*;
import static org.junit.jupiter.api.Assertions.*;

/** The JEI category's elements, each at its largest, neither overlap nor leave the background. */
class CalibratingLayoutTest {
    @Test
    void nothingOverlaps() {
        List<Box> boxes = boxes();
        for (int i = 0; i < boxes.size(); i++) {
            for (int j = i + 1; j < boxes.size(); j++) {
                assertFalse(boxes.get(i).overlaps(boxes.get(j)), boxes.get(i) + " overlaps " + boxes.get(j));
            }
        }
    }

    @Test
    void everythingInsideTheBackground() {
        for (Box b : boxes()) {
            assertTrue(b.inside(WIDTH, HEIGHT), b + " leaves " + WIDTH + "×" + HEIGHT);
        }
    }

    @Test
    void textRowsLeaveAGap() {
        assertTrue(PITCH >= FONT_HEIGHT + 2, "rows " + PITCH + " px apart for a " + FONT_HEIGHT + " px font");
        assertTrue(rowY(0) >= LEVER_ROW + SLOT_BG + 2, "first text row under the lever slots");
        assertTrue(BAR_Y - 1 >= rowY(ROWS - 1) + FONT_HEIGHT + 2, "bar under the last text row");
    }

    @Test
    void longLinesAreScaledToFit() {
        assertEquals(1f, fitScale(TEXT_W));
        // «Нагрузка: 16 ен на об/мин» is about 140 px; a 300 px line is scaled to the row width
        assertEquals(1f, fitScale(140));
        assertEquals(TEXT_W, Math.round(300 * fitScale(300)));
    }

    @Test
    void fluidSlotIsAFullSlot() {
        assertEquals(16, FLUID_W);
        assertEquals(16, FLUID_H);
    }
}
