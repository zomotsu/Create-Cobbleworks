import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Copies item textures from Create Cobblemon Balls Overhaul (xKcinnay, MIT) into FactorioMon, unchanged. Run from
 * the project root:
 *
 *   java tools/ImportTextures.java _ref/ccbo/src/main/resources/assets/createmonballsoverhaul/textures/item \
 *        src/main/resources/assets/factoriomon/textures/item
 *
 * Prints the file list that CREDITS.md quotes. Since stage 4 the textures that were derived from CCBO here
 * (stamped blanks, wet lid, casings, crumb; since 2026-12-03 also the brass ball base and mechanism) and the
 * borrowed die texture are FactorioMon's own, drawn by
 * {@code tools/ItemTextures.java}; this tool no longer writes them. Since 0.3.0 that also holds for the eight
 * uncalibrated balls whose tier changed ({@link #RETIERED}): ItemTextures redraws their base in the new tier.
 */
public class ImportTextures {
    private static final String[] TIERS = {"copper", "iron", "brass", "sturdy"};
    private static final String[] MODERN_TIERS = {"copper", "iron", "sturdy"};
    private static final String[] COLORS = {"red", "blue", "yellow", "green", "pink", "white", "black"};
    private static final String[] SPECIAL_LIDS = {"dive", "net", "lure", "dusk", "moon", "dream", "heavy", "luxury",
            "ancient_heavy", "ancient_leaden", "ancient_gigaton", "master", "beast", "ancient_origin"};
    private static final String[] BALLS = {"poke", "premier", "citrine", "verdant", "azure", "roseate", "slate", "heal",
            "cherish", "safari", "great", "fast", "sport", "park", "level", "friend", "nest", "ultra", "quick", "timer",
            "repeat", "love", "dive", "net", "lure", "moon", "dusk", "heavy", "luxury", "master", "beast", "dream",
            "ancient_poke", "ancient_azure", "ancient_citrine", "ancient_roseate", "ancient_slate", "ancient_verdant",
            "ancient_ivory", "ancient_great", "ancient_ultra", "ancient_heavy", "ancient_leaden", "ancient_gigaton",
            "ancient_feather", "ancient_wing", "ancient_jet", "ancient_origin"};

    /** Drawn by ItemTextures (base in the 0.3.0 tier), not copied. */
    private static final java.util.Set<String> RETIERED = java.util.Set.of("great", "park", "heal", "love", "luxury",
            "ultra", "dive", "net");

    record Entry(String dest, String source) {
    }

    public static void main(String[] args) throws IOException {
        Path src = Path.of(args[0]);
        Path dst = Path.of(args[1]);
        Files.createDirectories(dst);

        List<Entry> entries = new ArrayList<>();
        entries.add(new Entry("ball_stamp", "apricorn_punch.png"));
        // brass base and mechanism: since 2026-12-03 drawn by ItemTextures (overcharged rim), not copied
        for (String t : MODERN_TIERS) entries.add(new Entry(t + "_ball_base", "poke_ball_bases/" + t + "_ball_base.png"));
        for (String t : MODERN_TIERS) entries.add(new Entry(t + "_ball_mechanism", "poke_ball_bases/" + t + "_ball_mechanism.png"));
        for (String t : TIERS) entries.add(new Entry(t + "_ancient_ball_mechanism", "poke_ball_bases/" + t + "_ancient_ball_mechanism.png"));
        entries.add(new Entry("unfinished_mechanism", "poke_ball_bases/unfinished_copper_ball_mechanism.png"));
        entries.add(new Entry("unfinished_ancient_mechanism", "poke_ball_bases/unfinished_copper_ancient_ball_mechanism.png"));
        entries.add(new Entry("blank_ball_lid", "poke_ball_lids/blank_ball_lid.png"));
        entries.add(new Entry("apricorn_ball_lid", "poke_ball_lids/apricorn_ball_lid.png"));
        for (String c : COLORS) entries.add(new Entry(c + "_ball_lid", "poke_ball_lids/" + c + "_ball_lid.png"));
        for (String c : COLORS) entries.add(new Entry("coated_" + c + "_ball_lid", "poke_ball_lids/coated_" + c + "_ball_lid.png"));
        for (String s : SPECIAL_LIDS) entries.add(new Entry(s + "_ball_lid", "poke_ball_lids/" + s + "_ball_lid.png"));
        for (String b : BALLS) if (!RETIERED.contains(b)) entries.add(new Entry("unfinished_" + b + "_ball", "unfinished_balls/unfinished_" + b + "_ball.png"));
        entries.add(new Entry("tumblestone_dust", "tumblestone/tumblestone_dust.png"));
        entries.add(new Entry("sky_tumblestone_dust", "tumblestone/sky_tumblestone_dust.png"));

        for (Entry e : entries) {
            Files.copy(src.resolve(e.source), dst.resolve(e.dest + ".png"), StandardCopyOption.REPLACE_EXISTING);
            System.out.println("- " + e.dest + ".png <- " + e.source);
        }
        System.out.println("Copied unchanged: " + entries.size());
    }
}
