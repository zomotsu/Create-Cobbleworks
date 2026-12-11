import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Cuts the blue circle of the logo out of its white square and writes a 512x512 RGBA PNG (transparent outside the
 * circle, soft edge of about one pixel). JDK only, run from the project root:
 *
 *   java tools/LogoPrep.java logo_raw.jpeg src/main/resources/logo.png _share/create-cobbleworks-logo-512.png
 */
public class LogoPrep {
    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        int w = src.getWidth(), h = src.getHeight();
        // the circle: bounding box of the clearly blue pixels (the white watermark and the white sticker outline are not blue)
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int p = src.getRGB(x, y), r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
            if (b > 110 && b - r > 60 && b - g > 15) {
                if (x < minX) minX = x; if (x > maxX) maxX = x; if (y < minY) minY = y; if (y > maxY) maxY = y;
            }
        }
        double cx = (minX + maxX) / 2.0, cy = (minY + maxY) / 2.0, rad = ((maxX - minX) + (maxY - minY)) / 4.0;
        System.out.printf("image %dx%d, circle centre (%.1f, %.1f), radius %.1f (x %d..%d, y %d..%d)%n", w, h, cx, cy, rad, minX, maxX, minY, maxY);
        // cut 3 px inside the measured edge so no white fringe of the jpeg edge is left, feather over 4 px
        double edge = rad - 3.0;
        BufferedImage cut = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double d = Math.hypot(x + 0.5 - cx, y + 0.5 - cy);
            double alpha = Math.max(0, Math.min(1, (edge - d) / 4.0 + 0.5));
            int al = (int) Math.round(alpha * 255);
            int p = src.getRGB(x, y);
            int r = (p >> 16 & 255) * al / 255, g = (p >> 8 & 255) * al / 255, b = (p & 255) * al / 255;
            cut.setRGB(x, y, al << 24 | r << 16 | g << 8 | b);
        }
        // crop to the circle with a small margin, square, then halve step by step down to 512
        int side = (int) Math.ceil(2 * rad + 8);
        BufferedImage cur = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g0 = cur.createGraphics();
        g0.drawImage(cut, (int) Math.round(side / 2.0 - cx), (int) Math.round(side / 2.0 - cy), null);
        g0.dispose();
        int size = side;
        while (size > 512) {
            int next = Math.max(512, size / 2);
            BufferedImage n = new BufferedImage(next, next, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g = n.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(cur, 0, 0, next, next, null);
            g.dispose();
            cur = n; size = next;
        }
        BufferedImage out = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(cur, 0, 0, null);
        g.dispose();
        for (int i = 1; i < a.length; i++) {
            Path p = Path.of(a[i]);
            if (p.getParent() != null) Files.createDirectories(p.getParent());
            ImageIO.write(out, "png", p.toFile());
            System.out.println("wrote " + p);
        }
        System.out.printf("corner alpha %d, centre alpha %d, edge-midpoint alpha %d%n", out.getRGB(2, 2) >>> 24, out.getRGB(256, 256) >>> 24, out.getRGB(256, 2) >>> 24);
    }
}
