package dev.factoriomon.data.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Writes {@link FmRecipeMatrix} to {@code data/<namespace>/recipe/}. Cobblemon's ball recipes are read from the
 * Cobblemon jar of the data run, so the copies follow the installed Cobblemon version.
 */
public final class FmRecipeProvider implements DataProvider {
    private final PackOutput.PathProvider recipes;

    public FmRecipeProvider(PackOutput output) {
        this.recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        FmRecipeMatrix matrix = FmRecipeMatrix.build(FmRecipeProvider::readModResource);
        if (matrix.cobblemonCopies().isEmpty()) {
            throw new IllegalStateException("No Cobblemon ball recipes found: is Cobblemon loaded in the data run?");
        }
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            Path path = recipes.json(ResourceLocation.fromNamespaceAndPath(e.namespace(), e.path()));
            writes.add(DataProvider.saveStable(cache, e.file(), path));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    /** {@code data/<mod>/...} from that mod's file. */
    public static Optional<JsonObject> readModResource(String path) {
        String[] parts = path.split("/");
        if (parts.length < 3 || !parts[0].equals("data")) {
            return Optional.empty();
        }
        var file = ModList.get().getModFileById(parts[1]);
        if (file == null) {
            return Optional.empty();
        }
        Path found = file.getFile().findResource(parts);
        if (!Files.exists(found)) {
            return Optional.empty();
        }
        try (Reader reader = Files.newBufferedReader(found, StandardCharsets.UTF_8)) {
            return Optional.of(JsonParser.parseReader(reader).getAsJsonObject());
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read " + path, ex);
        }
    }

    @Override
    public String getName() {
        return "FactorioMon recipes";
    }
}
