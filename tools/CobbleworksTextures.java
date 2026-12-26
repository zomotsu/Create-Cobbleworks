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
 * {@code item/energized_mega_core} and the four overlays {@code item/overlay/*}.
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
        write(root.resolve("item/overlay/charge_ability_capsule.png"), paint(CHARGE_CAPSULE, CHARGE_KEY));
        write(root.resolve("item/overlay/charge_raidite.png"), paint(CHARGE_RAIDITE, CHARGE_KEY));
        write(root.resolve("item/overlay/echo_spark.png"), paint(ECHO_SPARK, ECHO_KEY));
        write(root.resolve("item/overlay/embers.png"), paint(EMBERS, EMBERS_KEY));
    }

    // ---- elite alloy: an ingot of violet alloy with brass at both ends and a teal seam (26.12.2026) ----
    static final String[] ELITE_ALLOY = {
            "................",
            "................",
            ".........ABB....",
            ".......AACDDE...",
            ".....AACFFFDDE..",
            "..AAACGFFFFFDHE.",
            ".ACCCGGGFFFIJHE.",
            ".BDGGGGGIIIKHLE.",
            ".BJDGGIIMNKKLLE.",
            ".BHJDIMKKNOOLLE.",
            ".BHHJKNKOOOOEE..",
            "..EHHOOOOPPP....",
            "...EHOOPP.......",
            "....EPP.........",
            "................",
            "................",
    };
    static final Object[] ELITE_ALLOY_KEY = {
            'A', 0xFF453B58, 'B', 0xFF94562E, 'C', 0xFFE6D8FB, 'D', 0xFFF5CB63, 'E', 0xFF5A2A1F, 'F', 0xFF73609A,
            'G', 0xFFA48BD0, 'H', 0xFFB0712F, 'I', 0xFF54446F, 'J', 0xFFD9A043, 'K', 0xFF7DEEE6, 'L', 0xFF84462A,
            'M', 0xFF3B3150, 'N', 0xFF35BFC0, 'O', 0xFF2A2338, 'P', 0xFF16121D,
    };

    // ---- calibration die: a brass gear wheel with a red crystal in the hub and a steel pin (26.12.2026) ----
    static final String[] CALIBRATION_DIE = {
            "................",
            "................",
            "......AAAAAA....",
            "....AABCCCCCD...",
            "...ABBCEEEECFD..",
            "..ABBCECEFEEFFD.",
            ".ABBCCCCFFFEEFD.",
            ".ABEECGHIFEEEJD.",
            ".ACECCHIKJJEEJD.",
            ".ACEEFIKLJEMMMN.",
            ".ACEFFEJJEMOPQN.",
            ".ACCEEEEEEMRSQN.",
            "..ACFEEEEJMSQN..",
            "...DFFFJJJNNN...",
            "....DDDDDD......",
            "................",
    };
    static final Object[] CALIBRATION_DIE_KEY = {
            'A', 0xFF94562E, 'B', 0xFFFFFBE4, 'C', 0xFFFFEBA3, 'D', 0xFF5A2A1F, 'E', 0xFF84462A, 'F', 0xFFF5CB63,
            'G', 0xFFFFF0EC, 'H', 0xFFFFBCC4, 'I', 0xFFFF86A0, 'J', 0xFFD9A043, 'K', 0xFFE8557F, 'L', 0xFFC23566,
            'M', 0xFF505159, 'N', 0xFF2E2E34, 'O', 0xFFF8F9FA, 'P', 0xFFBCBEC4, 'Q', 0xFF74757E, 'R', 0xFFDCDEE2,
            'S', 0xFF989AA2,
    };

    // ---- energised mega core: an orb of many colours in a brass cup, inside the overcharged rim (26.12.2026) ----
    static final String[] MEGA_CORE = {
            "................",
            "......AABB......",
            "....AACCCCBB....",
            "...ACCDDEEFGH...",
            "..ACDIIDEJJKLH..",
            "..ACIIDDJMMNOH..",
            ".AGPDDDJMMMNNOH.",
            ".AGJPPJJMMQNNOH.",
            ".BRMJJJMMQSSSTU.",
            ".BVWMMMMQSXSYZU.",
            "..BZaaaaYYYYZU..",
            "..BVaaYYYYXXZU..",
            "...HZZYYXXZZU...",
            "....HHZZZZUU....",
            "......HHUU......",
            "................",
    };
    static final Object[] MEGA_CORE_KEY = {
            'A', 0xFFD5FFF6, 'B', 0xFFA1FBE8, 'C', 0xFFA8408C, 'D', 0xFFFFCDEC, 'E', 0xFFFF9FD8, 'F', 0xFF5C1A4E,
            'G', 0xFF8260C0, 'H', 0xFF20C5B5, 'I', 0xFFFFF2FB, 'J', 0xFFC2A0F4, 'K', 0xFF8058C8, 'L', 0xFF4A3080,
            'M', 0xFF98BBF5, 'N', 0xFF5678CC, 'O', 0xFF2F4080, 'P', 0xFFE0CAFF, 'Q', 0xFF95E87A, 'R', 0xFF5A78C4,
            'S', 0xFF379A4C, 'T', 0xFF17432E, 'U', 0xFF11727A, 'V', 0xFF94562E, 'W', 0xFFFFEBA3, 'X', 0xFFB0712F,
            'Y', 0xFFD9A043, 'Z', 0xFF5A2A1F, 'a', 0xFFF5CB63,
    };

    // ---- overlays: layer1 over another mod's item, whose texture the model takes by reference (FmItems.overlaid) ----
    static final Object[] CHARGE_KEY = {'W', 0xFFD5FFF6, 'L', 0xFFA1FBE8, 'T', 0xFF20C5B5, 'D', 0xFF11727A};
    /** The overcharged rim around Cobblemon's Ability Capsule. */
    static final String[] CHARGE_CAPSULE = {
            "................",
            "................",
            "................",
            "...WWWWLLLLL....",
            "..W.........T...",
            ".W...........TT.",
            "W..............T",
            "W...............",
            "W...............",
            "W..............D",
            ".L...........DD.",
            "..L.........D...",
            "...LTTTTTTDD....",
            "................",
            "................",
            "................",
    };
    /** The overcharged rim around the raidite of Cobblemon Raid Dens. */
    static final String[] CHARGE_RAIDITE = {
            "......WW........",
            ".....W..LLL.....",
            "....W......L....",
            "...W........T...",
            "..W.........T...",
            "..W..........T..",
            "..W..........T..",
            "...L.........T..",
            "...L.........T..",
            "...L........T...",
            "..L........T....",
            "..L.......T.....",
            "...T......D.....",
            "....T....D......",
            ".....T..D.......",
            "......TD........",
    };
    /** A spark of echo in the middle of the darkened Ability Patch. */
    static final String[] ECHO_SPARK = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "........W.......",
            ".......WLT......",
            "........T.......",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
    };
    static final Object[] ECHO_KEY = {'W', 0xFF7DEEE6, 'L', 0xFFE4FFFB, 'T', 0xFF35BFC0};

    /** Embers on Cobblemon's Hard Stone, reddened by the game. */
    static final String[] EMBERS = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "..........A.....",
            ".....A....B.....",
            "......BA........",
            "........B.......",
            "................",
            "......B.........",
            "................",
            "................",
            "................",
            "................",
    };
    static final Object[] EMBERS_KEY = {
            'A', 0xFFFFEBA3, 'B', 0xFFF5CB63,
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
