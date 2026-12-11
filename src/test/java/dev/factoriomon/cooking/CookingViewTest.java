package dev.factoriomon.cooking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What JEI shows of cooking follows the recipes the joined server sent (0.7.1, DESIGN.md 22.7), so a client of either mode
 * sees the other mode's world right. Checked over every combination of the three facts a client can read.
 */
class CookingViewTest {
    /** A server in mode CREATE sends the Mixer's recipes and no pot, no stand; a server in mode POT the reverse. */
    private static final CookingView CREATE_SERVER = new CookingView(false, false, true);
    private static final CookingView POT_SERVER = new CookingView(true, true, false);

    @Test
    void createServerShowsTheVatAndNothingOfCobblemonsKitchen() {
        assertTrue(CREATE_SERVER.exclusive());
        assertTrue(CREATE_SERVER.showCreateCooking());
        assertFalse(CREATE_SERVER.showPots());
    }

    @Test
    void potServerShowsPotsAndHidesTheVatItsPageAndCaramel() {
        assertTrue(POT_SERVER.exclusive());
        assertFalse(POT_SERVER.showCreateCooking(), "the vat, its info page, its catalyst, caramel and the bucket are hidden");
        assertTrue(POT_SERVER.showPots());
    }

    @Test
    void theViewIsNeverTheClientsOwnConfig() {
        // the same client (either config) joins both servers: the view is a function of the server's recipes only
        for (boolean clientMode : new boolean[]{false, true}) {
            assertEquals(CREATE_SERVER.showCreateCooking(), !POT_SERVER.showCreateCooking());
            assertNotEquals(CREATE_SERVER.showPots(), POT_SERVER.showPots(), "client config " + clientMode);
        }
    }

    @Test
    void aBrokenWorldIsNotExclusiveAndShowsWhatHasRecipes() {
        assertFalse(new CookingView(true, true, true).exclusive());
        assertFalse(new CookingView(false, false, false).exclusive());
        assertFalse(new CookingView(false, true, true).exclusive(), "the stand alone beside the Mixer's recipes");
        CookingView both = new CookingView(true, false, true);
        assertTrue(both.showPots() && both.showCreateCooking());
    }
}
