package dev.factoriomon.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The decision of {@code automation.healingMachineRequiresWrench} and its two data files (final balance). */
class HealingMachineRulesTest {
    private static final String MACHINE = "cobblemon:healing_machine";

    @Test
    void onlyTheMachineItemOfTheMachineBlockIsErased() {
        assertTrue(HealingMachineRules.erasesDrop(true, MACHINE, MACHINE));
        assertFalse(HealingMachineRules.erasesDrop(false, MACHINE, MACHINE), "flag off: the ordinary drop");
        assertFalse(HealingMachineRules.erasesDrop(true, MACHINE, "minecraft:iron_ingot"), "a natural machine's iron stays");
        assertFalse(HealingMachineRules.erasesDrop(true, "cobblemon:pc", "cobblemon:pc"), "the PC is untouched");
        assertFalse(HealingMachineRules.erasesDrop(true, "minecraft:stone", MACHINE), "only that block's own roll");
    }

    @Test
    void dismantlingNeedsFlagShiftWrenchAndTheMachine() {
        assertTrue(HealingMachineRules.dismantles(true, true, true, MACHINE));
        assertFalse(HealingMachineRules.dismantles(false, true, true, MACHINE));
        assertFalse(HealingMachineRules.dismantles(true, false, true, MACHINE), "no Shift");
        assertFalse(HealingMachineRules.dismantles(true, true, false, MACHINE), "no wrench");
        assertFalse(HealingMachineRules.dismantles(true, true, true, "cobblemon:pc"), "the PC is untouched");
    }

    @Test
    void lootModifierFilesNameOurSerializerAndOnlyTheMachine() throws IOException {
        JsonObject list = read("/data/neoforge/loot_modifiers/global_loot_modifiers.json");
        assertEquals("factoriomon:healing_machine_requires_wrench", list.getAsJsonArray("entries").get(0).getAsString());
        assertEquals(1, list.getAsJsonArray("entries").size());
        JsonObject modifier = read("/data/factoriomon/loot_modifiers/healing_machine_requires_wrench.json");
        assertEquals("factoriomon:healing_machine_requires_wrench", modifier.get("type").getAsString());
        JsonObject condition = modifier.getAsJsonArray("conditions").get(0).getAsJsonObject();
        assertEquals("minecraft:block_state_property", condition.get("condition").getAsString());
        assertEquals(MACHINE, condition.get("block").getAsString());
        assertEquals(1, modifier.getAsJsonArray("conditions").size());
    }

    private static JsonObject read(String path) throws IOException {
        try (Reader in = new InputStreamReader(HealingMachineRulesTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }
}
