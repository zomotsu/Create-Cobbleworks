package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.block.entity.RestorationTankBlockEntity;
import dev.factoriomon.automation.RestorationPower;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.VatPowerSource;
import dev.factoriomon.content.worker.PokeGeneratorBlockEntity;
import dev.factoriomon.content.worker.WorkerMath;
import dev.factoriomon.mixin.FossilStructureAccessor;
import dev.factoriomon.registry.FmAttachments;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** 1.1.0 (PLAN_110 18): the Poké Generator and what runs on its energy. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class PokeGeneratorGameTests {
    private static final BlockPos POS = PokeDynamoGameTests.PASTURE.east();
    private static final int SETTLE = PokeDynamoGameTests.SETTLE;

    private PokeGeneratorGameTests() {
    }

    private static PokeGeneratorBlockEntity generator(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, FmBlocks.POKE_GENERATOR.getDefaultState());
        return (PokeGeneratorBlockEntity) h.getBlockEntity(pos);
    }

    private static void crew(GameTestHelper h, PokemonPastureBlockEntity pasture, String pokemon) {
        UUID owner = UUID.randomUUID();
        for (int i = 0; i < 4; i++) {
            PokeDynamoGameTests.send(h, pasture, owner, pokemon);
        }
    }

    private static IEnergyStorage energy(GameTestHelper h, BlockPos pos, Direction side) {
        return h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(pos), side);
    }

    private static int foodTicks(GameTestHelper h, PokeGeneratorBlockEntity be) {
        return be.saveWithFullMetadata(h.getLevel().registryAccess()).getInt("FoodTicks");
    }

    /** The promised rate; energy comes out and does not go in; it is saved; a full generator rests and eats nothing. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void generatorMakesEnergy(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeGeneratorBlockEntity generator = generator(h, POS);
        generator.crew().insertFeed(new ItemStack(CobblemonItems.ORAN_BERRY, 8), false);
        crew(h, pasture, "raichu level=50");
        IEnergyStorage out = energy(h, POS, Direction.UP);
        int[] before = new int[1];
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(generator.crew().workers().size() == 4 && generator.crew().power() > 0, "workers " + generator.crew().workers());
                    h.assertTrue(!out.canReceive() && out.receiveEnergy(100, false) == 0, "the generator took energy");
                    out.extractEnergy(Integer.MAX_VALUE, false);
                    h.assertTrue(out.getEnergyStored() == 0, "left " + out.getEnergyStored());
                })
                .thenIdle(40).thenExecute(() -> {
                    double rate = WorkerMath.energyPerTick(generator.crew().power(), FmConfig.workers());
                    int made = out.getEnergyStored();
                    h.assertTrue(rate > 30 && Math.abs(made - 40 * rate) <= rate + 1, "made " + made + " FE, " + rate + " per tick");
                    h.assertTrue(out.extractEnergy(10, true) == 10 && out.getEnergyStored() == made, "a simulated extraction took energy");
                    CompoundTag tag = generator.saveWithFullMetadata(h.getLevel().registryAccess());
                    PokeGeneratorBlockEntity copy = new PokeGeneratorBlockEntity(generator.getType(), h.absolutePos(POS), generator.getBlockState());
                    copy.loadWithComponents(tag, h.getLevel().registryAccess());
                    h.assertTrue(copy.energyCapability(null).getEnergyStored() == made, "not saved: " + tag);
                    generator.setStored(PokeGeneratorBlockEntity.CAPACITY);
                    before[0] = foodTicks(h, generator);
                })
                .thenIdle(40).thenExecute(() -> {
                    h.assertTrue(foodTicks(h, generator) == before[0], "a full generator eats");
                    h.assertTrue(out.getEnergyStored() == PokeGeneratorBlockEntity.CAPACITY, "stored " + out.getEnergyStored());
                })
                .thenSucceed();
    }

    /** The whole way without any other mod: Electric Pokémon, generator, Restoration Tank, and the countdown runs faster. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void electricPokemonHurryAFossil(GameTestHelper h) {
        AutomationGameTests.Machine machine = AutomationGameTests.fossilMachine(h);
        BlockPos generatorPos = machine.tank().north();
        BlockPos pasturePos = generatorPos.west();
        h.setBlock(pasturePos, CobblemonBlocks.PASTURE.defaultBlockState());
        PokeGeneratorBlockEntity generator = generator(h, generatorPos);
        generator.crew().insertFeed(new ItemStack(CobblemonItems.ORAN_BERRY, 8), false);
        crew(h, (PokemonPastureBlockEntity) h.getBlockEntity(pasturePos), "raichu level=50");
        var base = RestorationPower.base((RestorationTankBlockEntity) h.getBlockEntity(machine.tank()));
        h.assertTrue(base != null, "no base of the tank");
        h.startSequence()
                .thenIdle(SETTLE + 20).thenExecute(() -> {
                    int charged = base.getData(FmAttachments.FE_BUFFER).energy();
                    h.assertTrue(charged > 0, "the tank got no energy; generator power " + generator.crew().power());
                    FossilStructureAccessor fields = (FossilStructureAccessor) (Object) machine.structure();
                    fields.factoriomon$setTimeRemaining(14_000);
                    RestorationPower.speedUp(machine.structure(), h.getLevel());
                    int left = fields.factoriomon$timeRemaining();
                    fields.factoriomon$setTimeRemaining(-1);
                    h.assertTrue(left < 14_000, "no tick saved with " + charged + " FE");
                })
                .thenSucceed();
    }

    /** Two consumers get their turn, and two generators do not feed each other. */
    @GameTest(template = "empty", batch = "poke_generator_energy_vat")
    public static void everyNeighbourGetsEnergy(GameTestHelper h) {
        // Without Create: New Age the vat runs on heat by default and refuses energy
        VatPowerSource before = FmConfig.SERVER.vatPowerSource.get();
        FmConfig.SERVER.vatPowerSource.set(VatPowerSource.ENERGY);
        PokeGeneratorBlockEntity generator = generator(h, POS);
        PokeGeneratorBlockEntity other = generator(h, POS.above());
        for (Direction side : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            h.setBlock(POS.relative(side), FmBlocks.APOTHECARY_VAT.getDefaultState());
        }
        h.onEachTick(() -> generator.setStored(4000));
        h.runAfterDelay(20, () -> {
            FmConfig.SERVER.vatPowerSource.set(before);
            for (Direction side : new Direction[]{Direction.EAST, Direction.SOUTH}) {
                int got = energy(h, POS.relative(side), side.getOpposite()).getEnergyStored();
                h.assertTrue(got >= 4000, side + " got " + got);
            }
            h.assertTrue(other.energyCapability(null).getEnergyStored() == 0, "a generator charged a generator");
            h.succeed();
        });
    }

    /** With Create: New Age a motor takes the energy straight from the generator. */
    @GameTest(template = "empty")
    public static void newAgeMotorTakesEnergy(GameTestHelper h) {
        if (!ModList.get().isLoaded("create_new_age")) {
            h.succeed();
            return;
        }
        PokeGeneratorBlockEntity generator = generator(h, POS);
        generator.setStored(PokeGeneratorBlockEntity.CAPACITY);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            h.setBlock(POS.relative(side), BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create_new_age", "basic_motor")));
        }
        h.runAfterDelay(20, () -> {
            int left = generator.energyCapability(null).getEnergyStored();
            h.assertTrue(left < PokeGeneratorBlockEntity.CAPACITY, "no motor took energy");
            h.succeed();
        });
    }
}
