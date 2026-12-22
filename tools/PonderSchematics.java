import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

/**
 * Writes the Ponder schematics (structure-template NBT, gzip) without a game client: three of the Calibrator and,
 * since 0.6.0, one of the Stamp Press.
 * Run from the project root: {@code java tools/PonderSchematics.java}.
 *
 * <p>Layout shared by all scenes (see {@code CalibratorScenes}): 5×5 checkerboard base at y 0, Calibrator at
 * (2,1,2) facing north (shaft at the back), shaft (2,1,3), creative motor (2,1,4). Block entities are left out:
 * Ponder's SchematicLevel creates them on demand from the block state.
 */
public class PonderSchematics {
    private static final int DATA_VERSION = 3955; // 1.21.1
    private static final Path OUT = Path.of("src/main/resources/assets/factoriomon/ponder");

    public static void main(String[] args) throws IOException {
        Files.createDirectories(OUT);

        Schematic basics = base();
        basics.put(2, 2, 2, "create:andesite_funnel", "extracting", "false", "facing", "up", "powered", "false");
        basics.put(1, 1, 2, "create:andesite_funnel", "extracting", "true", "facing", "west", "powered", "false");
        basics.write("calibrator_basics");

        Schematic levers = base();
        for (int x = 3; x <= 4; x++) {
            levers.put(x, 1, 2, "create:fluid_pipe", "north", "false", "south", "false", "east", "true", "west", "true",
                    "up", "false", "down", "false", "waterlogged", "false");
        }
        levers.write("calibrator_levers");

        Schematic scrap = base();
        scrap.put(1, 1, 2, "create:brass_funnel", "extracting", "true", "facing", "west", "powered", "false");
        scrap.put(3, 1, 2, "create:andesite_funnel", "extracting", "true", "facing", "east", "powered", "false");
        scrap.write("calibrator_scrap_loop");

        // 0.6.0, StampPressScenes: Depot at (2,1,2), a plain Mechanical Press two blocks above it facing north (the scene
        // swaps it for the Stamp Press), shaft (2,3,3) and creative motor (2,3,4) on an andesite casing pillar.
        Schematic stamp = new Schematic(5, 4, 5);
        plate(stamp);
        stamp.put(2, 1, 2, "create:depot");
        stamp.put(2, 3, 2, "create:mechanical_press", "facing", "north");
        stamp.put(2, 3, 3, "create:shaft", "axis", "z", "waterlogged", "false");
        stamp.put(2, 3, 4, "create:creative_motor", "facing", "north");
        stamp.put(2, 1, 4, "create:andesite_casing");
        stamp.put(2, 2, 4, "create:andesite_casing");
        stamp.write("stamp_press");

        // 0.7.1, VatScenes: a casing pedestal (the scene swaps it for a Blaze Burner) at (2,1,2), the Apothecary Vat on it,
        // a shaft above it (axis y) with a creative motor on top facing down, and a fluid pipe line on the east side.
        Schematic vat = new Schematic(5, 5, 5);
        plate(vat);
        vat.put(2, 1, 2, "create:andesite_casing");
        vat.put(2, 2, 2, "factoriomon:apothecary_vat");
        vat.put(2, 3, 2, "create:shaft", "axis", "y", "waterlogged", "false");
        vat.put(2, 4, 2, "create:creative_motor", "facing", "down");
        for (int x = 3; x <= 4; x++) {
            vat.put(x, 2, 2, "create:fluid_pipe", "north", "false", "south", "false", "east", x == 4 ? "false" : "true",
                    "west", "true", "up", "false", "down", "false", "waterlogged", "false");
        }
        vat.write("apothecary_vat");

        // 1.1.0, WorkerScenes: a Pasture at (3,1,2) facing the viewer; beside it the dynamo with a shaft and a fan, or
        // the hearth with a Basin on it.
        Schematic dynamo = pasture();
        dynamo.put(2, 1, 2, "factoriomon:poke_dynamo", "facing", "west");
        dynamo.put(1, 1, 2, "create:shaft", "axis", "x", "waterlogged", "false");
        dynamo.put(0, 1, 2, "create:encased_fan", "facing", "west");
        dynamo.write("poke_dynamo");
        Schematic hearth = pasture();
        hearth.put(2, 1, 2, "factoriomon:poke_hearth", "blaze", "none");
        hearth.put(2, 2, 2, "create:basin", "facing", "down");
        hearth.write("poke_hearth");
        Schematic water = pasture();
        water.put(2, 1, 2, "factoriomon:poke_spring");
        water.put(2, 2, 2, "create:fluid_tank", "bottom", "true", "shape", "window", "top", "true");
        water.put(4, 1, 2, "factoriomon:poke_freezer");
        water.write("poke_water");
    }

    private static void plate(Schematic s) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                s.put(x, 0, z, (x + z) % 2 == 0 ? "minecraft:white_concrete" : "minecraft:snow_block");
            }
        }
    }

    private static Schematic pasture() {
        Schematic s = new Schematic(5, 4, 5);
        plate(s);
        s.put(3, 1, 2, "cobblemon:pasture", "facing", "north", "part", "bottom", "on", "true", "waterlogged", "false");
        s.put(3, 2, 2, "cobblemon:pasture", "facing", "north", "part", "top", "on", "true", "waterlogged", "false");
        return s;
    }

    private static Schematic base() {
        Schematic s = new Schematic(5, 3, 5);
        plate(s);
        s.put(2, 1, 2, "factoriomon:ball_calibrator", "bottom_shaft", "false", "facing", "north");
        s.put(2, 1, 3, "create:shaft", "axis", "z", "waterlogged", "false");
        s.put(2, 1, 4, "create:creative_motor", "facing", "north");
        return s;
    }

    private record State(String name, Map<String, String> props) {
    }

    private record Block(int x, int y, int z, int state) {
    }

    private static final class Schematic {
        final int sx, sy, sz;
        final List<State> palette = new ArrayList<>();
        final Map<String, Block> blocks = new LinkedHashMap<>();

        Schematic(int sx, int sy, int sz) {
            this.sx = sx;
            this.sy = sy;
            this.sz = sz;
        }

        void put(int x, int y, int z, String name, String... props) {
            Map<String, String> map = new LinkedHashMap<>();
            for (int i = 0; i < props.length; i += 2) {
                map.put(props[i], props[i + 1]);
            }
            State state = new State(name, map);
            int index = palette.indexOf(state);
            if (index < 0) {
                palette.add(state);
                index = palette.size() - 1;
            }
            blocks.put(x + "," + y + "," + z, new Block(x, y, z, index));
        }

        void write(String name) throws IOException {
            Path file = OUT.resolve(name + ".nbt");
            try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(file.toFile())))) {
                out.writeByte(10);
                out.writeUTF("");

                intList(out, "size", sx, sy, sz);

                listHeader(out, "entities", 0, 0);

                listHeader(out, "blocks", 10, blocks.size());
                for (Block b : blocks.values()) {
                    intList(out, "pos", b.x, b.y, b.z);
                    out.writeByte(3);
                    out.writeUTF("state");
                    out.writeInt(b.state);
                    out.writeByte(0);
                }

                listHeader(out, "palette", 10, palette.size());
                for (State s : palette) {
                    out.writeByte(8);
                    out.writeUTF("Name");
                    out.writeUTF(s.name);
                    if (!s.props.isEmpty()) {
                        out.writeByte(10);
                        out.writeUTF("Properties");
                        for (Map.Entry<String, String> e : s.props.entrySet()) {
                            out.writeByte(8);
                            out.writeUTF(e.getKey());
                            out.writeUTF(e.getValue());
                        }
                        out.writeByte(0);
                    }
                    out.writeByte(0);
                }

                out.writeByte(3);
                out.writeUTF("DataVersion");
                out.writeInt(DATA_VERSION);
                out.writeByte(0);
            }
            System.out.println("wrote " + file + " (" + blocks.size() + " blocks, " + palette.size() + " states)");
        }

        private static void listHeader(DataOutputStream out, String name, int type, int size) throws IOException {
            out.writeByte(9);
            out.writeUTF(name);
            out.writeByte(type);
            out.writeInt(size);
        }

        private static void intList(DataOutputStream out, String name, int... values) throws IOException {
            listHeader(out, name, 3, values.length);
            for (int v : values) {
                out.writeInt(v);
            }
        }
    }
}
