import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Writes the Ball Calibrator's block models and its own pixel-art textures. JDK only:
 * {@code java tools/CalibratorAssets.java} from the project root. Output:
 * <ul>
 * <li>{@code models/block/ball_calibrator/block.json} — frame (Blockbench-style elements; front = north);</li>
 * <li>{@code models/block/ball_calibrator/ring.json} — gimbal ring, spin axis Y (partial model);</li>
 * <li>{@code models/block/ball_calibrator/shaft.json} — shaft stub pointing south (partial model);</li>
 * <li>{@code models/block/ball_calibrator/item.json} — all of it for the inventory;</li>
 * <li>{@code textures/block/ball_calibrator/{ring,glass,front,plate}.png}.</li>
 * </ul>
 * Casings and the shaft use Create's textures ({@code create:block/brass_casing}, {@code andesite_casing},
 * {@code axis}, {@code axis_top}).
 */
public class CalibratorAssets {
    static final Path ASSETS = Path.of("src/main/resources/assets/factoriomon");

    public static void main(String[] args) throws IOException {
        textures();
        List<String> frame = frame();
        List<String> ring = ring();
        List<String> shaft = shaft();
        model("block", """
                "brass": "create:block/brass_casing",
                "andesite": "create:block/andesite_casing",
                "plate": "factoriomon:block/ball_calibrator/plate",
                "glass": "factoriomon:block/ball_calibrator/glass",
                "front": "factoriomon:block/ball_calibrator/front",
                "particle": "create:block/brass_casing\"""", frame, "cutout_mipped");
        model("ring", """
                "ring": "factoriomon:block/ball_calibrator/ring",
                "particle": "factoriomon:block/ball_calibrator/ring\"""", ring, null);
        model("shaft", """
                "axis": "create:block/axis",
                "axis_top": "create:block/axis_top",
                "particle": "create:block/axis\"""", shaft, null);
        List<String> all = new ArrayList<>(frame);
        all.addAll(ring);
        all.addAll(shaft);
        model("item", """
                "brass": "create:block/brass_casing",
                "andesite": "create:block/andesite_casing",
                "plate": "factoriomon:block/ball_calibrator/plate",
                "glass": "factoriomon:block/ball_calibrator/glass",
                "front": "factoriomon:block/ball_calibrator/front",
                "ring": "factoriomon:block/ball_calibrator/ring",
                "axis": "create:block/axis",
                "axis_top": "create:block/axis_top",
                "particle": "create:block/brass_casing\"""", all, "cutout_mipped");
        System.out.println("Calibrator models and textures written.");
    }

    // Models

    static List<String> frame() {
        List<String> e = new ArrayList<>();
        // Bottom plate (andesite) with a 4×4 hole for a shaft from below.
        ring(e, "Bottom", 0, 0, 0, 16, 2, 16, 6, 10, "andesite", 'y');
        // Top plate (brass) with an 8×8 opening for the input.
        ring(e, "Top", 0, 14, 0, 16, 16, 16, 4, 12, "brass", 'y');
        // Corner posts.
        for (int[] c : new int[][]{{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
            e.add(box("Post", c[0], 2, c[1], c[0] + 2, 14, c[1] + 2, "brass", null));
        }
        // Back wall (andesite) with a 4×4 hole for a shaft from behind.
        ring(e, "Back", 2, 2, 14, 14, 14, 16, 6, 10, "plate", 'z');
        // Front: gauge panel below, window above.
        e.add(box("Front panel", 2, 2, 0.5, 14, 6, 1.5, "front", new double[]{2, 10, 14, 14}));
        e.add(box("Front glass", 2, 6, 1, 14, 14, 1, "glass", null));
        // Side windows.
        e.add(box("West glass", 1, 2, 2, 1, 14, 14, "glass", null));
        e.add(box("East glass", 15, 2, 2, 15, 14, 14, "glass", null));
        return e;
    }

    static List<String> ring() {
        List<String> e = new ArrayList<>();
        // Outer ring in the XY plane (spins around Y), radius 4.5.
        e.add(box("Outer top", 3.5, 11, 7.25, 12.5, 12.5, 8.75, "ring", null));
        e.add(box("Outer bottom", 3.5, 3.5, 7.25, 12.5, 5, 8.75, "ring", null));
        e.add(box("Outer west", 3.5, 5, 7.25, 5, 11, 8.75, "ring", null));
        e.add(box("Outer east", 11, 5, 7.25, 12.5, 11, 8.75, "ring", null));
        // Inner ring in the YZ plane, radius 3.
        e.add(box("Inner top", 7.5, 9.5, 5, 8.5, 10.5, 11, "ring", null));
        e.add(box("Inner bottom", 7.5, 5.5, 5, 8.5, 6.5, 11, "ring", null));
        e.add(box("Inner north", 7.5, 6.5, 5, 8.5, 9.5, 6, "ring", null));
        e.add(box("Inner south", 7.5, 6.5, 10, 8.5, 9.5, 11, "ring", null));
        // Pivots to the frame.
        e.add(box("Pivot top", 7.25, 12.5, 7.25, 8.75, 14, 8.75, "ring", null));
        e.add(box("Pivot bottom", 7.25, 2, 7.25, 8.75, 3.5, 8.75, "ring", null));
        return e;
    }

    static List<String> shaft() {
        List<String> e = new ArrayList<>();
        e.add("""
                {"name": "Shaft", "from": [6, 6, 12], "to": [10, 10, 16], "faces": {
                  "north": {"uv": [6, 6, 10, 10], "rotation": 180, "texture": "#axis_top"},
                  "south": {"uv": [6, 6, 10, 10], "texture": "#axis_top"},
                  "east": {"uv": [6, 0, 10, 4], "rotation": 270, "texture": "#axis"},
                  "west": {"uv": [6, 0, 10, 4], "rotation": 90, "texture": "#axis"},
                  "up": {"uv": [6, 0, 10, 4], "rotation": 180, "texture": "#axis"},
                  "down": {"uv": [6, 0, 10, 4], "texture": "#axis"}}}""");
        return e;
    }

    /** A plate from (x1,y1,z1) to (x2,y2,z2) with a square hole [h1,h2] in the two other axes (normal = axis). */
    static void ring(List<String> e, String name, double x1, double y1, double z1, double x2, double y2, double z2,
                     double h1, double h2, String tex, char axis) {
        if (axis == 'y') {
            e.add(box(name + " north", x1, y1, z1, x2, y2, h1, tex, null));
            e.add(box(name + " south", x1, y1, h2, x2, y2, z2, tex, null));
            e.add(box(name + " west", x1, y1, h1, h1, y2, h2, tex, null));
            e.add(box(name + " east", h2, y1, h1, x2, y2, h2, tex, null));
        } else {
            e.add(box(name + " bottom", x1, y1, z1, x2, h1, z2, tex, null));
            e.add(box(name + " top", x1, h2, z1, x2, y2, z2, tex, null));
            e.add(box(name + " west", x1, h1, z1, h1, h2, z2, tex, null));
            e.add(box(name + " east", h2, h1, z1, x2, h2, z2, tex, null));
        }
    }

    /** Box with all six faces, UV taken from the face's position in the block (as Blockbench's auto UV). */
    static String box(String name, double x1, double y1, double z1, double x2, double y2, double z2, String tex, double[] northUv) {
        StringBuilder f = new StringBuilder();
        face(f, "north", northUv != null ? northUv : new double[]{16 - x2, 16 - y2, 16 - x1, 16 - y1}, tex);
        face(f, "south", new double[]{x1, 16 - y2, x2, 16 - y1}, tex);
        face(f, "west", new double[]{z1, 16 - y2, z2, 16 - y1}, tex);
        face(f, "east", new double[]{16 - z2, 16 - y2, 16 - z1, 16 - y1}, tex);
        face(f, "up", new double[]{x1, z1, x2, z2}, tex);
        face(f, "down", new double[]{x1, 16 - z2, x2, 16 - z1}, tex);
        f.setLength(f.length() - 2);
        return String.format(Locale.ROOT, "{\"name\": \"%s\", \"from\": [%s, %s, %s], \"to\": [%s, %s, %s], \"faces\": {%s}}",
                name, n(x1), n(y1), n(z1), n(x2), n(y2), n(z2), f);
    }

    static void face(StringBuilder f, String dir, double[] uv, String tex) {
        // Zero-area faces of thin glass panes are fine: Minecraft skips nothing, the face is just flat.
        f.append(String.format(Locale.ROOT, "\"%s\": {\"uv\": [%s, %s, %s, %s], \"texture\": \"#%s\"}, ",
                dir, n(uv[0]), n(uv[1]), n(uv[2]), n(uv[3]), tex));
    }

    static String n(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    static void model(String name, String textures, List<String> elements, String renderType) throws IOException {
        StringBuilder s = new StringBuilder();
        s.append("{\n  \"credit\": \"FactorioMon (Zomotsu), generated by tools/CalibratorAssets.java\",\n");
        s.append("  \"parent\": \"block/block\",\n");
        if (renderType != null) {
            s.append("  \"render_type\": \"minecraft:").append(renderType).append("\",\n");
        }
        s.append("  \"textures\": {\n");
        for (String line : textures.strip().split("\n")) {
            s.append("    ").append(line.strip()).append("\n");
        }
        s.append("  },\n  \"elements\": [\n");
        for (int i = 0; i < elements.size(); i++) {
            String el = elements.get(i).replaceAll("\\s*\n\\s*", " ");
            s.append("    ").append(el).append(i + 1 < elements.size() ? ",\n" : "\n");
        }
        s.append("  ]\n}\n");
        Path file = ASSETS.resolve("models/block/ball_calibrator/" + name + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, s.toString(), StandardCharsets.UTF_8);
    }

    // Textures (16×16, ARGB)

    static final int BRASS_DARK = 0xFF5A3A17;
    static final int BRASS_SHADOW = 0xFF8A5E24;
    static final int BRASS = 0xFFB98A35;
    static final int BRASS_LIGHT = 0xFFE3B957;
    static final int BRASS_SHINE = 0xFFFFE08A;
    static final int AND_DARK = 0xFF4A4B47;
    static final int AND = 0xFF7D7E78;
    static final int AND_LIGHT = 0xFFA3A49D;

    static void textures() throws IOException {
        Path dir = ASSETS.resolve("textures/block/ball_calibrator");
        Files.createDirectories(dir);

        // Gimbal ring: brass band with a bright edge, a dark groove and rivets.
        BufferedImage ring = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = switch (y % 4) {
                    case 0 -> BRASS_LIGHT;
                    case 1 -> BRASS;
                    case 2 -> BRASS_SHADOW;
                    default -> BRASS_DARK;
                };
                if (y % 4 == 1 && x % 4 == 2) {
                    c = BRASS_SHINE; // rivet
                }
                ring.setRGB(x, y, c);
            }
        }
        write(ring, dir.resolve("ring.png"));

        // Window glass: transparent with two light streaks and a thin lower edge.
        BufferedImage glass = image();
        int streak = 0xFFCFE8F2;
        int streakDim = 0xFF9FC4D2;
        for (int i = 0; i < 5; i++) {
            glass.setRGB(3 + i, 9 - i, streak);
            glass.setRGB(4 + i, 9 - i, streakDim);
            glass.setRGB(9 + i / 2, 12 - i, streakDim);
        }
        write(glass, dir.resolve("glass.png"));

        // Back plate: andesite with a bevel and bolts in the corners.
        BufferedImage plate = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = AND;
                if (x == 0 || y == 0) {
                    c = AND_LIGHT;
                } else if (x == 15 || y == 15) {
                    c = AND_DARK;
                } else if ((x * 7 + y * 3) % 11 == 0) {
                    c = 0xFF747570; // speckle
                }
                plate.setRGB(x, y, c);
            }
        }
        for (int[] b : new int[][]{{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
            plate.setRGB(b[0], b[1], BRASS_LIGHT);
            plate.setRGB(b[0] + (b[0] < 8 ? 1 : -1), b[1] + (b[1] < 8 ? 1 : -1), BRASS_DARK);
        }
        write(plate, dir.resolve("plate.png"));

        // Front panel: andesite plate whose rows 10–13 carry an RPM gauge (grey, green window, bright exact zone, red).
        BufferedImage front = image();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                front.setRGB(x, y, y == 10 ? AND_LIGHT : y == 13 ? AND_DARK : AND);
            }
        }
        for (int x = 3; x <= 12; x++) {
            int c = x <= 5 ? 0xFF5E5E5E : x <= 9 ? 0xFF3FA34D : 0xFFC0392B;
            if (x == 7 || x == 8) {
                c = 0xFFA8F0B4;
            }
            front.setRGB(x, 11, c);
            front.setRGB(x, 12, darker(c));
        }
        front.setRGB(2, 11, BRASS_DARK);
        front.setRGB(2, 12, BRASS_DARK);
        front.setRGB(13, 11, BRASS_DARK);
        front.setRGB(13, 12, BRASS_DARK);
        front.setRGB(8, 10, 0xFFF4F4F4); // needle
        front.setRGB(8, 11, 0xFFF4F4F4);
        write(front, dir.resolve("front.png"));
    }

    static int darker(int argb) {
        int r = ((argb >> 16) & 0xFF) * 3 / 4;
        int g = ((argb >> 8) & 0xFF) * 3 / 4;
        int b = (argb & 0xFF) * 3 / 4;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static BufferedImage image() {
        return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
    }

    static void write(BufferedImage image, Path file) throws IOException {
        ImageIO.write(image, "png", file.toFile());
    }
}
