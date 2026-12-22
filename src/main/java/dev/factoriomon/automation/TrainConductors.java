package dev.factoriomon.automation;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.worker.WorkerAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Pokémon as train conductors (1.1.0, PLAN_110 18). Create lets any mob on a seat in front of the Train Controls drive by a
 * schedule, and a wild Pokémon does: Cobblemon never despawns a passenger, and the train saves it with its carriage. A
 * Pokémon with an owner does not last: Create saves and reloads the passengers when it assembles or unloads a train, and
 * Cobblemon puts a Pokémon reloaded like that back into its ball. This class only tells the owner so, and gives the advancement.
 */
public final class TrainConductors {
    public static final String OWNED = FactorioMon.ID + ".hint.train_owned";

    private TrainConductors() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(TrainConductors::onMount);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, TrainConductors::onSchedule);
    }

    private static void onMount(EntityMountEvent event) {
        if (event.isMounting() && !event.getLevel().isClientSide && event.getEntityBeingMounted() instanceof CarriageContraptionEntity
                && event.getEntityMounting() instanceof PokemonEntity pokemon && pokemon.getOwnerUUID() != null
                && event.getLevel().getPlayerByUUID(pokemon.getOwnerUUID()) instanceof ServerPlayer owner) {
            owner.displayClientMessage(Component.translatable(OWNED, pokemon.getPokemon().getDisplayName(false)), true);
        }
    }

    /** After Create, which cancels the click when it takes the schedule. */
    private static void onSchedule(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.isCanceled() && event.getEntity() instanceof ServerPlayer player && drivesBySchedule(event.getTarget())) {
            WorkerAdvancements.award(player, WorkerAdvancements.CONDUCTOR);
        }
    }

    /** A Pokémon on a train that has a schedule and somebody to follow it. */
    public static boolean drivesBySchedule(Entity entity) {
        return entity instanceof PokemonEntity && entity.getVehicle() instanceof CarriageContraptionEntity carriage && carriage.getCarriage() != null
                && carriage.getCarriage().train.runtime.getSchedule() != null
                && carriage.checkConductors().either(Boolean::booleanValue);
    }
}
