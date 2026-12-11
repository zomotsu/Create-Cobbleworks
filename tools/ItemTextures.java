import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

/**
 * FactorioMon's 34 own item textures (0.5.0 adds the unsoldered copper core and the energised mega core, section 15).
 * Twenty-eight of the first 32 are made from a finished 16×16 sprite of another mod (eight of them
 * are the uncalibrated balls whose tier changed in 0.3.0, see section 9; one is the unfinished Exp. Candy XL of 0.4.0,
 * section 10; eight are the held item mode of 0.5.0, sections 11 to 13) (stage 5; the stage 4
 * textures drawn from ellipses are gone); the four stamped blanks are hand-placed pixel maps in the colours of Create's
 * metal sheets (stage 5.1, so that the Press recipe blank → ball base shows two different things). The brass line
 * (blank, base, mechanism, deformed casing) also gets the overcharged rim of Create: New Age (1a). Each of the eleven
 * starts as a copy of its source; only a few pixels are moved or recoloured, and new pixels take the source's own
 * colours (or, for a recolour, a ramp with the same number of tones). JDK only, run from the project root:
 *
 *   java tools/ItemTextures.java [output folder]
 *
 * Sources (not in the repository, see CREDITS.md):
 *   _ref/ccbo/...                — Create Cobblemon Balls Overhaul by xKcinnay (MIT)
 *   _ref/external/white_apricorn.png       — Cobblemon 1.8.4, assets/cobblemon/textures/item/ (MPL-2.0)
 *   _ref/external/exp_candy_{xl,l}.png     — Cobblemon 1.8.4, assets/cobblemon/textures/item/experience_candy/ (MPL-2.0)
 *   _ref/external/{hard_stone,heat_rock,icy_rock,damp_rock,power_weight,eject_button}.png
 *                                          — Cobblemon 1.8.4, assets/cobblemon/textures/item/held_items/ (MPL-2.0)
 *
 * Coordinates below are {x, y}, x to the right, y down, as in the PNG.
 */
public class ItemTextures {
    static final Path CCBO = Path.of("_ref/ccbo/src/main/resources/assets/createmonballsoverhaul/textures/item");
    static final Path EXT = Path.of("_ref/external");
    static Path out = Path.of("src/main/resources/assets/factoriomon/textures/item");

    static final int T = 0;

    public static void main(String[] args) throws IOException {
        if (args.length > 0) out = Path.of(args[0]);
        Files.createDirectories(out);
        List<String> written = new ArrayList<>();
        String[] blankTiers = {"copper", "iron", "brass", "sturdy"};
        for (int i = 0; i < blankTiers.length; i++) {
            int[][] blank = stampedBlank(i);
            write(written, "stamped_" + blankTiers[i] + "_blank", blankTiers[i].equals("brass") ? overcharged(blank) : blank);
        }
        for (String tier : new String[]{"copper", "iron", "brass"}) {
            int[][] casing = deformedCasing(ccbo("poke_ball_bases/" + tier + "_ball_mechanism"));
            write(written, "deformed_" + tier + "_casing", tier.equals("brass") ? overcharged(casing) : casing);
        }
        // The brass (overcharged) ball base and mechanism: CCBO's sprites with the overcharged rim (until 2026-12-03
        // ImportTextures copied them unchanged)
        write(written, "brass_ball_base", overcharged(ccbo("poke_ball_bases/brass_ball_base")));
        write(written, "brass_ball_mechanism", overcharged(ccbo("poke_ball_bases/brass_ball_mechanism")));
        write(written, "splintered_ancient_casing", splinteredCasing(ccbo("poke_ball_bases/copper_ancient_ball_mechanism"),
                ccbo("poke_ball_lids/apricorn_ball_lid")));
        write(written, "apricorn_crumb", apricornCrumb(ccbo("tumblestone/tumblestone_dust")));
        write(written, "wet_ball_lid", wetLid(ccbo("poke_ball_lids/white_ball_lid")));
        write(written, "washed_apricorn", washedApricorn(ext("white_apricorn")));
        // elite_alloy, precision_calibration_die, energized_mega_core, charged_ability_capsule, dormant_ability_patch and
        // block/stamp_press_side are drawn from scratch by tools/CobbleworksTextures.java (1.0.3, redrawn 2026-12-11)
        for (String[] r : RETIERED) {
            write(written, "unfinished_" + r[0] + "_ball", retiered(ccbo("unfinished_balls/unfinished_" + r[0] + "_ball"),
                    ccbo("unfinished_balls/unfinished_" + r[1] + "_ball")));
        }
        write(written, "unfinished_exp_candy", unfinishedCandy(ext("exp_candy_xl"), ext("exp_candy_l")));
        int[][] hardStone = ext("hard_stone");
        write(written, "weather_rock_blank", weatherBlank(hardStone));
        write(written, "damp_weather_rock_blank", dampBlank(hardStone));
        write(written, "heated_weather_rock_blank", heatedBlank(hardStone));
        write(written, "frozen_weather_rock_blank", frozenBlank(hardStone));
        write(written, "polished_weather_rock_blank", polishedBlank(hardStone));
        write(written, "power_core", powerCore(ext("power_weight")));
        write(written, "unfinished_held_item", unfinishedHeldItem(ext("eject_button")));
        write(written, "unfinished_battle_item", unfinishedBattleItem(ext("eject_button")));
        // unfinished_mega_stone / unfinished_mega_accessory: нарисованы вручную (2026-12-04), не генерировать
        write(written, "unsoldered_copper_core", unsolderedCore(ccbo("poke_ball_bases/copper_ball_mechanism")));
        System.out.println("Written " + written.size() + " textures to " + out + ": " + written);
    }

    // 1. Stamped blanks (redrawn 2026-12-11): a thin round metal blank in the three-quarter view of our golden blanks,
    // before the Press dishes it into a ball base. Explicit 16×16 map: top ellipse (rows 3–10) with the stamp's incised
    // ring (its far wall in shadow, its near wall lit), a lit lip along the front edge and a side wall of 2 px (rows
    // 9–12), light from the upper left, selective outline (lit side L, shadow side O). It stays one pixel off every
    // border so that the brass one can take the overcharged rim. Colours are our own ramps per tier.

    static final String[] BLANK = {
            "................",
            "................",
            "................",
            ".....LLLLLL.....",
            "...LLHHhhllLO...",
            "..LHhhggggllmO..",
            ".LHhgghhllmGmmO.",
            ".LhhglllmmmGmdO.",
            ".LHlmlGGGGmmddO.",
            ".LmHhlllmmmlmaO.",
            ".LmmmhhlllmdaaO.",
            "..OmdddddaaaaO..",
            "...OOdddaaaOO...",
            ".....OOOOOO.....",
            "................",
            "................",
    };

    /**
     * Roles of {@link #BLANK} per tier (copper, iron, brass, sturdy): O outline on the shadow side, L outline on the
     * lit side, a deep wall, d wall / shadow, m mid, l light, h lighter, H brightest, g groove in shadow, G groove lit.
     * Light tones lean warm, the outline and the wall lean cold.
     */
    static final String ROLES = "OLadmlhHgG";
    static final int[][] SHEETS = {
            {0x451C1C, 0x8A3B26, 0x6E2E22, 0x9C4530, 0xC8653F, 0xE88A5E, 0xFFB48D, 0xFFDCC8, 0x7A3424, 0xFFC2A2},   // copper
            {0x2A2F3D, 0x5D6577, 0x565D6E, 0x7F8696, 0xA8AEBB, 0xC9CED8, 0xE4E8EF, 0xFFFFFF, 0x6B7282, 0xEEF1F6},   // iron
            {0x5A2A1F, 0x94562E, 0x84462A, 0xB0712F, 0xD9A043, 0xF5CB63, 0xFFEBA3, 0xFFFBE4, 0x9C5E2C, 0xFFF2BF},   // brass
            {0x12121E, 0x3A394C, 0x1F1E2B, 0x2C2B3B, 0x403F53, 0x545369, 0x6F6C85, 0x9592AB, 0x1A1926, 0x7F7C96},   // sturdy
    };

    static int[][] stampedBlank(int tier) {
        int[][] c = new int[16][16];
        for (int y = 0; y < 16; y++) {
            if (BLANK[y].length() != 16) throw new IllegalStateException("BLANK row " + y + " has " + BLANK[y].length() + " chars");
            for (int x = 0; x < 16; x++) {
                int role = ROLES.indexOf(BLANK[y].charAt(x));
                if (role >= 0) c[y][x] = 0xFF000000 | SHEETS[tier][role];
            }
        }
        return c;
    }

    // 1a. Overcharged rim (2026-12-03) for the brass line, which is made of New Age's overcharged gold: the electric
    // outline of Create: New Age's overcharged_gold and overcharged_golden_sheet, one ring of pixels around the sprite
    // (4-neighbours of its opaque pixels), lit from the upper left like those sprites. Only the four colour values are
    // taken from New Age, no pixels. A sprite whose pixels touch the 16×16 border would lose part of the ring: refused.

    static final int RIM_LIGHT = 0xA1FBE8, RIM_MID = 0x20C5B5, RIM_DARK = 0x11727A, RIM_GLINT = 0xD5FFF6;

    static int[][] overcharged(int[][] s) {
        double cx = 0, cy = 0;
        int n = 0;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (s[y][x] == T) continue;
                if (x == 0 || y == 0 || x == 15 || y == 15) {
                    throw new IllegalStateException("sprite touches the 16×16 border at " + x + "," + y + ": rim would be cut");
                }
                cx += x;
                cy += y;
                n++;
            }
        }
        cx /= n;
        cy /= n;
        int[][] c = copy(s);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                // s = cosine to the lower right diagonal times √2: −1.41 upper left … +1.41 lower right
                double dx = x - cx, dy = y - cy, d = (dx + dy) / Math.max(1e-6, Math.hypot(dx, dy));
                if (s[y][x] != T) {
                    // the sprite's own upper left edge: New Age's pale glint on the metal under the rim
                    if ((s[y - 1][x] == T || s[y][x - 1] == T) && d < -1.2) c[y][x] = 0xFF000000 | RIM_GLINT;
                } else if (y > 0 && s[y - 1][x] != T || y < 15 && s[y + 1][x] != T
                        || x > 0 && s[y][x - 1] != T || x < 15 && s[y][x + 1] != T) {
                    c[y][x] = 0xFF000000 | (d < -0.3 ? RIM_LIGHT : d > 0.75 ? RIM_DARK : RIM_MID);
                }
            }
        }
        return c;
    }

    // 4. Deformed casings: the CCBO ball mechanism, its upper right pushed in by two pixels (the outline follows the
    // dent) and a crack from the dent towards the centre.

    static int[][] deformedCasing(int[][] mech) {
        int[][] c = copy(mech);
        int[] r = ramp(mech);
        int dark = r[0];
        // dent: columns 8..12 of the top are squashed down (1, 2, 3, 2, 1 pixels); each column's pixels from its top
        // edge to row 8 are resampled into the shorter span, so the rim and shading move with it
        int[] depth = {1, 2, 3, 2, 1};
        for (int i = 0; i < depth.length; i++) {
            int x = 8 + i, top = 0;
            while (mech[top][x] == T) top++;
            int len = 8 - top + 1, newLen = len - depth[i];
            for (int y = top; y <= 8; y++) {
                int k = y - top - depth[i];
                c[y][x] = k < 0 ? T : mech[top + (int) Math.floor(k * (double) len / newLen)][x];
            }
        }
        // crack from the bottom of the dent down to the lower left: darkest tone, a lit pixel on its lower side
        set(c, dark, 10, 6, 9, 7, 8, 8, 7, 9, 7, 10);
        set(c, r[r.length - 2], 10, 7, 9, 8, 8, 9);
        return c;
    }

    // 5. Splintered ancient casing: the CCBO copper ancient mechanism with its right part broken off (a stepped
    // break) and three splinters in the colours of CCBO's wooden apricorn lid.

    static int[][] splinteredCasing(int[][] mech, int[][] woodLid) {
        int[][] c = copy(mech);
        int[] w = ramp(woodLid);                // without its outline greys (212121, 282828, 333333) and white glint
        int[] wood = Arrays.stream(w).filter(v -> luminance(v) > 70 && luminance(v) < 250).toArray();
        // chip: a wedge off the upper right of the body
        clear(c, 10, 4, 11, 4, 10, 5, 11, 5, 11, 6, 12, 6, 12, 7, 13, 7);
        // the broken face in the source's own dark copper tones (6D3421, 9C4E31)
        set(c, 0x6D3421, 9, 4, 10, 6, 11, 7);
        set(c, 0x9C4E31, 9, 5);
        // splinters of apricorn wood sticking out of the break, lit side up
        int light = wood[wood.length - 1], mid = wood[wood.length - 3], dark = wood[0];
        set(c, light, 10, 3);
        set(c, mid, 11, 2);
        set(c, light, 11, 5);
        set(c, mid, 12, 5);
        set(c, dark, 13, 4);
        set(c, mid, 13, 6);                                   // a loose chip
        return c;
    }

    // 6. Apricorn crumb: CCBO's tumblestone dust heap, recoloured tone for tone into the wood of CCBO's apricorn lid,
    // with four bits of apricorn shell in the colours of CCBO's apricorn bits.

    static int[][] apricornCrumb(int[][] dust) {
        int[] from = ramp(dust);
        int[] to = {0x4E4229, 0x655733, 0x807046, 0xAA9764, 0xC3B07C, 0xDCCDA4, 0xF2EAD2};
        int[][] c = recolour(dust, from, to);
        set(c, 0xDC4A2E, 7, 6);                               // red
        set(c, 0xEFB415, 10, 8);                              // yellow
        set(c, 0x4BAC00, 5, 9);                               // green
        set(c, 0x2473E2, 9, 11);                              // blue
        return c;
    }

    // 2. Wet lid: CCBO's white lid unchanged, three drops hanging from its lower rim. Greyscale like the lid, because
    // the whole texture is tinted in game by the coat colour.

    static int[][] wetLid(int[][] lid) {
        int[][] c = copy(lid);
        // each drop: lit on top, the lid's shade tone at its lower end (both colours of the lid itself)
        int bead = 0xE9E6E9, shade = 0xB1AAB0;
        set(c, bead, 5, 10, 9, 12, 12, 11);
        set(c, shade, 5, 11, 9, 13);
        return c;
    }

    // 3. Washed apricorn: Cobblemon's apricorn; the stem and leaf are untouched, the body's eight tones are moved to a
    // cleaner and lighter white (same shading, same 2×2 highlight), and three water drops sit on it.

    static int[][] washedApricorn(int[][] apricorn) {
        int[] body = {0x524C51, 0x6A6369, 0x999298, 0xB0A9AF, 0xCECACE, 0xE8E5E8, 0xF3F3F3, 0xFFFFFF};
        int[] clean = {0x6C6A6E, 0x8A878C, 0xB3B1B5, 0xC9C7CB, 0xDEDDE0, 0xF0EFF1, 0xF8F8F9, 0xFFFFFF};
        int[][] c = recolour(apricorn, body, clean);
        int deep = 0x3A8BC0, water = 0x7FC8F0, glint = 0xE8F8FF;
        set(c, glint, 3, 8);                                  // drop on the left side
        set(c, water, 3, 9);
        set(c, deep, 3, 10);
        set(c, water, 8, 10);                                 // drop on the belly
        set(c, deep, 8, 11);
        set(c, water, 6, 14);                                 // drop falling from the bottom
        return c;
    }

    // 9. Uncalibrated balls on a new tier (0.3.0, BallLines): CCBO drew their metal base in the tier they had before.
    // In all of CCBO's modern unfinished balls the base is the same 19 pixels under the lid; they are taken from the
    // CCBO sprite of a ball that is already on the new tier: Poke (copper), Sport (iron), Repeat (brass, in game
    // "overcharged"; CCBO's brass balls have no overcharged rim, so neither do these). The lid is not touched.

    static final String[][] RETIERED = {
            {"great", "poke"}, {"park", "poke"},
            {"heal", "sport"}, {"love", "sport"}, {"luxury", "sport"}, {"ultra", "sport"},
            {"dive", "repeat"}, {"net", "repeat"},
    };
    static final int[][] BALL_BASE = {
            {3, 9}, {5, 9}, {6, 9}, {4, 10}, {5, 10}, {6, 10}, {11, 10},
            {4, 11}, {5, 11}, {6, 11}, {7, 11}, {8, 11}, {9, 11}, {10, 11}, {11, 11},
            {6, 12}, {7, 12}, {8, 12}, {9, 12},
    };

    static int[][] retiered(int[][] ball, int[][] reference) {
        int[][] c = copy(ball);
        for (int[] p : BALL_BASE) {
            int x = p[0], y = p[1];
            if (ball[y][x] == T || reference[y][x] == T) {
                throw new IllegalStateException("no base pixel at " + x + "," + y + ": CCBO sprite layout changed");
            }
            c[y][x] = reference[y][x];
        }
        return c;
    }

    // 10. Unfinished Exp. Candy XL (0.4.0, cooking mode CREATE): the transitional item of the XL assembly, three L
    // candies being coated with caramel. Cobblemon's XL sprite; from row 9 down its seven tones are moved tone for tone
    // to the seven tones of Cobblemon's L sprite (the same shading roles, white stays white): the top is already XL,
    // the bottom is still the violet L.

    static int[][] unfinishedCandy(int[][] xl, int[][] l) {
        int[] from = ramp(xl), to = ramp(l);
        if (from.length != to.length) {
            throw new IllegalStateException("XL has " + from.length + " tones, L " + to.length + ": Cobblemon sprites changed");
        }
        int[][] top = copy(xl);
        int[][] bottom = recolour(xl, from, to);
        for (int y = 9; y < 16; y++) top[y] = bottom[y];
        return top;
    }

    // 11. Weather rock blanks (0.5.0, held item mode CREATE): the blank is pressed from Hard Stone and dripstone, so it is
    // Cobblemon's Hard Stone, its seven tones moved tone for tone to the seven tones of the rock under the crystals of
    // Cobblemon's weather rocks (taken from heat_rock.png). The four treated blanks keep that shape:
    //  - damp: the same rock a little darker and three water drops in the colours of Cobblemon's Damp Rock;
    //  - heated: the seven tones of the Heat Rock's crystals (dark red to pale pink);
    //  - frozen: seven tones of the Icy Rock's ice (taken from icy_rock.png) and three frost sparkles on the shaded side;
    //  - polished: the rock ramp moved up one step with a lighter top, less contrast, and two pixels of sheen.

    static final int[] ROCK = {0x523D39, 0x634A40, 0x805E50, 0x9E7269, 0xAA8A78, 0xBD9A86, 0xD3BCAA};

    static int[][] weatherBlank(int[][] hardStone) {
        return recolour(hardStone, sevenTones(hardStone), ROCK);
    }

    static int[][] dampBlank(int[][] hardStone) {
        int[] wet = {0x3F322F, 0x4E3D36, 0x674C42, 0x7E5D55, 0x8A7064, 0x9C7F70, 0xB5A090};
        int[][] c = recolour(hardStone, sevenTones(hardStone), wet);
        int deep = 0x4BABB5, water = 0x8CC6C8, glint = 0xD7FFF1;   // Damp Rock's water
        set(c, glint, 10, 4);
        set(c, water, 10, 5, 6, 9, 8, 14);                     // the third drop falls from the bottom
        set(c, deep, 10, 6, 6, 10);
        return c;
    }

    static int[][] heatedBlank(int[][] hardStone) {
        int[] hot = {0x892D46, 0x9D3653, 0xAD4464, 0xD65D84, 0xEC759D, 0xF48EB1, 0xF6B6CD};   // Heat Rock's crystals
        return recolour(hardStone, sevenTones(hardStone), hot);
    }

    static int[][] frozenBlank(int[][] hardStone) {
        int[] ice = {0x356977, 0x447D8D, 0x5190A0, 0x77B0BC, 0x99BACD, 0xD2EBF4, 0xF8F6F6};   // Icy Rock's ice
        int[][] c = recolour(hardStone, sevenTones(hardStone), ice);
        set(c, 0xF8F6F6, 11, 6, 12, 8, 9, 10);
        return c;
    }

    static int[][] polishedBlank(int[][] hardStone) {
        int[] smooth = {0x634A40, 0x805E50, 0x9E7269, 0xAA8A78, 0xBD9A86, 0xD3BCAA, 0xEDE2D6};
        int[][] c = recolour(hardStone, sevenTones(hardStone), smooth);
        set(c, 0xEDE2D6, 9, 6, 10, 7);
        return c;
    }

    static int[] sevenTones(int[][] s) {
        int[] r = ramp(s);
        if (r.length != 7) throw new IllegalStateException("Hard Stone has " + r.length + " tones, not 7: Cobblemon sprite changed");
        return r;
    }

    // 12. Power core (0.5.0): Cobblemon's Power Weight ring, its six greens moved tone for tone to six greys of Cobblemon's
    // Hard Stone (concrete), and its empty middle filled with a diamond in the colours of the vanilla diamond.

    static int[][] powerCore(int[][] weight) {
        int[] from = ramp(weight);
        int[] concrete = {0x333838, 0x4D5353, 0x6C7272, 0x929797, 0xAEB2B2, 0xE7E9E9};
        if (from.length != concrete.length) throw new IllegalStateException("Power Weight has " + from.length + " tones");
        int[][] c = recolour(weight, from, concrete);
        for (int[] p : new int[][]{{7, 7}, {7, 8}, {8, 8}, {8, 9}}) {
            if (c[p[1]][p[0]] != T) throw new IllegalStateException("the ring is not empty at " + p[0] + "," + p[1]);
        }
        set(c, 0xA1FBE8, 7, 7);
        set(c, 0x4AEDD9, 7, 8, 8, 8);
        set(c, 0x1AAAA7, 8, 9);
        return c;
    }

    // 13. Transitional items of the held item lines (0.5.0): Cobblemon's Eject Button, a grey plate in a gold frame with
    // a red button. Tier 0 (unfinished held item): the button's two reds become the plate's own greys, an empty frame.
    // Tier 2 (unfinished battle item): the plate's six greys move to a darker steel ramp and the button turns to the gold
    // of the gilded enamel the battle lines pour on it.

    static final int[] BUTTON_RED = {0xB83C13, 0xFF5D2C};

    static int[][] unfinishedHeldItem(int[][] button) {
        return recolour(button, BUTTON_RED, new int[]{0x7B7784, 0x9094A4});
    }

    static int[][] unfinishedBattleItem(int[][] button) {
        int[] plate = {0x4A4850, 0x615E69, 0x67636F, 0x7B7784, 0x9094A4, 0xC3C6D6};
        int[] steel = {0x2B2930, 0x3A3740, 0x423E49, 0x4F4B58, 0x6B6E7C, 0x9497A6};
        int[][] c = recolour(button, plate, steel);
        return recolour(c, BUTTON_RED, new int[]{0xB08A1E, 0xFFE27A});
    }

    // 14. Transitional items of the mega lines (0.5.0 part 2): the battle item's steel plate with a lighter violet tint, and a
    // button of keystone gold (stones) or Energiser cyan (accessories).

    static int[][] unfinishedMega(int[][] button, int[] buttonColours) {
        int[] plate = {0x4A4850, 0x615E69, 0x67636F, 0x7B7784, 0x9094A4, 0xC3C6D6};
        int[] violet = {0x2E2A44, 0x3D3858, 0x453F63, 0x58507A, 0x7A72A0, 0xA9A3CF};
        int[][] c = recolour(button, plate, violet);
        return recolour(c, BUTTON_RED, buttonColours);
    }

    // 15. 0.5.0. The unsoldered copper core: the CCBO copper mechanism with its lid lifted by one pixel (the open seam),
    // the shaft showing through the seam and sticking out on top in the mechanism's own pale steel, and five specks of
    // patina from the weathered copper block in it (only the three colour values are taken from vanilla's
    // weathered_copper.png, no pixels). The energised mega core: our hand-drawn unfinished mega stone, its violet ramp
    // recoloured to the cyan of New Age's overcharged rim, and that rim around it (section 1a).

    static final int PATINA_DARK = 0x497164, PATINA_MID = 0x64A077, PATINA_LIGHT = 0x7AB799;

    static int[][] unsolderedCore(int[][] mech) {
        int[][] c = new int[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (y <= 7) {
                    if (y >= 1) c[y - 1][x] = mech[y][x];
                } else {
                    c[y][x] = mech[y][x];
                }
            }
        }
        int steel = 0xE9E6E9;
        set(c, steel, 7, 7, 8, 7, 7, 1, 8, 1);
        int[][] specks = {{6, 2, PATINA_LIGHT}, {11, 5, PATINA_MID}, {4, 9, PATINA_MID}, {9, 10, PATINA_DARK}, {11, 8, PATINA_LIGHT}};
        for (int[] p : specks) {
            if (c[p[1]][p[0]] == T) throw new IllegalStateException("patina speck off the core at " + p[0] + "," + p[1]);
            set(c, p[2], p[0], p[1]);
        }
        return c;
    }


    // Helpers

    static int[][] ccbo(String name) throws IOException {
        return load(CCBO.resolve(name + ".png"));
    }

    static int[][] ext(String name) throws IOException {
        return load(EXT.resolve(name + ".png"));
    }

    static int[][] load(Path p) throws IOException {
        BufferedImage img = ImageIO.read(p.toFile());
        if (img == null || img.getWidth() != 16 || img.getHeight() != 16) throw new IOException("not a 16×16 PNG: " + p);
        int[][] c = new int[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int argb = img.getRGB(x, y);
                c[y][x] = (argb >>> 24) == 0 ? T : argb;
            }
        }
        return c;
    }

    static int[][] copy(int[][] s) {
        int[][] c = new int[16][];
        for (int y = 0; y < 16; y++) c[y] = s[y].clone();
        return c;
    }

    /** The opaque colours of a sprite, darkest first (RGB without alpha). */
    static int[] ramp(int[][] s) {
        TreeSet<Integer> set = new TreeSet<>((a, b) -> luminance(a) != luminance(b)
                ? Integer.compare(luminance(a), luminance(b)) : Integer.compare(a, b));
        for (int[] row : s) for (int v : row) if (v != T) set.add(v & 0xFFFFFF);
        return set.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Replaces colour from[i] by to[i] (from and to darkest first; to may be longer or shorter: mapped by rank). */
    static int[][] recolour(int[][] s, int[] from, int[] to) {
        int[][] c = copy(s);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (c[y][x] == T) continue;
                int rgb = c[y][x] & 0xFFFFFF;
                for (int i = 0; i < from.length; i++) {
                    if (from[i] == rgb) {
                        int j = from.length == 1 ? 0 : Math.round(i * (to.length - 1f) / (from.length - 1));
                        c[y][x] = 0xFF000000 | to[j];
                        break;
                    }
                }
            }
        }
        return c;
    }

    static boolean isGrey(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 12;
    }

    static int luminance(int c) {
        return (int) Math.round(0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255));
    }

    static void set(int[][] c, int rgb, int... xy) {
        for (int i = 0; i < xy.length; i += 2) c[xy[i + 1]][xy[i]] = 0xFF000000 | rgb;
    }

    static void clear(int[][] c, int... xy) {
        for (int i = 0; i < xy.length; i += 2) c[xy[i + 1]][xy[i]] = T;
    }

    static void write(List<String> written, String name, int[][] c) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) img.setRGB(x, y, c[y][x]);
        ImageIO.write(img, "png", out.resolve(name + ".png").toFile());
        written.add(name);
    }
}
