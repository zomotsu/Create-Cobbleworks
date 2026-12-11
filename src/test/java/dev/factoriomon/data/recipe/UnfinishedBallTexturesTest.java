package dev.factoriomon.data.recipe;

import dev.factoriomon.data.recipe.BallLines.Line;
import dev.factoriomon.data.recipe.BallLines.Mechanism;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The metal base of every modern uncalibrated ball sprite is drawn in the tier of its mechanism in {@link BallLines}
 * (0.3.0: eight balls moved tier and kept CCBO's old base). The base is the same 19 pixels in all of them; their
 * colours must all come from the tier's palette (the colours of CCBO's copper, iron and brass bases).
 */
class UnfinishedBallTexturesTest {
    private static final Path TEXTURES = Path.of("src/main/resources/assets/factoriomon/textures/item");
    private static final int[][] BASE = {
            {3, 9}, {5, 9}, {6, 9}, {4, 10}, {5, 10}, {6, 10}, {11, 10},
            {4, 11}, {5, 11}, {6, 11}, {7, 11}, {8, 11}, {9, 11}, {10, 11}, {11, 11},
            {6, 12}, {7, 12}, {8, 12}, {9, 12},
    };
    private static final Map<Mechanism, Set<Integer>> PALETTES = Map.of(
            Mechanism.COPPER, Set.of(0x6D3421, 0x9C4E31, 0xC15A36, 0xE77C56, 0xFC9982, 0xFBC3B6, 0xE9E6E9),
            Mechanism.IRON, Set.of(0x353535, 0x5E5E5E, 0x727272, 0xA8A8A8, 0xD8D8D8, 0xFFFFFF),
            Mechanism.BRASS, Set.of(0x602F24, 0x995A3D, 0xB57849, 0xFBCC68, 0xFFEB94, 0xFFF9C7, 0xFFFEF5));

    @Test
    void baseFollowsTheTier() throws IOException {
        int checked = 0;
        for (Line line : BallLines.LINES.values()) {
            Set<Integer> palette = PALETTES.get(line.mechanism());
            if (palette == null) {
                continue; // ancient and sturdy (elite) balls
            }
            String name = line.ball().unfinishedId();
            BufferedImage img = ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
            assertNotNull(img, name);
            for (int[] p : BASE) {
                int argb = img.getRGB(p[0], p[1]);
                assertTrue((argb >>> 24) != 0, name + ": no base pixel at " + p[0] + "," + p[1]);
                assertTrue(palette.contains(argb & 0xFFFFFF), String.format("%s: base pixel %d,%d is %06X, not %s",
                        name, p[0], p[1], argb & 0xFFFFFF, line.mechanism()));
            }
            checked++;
        }
        assertEquals(29, checked, "modern copper, iron and brass balls");
    }
}
