package dev.factoriomon.client;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.gui.PokemonGuiUtilsKt;
import com.cobblemon.mod.common.client.gui.ProfileTransformType;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.pokemon.RenderablePokemon;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Small portraits of species for the rows on the map, 18 by 17 pixels. */
final class RadarPortraits {
    private record Portrait(RenderablePokemon pokemon, FloatingState state) {}

    private final Map<ResourceLocation, Portrait> portraits = new HashMap<>();

    void draw(GuiGraphics g, ResourceLocation id, int x, int y) {
        var portrait = portraits.computeIfAbsent(id, key -> {
            var species = PokemonSpecies.getByIdentifier(key);
            return species == null ? null : new Portrait(new RenderablePokemon(species, Set.of(), ItemStack.EMPTY), new FloatingState());
        });
        if (portrait == null) return;
        g.flush();
        g.enableScissor(x, y, x + 18, y + 17);
        g.pose().pushPose();
        g.pose().translate(x + 9, y + 1, 0);
        g.pose().scale(2, 2, 1);
        PokemonGuiUtilsKt.drawProfilePokemon(portrait.pokemon, g.pose(),
                new Quaternionf().rotationXYZ((float) Math.toRadians(13), (float) Math.toRadians(35), 0), PoseType.PROFILE, portrait.state,
                0, 4.5f, ProfileTransformType.PROFILE, false, 1, 1, 1, 1, 0, 0, 15);
        g.pose().popPose();
        g.disableScissor();
    }
}
