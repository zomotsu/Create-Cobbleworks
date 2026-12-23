package dev.factoriomon.content.worker;

import dev.factoriomon.content.FmAdvancements;
import dev.factoriomon.content.worker.WorkerMath.Candidate;
import dev.factoriomon.content.worker.WorkerMath.Heat;
import dev.factoriomon.content.worker.WorkerMath.Job;
import dev.factoriomon.content.worker.WorkerMath.Settings;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Advancements of the Pokémon at work, {@code data/factoriomon/advancement/workers}. The game cannot see what they ask for,
 * so their only criterion, {@code done}, is granted from here to the player who placed the block.
 */
public final class WorkerAdvancements {
    public static final String FULL_CREW = "full_crew";
    public static final String TEAMWORK = "teamwork";
    public static final String FAVOURITE = "favourite";
    public static final String HOT_SHIFT = "hot_shift";
    public static final String FIRST_ICE = "first_ice";
    public static final String LIVE_WIRE = "live_wire";
    public static final String CONDUCTOR = "conductor";
    public static final String FULL_STEAM = "full_steam";

    private WorkerAdvancements() {
    }

    static void check(ServerPlayer player, Job job, List<Candidate> crew, int power, Settings settings) {
        if (job == Job.RUNNING) {
            return; // one runner is no crew
        }
        if (WorkerMath.isFull(crew, settings)) {
            award(player, FULL_CREW);
        }
        if (WorkerMath.teamwork(crew, settings)) {
            award(player, TEAMWORK);
        }
        if (job == Job.HEATING && WorkerMath.heat(power, settings) == Heat.SUPERHEATED) {
            award(player, HOT_SHIFT);
        }
    }

    public static void award(ServerPlayer player, String name) {
        FmAdvancements.award(player, "workers/" + name);
    }
}
