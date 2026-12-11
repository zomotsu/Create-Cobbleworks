import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The still and flowing texture of all 15 FactorioMon fluids (stage 5.1). Every fluid tints them with its own colour
 * ({@code FmFluids.Type}). Until 5.1 the fluids tinted Minecraft's water: that texture is only about 69 % bright and
 * 70 % opaque, so a red sap looked muddy pink on JEI's grey slot. These are near white (221–255) and fully opaque, so
 * the tint shows almost as it is. Drawn here, JDK only, run from the project root:
 *
 *   java tools/FluidTextures.java
 *
 * Output: {@code textures/block/fluid/tinted_{still,flow}.png} with {@code .mcmeta} (the {@code block} folder is in the
 * block atlas). Still: 16×16, 16 frames; flowing: 32×32, 16 frames, the pattern moves down one cycle per loop.
 */
public class FluidTextures {
    static final Path OUT = Path.of("src/main/resources/assets/factoriomon/textures/block/fluid");
    static final int FRAMES = 16;
    /** Five tones, as in Create's own fluids: brightest for crests, darkest for troughs. */
    static final int[] TONES = {221, 230, 238, 246, 255};

    public static void main(String[] args) throws IOException {
        Files.createDirectories(OUT);
        write("tinted_still", 16, (x, y, t) -> {
            double a = 2 * Math.PI * t / FRAMES;
            return Math.sin(2 * Math.PI * x / 16 + a) * 0.5 + Math.sin(2 * Math.PI * (x + y) / 16 - a) * 0.35
                    + Math.cos(2 * Math.PI * y / 8 + a) * 0.15 + hash(x, y) * 0.25;
        });
        write("tinted_flow", 32, (x, y, t) -> {
            double v = y - t * 32.0 / FRAMES;     // moves down by the texture height once per loop
            return Math.sin(2 * Math.PI * v / 16 + Math.sin(2 * Math.PI * x / 32) * 1.2) * 0.6
                    + Math.sin(2 * Math.PI * x / 8) * 0.25 + hash(x, Math.floorMod((int) Math.floor(v), 32)) * 0.25;
        });
        System.out.println("Written " + OUT.resolve("tinted_still.png") + " and tinted_flow.png");
    }

    interface Wave {
        double at(int x, int y, int frame);
    }

    static void write(String name, int size, Wave wave) throws IOException {
        BufferedImage img = new BufferedImage(size, size * FRAMES, BufferedImage.TYPE_INT_ARGB);
        for (int t = 0; t < FRAMES; t++) {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    double w = Math.max(-1, Math.min(1, wave.at(x, y, t) / 1.25));
                    int tone = TONES[(int) Math.min(TONES.length - 1, Math.floor((w + 1) / 2 * TONES.length))];
                    img.setRGB(x, t * size + y, 0xFF000000 | tone << 16 | tone << 8 | tone);
                }
            }
        }
        ImageIO.write(img, "png", OUT.resolve(name + ".png").toFile());
        Files.writeString(OUT.resolve(name + ".png.mcmeta"), "{\n  \"animation\": {\n    \"frametime\": 2,\n    \"interpolate\": true\n  }\n}\n");
    }

    /** A fixed pixel jitter in -1..1, the same in every frame. */
    static double hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 32767.5 - 1;
    }
}
