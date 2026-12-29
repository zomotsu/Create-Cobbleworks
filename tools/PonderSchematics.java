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
        Schematic treadmill = pasture();
        treadmill.put(2, 1, 2, "factoriomon:poke_treadmill", "facing", "west", "front", "false");
        treadmill.put(1, 1, 2, "factoriomon:poke_treadmill", "facing", "west", "front", "true");
        treadmill.put(2, 1, 1, "create:shaft", "axis", "z", "waterlogged", "false");
        treadmill.put(2, 1, 0, "create:encased_fan", "facing", "north");
        treadmill.write("poke_treadmill");
        Schematic hearth = pasture();
        hearth.put(2, 1, 2, "factoriomon:poke_hearth", "blaze", "none");
        hearth.put(2, 2, 2, "create:basin", "facing", "down");
        hearth.write("poke_hearth");
        // 1.3.0, only shown with Create: New Age: two heat pipes over the hearth, a Stirling Engine on the second, a fan at its shaft
        Schematic pipes = pasture();
        pipes.put(2, 1, 2, "factoriomon:poke_hearth", "blaze", "none");
        pipes.put(2, 2, 2, "create_new_age:heat_pipe", "north", "false", "south", "false", "east", "false", "west", "true", "up", "false", "down", "false");
        pipes.put(1, 2, 2, "create_new_age:heat_pipe", "north", "false", "south", "false", "east", "true", "west", "false", "up", "true", "down", "false");
        pipes.put(1, 3, 2, "create_new_age:stirling_engine", "axis", "x");
        pipes.put(0, 3, 2, "create:encased_fan", "facing", "west");
        pipes.write("poke_hearth_pipes");
        Schematic water = pasture();
        water.put(2, 1, 2, "factoriomon:poke_spring");
        water.put(2, 2, 2, "create:fluid_tank", "bottom", "true", "shape", "window", "top", "true");
        water.put(4, 1, 2, "factoriomon:poke_freezer");
        water.write("poke_water");
        Schematic generator = pasture();
        generator.put(2, 1, 2, "factoriomon:poke_generator");
        generator.put(1, 1, 2, "cobblemon:restoration_tank", "facing", "south", "on", "false", "part", "bottom", "triggered", "false");
        generator.put(1, 2, 2, "cobblemon:restoration_tank", "facing", "south", "on", "false", "part", "top", "triggered", "false");
        generator.put(0, 1, 2, "cobblemon:fossil_analyzer", "facing", "south", "on", "false");
        generator.put(0, 2, 2, "cobblemon:monitor", "facing", "south", "screen", "off");
        generator.write("poke_generator");
        // 1.4.0: the Pokémon Radar on a Depot, beside a generator and under an Energiser of Create: New Age
        Schematic radar = pasture();
        radar.put(2, 1, 2, "factoriomon:poke_generator");
        radar.put(1, 1, 2, "create:depot", "waterlogged", "false");
        radar.write("pokemon_radar");
        Schematic energiser = new Schematic(5, 4, 5);
        plate(energiser);
        energiser.put(2, 1, 2, "create:depot", "waterlogged", "false");
        energiser.put(2, 3, 2, "create_new_age:basic_energiser", "facing", "north");
        energiser.put(2, 3, 3, "create:shaft", "axis", "z", "waterlogged", "false");
        energiser.put(2, 3, 4, "create:cogwheel", "axis", "z", "waterlogged", "false");
        energiser.put(2, 2, 4, "create:cogwheel", "axis", "z", "waterlogged", "false");
        energiser.put(2, 1, 4, "create:cogwheel", "axis", "z", "waterlogged", "false");
        energiser.put(3, 1, 2, "create:andesite_casing");
        energiser.put(3, 2, 2, "create:andesite_casing");
        energiser.put(3, 3, 2, "factoriomon:poke_generator");
        energiser.write("radar_energiser");

        // 1.1.0, ProductionScenes: two rows of stations, seven blocks apart from left to right as the viewer sees them
        Schematic line = new Schematic(7, 5, 7);
        plate(line, 7);
        line.put(5, 1, 5, "create:basin", "facing", "down");
        line.put(5, 3, 5, "create:mechanical_mixer");
        line.put(3, 1, 5, "create:mechanical_saw", "axis_along_first", "false", "facing", "up", "flipped", "false");
        line.put(1, 1, 5, "create:depot");
        line.put(1, 3, 5, "create:spout");
        line.put(5, 1, 1, "minecraft:campfire", "facing", "north", "lit", "true", "signal_fire", "false", "waterlogged", "false");
        line.put(3, 1, 1, "create:basin", "facing", "down");
        line.put(3, 3, 1, "create:mechanical_press", "facing", "north");
        line.put(1, 1, 1, "factoriomon:ball_calibrator", "bottom_shaft", "false", "facing", "north");
        line.write("ball_line");

        // CobblemonScenes: crops in front, the harvesters behind them move towards the viewer
        Schematic harvest = new Schematic(5, 4, 5);
        plate(harvest);
        for (int z = 0; z <= 2; z++) {
            harvest.put(1, 0, z, "minecraft:farmland", "moisture", "7");
            harvest.put(1, 1, z, "cobblemon:hearty_grains", "age", z == 0 ? "3" : "6", "half", "lower");
            if (z > 0) {
                harvest.put(1, 2, z, "cobblemon:hearty_grains", "age", "6", "half", "upper");
            }
            harvest.put(4, 1, z, "cobblemon:apricorn_log", "axis", "y");
            harvest.put(4, 2, z, "cobblemon:apricorn_leaves", "distance", "1", "persistent", "true", "waterlogged", "false");
            harvest.put(3, 2, z, "cobblemon:red_apricorn", "age", z == 0 ? "1" : "3", "facing", "east");
        }
        harvest.put(0, 1, 0, "minecraft:magma_block");
        harvest.put(0, 2, 0, "cobblemon:tumblestone_cluster", "facing", "up", "waterlogged", "false");
        harvest.put(1, 2, 3, "create:mechanical_harvester", "facing", "north");
        harvest.put(3, 2, 3, "create:mechanical_harvester", "facing", "north");
        for (int x = 1; x <= 3; x++) {
            harvest.put(x, 2, 4, "create:andesite_casing");
        }
        harvest.put(2, 3, 4, "cobblemon:gilded_chest", "facing", "north");
        harvest.write("cobblemon_harvest");

        Schematic logistics = new Schematic(5, 4, 5);
        plate(logistics);
        logistics.put(2, 1, 2, "create:mechanical_arm", "ceiling", "false");
        logistics.nbt(2, 1, 2, Map.of("id", "create:mechanical_arm", "Phase", "SEARCH_INPUTS", "InteractionPoints", List.of(
                point("gilded_chest", 2, 1, 0, "TAKE"), point("campfire_pot", -2, 0, 0, "DEPOSIT"), point("fossil_analyzer", 0, 0, -2, "DEPOSIT"))));
        logistics.put(2, 1, 3, "create:cogwheel", "axis", "y", "waterlogged", "false");
        logistics.put(2, 1, 4, "create:cogwheel", "axis", "y", "waterlogged", "false");
        logistics.put(2, 2, 4, "create:creative_motor", "facing", "down");
        logistics.put(4, 1, 2, "create:chute", "facing", "down", "shape", "normal", "waterlogged", "false");
        logistics.put(4, 2, 2, "cobblemon:gilded_chest", "facing", "north");
        logistics.put(4, 3, 2, "create:andesite_funnel", "extracting", "false", "facing", "up", "powered", "false");
        logistics.put(0, 1, 2, "cobblemon:campfire", "facing", "north");
        logistics.put(2, 1, 0, "cobblemon:fossil_analyzer", "facing", "south", "on", "false");
        logistics.write("cobblemon_logistics");

        Schematic tm = new Schematic(5, 4, 5);
        plate(tm);
        tm.put(1, 1, 2, "cobblemon:tm_machine", "active", "false", "dispensed", "false", "empty", "true", "facing", "north", "open", "false", "waterlogged", "false");
        tm.put(1, 1, 3, "minecraft:lever", "face", "floor", "facing", "north", "powered", "false");
        tm.put(1, 1, 1, "create:andesite_funnel", "extracting", "true", "facing", "north", "powered", "false");
        tm.put(0, 1, 2, "create:display_link", "facing", "west", "powered", "false");
        tm.put(3, 1, 2, "create:mechanical_arm", "ceiling", "false");
        tm.nbt(3, 1, 2, Map.of("id", "create:mechanical_arm", "Phase", "SEARCH_INPUTS", "InteractionPoints", List.of(
                Map.of("Type", "create:depot", "Pos", Map.of("X", 0, "Y", 0, "Z", -2), "Mode", "TAKE"), point("tm_machine", -2, 0, 0, "DEPOSIT"))));
        tm.put(3, 1, 3, "create:cogwheel", "axis", "y", "waterlogged", "false");
        tm.put(3, 1, 4, "create:cogwheel", "axis", "y", "waterlogged", "false");
        tm.put(3, 2, 4, "create:creative_motor", "facing", "down");
        tm.put(3, 1, 0, "create:depot");
        tm.write("tm_machine");

        Schematic machines = new Schematic(5, 4, 5);
        plate(machines);
        machines.put(3, 1, 2, "cobblemon:restoration_tank", "facing", "south", "on", "false", "part", "bottom", "triggered", "false");
        machines.put(3, 2, 2, "cobblemon:restoration_tank", "facing", "south", "on", "false", "part", "top", "triggered", "false");
        machines.put(2, 1, 2, "cobblemon:fossil_analyzer", "facing", "south", "on", "false");
        machines.put(2, 2, 2, "cobblemon:monitor", "facing", "south", "screen", "off");
        machines.put(4, 1, 2, "create:fluid_pipe", "north", "false", "south", "true", "east", "false", "west", "true",
                "up", "false", "down", "false", "waterlogged", "false");
        machines.put(4, 1, 3, "create:mechanical_pump", "facing", "north", "waterlogged", "false");
        machines.put(4, 1, 4, "create:basin", "facing", "down");
        machines.put(0, 1, 2, "cobblemon:healing_machine", "charge", "0", "facing", "north", "natural", "false");
        machines.put(0, 1, 3, "create:display_link", "facing", "south", "powered", "false");
        machines.write("cobblemon_machines");

        // WorkerScenes: the Pasture between a hearth under a boiler and a spring whose water a pump lifts into it
        Schematic farm = new Schematic(6, 7, 6);
        plate(farm, 6);
        farm.put(4, 1, 2, "cobblemon:pasture", "facing", "north", "part", "bottom", "on", "true", "waterlogged", "false");
        farm.put(4, 2, 2, "cobblemon:pasture", "facing", "north", "part", "top", "on", "true", "waterlogged", "false");
        farm.put(3, 1, 2, "factoriomon:poke_hearth", "blaze", "none");
        farm.put(5, 1, 2, "factoriomon:poke_spring");
        for (int y = 2; y <= 5; y++) {
            farm.put(3, y, 2, "create:fluid_tank", "bottom", String.valueOf(y == 2), "shape", "window", "top", String.valueOf(y == 5));
        }
        farm.put(5, 2, 2, "create:mechanical_pump", "facing", "up", "waterlogged", "false");
        farm.put(5, 2, 3, "create:cogwheel", "axis", "y", "waterlogged", "false");
        farm.put(5, 1, 3, "create:creative_motor", "facing", "up");
        farm.put(5, 3, 2, "create:fluid_pipe", "north", "false", "south", "false", "east", "false", "west", "true",
                "up", "false", "down", "true", "waterlogged", "false");
        farm.put(4, 3, 2, "create:fluid_pipe", "north", "false", "south", "false", "east", "true", "west", "true",
                "up", "false", "down", "false", "waterlogged", "false");
        farm.put(2, 4, 2, "create:steam_engine", "face", "wall", "facing", "west", "waterlogged", "false");
        farm.put(0, 4, 2, "create:powered_shaft", "axis", "z", "waterlogged", "false");
        farm.put(0, 4, 3, "create:shaft", "axis", "z", "waterlogged", "false");
        farm.put(3, 1, 1, "create:andesite_funnel", "extracting", "false", "facing", "north", "powered", "false");
        farm.put(5, 1, 1, "create:andesite_funnel", "extracting", "false", "facing", "north", "powered", "false");
        farm.write("poke_farm");
        conductor();
    }

    /** A train of one bogey that a Pokémon drives: track along x, the train at x 1 to 3. */
    private static void conductor() throws IOException {
        Schematic train = new Schematic(7, 5, 7);
        plate(train, 7);
        for (int x = 0; x < 7; x++) {
            train.put(x, 1, 3, "create:track", "shape", "xo", "turn", "false", "waterlogged", "false");
        }
        train.put(2, 2, 3, "create:small_bogey", "axis", "x", "waterlogged", "false");
        for (int x = 1; x <= 3; x++) {
            train.put(x, 3, 3, "create:railway_casing");
        }
        train.put(2, 4, 3, "create:red_seat", "waterlogged", "false");
        train.put(3, 4, 3, "create:controls", "facing", "west", "open", "true", "virtual", "false", "waterlogged", "false");
        train.write("train_conductor");
    }

    private static Map<String, Object> point(String type, int x, int y, int z, String mode) {
        return Map.of("Type", "factoriomon:" + type, "Pos", Map.of("X", x, "Y", y, "Z", z), "Mode", mode);
    }

    private static void plate(Schematic s) {
        plate(s, 5);
    }

    private static void plate(Schematic s, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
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
        final Map<String, Map<String, Object>> nbt = new LinkedHashMap<>();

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

        /** Block entity data, for the few that a scene cannot set up on its own. */
        void nbt(int x, int y, int z, Map<String, Object> tag) {
            nbt.put(x + "," + y + "," + z, tag);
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
                    Map<String, Object> tag = nbt.get(b.x + "," + b.y + "," + b.z);
                    if (tag != null) {
                        out.writeByte(10);
                        out.writeUTF("nbt");
                        payload(out, tag);
                    }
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

        private static int type(Object value) {
            return value instanceof Integer ? 3 : value instanceof String ? 8 : value instanceof List ? 9 : 10;
        }

        private static void payload(DataOutputStream out, Object value) throws IOException {
            switch (value) {
                case Integer i -> out.writeInt(i);
                case String s -> out.writeUTF(s);
                case List<?> list -> {
                    out.writeByte(type(list.getFirst()));
                    out.writeInt(list.size());
                    for (Object o : list) {
                        payload(out, o);
                    }
                }
                case Map<?, ?> map -> {
                    for (Object key : map.keySet().stream().sorted().toList()) { // always the same file
                        out.writeByte(type(map.get(key)));
                        out.writeUTF((String) key);
                        payload(out, map.get(key));
                    }
                    out.writeByte(0);
                }
                default -> throw new IllegalArgumentException(String.valueOf(value));
            }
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
