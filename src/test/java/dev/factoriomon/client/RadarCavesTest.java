package dev.factoriomon.client;

import dev.factoriomon.client.RadarCaves.Block;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class RadarCavesTest {
    private static class World implements RadarCaves.World {
        int sky;
        public int sky(int x, int y, int z) { return sky; }
        public int top(int x, int z) { return 200; }
        public Block block(int x, int y, int z) { return Block.AIR; }
    }

    @Test
    void noSkyLightEvenWithVeryHighCeiling() {
        var caves = new RadarCaves();
        caves.update(new World() {
            public Block block(int x, int y, int z) {
                if (y == 200) return Block.SOLID;
                return Block.AIR;
            }
        }, 0, -30, 0);
        assertTrue(caves.indoors());
    }

    @Test
    void leavesAndSingleBranchAreNotARoof() {
        var caves = new RadarCaves();
        var world = new World() {
            public Block block(int x, int y, int z) {
                if (y == 4 && x == 0 && z == 0) return Block.SOLID;
                return y >= 4 ? Block.LEAVES : Block.AIR;
            }
        };
        world.sky = 8;
        caves.update(world, 0, 0, 0);
        assertFalse(caves.indoors());
        world.sky = 0;
        caves.update(world, 0, 0, 0);
        assertTrue(caves.indoors());
    }

    @Test
    void glassRoofWithSteppedSlabsAdmitsLight() {
        var caves = new RadarCaves();
        var world = new World() {
            public Block block(int x, int y, int z) {
                if (x == 0 && z == 0 && y == 4) return Block.GLASS;
                return Math.abs(x) + Math.abs(z) == 1 && y == 6 ? Block.SLAB : Block.AIR;
            }
        };
        world.sky = 15;
        caves.update(world, 0, 0, 0);
        assertTrue(caves.indoors());
    }

    private static class Tunnel extends World {
        Block gate;
        int reads;
        Tunnel(Block gate) { this.gate = gate; }

        public Block block(int x, int y, int z) {
            reads++;
            if (y != 0 || z != 0) return Block.SOLID;
            return x == 1 ? gate : Block.AIR;
        }
    }

    @ParameterizedTest
    @EnumSource(value = Block.class, names = {"DOOR", "TRAPDOOR", "GATE", "WATER"})
    void closedPassagesAndWaterConnect(Block gate) {
        var caves = new RadarCaves();
        caves.update(new Tunnel(gate), 0, 0, 0);
        assertTrue(caves.connected(2, 0, 0));
    }

    @ParameterizedTest
    @EnumSource(value = Block.class, names = {"GLASS", "BARS", "SOLID", "MISSING"})
    void wallsAndUnloadedCellsDoNotConnect(Block wall) {
        var caves = new RadarCaves();
        caves.update(new Tunnel(wall), 0, 0, 0);
        assertFalse(caves.connected(2, 0, 0));
    }

    @Test
    void sealedNeighborAndDiagonalDoNotLeakInEitherMode() {
        var world = new World() {
            public Block block(int x, int y, int z) {
                return x == 0 && z == 0 || x == 1 && z == 1 ? Block.AIR : Block.SOLID;
            }
        };
        for (boolean manual : new boolean[]{false, true}) {
            var caves = new RadarCaves();
            caves.update(world, 0, -30, 0, manual);
            assertTrue(caves.connected(0, -18, 0));
            assertFalse(caves.connected(1, -30, 1));
            assertFalse(caves.connected(1, -24, 1));
            assertFalse(caves.connected(0, -17, 0));
        }
    }

    @Test
    void manualModeOnSurfaceStillSeedsAtPlayer() {
        var world = new World() {
            public int top(int x, int z) { return x == 1 ? 12 : -1; }
            public Block block(int x, int y, int z) {
                if (y < 0) return Block.SOLID;
                return x == 1 ? Block.GLASS : Block.AIR;
            }
        };
        world.sky = 15;
        var caves = new RadarCaves();
        caves.update(world, 0, 0, 0, true);
        assertFalse(caves.indoors());
        assertTrue(caves.connected(-1, 0, 0));
        assertFalse(caves.connected(2, 0, 0));
        caves.update(world, -1, 0, 0, true);
        assertTrue(caves.connected(-9, 0, 0));
        assertFalse(caves.connected(2, 0, 0));
        caves.update(world, 0, 0, 0, true);
        assertFalse(caves.connected(-9, 0, 0));
    }

    @Test
    void climbOverStairButNotThroughIt() {
        var caves = new RadarCaves();
        caves.update(new World() {
            public Block block(int x, int y, int z) {
                if (z != 0 || y < 0 || y > 1) return Block.SOLID;
                return x == 1 && y == 0 ? Block.STEP : Block.AIR;
            }
        }, 0, 0, 0);
        assertFalse(caves.connected(1, 0, 0));
        assertTrue(caves.connected(2, 0, 0));
    }

    @Test
    void eightStepsFromExitAndNoNinthStep() {
        var world = new Tunnel(Block.AIR) {
            public int top(int x, int z) { return x < 3 ? 5 : -1; }
        };
        var caves = new RadarCaves();
        caves.update(world, 0, 0, 0);
        assertTrue(caves.connected(10, 0, 0));
        assertFalse(caves.connected(11, 0, 0));
        caves.update(world, 4, 0, 0, true);
        assertTrue(caves.connected(12, 0, 0));
        assertFalse(caves.connected(13, 0, 0));
        caves.update(world, 2, 0, 0, true);
        assertFalse(caves.connected(11, 0, 0));
    }

    @Test
    void aLaterShorterRouteFromAnotherExitCanExtendTheReach() {
        var world = new World() {
            public int top(int x, int z) { return z == 0 && x > 0 ? -1 : 5; }
            public Block block(int x, int y, int z) {
                if (y != 0) return Block.SOLID;
                if (z == 0 || z == 4 && x >= 0 && x <= 6 || (x == 0 || x == 6) && z > 0 && z <= 4) return Block.AIR;
                return Block.SOLID;
            }
        };
        var caves = new RadarCaves();
        caves.update(world, 0, 0, 0);
        assertTrue(caves.connected(13, 0, 0));
        assertFalse(caves.connected(14, 0, 0));
    }

    @Test
    void fullNearCylinderWithinTenTicksAndSharedBudget() {
        var world = new World() {
            int calls;
            public int sky(int x, int y, int z) { calls++; return 7; }
            public int top(int x, int z) { calls++; return 200; }
            public Block block(int x, int y, int z) {
                calls++;
                return y == 200 ? Block.SOLID : Block.AIR;
            }
        };
        var caves = new RadarCaves();
        for (int tick = 0; tick < 60; tick++) {
            world.calls = 0;
            caves.update(world, -17, -30, 31);
            assertEquals(world.calls, caves.checks());
            assertTrue(world.calls <= 2048);
            if (tick == 9) {
                for (int x = -12; x <= 12; x++) {
                    for (int z = -12; z <= 12; z++) {
                        if (x * x + z * z > 144) continue;
                        for (int y = -12; y <= 12; y++) assertTrue(caves.connected(-17 + x, -30 + y, 31 + z));
                    }
                }
            }
        }
        assertTrue(caves.connected(15, -18, 31));
        assertFalse(caves.connected(15, -30, 32));
        assertEquals(1, world.calls, "Idle survey should only read sky light");
    }

    @Test
    void stepRetainsOverlapAndOnlySamplesNewRim() {
        var world = new Tunnel(Block.AIR);
        var caves = new RadarCaves();
        caves.update(world, 0, 0, 0);
        assertTrue(caves.connected(32, 0, 0));
        world.reads = 0;
        caves.update(world, 1, 0, 0);
        assertTrue(caves.connected(33, 0, 0));
        assertFalse(caves.connected(-32, 0, 0));
        assertTrue(caves.connected(-31, 0, 0));
        assertTrue(world.reads <= 5, "Should not re-read the overlap");
    }

    @Test
    void movingDuringSurveyKeepsTheFarFrontier() {
        var world = new World();
        var caves = new RadarCaves();
        for (int i = 0; i < 80; i++) {
            caves.update(world, i % 2, -30 + i % 2, i % 2);
            assertTrue(caves.checks() <= 2048);
        }
        assertTrue(caves.connected(29, -21, 0));
        assertTrue(caves.connected(-26, -40, 4));
    }

    @Test
    void clippingTheOnlyRouteDisconnectsTheOtherSide() {
        var world = new World() {
            public Block block(int x, int y, int z) {
                return z == 0 && (y == 0 || y == 2 || x == -32 && y == 1) ? Block.AIR : Block.SOLID;
            }
        };
        var caves = new RadarCaves();
        caves.update(world, 0, 0, 0);
        assertTrue(caves.connected(0, 2, 0));
        caves.update(world, 1, 0, 0);
        assertFalse(caves.connected(0, 2, 0));
    }

    @Test
    void wallChangesAndChunkLifecycleInvalidateCachedConnectivity() {
        var world = new Tunnel(Block.DOOR);
        var caves = new RadarCaves();
        caves.update(world, 0, 0, 0);
        assertTrue(caves.connected(2, 0, 0));
        world.gate = Block.GLASS;
        caves.changed(1, 0, 0);
        assertFalse(caves.connected(2, 0, 0));
        caves.update(world, 0, 0, 0);
        assertFalse(caves.connected(2, 0, 0));
        world.gate = Block.GATE;
        caves.changed(1, 0, 0);
        caves.update(world, 0, 0, 0);
        assertTrue(caves.connected(2, 0, 0));
        world.gate = Block.MISSING;
        caves.chunkChanged(0, 0);
        caves.update(world, 0, 0, 0);
        assertFalse(caves.connected(2, 0, 0));
        world.gate = Block.AIR;
        caves.chunkChanged(0, 0);
        caves.update(world, 0, 0, 0);
        assertTrue(caves.connected(2, 0, 0));
        caves.reset();
        assertFalse(caves.connected(2, 0, 0));
    }

    @Test
    void sliceFollowsFloorWithoutLeakingThroughWallsOrCeilings() {
        var world = new World() {
            public Block block(int x, int y, int z) {
                if (x == -2) return Block.MISSING;
                if (x == 2 || y == -31 || y == -27 && z != 4) return Block.SOLID;
                return Block.AIR;
            }
        };
        var caves = new RadarCaves();
        for (int n = 0; n < 60; n++) caves.update(world, 0, -30, 0);
        assertEquals(0, caves.slice(0, 0));
        assertEquals(RadarCaves.CAP, caves.slice(2, 0));
        assertEquals(RadarCaves.EMPTY, caves.slice(3, 0));
        assertEquals(RadarCaves.EMPTY, caves.slice(-2, 0));
        assertTrue(caves.connected(0, -26, 0));
        assertFalse(caves.onLayer(0, -26, 0));
        assertFalse(caves.onLayer(3, -30, 0));
        assertTrue(caves.onLayer(1, -30, 0));
        caves.update(world, 0, -26, 0);
        assertTrue(caves.onLayer(0, -26, 0));
        assertFalse(caves.onLayer(0, -30, 0));
    }

    /** Two rooms over each other and a shaft with a ladder between them: floors at -30 and -24. */
    private static class House extends World {
        public Block block(int x, int y, int z) {
            if (Math.abs(x) > 5 || Math.abs(z) > 5 || y == -31 || y == -20) return Block.SOLID;
            return y == -25 && (x != 4 || z != 4) ? Block.SOLID : Block.AIR;
        }
    }

    @Test
    void levelButtonsWalkOverTheStoreysOnly() {
        var caves = new RadarCaves();
        for (int n = 0; n < 60; n++) caves.update(new House(), 0, -30, 0);
        assertEquals(6, caves.next(1));
        assertEquals(RadarCaves.EMPTY, caves.next(-1));
        assertFalse(caves.onLayer(0, -24, 0));
        caves.level = 6;
        assertEquals(RadarCaves.EMPTY, caves.next(1));
        assertEquals(0, caves.next(-1));
        assertEquals(0, caves.slice(0, 0));
        assertEquals(-6, caves.slice(4, 4), "down the shaft");
        assertEquals(RadarCaves.CAP, caves.slice(6, 0));
        assertTrue(caves.onLayer(0, -24, 0));
        assertFalse(caves.onLayer(0, -30, 0));
        assertTrue(caves.connected(0, -30, 0), "the seed stays with the player");
        var section = new RadarCaves.Section();
        section.read(caves);
        assertEquals(0, section.floor[section.floor.length / 2]);
        // The player climbs to the upper room: the same place in the world is now the player's own level.
        caves.level = 0;
        caves.update(new House(), 0, -24, 0);
        for (int n = 0; n < 60; n++) caves.update(new House(), 0, -24, 0);
        assertEquals(-6, caves.next(-1));
        assertEquals(RadarCaves.EMPTY, caves.next(1));
    }

    @Test
    void oneRoomHasNoOtherLevel() {
        var caves = new RadarCaves();
        for (int n = 0; n < 60; n++) {
            caves.update(new World() {
                public Block block(int x, int y, int z) {
                    // A wall that ends one block under the ceiling, and a shelf along the other side.
                    boolean partition = x == 3 && z != 0 && y <= -27, shelf = x == -5 && y == -30;
                    return Math.abs(x) > 9 || Math.abs(z) > 9 || y < -30 || y > -26 || partition || shelf ? Block.SOLID : Block.AIR;
                }
            }, 0, -30, 0);
        }
        assertEquals(RadarCaves.EMPTY, caves.next(1));
        assertEquals(RadarCaves.EMPTY, caves.next(-1));
    }

    @Test
    void partialSliceKeepsConfirmedStepsAndDropsSealedBranch() {
        var world = new World() {
            boolean sealed;
            public Block block(int x, int y, int z) {
                if (z != 0 || y > 2 || y < Integer.signum(x) || sealed && x == 2) return Block.SOLID;
                return Block.AIR;
            }
        };
        var caves = new RadarCaves();
        caves.update(world, 0, 0, 0);
        assertEquals(-1, caves.slice(-1, 0));
        assertEquals(1, caves.slice(1, 0));
        assertTrue(caves.onLayer(4, 1, 0));
        world.sealed = true;
        caves.changed(2, 1, 0);
        caves.update(world, 0, 0, 0);
        assertEquals(RadarCaves.EMPTY, caves.slice(4, 0));
    }

    @Test
    void darkCapClosesPillarAndCornersWithoutSurveyingItsInterior() {
        var world = new World() {
            public Block block(int x, int y, int z) {
                if (x == 5 && z == 0) fail("Hidden column sampled");
                if (Math.abs(x) >= 10 || Math.abs(z) >= 8 || y < 0 || y > 3) return Block.SOLID;
                return Math.abs(x - 5) <= 2 && Math.abs(z) <= 2 ? Block.SOLID : Block.AIR;
            }
        };
        var caves = new RadarCaves();
        for (int i = 0; i < 5; i++) caves.update(world, 0, 0, 0);
        var section = new RadarCaves.Section();
        section.read(caves);
        int center = section.floor.length / 2;
        for (int x = 3; x <= 7; x++) {
            for (int z = -2; z <= 2; z++) {
                assertEquals(RadarCaves.CAP, section.floor[center + x + z * RadarCaves.Section.WIDTH]);
            }
        }
        assertEquals(0, section.id[center + 5]);
        assertFalse(caves.onLayer(5, 0, 0));
        assertEquals(RadarCaves.CAP, section.floor[center + 10 + 8 * RadarCaves.Section.WIDTH]);
        assertEquals(RadarCaves.EMPTY, section.floor[center + 11]);
    }

    @Test
    void raisedFloorHasWallButUnloadedEdgeAndDeepDropRemainEmpty() {
        var caves = new RadarCaves();
        var world = new World() {
            public Block block(int x, int y, int z) {
                if (x < -2) return Block.MISSING;
                if (z > 5 && z < 9) return Block.AIR;
                return x >= 5 || z >= 9 || y > 3 || y < (x > 0 ? 1 : 0) ? Block.SOLID : Block.AIR;
            }
        };
        for (int i = 0; i < 20; i++) caves.update(world, 0, 0, 0);
        var section = new RadarCaves.Section();
        section.read(caves);
        int center = section.floor.length / 2;
        assertEquals(1, section.floor[center + 4]);
        assertEquals(RadarCaves.CAP, section.floor[center + 5]);
        assertEquals(RadarCaves.EMPTY, section.floor[center - 3]);
        assertEquals(RadarCaves.EMPTY, section.floor[center + 9 * RadarCaves.Section.WIDTH]);
    }

    @Test
    void projectionKeepsTheCenterOfEveryFloorClearOfTheNearestWall() {
        for (int pitch = 18; pitch <= 68; pitch++) {
            float tilt = (float) Math.toRadians(pitch);
            for (int yaw = 0; yaw < 360; yaw++) {
                // Inverse of the orthographic tilt: screen Y is z*sin(tilt) - height*cos(tilt).
                double rise = RadarCaves.elevation(RadarCaves.CAP) - RadarCaves.elevation(-RadarCaves.VERTICAL);
                double shift = rise * RadarCaves.verticalScale(tilt) * Math.cos(tilt) / Math.sin(tilt);
                double angle = Math.toRadians(yaw);
                assertTrue(Math.abs(shift * Math.sin(angle)) < 0.5);
                assertTrue(Math.abs(shift * Math.cos(angle)) < 0.5);
            }
        }
        assertEquals(0, RadarCaves.elevation(0));
        for (int h = -RadarCaves.VERTICAL; h < 1; h++) {
            assertTrue(RadarCaves.elevation(h) < RadarCaves.elevation(h + 1));
        }
    }

    @Test
    void falloffOnlyAffectsLastFiveStepsOfRadiusOrOpenSky() {
        var caves = new RadarCaves();
        var section = new RadarCaves.Section();
        int center = section.floor.length / 2;
        caves.update(new Tunnel(Block.AIR) {
            public int top(int x, int z) { return x < 3 ? 5 : -1; }
        }, 0, 0, 0);
        section.read(caves);
        assertEquals(255, section.brightness[center - 27]);
        assertEquals(255, section.brightness[center + 5]);
        for (int i = 1; i <= 5; i++) {
            int value = section.brightness[center - 27 - i];
            assertTrue(value < section.brightness[center - 26 - i]);
            assertEquals(value, section.brightness[center + 5 + i]);
        }
        var closed = new RadarCaves();
        closed.update(new Tunnel(Block.AIR) {
            public Block block(int x, int y, int z) {
                return x == -31 ? Block.SOLID : super.block(x, y, z);
            }
        }, 0, 0, 0);
        section.read(closed);
        assertEquals(255, section.brightness[center - 30]);
    }

    @Test
    void wetFloorDoesNotProjectMarkersOntoTheBottomOfTheLake() {
        var caves = new RadarCaves();
        caves.update(new World() {
            public Block block(int x, int y, int z) {
                if (y < -5 || y > 3) return Block.SOLID;
                return y < 0 ? Block.WATER : Block.AIR;
            }
        }, 0, 0, 0);
        assertEquals(0, caves.slice(0, 0));
        assertEquals(RadarCaves.WATER_SURFACE, caves.material(0, 0, 0));
        assertTrue(caves.onLayer(0, 1, 0));
        assertFalse(caves.onLayer(0, -4, 0));
    }

    @Test
    void underwaterPathDoesNotResetTheShorelineFade() {
        var world = new World() {
            public int top(int x, int z) { return x < 3 ? 3 : -1; }
            public Block block(int x, int y, int z) {
                if (z != 0 || y < -3 || x < 3 && y >= 3) return Block.SOLID;
                return y < 0 ? Block.WATER : Block.AIR;
            }
        };
        var caves = new RadarCaves();
        for (int tick = 0; tick < 8; tick++) caves.update(world, 0, 0, 0);
        var section = new RadarCaves.Section();
        section.read(caves);
        int center = section.floor.length / 2;
        assertTrue(caves.connected(14, -2, 0));
        assertEquals(255, section.brightness[center + 5]);
        for (int x = 6; x <= 10; x++) {
            assertEquals(RadarCaves.WATER_SURFACE, section.id[center + x]);
            assertTrue(section.brightness[center + x] < section.brightness[center + x - 1]);
        }
        assertEquals(RadarCaves.EMPTY, section.floor[center + 11]);
        assertEquals(RadarCaves.EMPTY, section.floor[center + 14]);
    }

    @ParameterizedTest
    @EnumSource(value = Block.class, names = {"SLAB", "STEP", "SOLID"})
    void roomIsSurveyedWhenStandingInAPartialBlock(Block underfoot) {
        var world = new World() {
            public Block block(int x, int y, int z) {
                if (x == 0 && y == 0 && z == 0 || x == 3 && y == 0 && z == 0) return underfoot;
                return y < 0 || y > 3 || Math.abs(x) > 5 || Math.abs(z) > 5 ? Block.SOLID : Block.AIR;
            }
        };
        var blind = new RadarCaves();
        blind.update(world, 0, 0, 0);
        assertFalse(blind.connected(2, 0, 0), "the feet block is a wall");
        var caves = new RadarCaves();
        for (int i = 0; i < 20; i++) caves.update(world, 0, RadarCaves.feet(world, 0, 0, 0), 0);
        assertTrue(caves.connected(2, 0, 0));
        assertTrue(caves.onLayer(3, 0, 0), "a Pokémon on the same kind of block is on the layer");
        assertEquals(0, RadarCaves.feet(world, 2, 0, 0));
        assertEquals(-3, RadarCaves.feet(world, 0, -3, 0), "inside a wall nothing changes");
    }
}
