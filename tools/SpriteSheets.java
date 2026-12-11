import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Review sheets for the 17 original textures (no texture is written here). JDK only, from the project root:
 *
 *   java tools/SpriteSheets.java audit   [out png]                      — all 17 at x12 on the slot grey
 *   java tools/SpriteSheets.java preview <old dir> <new dir> <anchor,anchor> <name[=reference png],...> [out png]
 *
 * In preview, each row shows: before x12 | after x12 on #8B8B8B | after x12 on Create blue #2B5B84 | after x2 and x1,
 * then the reference sprite x12 when a name carries "=path" (a target shape to compare with, it is only displayed).
 * Names are paths relative to the textures root without ".png" (item/elite_alloy).
 */
public class SpriteSheets {
    static final Path TEX = Path.of("src/main/resources/assets/factoriomon/textures");
    static final String[] ALL17 = {
            "block/stamp_press_side", "item/elite_alloy", "item/precision_calibration_die",
            "item/stamped_copper_blank", "item/stamped_iron_blank", "item/stamped_brass_blank", "item/stamped_sturdy_blank",
            "item/energized_mega_core", "item/unfinished_mega_accessory", "item/unfinished_mega_stone",
            "block/stamp_press_die",
            "block/ball_calibrator/front", "block/ball_calibrator/glass", "block/ball_calibrator/plate", "block/ball_calibrator/ring",
            "block/fluid/tinted_flow", "block/fluid/tinted_still",
    };
    static final Color SLOT = new Color(0x8B8B8B), BLUE = new Color(0x2B5B84), BG = new Color(0x3A3A3A);

    public static void main(String[] a) throws IOException {
        if (a[0].equals("audit")) audit(Path.of(a.length > 1 ? a[1] : "_share/audit_all_17.png"));
        else preview(Path.of(a[1]), Path.of(a[2]), a[3].split(","), a[4].split(","),
                Path.of(a.length > 5 ? a[5] : "_share/sprites_preview.png"));
    }

    static BufferedImage load(Path p) throws IOException {
        BufferedImage im = ImageIO.read(p.toFile());
        // animated strips (fluids): first 16x16 frame
        return im.getHeight() > im.getWidth() ? im.getSubimage(0, 0, im.getWidth(), im.getWidth()) : im;
    }

    static void tile(Graphics2D g, BufferedImage im, int x, int y, int scale, Color bg) {
        int w = im.getWidth() * scale, h = im.getHeight() * scale;
        g.setColor(bg);
        g.fillRect(x, y, w, h);
        g.drawImage(im, x, y, w, h, null);
    }

    static void label(Graphics2D g, String s, int x, int y) {
        g.setColor(Color.WHITE);
        g.drawString(s, x, y);
    }

    static void audit(Path out) throws IOException {
        int cell = 16 * 12, pad = 24, cols = 6, rows = (ALL17.length + cols - 1) / cols;
        BufferedImage sheet = new BufferedImage(cols * (cell + pad) + pad, rows * (cell + pad + 20) + pad, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(BG);
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        for (int i = 0; i < ALL17.length; i++) {
            int x = pad + (i % cols) * (cell + pad), y = pad + (i / cols) * (cell + pad + 20);
            label(g, (i + 1) + ". " + ALL17[i].substring(ALL17[i].lastIndexOf('/') + 1), x, y + 12);
            tile(g, load(TEX.resolve(ALL17[i] + ".png")), x, y + 18, 12, SLOT);
        }
        write(sheet, out);
    }

    static void preview(Path oldDir, Path newDir, String[] anchors, String[] names, Path out) throws IOException {
        int big = 16 * 12, pad = 20, head = 22;
        int colW = big + pad;
        int w = pad + 5 * colW + 20;
        int h = pad + head + big + pad + names.length * (head + big + pad);
        BufferedImage sheet = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(BG);
        g.fillRect(0, 0, w, h);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        int y = pad;
        label(g, "Эталоны стиля (не менялись)", pad, y + 14);
        for (int i = 0; i < anchors.length; i++) {
            BufferedImage im = load(newDir.resolve(anchors[i] + ".png"));
            int x = pad + i * colW;
            tile(g, im, x, y + head, 12, SLOT);
            label(g, anchors[i].substring(anchors[i].lastIndexOf('/') + 1), x, y + head + big + 14);
        }
        y += head + big + pad;
        for (String entry : names) {
            String n = entry.contains("=") ? entry.substring(0, entry.indexOf('=')) : entry;
            Path ref = entry.contains("=") ? Path.of(entry.substring(entry.indexOf('=') + 1)) : null;
            String shortName = n.substring(n.lastIndexOf('/') + 1);
            label(g, shortName + ":   Было x12  |  Стало x12 (слот)  |  Стало x12 (Create)  |  Стало x2, x1  |  "
                    + (ref != null ? "Цель (Cobblemon): " + ref.getFileName() : ""), pad, y + 14);
            BufferedImage was = load(oldDir.resolve(n + ".png")), now = load(newDir.resolve(n + ".png"));
            tile(g, was, pad, y + head, 12, SLOT);
            tile(g, now, pad + colW, y + head, 12, SLOT);
            tile(g, now, pad + 2 * colW, y + head, 12, BLUE);
            // x2 inside an inventory-like slot, plus x1 beside it
            int sx = pad + 3 * colW;
            g.setColor(new Color(0x373737));
            g.fillRect(sx, y + head, 36, 36);
            tile(g, now, sx + 2, y + head + 2, 2, SLOT);
            g.setColor(new Color(0x373737));
            g.fillRect(sx + 44, y + head, 20, 20);
            tile(g, now, sx + 46, y + head + 2, 1, SLOT);
            if (ref != null) tile(g, load(ref), pad + 4 * colW - 100, y + head, 12, SLOT);
            y += head + big + pad;
        }
        write(sheet, out);
    }

    static void write(BufferedImage im, Path out) throws IOException {
        Files.createDirectories(out.toAbsolutePath().getParent());
        ImageIO.write(im, "png", out.toFile());
        System.out.println("wrote " + out);
    }
}
