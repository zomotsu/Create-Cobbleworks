package dev.factoriomon.data.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * One step of a sequenced assembly (DESIGN.md 7: Д Deployer, Дз Spout, П Press, Пл Saw, Э Energiser).
 * {@code ref} is an item or {@code #tag} for the Deployer, a fluid or {@code #fluid_tag} for the Spout
 * ({@code potion:<id>} is Create's potion fluid).
 */
public record Step(Kind kind, String ref, int amount) {
    public enum Kind {
        DEPLOY("create:deploying"),
        SPOUT("create:filling"),
        PRESS("create:pressing"),
        SAW("create:cutting"),
        ENERGISE("create_new_age:energising");

        public final String type;

        Kind(String type) {
            this.type = type;
        }
    }

    /** Ticks of a Saw step (Create's default for cutting recipes without a time is too fast to see). */
    public static final int SAW_TIME = 50;

    public static Step deploy(String ref) {
        return new Step(Kind.DEPLOY, ref, 0);
    }

    public static Step spout(String fluidRef, int amount) {
        return new Step(Kind.SPOUT, fluidRef, amount);
    }

    public static Step press() {
        return new Step(Kind.PRESS, null, 0);
    }

    public static Step saw() {
        return new Step(Kind.SAW, null, 0);
    }

    public static Step energise(int fe) {
        return new Step(Kind.ENERGISE, null, fe);
    }

    /**
     * What tells two first steps on the same start item apart for Create: the Deployer and the Spout pass the held
     * item and the fluid to the lookup (DeployerBlockEntity, FillingBySpout), the Press, the Saw and the Energiser
     * take the first sequenced assembly whose start and step type match (SequencedAssemblyRecipe.getRecipe without
     * a filter). Two first steps collide when their keys are equal.
     */
    public String collisionKey() {
        return switch (kind) {
            case DEPLOY, SPOUT -> kind.type + " " + ref;
            default -> kind.type;
        };
    }

    /** The step as an entry of the {@code sequence} array; {@code transitional} is the item being assembled. */
    public JsonObject json(String transitional) {
        JsonArray ingredients = J.array(J.item(transitional));
        switch (kind) {
            case DEPLOY -> ingredients.add(J.ingredient(ref));
            case SPOUT -> ingredients.add(ref.startsWith("potion:") ? J.potion(ref.substring(7), amount) : J.fluid(ref, amount));
            default -> {
            }
        }
        JsonObject o = new JsonObject();
        o.addProperty("type", kind.type);
        if (kind == Kind.ENERGISE) {
            o.addProperty("energy_needed", amount);
        }
        o.add("ingredients", ingredients);
        if (kind == Kind.SAW) {
            o.addProperty("processing_time", SAW_TIME);
        }
        o.add("results", J.array(J.result(transitional)));
        return o;
    }

    @Override
    public String toString() {
        return switch (kind) {
            case DEPLOY -> "Д " + ref;
            case SPOUT -> "Дз " + ref + " " + amount;
            case PRESS -> "П";
            case SAW -> "Пл";
            case ENERGISE -> "Э " + amount;
        };
    }
}
