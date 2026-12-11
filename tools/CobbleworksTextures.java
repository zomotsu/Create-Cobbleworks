import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Original textures of Create: Cobbleworks drawn from scratch (1.0.3), no source image is read:
 * {@code block/stamp_press_side}, {@code item/elite_alloy}, {@code item/precision_calibration_die},
 * {@code item/energized_mega_core}, {@code item/charged_ability_capsule}, {@code item/dormant_ability_patch}.
 * (The four stamped blanks are drawn the same way in {@code tools/ItemTextures.java}, which adds the overcharged rim.)
 *
 * Every item is an explicit 16×16 character map; each character names a tone of a material ramp below. Rules:
 * light from the upper left; flat surfaces get one tone per plane, round ones get tone bands across the axis (no
 * pillow shading); outlines are selective: the lit side a mid-dark tone of the material, the shadow side its darkest
 * tone, never black; light tones lean warm, shadows lean cold and more saturated. Round parts (die, core) use the
 * three-quarter cylinder of our golden blanks: top ellipse rows 1–8, side wall rows 9–13.
 * JDK only, run from the project root:
 *
 *   java tools/CobbleworksTextures.java [output root, default src/main/resources/assets/factoriomon/textures]
 */
public class CobbleworksTextures {
    static final int T = 0;

    // ---- material ramps, index 0 = outline (darkest, cold) ... 6 = specular (lightest, warm) ----
    /** Cool steel: graphite blue shadows, near-white highlights. */
    static final int[] STEEL = {0xFF272C3F, 0xFF3E465C, 0xFF5B6479, 0xFF7F889D, 0xFFA8B0C2, 0xFFD0D6E2, 0xFFF3F6FB};
    /** Brass: red-brown shadows, cream highlights. */
    static final int[] BRASS = {0xFF5A2A1F, 0xFF84462A, 0xFFB0712F, 0xFFD9A043, 0xFFF5CB63, 0xFFFFEBA3, 0xFFFFFBE4};
    /** Elite alloy: indigo shadows, lavender highlights. */
    static final int[] VIOLET = {0xFF21154A, 0xFF352270, 0xFF4F3496, 0xFF6F4FC0, 0xFF9677DD, 0xFFBEA4F3, 0xFFEADFFF};
    /** New Age charge: sea-blue shadows, mint highlights. */
    static final int[] TEAL = {0xFF0B3B4C, 0xFF0E5E6B, 0xFF158B8A, 0xFF25BBAC, 0xFF5ADFCB, 0xFFA3F5E3, 0xFFE3FFF8};
    /** Dark alloy of the dormant patch: violet-graphite. */
    static final int[] GRAPHITE = {0xFF1A1727, 0xFF2C2A3C, 0xFF433F55, 0xFF5E5972, 0xFF837E98, 0xFFB0ACC2, 0xFFE1DFEC};
    static final int GLASS = 0xFFE9F7FF;
    /** Dead steel of the dormant patch: cold blue-grey, no warm light left. */
    static final int[] DEAD_STEEL = {0xFF14151F, 0xFF22252F, 0xFF333846, 0xFF484E5E, 0xFF5F6678, 0xFF7E8597, 0xFFA3A9B8};
    /** The patch's switched-off indicator strip: desaturated sea green. */
    static final int[] DIM_STRIP = {0xFF1B3036, 0xFF2A474C, 0xFF3C5F61};

    // steel and brass ramps of the side panel (unchanged since 1.0.3)
    static final int K = 0xFF23252B, S0 = 0xFF3C3F48, S1 = 0xFF575B67, S2 = 0xFF7A7F8D, S3 = 0xFFA1A6B3, S4 = 0xFFCDD1DA, S5 = 0xFFF0F2F7;
    static final int B1 = 0xFF7A5120, B2 = 0xFFA97426, B3 = 0xFFD39F3A, B4 = 0xFFF0C95F;

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : "src/main/resources/assets/factoriomon/textures");
        write(root.resolve("block/stamp_press_side.png"), stampPressSide());
        write(root.resolve("item/elite_alloy.png"), paint(ELITE_ALLOY, ELITE_ALLOY_KEY));
        write(root.resolve("item/precision_calibration_die.png"), paint(CALIBRATION_DIE, CALIBRATION_DIE_KEY));
        write(root.resolve("item/energized_mega_core.png"), paint(MEGA_CORE, MEGA_CORE_KEY));
        write(root.resolve("item/charged_ability_capsule.png"), paint(CAPSULE, CAPSULE_KEY));
        write(root.resolve("item/dormant_ability_patch.png"), paint(PATCH, PATCH_KEY));
    }

    // ---- elite alloy: a classic ingot from lower left to upper right (2:1 steps), top face, lit fascia, front face,
    // a shadowed right end; an inlaid brass collar crosses the top, the fascia and the front ----
    static final String[] ELITE_ALLOY = {
            "................",
            "................",
            "............lo..",
            "..........llqQo.",
            "........llqqqQo.",
            "......kkhhqqhqo.",
            "....llYyhhhhpdo.",
            "..llhhybHHpppdo.",
            ".lhhhhYyPPppddo.",
            ".lhhHHbBPPddoo..",
            ".lHHPPbBppoo....",
            ".oPPPPBdoo......",
            ".oPPppKK........",
            ".oppoo..........",
            "..oo............",
            "................",
    };
    static final Object[] ELITE_ALLOY_KEY = {
            'o', VIOLET[0], 'l', VIOLET[2], 'd', VIOLET[1], 'p', VIOLET[2], 'P', VIOLET[3], 'Q', VIOLET[3],
            'q', VIOLET[4], 'h', VIOLET[5], 'H', VIOLET[6],
            'K', BRASS[0], 'k', BRASS[1], 'B', BRASS[2], 'b', BRASS[3], 'y', BRASS[4], 'Y', BRASS[5],
    };

    // ---- calibration die: a steel cylinder seen three-quarter; rim lit on the upper left, a recess whose far wall is in
    // shadow and near lip is lit, a brass socket with a violet crystal, three brass ticks on the side wall ----
    static final String[] CALIBRATION_DIE = {
            "................",
            "......llll......",
            "...lll6654llo...",
            "..l6554444333o..",
            ".l65411bB22332o.",
            "l55412ywvB22332o",
            "l54422bvnd23322o",
            "l644322Bd223322o",
            "l46544444333331o",
            "l44655444343321o",
            ".l4y4355442B11o.",
            "..oy333b322B1o..",
            "...ooo3b22ooo...",
            "......oooo......",
            "................",
            "................",
    };
    static final Object[] CALIBRATION_DIE_KEY = {
            'o', STEEL[0], 'l', STEEL[2], '1', STEEL[1], '2', STEEL[2], '3', STEEL[3], '4', STEEL[4], '5', STEEL[5], '6', STEEL[6],
            'd', BRASS[1], 'B', BRASS[2], 'b', BRASS[3], 'y', BRASS[4],
            'n', VIOLET[2], 'v', VIOLET[4], 'w', VIOLET[6],
    };

    // ---- energised mega core: a brass housing (same cylinder) holding a glowing teal orb in a socket; three teal
    // windows in the side wall ----
    static final String[] MEGA_CORE = {
            "................",
            "................",
            ".....llllll.....",
            "...llAWWDDDll...",
            "..lAWWACCDDDDo..",
            ".lAWACCCCDDDEEo.",
            ".lAACCCAACDEEEo.",
            ".lDkCCCACCEEkEEo",
            ".lD5DCCCCCEE3EEo",
            ".56DDDEEEEEEF43o",
            ".K4666EEEE54411o",
            "..K44355552221K.",
            "...KK3333322KK..",
            ".....KKKKKK.....",
            "................",
            "................",
    };
    static final Object[] MEGA_CORE_KEY = {
            'o', TEAL[0], 'l', TEAL[2], 'K', BRASS[0], 'k', BRASS[1],
            '1', BRASS[1], '2', BRASS[2], '3', BRASS[3], '4', BRASS[4], '5', BRASS[5], '6', BRASS[6],
            'G', TEAL[0], 'F', TEAL[1], 'E', TEAL[2], 'D', TEAL[3], 'C', TEAL[4], 'A', TEAL[5], 'W', TEAL[6],
    };

    // ---- charged ability capsule: a glass cylinder at 45° with brass end caps, a white glint along the lit side and a
    // calm teal charge ----
    static final String[] CAPSULE = {
            "................",
            "................",
            "................",
            ".......llloo....",
            "......lWvBybo...",
            ".....lWvvudBo...",
            "....lWYvuqrdo...",
            "...lWggYqrrmo...",
            "...lggtcbrmmo...",
            "...lBtcnnbmo....",
            "...lydnnkko.....",
            "...lbBdkko......",
            "....ooooo.......",
            "................",
            "................",
            "................",
    };
    static final Object[] CAPSULE_KEY = {
            'o', 0xFF1E2A44, 'l', 0xFF3E5674,
            'd', BRASS[1], 'B', BRASS[2], 'b', BRASS[3], 'y', BRASS[4], 'Y', BRASS[5], 'H', BRASS[6],
            'W', GLASS, 'g', TEAL[5], 't', TEAL[4], 'c', TEAL[3], 'n', TEAL[2], 'k', TEAL[1],
            'v', VIOLET[5], 'u', VIOLET[4], 'q', VIOLET[3], 'r', VIOLET[2], 'm', VIOLET[1],
    };

    // ---- dormant ability patch: an asymmetric shard of dark alloy, a lit upper-left facet, a shaded lower-right facet,
    // its thickness on the lower edge, chipped corners and a dim teal inclusion ----
    static final String[] PATCH = {
            "................",
            "................",
            ".......lllo.....",
            "......l6555oo...",
            ".....l6544442o..",
            "....l6544k4432o.",
            "...l6544kct442o.",
            "..l6544kct4442o.",
            "..l644kct44432o.",
            "...l44ct44432o..",
            "...l54444432o...",
            "..l51344432o....",
            "..l4322332o.....",
            "..o222222o......",
            "...oooooo.......",
            "................",
    };
    static final Object[] PATCH_KEY = {
            'o', DEAD_STEEL[0], 'l', DEAD_STEEL[2], '1', DEAD_STEEL[0], '2', DEAD_STEEL[1], '3', DEAD_STEEL[3],
            '4', DEAD_STEEL[4], '5', DEAD_STEEL[5], '6', DEAD_STEEL[6],
            'k', DIM_STRIP[0], 'c', DIM_STRIP[1], 't', DIM_STRIP[2],
    };

    static int[][] paint(String[] rows, Object[] key) {
        Map<Character, Integer> k = new HashMap<>();
        for (int i = 0; i < key.length; i += 2) k.put((Character) key[i], (Integer) key[i + 1]);
        if (rows.length != 16) throw new IllegalStateException(rows.length + " rows");
        int[][] c = new int[16][16];
        for (int y = 0; y < 16; y++) {
            if (rows[y].length() != 16) throw new IllegalStateException("row " + y + " has " + rows[y].length() + " chars: " + rows[y]);
            for (int x = 0; x < 16; x++) {
                char ch = rows[y].charAt(x);
                if (ch == '.') continue;
                Integer v = k.get(ch);
                if (v == null) throw new IllegalStateException("no colour for '" + ch + "' at " + x + "," + y);
                c[y][x] = v;
            }
        }
        return c;
    }

    // Stamp Press side panel: a bevelled steel frame with rivets and a recess showing a press head over an anvil.
    static int[][] stampPressSide() {
        int[][] c = new int[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int edge = Math.min(Math.min(x, y), Math.min(15 - x, 15 - y));
                boolean upperLeft = x + y < 15;
                int v;
                if (edge == 0) v = S1;
                else if (edge == 1) v = upperLeft ? S4 : S2;
                else if (edge == 2) v = S3;
                else v = S0;                                                 // recess
                c[y][x] = v;
            }
        }
        // the recess has a darker top and a lit bottom lip (3..12)
        for (int x = 3; x <= 12; x++) {
            c[3][x] = K;
            c[12][x] = S1;
        }
        for (int y = 3; y <= 12; y++) {
            c[y][3] = K;
            c[y][12] = S1;
        }
        // rivets
        for (int[] p : new int[][]{{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
            c[p[1]][p[0]] = S5;
        }
        // press head: brass rod over a steel plate
        set(c, B4, 6, 4, 6, 5, 6, 6);
        set(c, B3, 7, 4, 7, 5, 7, 6);
        set(c, B2, 8, 4, 8, 5, 8, 6);
        set(c, B1, 9, 4, 9, 5, 9, 6);
        set(c, S4, 5, 7, 6, 7, 7, 7, 8, 7, 9, 7, 10, 7);
        set(c, S3, 5, 8, 6, 8, 7, 8, 8, 8, 9, 8, 10, 8);
        set(c, S1, 5, 9, 6, 9, 7, 9, 8, 9, 9, 9, 10, 9);
        // anvil
        set(c, S2, 4, 10, 5, 10, 6, 10, 7, 10, 8, 10, 9, 10, 10, 10, 11, 10);
        set(c, S4, 4, 11, 5, 11, 6, 11, 7, 11, 8, 11, 9, 11, 10, 11, 11, 11);
        return c;
    }

    // set(c, colour, x0, y0, x1, y1, ...) paints the listed pixels
    static void set(int[][] c, int colour, int... xy) {
        for (int i = 0; i < xy.length; i += 2) c[xy[i + 1]][xy[i]] = colour;
    }

    static void write(Path file, int[][] c) throws IOException {
        BufferedImage im = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) im.setRGB(x, y, c[y][x]);
        Files.createDirectories(file.getParent());
        ImageIO.write(im, "png", file.toFile());
        System.out.println("wrote " + file);
    }
}
