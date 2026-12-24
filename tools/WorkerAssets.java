import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Models and textures of the Poké Dynamo, Hearth, Spring, Freezer and Generator (1.1.0). The textures are drawn here from scratch;
 * the rest is only referenced from Create and Minecraft. JDK only, run from the project root:
 *
 *   java tools/WorkerAssets.java
 */
public class WorkerAssets {
    static final Path ASSETS = Path.of("src/main/resources/assets/factoriomon");

    static final int[] RED = {0xFF5E1420, 0xFF8E1F28, 0xFFC23232, 0xFFE4524A, 0xFFF58A76};
    static final int[] WHITE = {0xFF6F7488, 0xFFA3A8B8, 0xFFCFD3DC, 0xFFEDEFF3, 0xFFFFFFFF};
    static final int[] STEEL = {0xFF23252B, 0xFF3C3F48, 0xFF575B67, 0xFF7A7F8D, 0xFFA1A6B3};
    static final int[] ANDESITE = {0xFF55574F, 0xFF6E7168, 0xFF82857B, 0xFF979A8F, 0xFFAFB2A6};
    static final int[] COPPER = {0xFF5C2A20, 0xFF8A4230, 0xFFB86245, 0xFFDC8A62, 0xFFF6B58C};
    static final int[] BRICK = {0xFF5B2C25, 0xFF7C3E32, 0xFF97503F, 0xFFAF6550, 0xFFC67F66};
    static final int MORTAR = 0xFF8C8078, MORTAR_DARK = 0xFF6B615C, SOOT = 0xFF241E20;

    public static void main(String[] args) throws IOException {
        texture("poke_dynamo/front", dynamoFront());
        texture("poke_dynamo/rotor", rotor());
        texture("poke_treadmill/front", treadmillFront());
        texture("poke_treadmill/rail", treadmillRail());
        texture("poke_hearth/side", hearthSide());
        texture("poke_hearth/top", hearthTop());
        texture("poke_spring/side", frame(COPPER));
        texture("poke_spring/window", window(DROP, WATER));
        texture("poke_freezer/side", frame(FROST));
        texture("poke_freezer/window", window(FLAKE, SNOW));
        texture("poke_generator/side", frame(GOLD));
        texture("poke_generator/window", window(BOLT, SPARK));
        texture("poke_generator/coil", coil());
        texture("poke_generator/cap", generatorCap());
        dynamo();
        treadmill();
        hearth();
        tank("poke_spring", null);
        tank("poke_freezer", "minecraft:block/packed_ice");
        generator();
    }

    // ---- textures ----

    static void texture(String name, BufferedImage image) throws IOException {
        Path file = ASSETS.resolve("textures/block/" + name + ".png");
        Files.createDirectories(file.getParent());
        ImageIO.write(image, "png", file.toFile());
    }

    static BufferedImage image() {
        return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
    }

    /** A Poké Ball with its middle at (cx, cy); light from the upper left. */
    static void ball(BufferedImage im, double cx, double cy, double r, double band) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy, d = Math.hypot(dx, dy);
                if (d > r) {
                    continue;
                }
                int tone = Math.clamp(Math.round(2.4 - (dx + dy) / r * 1.5), 1, 4);
                im.setRGB(x, y, d > r - 1 ? STEEL[0] : Math.abs(dy) < band ? STEEL[0] : dy < 0 ? RED[tone] : WHITE[tone]);
            }
        }
    }

    static BufferedImage dynamoFront() {
        BufferedImage im = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int speck = Math.floorMod(x * 7 + y * 13 + x * y, 11);
                im.setRGB(x, y, ANDESITE[speck == 0 ? 1 : speck == 5 ? 3 : 2]);
            }
        }
        ball(im, 8, 8, 6.6, 1);
        for (int y = 5; y < 11; y++) {
            for (int x = 5; x < 11; x++) {
                boolean corner = (x == 5 || x == 10) && (y == 5 || y == 10);
                boolean hole = x > 5 && x < 10 && y > 5 && y < 10;
                im.setRGB(x, y, corner ? STEEL[0] : hole ? 0xFF15161A : STEEL[y == 5 || x == 5 ? 4 : 3]);
            }
        }
        return im;
    }

    /** Andesite with a closed Poké Ball: the front end of the treadmill. */
    static BufferedImage treadmillFront() {
        BufferedImage im = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int speck = Math.floorMod(x * 7 + y * 13 + x * y, 11);
                im.setRGB(x, y, ANDESITE[speck == 0 ? 1 : speck == 5 ? 3 : 2]);
            }
        }
        ball(im, 8, 8, 4.6, 0.8);
        im.setRGB(7, 7, WHITE[4]);
        im.setRGB(8, 7, WHITE[3]);
        im.setRGB(7, 8, WHITE[3]);
        im.setRGB(8, 8, WHITE[2]);
        return im;
    }

    /** The upper edge of the frame: steel with red and white marks. Drawn along V, two pixels wide, repeated over X. */
    static BufferedImage treadmillRail() {
        BufferedImage im = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int edge = x % 2;
                im.setRGB(x, y, y % 8 < 3 ? RED[3 - edge] : y % 8 == 3 || y % 8 == 7 ? STEEL[1] : WHITE[3 - edge]);
            }
        }
        return im;
    }

    /** Left half: copper windings. Right half: a red and white magnet, so that the turning is easy to see. */
    static BufferedImage rotor() {
        BufferedImage im = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int u = x % 8;
                boolean cap = y == 0 || y >= 11;
                int edge = u == 0 ? 1 : u >= 6 ? -1 : 0;
                int color;
                if (cap) {
                    color = STEEL[2 + edge];
                } else if (x < 8) {
                    color = COPPER[(y % 2 == 0 ? 3 : 1) + (y % 2 == 0 ? edge : 0)];
                } else {
                    color = (y < 6 ? RED : WHITE)[2 + edge];
                }
                im.setRGB(x, y, color);
            }
        }
        return im;
    }

    static void bricks(BufferedImage im) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int row = y / 4, col = Math.floorMod(x + (row % 2) * 4, 16);
                int inY = y % 4, inX = col % 8;
                int tone = 1 + Math.floorMod(row * 5 + (col / 8) * 3, 3);
                im.setRGB(x, y, inY == 3 ? MORTAR_DARK : inX == 7 ? MORTAR : BRICK[inY == 0 ? tone + 1 : inY == 2 && inX > 4 ? tone - 1 : tone]);
            }
        }
    }

    static BufferedImage hearthSide() {
        BufferedImage im = image();
        bricks(im);
        // The opening, 3..13 x 4..12, is cut out by the model; only its sooty rim is seen
        for (int x = 2; x < 14; x++) {
            im.setRGB(x, 3, mix(im.getRGB(x, 3), SOOT));
        }
        for (int y = 4; y < 12; y++) {
            im.setRGB(2, y, mix(im.getRGB(2, y), SOOT));
            im.setRGB(13, y, mix(im.getRGB(13, y), SOOT));
            for (int x = 3; x < 13; x++) {
                im.setRGB(x, y, SOOT);
            }
        }
        return im;
    }

    static int mix(int a, int b) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out = out << 8 | (((a >> shift & 255) + (b >> shift & 255)) / 2);
        }
        return out;
    }

    /** An iron grate in a brick rim, a Poké Ball rivet in the middle. */
    static BufferedImage hearthTop() {
        BufferedImage im = image();
        bricks(im);
        for (int y = 2; y < 14; y++) {
            for (int x = 2; x < 14; x++) {
                boolean rim = x == 2 || y == 2 || x == 13 || y == 13;
                boolean bar = (x - 2) % 3 == 0 || (y - 2) % 4 == 0;
                im.setRGB(x, y, rim ? STEEL[x == 2 || y == 2 ? 3 : 1] : bar ? STEEL[2] : SOOT);
            }
        }
        ball(im, 8, 8, 3.2, 0.6);
        im.setRGB(7, 7, WHITE[4]);
        im.setRGB(8, 7, WHITE[3]);
        im.setRGB(7, 8, WHITE[3]);
        im.setRGB(8, 8, WHITE[2]);
        return im;
    }

    static final int[] FROST = {0xFF2E3B52, 0xFF4B6080, 0xFF6F8CAD, 0xFF9DB9D2, 0xFFD2E5F2};
    static final int[] WATER = {0xFF1C3F8F, 0xFF2F66C8, 0xFF5B9BEC, 0xFFA9D3FF};
    static final int[] SNOW = {0xFF5F86B5, 0xFF9CC4E6, 0xFFD5EBFA, 0xFFFFFFFF};
    /** Emblems on the glass; 0 to 3 are tones. */
    static final String[] DROP = {
            "...00...",
            "...21...",
            "..0210..",
            "..3221..",
            ".032110.",
            ".032110.",
            ".021110.",
            "..0000.."};
    static final String[] FLAKE = {
            "...33...",
            ".2.32.2.",
            "..2312..",
            "33331111",
            "33322111",
            "..2312..",
            ".2.32.2.",
            "...21..."};

    static final int[] GOLD = {0xFF5F3F12, 0xFF946619, 0xFFC8942C, 0xFFE8BE55, 0xFFFBE59A};
    static final int[] SPARK = {0xFFC27A08, 0xFFF2B418, 0xFFFFDE4A, 0xFFFFF8C0};
    static final String[] BOLT = {
            "....332.",
            "...332..",
            "..332...",
            ".333222.",
            "...221..",
            "..221...",
            ".211....",
            ".10....."};

    /** Copper wire wound round a core; the ends are steel. */
    static BufferedImage coil() {
        BufferedImage im = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int light = x < 6 ? 1 : x > 10 ? -1 : 0;
                im.setRGB(x, y, y < 4 || y > 11 ? STEEL[2 + light] : COPPER[y % 2 == 0 ? 3 + light : 1]);
            }
        }
        return im;
    }

    /** The lid: steel in a golden rim, a Poké Ball in the middle. */
    static BufferedImage generatorCap() {
        BufferedImage im = frame(GOLD);
        for (int y = 3; y < 13; y++) {
            for (int x = 3; x < 13; x++) {
                im.setRGB(x, y, STEEL[x == 3 || y == 3 ? 1 : (x + y) % 5 == 0 ? 3 : 2]);
            }
        }
        ball(im, 8, 8, 4.2, 0.6);
        im.setRGB(7, 7, WHITE[4]);
        im.setRGB(8, 7, WHITE[3]);
        im.setRGB(7, 8, WHITE[3]);
        im.setRGB(8, 8, WHITE[2]);
        return im;
    }

    /** A riveted metal frame; the model cuts the window out of it. */
    static BufferedImage frame(int[] metal) {
        BufferedImage im = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int edge = Math.min(Math.min(x, y), Math.min(15 - x, 15 - y));
                boolean lit = x == edge || y == edge;
                int tone = edge == 0 ? (lit ? 3 : 1) : edge == 1 ? 2 : edge == 2 ? (lit ? 1 : 3) : 2;
                im.setRGB(x, y, metal[tone]);
            }
        }
        for (int[] rivet : new int[][]{{1, 1}, {14, 1}, {1, 14}, {14, 14}, {7, 1}, {8, 14}}) {
            im.setRGB(rivet[0], rivet[1], metal[4]);
        }
        for (int[] corner : new int[][]{{0, 0}, {15, 0}, {0, 15}, {15, 15}}) {
            im.setRGB(corner[0], corner[1], metal[0]);
        }
        return im;
    }

    /** Clear glass with two glints and the emblem in the middle. */
    static BufferedImage window(String[] emblem, int[] tones) {
        BufferedImage im = image();
        for (int[] glint : new int[][]{{3, 5}, {4, 4}, {5, 3}, {12, 11}, {11, 12}}) {
            im.setRGB(glint[0], glint[1], 0xFFE9F7FF);
        }
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                char c = emblem[y].charAt(x);
                if (c != '.') {
                    im.setRGB(x + 4, y + 4, tones[c - '0']);
                }
            }
        }
        return im;
    }

    // ---- models ----

    static final String[] SIDES = {"north", "south", "west", "east", "up", "down"};

    static final class Model {
        final Map<String, String> textures = new TreeMap<>();
        final List<String> elements = new ArrayList<>();
        String extra = "";
        /** Moves the boxes along Z; their UVs stay. */
        double shift;

        Model texture(String key, String value) {
            textures.put(key, value);
            return this;
        }

        /** A box; {@code tex} is one texture for all sides or six in the order of {@link #SIDES} (null: no face). UVs as the block's own. */
        Model box(double x0, double y0, double z0, double x1, double y1, double z1, String rotation, String... tex) {
            StringBuilder faces = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                String t = tex.length == 1 ? tex[0] : tex[i];
                if (t == null) {
                    continue;
                }
                double[] uv = switch (SIDES[i]) {
                    case "north" -> new double[]{16 - x1, 16 - y1, 16 - x0, 16 - y0};
                    case "south" -> new double[]{x0, 16 - y1, x1, 16 - y0};
                    case "west" -> new double[]{z0, 16 - y1, z1, 16 - y0};
                    case "east" -> new double[]{16 - z1, 16 - y1, 16 - z0, 16 - y0};
                    case "up" -> new double[]{x0, z0, x1, z1};
                    default -> new double[]{x0, 16 - z1, x1, 16 - z0};
                };
                boolean outer = switch (SIDES[i]) {
                    case "north" -> z0 == 0;
                    case "south" -> z1 == 16;
                    case "west" -> x0 == 0;
                    case "east" -> x1 == 16;
                    case "up" -> y1 == 16;
                    default -> y0 == 0;
                };
                face(faces, SIDES[i], uv, 0, t, outer && shift == 0 && rotation.isEmpty());
            }
            element(x0, y0, z0 + shift, x1, y1, z1 + shift, rotation, faces);
            return this;
        }

        static void face(StringBuilder faces, String side, double[] uv, int turn, String texture, boolean cull) {
            faces.append(faces.isEmpty() ? "" : ",\n      ").append("\"").append(side).append("\": {\"uv\": ").append(list(uv))
                    .append(turn == 0 ? "" : ", \"rotation\": " + turn).append(", \"texture\": \"#").append(texture).append("\"")
                    .append(cull ? ", \"cullface\": \"" + side + "\"" : "").append("}");
        }

        void element(double x0, double y0, double z0, double x1, double y1, double z1, String rotation, StringBuilder faces) {
            elements.add("    {\"from\": " + list(x0, y0, z0) + ", \"to\": " + list(x1, y1, z1) + rotation + ", \"faces\": {\n      " + faces + "}}");
        }

        void write(String name) throws IOException {
            StringBuilder out = new StringBuilder("{\n  \"credit\": \"Create: Cobbleworks (Zomotsu), generated by tools/WorkerAssets.java\",\n"
                    + "  \"parent\": \"block/block\",\n" + extra + "  \"textures\": {\n");
            out.append(String.join(",\n", textures.entrySet().stream().map(e -> "    \"" + e.getKey() + "\": \"" + e.getValue() + "\"").toList()));
            out.append("\n  },\n  \"elements\": [\n").append(String.join(",\n", elements)).append("\n  ]\n}\n");
            Path file = ASSETS.resolve("models/block/" + name + ".json");
            Files.createDirectories(file.getParent());
            Files.writeString(file, out);
        }
    }

    static String list(double... values) {
        List<String> parts = new ArrayList<>();
        for (double v : values) {
            parts.add(v == Math.rint(v) ? Integer.toString((int) v) : String.format(Locale.ROOT, "%s", v));
        }
        return "[" + String.join(", ", parts) + "]";
    }

    /** The body faces north: that is where the shaft comes out. The Pasture may touch any other side. */
    static Model dynamoBody() {
        Model m = new Model().texture("casing", "create:block/andesite_casing").texture("inner", "create:block/andesite_block")
                .texture("front", "factoriomon:block/poke_dynamo/front").texture("particle", "create:block/andesite_casing");
        m.box(0, 0, 0, 16, 3, 16, "", "casing", "casing", "casing", "casing", "inner", "casing");
        m.box(0, 13, 0, 16, 16, 16, "", "casing", "casing", "casing", "casing", "casing", "inner");
        m.box(0, 3, 0, 16, 13, 2, "", "front", "inner", "casing", "casing", null, null);
        m.box(0, 3, 14, 16, 13, 16, "", "inner", "casing", "casing", "casing", null, null);
        return m;
    }

    /** The part that turns, modelled like Create's half shaft: the axis is Z and it comes out in the south. */
    static void rotorParts(Model m, boolean flipped) {
        m.texture("rotor", "factoriomon:block/poke_dynamo/rotor").texture("cap", "create:block/industrial_iron_block")
                .texture("axis", "create:block/axis").texture("axis_top", "create:block/axis_top");
        for (int turned = 0; turned < 2; turned++) {
            double u = turned * 8 + 0.5;
            double[] along = {u, 0, u + 7, 11};
            StringBuilder faces = new StringBuilder();
            Model.face(faces, "up", along, 0, "rotor", false);
            Model.face(faces, "down", along, 0, "rotor", false);
            Model.face(faces, "east", along, 90, "rotor", false);
            Model.face(faces, "west", along, 90, "rotor", false);
            Model.face(faces, "north", new double[]{4, 4, 11, 11}, 0, "cap", false);
            Model.face(faces, "south", new double[]{4, 4, 11, 11}, 0, "cap", false);
            // A hair longer, so that the two end caps do not flicker
            double e = turned * 0.05;
            m.element(4.5, 4.5, 2.5 - e, 11.5, 11.5, 13.5 + e, turned == 0 ? ""
                    : ", \"rotation\": {\"origin\": [8, 8, 8], \"axis\": \"z\", \"angle\": 45}", faces);
        }
        StringBuilder shaft = new StringBuilder();
        // Its end stands a hair out of the front plate
        double from = flipped ? -0.02 : 13, to = flipped ? 3 : 16.02;
        Model.face(shaft, flipped ? "north" : "south", new double[]{6, 6, 10, 10}, 0, "axis_top", false);
        Model.face(shaft, "east", new double[]{6, 0, 10, 3}, 270, "axis", false);
        Model.face(shaft, "west", new double[]{6, 0, 10, 3}, 90, "axis", false);
        Model.face(shaft, "up", new double[]{6, 0, 10, 3}, 180, "axis", false);
        Model.face(shaft, "down", new double[]{6, 0, 10, 3}, 0, "axis", false);
        m.element(6, 6, from, 10, 10, to, "", shaft);
    }

    static void dynamo() throws IOException {
        dynamoBody().write("poke_dynamo/block");
        Model rotor = new Model().texture("particle", "create:block/axis");
        rotorParts(rotor, false);
        rotor.write("poke_dynamo/rotor");
        Model item = dynamoBody();
        rotorParts(item, true);
        item.write("poke_dynamo/item");
    }

    /** Runs north; the shaft goes across the rear half. {@code shift} moves a half along Z for the item. */
    static void treadmillHalf(Model m, boolean front, double shift) {
        m.texture("casing", "create:block/andesite_casing").texture("inner", "create:block/andesite_block").texture("rail", "factoriomon:block/poke_treadmill/rail")
                .texture("front", "factoriomon:block/poke_treadmill/front").texture("particle", "create:block/andesite_casing");
        m.shift = shift;
        m.box(0, 0, 0, 16, 3, 16, "", "casing", "casing", "casing", "casing", "inner", "casing");
        for (int x = 0; x <= 14; x += 14) {
            if (front) {
                m.box(x, 3, 2, x + 2, 13, 16, "", null, null, "casing", "casing", null, null);
            } else { // with a hole for the shaft
                m.box(x, 3, 0, x + 2, 6, 16, "", null, "casing", "casing", "casing", "inner", null);
                m.box(x, 10, 0, x + 2, 13, 16, "", null, "casing", "casing", "casing", null, "inner");
                m.box(x, 6, 0, x + 2, 10, 6, "", null, "inner", "casing", "casing", null, null);
                m.box(x, 6, 10, x + 2, 10, 16, "", "inner", "casing", "casing", "casing", null, null);
            }
            m.box(x, 13, front ? 2 : 0, x + 2, 14, 16, "", "rail", "rail", "rail", "rail", "rail", null);
        }
        if (front) {
            m.box(0, 3, 0, 16, 14, 2, "", "front", "inner", "casing", "casing", "casing", null);
        }
    }

    /** The belt over both halves, as seen from the rear one: its top at 13, open at the rear end. */
    static void treadmillBelt(Model m, double shift) {
        m.texture("belt", "create:block/belt");
        m.shift = shift;
        m.box(2, 5, 0, 14, 13, 15, "", null, "belt", null, null, "belt", "belt");
        m.shift = shift - 16;
        m.box(2, 5, 2, 14, 13, 16, "", null, null, null, null, "belt", "belt");
    }

    static void treadmill() throws IOException {
        for (boolean front : new boolean[]{false, true}) {
            Model half = new Model();
            treadmillHalf(half, front, 0);
            half.write("poke_treadmill/" + (front ? "front" : "rear"));
        }
        Model belt = new Model().texture("particle", "create:block/belt");
        treadmillBelt(belt, 0);
        belt.write("poke_treadmill/belt");
        Model item = new Model();
        treadmillHalf(item, false, 8);
        treadmillHalf(item, true, -8);
        treadmillBelt(item, 8);
        item.shift = 8;
        item.texture("axis", "create:block/axis").texture("axis_top", "create:block/axis_top");
        item.box(-0.02, 6, 6, 16.02, 10, 10, "", null, null, "axis_top", "axis_top", null, null);
        item.extra = """
                  "display": {
                    "gui": {"rotation": [30, 225, 0], "translation": [0, 1, 0], "scale": [0.42, 0.42, 0.42]},
                    "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
                    "fixed": {"rotation": [0, 90, 0], "scale": [0.4, 0.4, 0.4]},
                    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.28, 0.28, 0.28]},
                    "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3, 0.3, 0.3]},
                    "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.3, 0.3, 0.3]}
                  },
                """;
        item.write("poke_treadmill/item");
    }

    /** A framed glass tank; {@code lid} null leaves it open at the top. The water is drawn by WorkerTankRenderer. */
    static void tank(String id, String lid) throws IOException {
        Model m = tankFrame(id);
        if (lid != null) {
            m.texture("lid", lid);
            m.box(3, 14, 3, 13, 15, 13, "", null, null, null, null, "lid", "lid");
        }
        m.write(id + "/block");
    }

    /** The frame of the tanks with a coil inside and a solid lid. */
    static void generator() throws IOException {
        Model m = tankFrame("poke_generator").texture("coil", "factoriomon:block/poke_generator/coil").texture("cap", "factoriomon:block/poke_generator/cap");
        m.box(5, 3, 5, 11, 13, 11, "", "coil", "coil", "coil", "coil", null, null);
        m.box(3, 13, 3, 13, 16, 13, "", null, null, null, null, "cap", "side");
        m.write("poke_generator/block");
    }

    static Model tankFrame(String id) {
        Model m = new Model().texture("side", "factoriomon:block/" + id + "/side").texture("window", "factoriomon:block/" + id + "/window")
                .texture("bottom", "create:block/andesite_casing").texture("particle", "factoriomon:block/" + id + "/side");
        m.extra = "  \"render_type\": \"minecraft:cutout\",\n";
        m.box(0, 0, 0, 16, 3, 16, "", "side", "side", "side", "side", "side", "bottom");
        for (int x = 0; x <= 13; x += 13) {
            for (int z = 0; z <= 13; z += 13) {
                m.box(x, 3, z, x + 3, 13, z + 3, "", "side", "side", "side", "side", null, null);
            }
        }
        m.box(0, 13, 0, 16, 16, 3, "", "side", "side", "side", "side", "side", "side");
        m.box(0, 13, 13, 16, 16, 16, "", "side", "side", "side", "side", "side", "side");
        m.box(0, 13, 3, 3, 16, 13, "", null, null, "side", "side", "side", "side");
        m.box(13, 13, 3, 16, 16, 13, "", null, null, "side", "side", "side", "side");
        m.box(3, 3, 1, 13, 13, 1, "", "window", null, null, null, null, null);
        m.box(3, 3, 15, 13, 13, 15, "", null, "window", null, null, null, null);
        m.box(1, 3, 3, 1, 13, 13, "", null, null, "window", null, null, null);
        m.box(15, 3, 3, 15, 13, 13, "", null, null, null, "window", null, null);
        return m;
    }

    static void hearth() throws IOException {
        hearth("block", "minecraft:block/coal_block", null, "inert");
        hearth("embers", "minecraft:block/magma", null, "idle");
        hearth("lit", "minecraft:block/magma", "minecraft:block/campfire_fire", "active");
        hearth("seething", "minecraft:block/magma", "minecraft:block/soul_campfire_fire", "super_active");
    }

    /** Seen behind the bars also in the shade of the hearth. */
    static final String GLOW = ", \"neoforge_data\": {\"block_light\": 15, \"sky_light\": 15, \"ambient_occlusion\": false}";

    /** Twice: empty, and with the blaze of a Blaze Burner behind the bars. */
    static void hearth(String name, String bed, String fire, String blaze) throws IOException {
        hearthModel(name, bed, fire, null);
        hearthModel(name + "_burner", bed, fire, "create:block/blaze_" + blaze);
    }

    static void hearthModel(String name, String bed, String fire, String blaze) throws IOException {
        Model m = new Model().texture("side", "factoriomon:block/poke_hearth/side").texture("top", "factoriomon:block/poke_hearth/top")
                .texture("bed", bed).texture("iron", "create:block/industrial_iron_block").texture("particle", "minecraft:block/bricks")
                .texture("bottom", "create:block/andesite_casing");
        m.extra = "  \"render_type\": \"minecraft:cutout\",\n";
        m.box(0, 0, 0, 16, 4, 16, "", "side", "side", "side", "side", "side", "bottom");
        m.box(0, 12, 0, 16, 16, 16, "", "side", "side", "side", "side", "top", "side");
        for (int x = 0; x <= 13; x += 13) {
            for (int z = 0; z <= 13; z += 13) {
                m.box(x, 4, z, x + 3, 12, z + 3, "", "side", "side", "side", "side", null, null);
            }
        }
        m.box(3, 4, 3, 13, 5, 13, "", "bed", "bed", "bed", "bed", "bed", null);
        for (double at : new double[]{5, 7.5, 10}) {
            m.box(at, 4, 1, at + 1, 12, 2, "", "iron", "iron", "iron", "iron", null, null);
            m.box(at, 4, 14, at + 1, 12, 15, "", "iron", "iron", "iron", "iron", null, null);
            m.box(1, 4, at, 2, 12, at + 1, "", "iron", "iron", "iron", "iron", null, null);
            m.box(14, 4, at, 15, 12, at + 1, "", "iron", "iron", "iron", "iron", null, null);
        }
        if (fire != null) {
            m.texture("fire", fire);
            for (int angle : new int[]{45, -45}) {
                StringBuilder faces = new StringBuilder();
                Model.face(faces, "north", new double[]{0, 0, 16, 16}, 0, "fire", false);
                Model.face(faces, "south", new double[]{0, 0, 16, 16}, 0, "fire", false);
                m.element(2, 5, 8, 14, 12, 8, ", \"rotation\": {\"origin\": [8, 8, 8], \"axis\": \"y\", \"angle\": " + angle + "}, \"shade\": false" + (blaze == null ? "" : GLOW), faces);
            }
        }
        if (blaze != null) {
            // The head of Create's blaze, 7 of 8 pixels wide, its face to all four sides
            m.texture("blaze", blaze);
            StringBuilder faces = new StringBuilder();
            for (String side : new String[]{"north", "east", "south", "west"}) {
                Model.face(faces, side, new double[]{8, 0, 16, 8}, 0, "blaze", false);
            }
            Model.face(faces, "up", new double[]{0, 8, 8, 16}, 0, "blaze", false);
            m.element(4.5, 5, 4.5, 11.5, 12, 11.5, ", \"shade\": false" + (blaze.endsWith("inert") ? "" : GLOW), faces);
        }
        m.write("poke_hearth/" + name);
    }
}
