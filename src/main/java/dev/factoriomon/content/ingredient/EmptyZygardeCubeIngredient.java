package dev.factoriomon.content.ingredient;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import dev.factoriomon.registry.FmIngredients;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * Ingredient {@code {"type": "factoriomon:empty_zygarde_cube"}}: a Mega Showdown Zygarde Cube that holds nothing, fresh from
 * the crafter or emptied again. Mega Showdown 1.4 keeps what a cube holds in two data components (read from
 * {@code ZygardeCube} and the two record classes, not guessed):
 * <ul>
 * <li>{@code mega_showdown:inventory}, an {@code InventoryStorage(CompoundTag tag, int count)}: {@code count} is the number
 * of slots of the container (the cube builds it with 2), the cells themselves are in {@code tag.Items} as a list of
 * {@code {Slot, Item}}; empty slots are not written. The component is absent on a fresh cube, and an emptied cube keeps it
 * with an empty {@code Items} list.</li>
 * <li>{@code mega_showdown:pokemon_storage}, a {@code PokemonStorge(CompoundTag tag)}: the Pokemon of a cube that was
 * filled completely. Absent or empty tag on an empty cube.</li>
 * </ul>
 * The components are read through their own codecs, so this class needs no Mega Showdown classes. A cube passes only
 * when both are empty, whatever else (a name, damage) it carries.
 */
public final class EmptyZygardeCubeIngredient implements ICustomIngredient {
    public static final ResourceLocation CUBE = ResourceLocation.fromNamespaceAndPath("mega_showdown", "zygarde_cube");
    public static final ResourceLocation INVENTORY = ResourceLocation.fromNamespaceAndPath("mega_showdown", "inventory");
    public static final ResourceLocation POKEMON_STORAGE =
            ResourceLocation.fromNamespaceAndPath("mega_showdown", "pokemon_storage");
    /** Slots of the cube's container ({@code InventoryStorage.defaultStorage(2)} in {@code ZygardeCube}). */
    public static final int CUBE_SLOTS = 2;

    public static final EmptyZygardeCubeIngredient INSTANCE = new EmptyZygardeCubeIngredient();
    public static final MapCodec<EmptyZygardeCubeIngredient> CODEC = MapCodec.unit(INSTANCE);

    private EmptyZygardeCubeIngredient() {
    }

    @Override
    public boolean test(ItemStack stack) {
        Optional<Item> cube = BuiltInRegistries.ITEM.getOptional(CUBE);
        return cube.isPresent() && stack.is(cube.get()) && isEmpty(stack);
    }

    /** Whether a Zygarde Cube holds no cells and no Pokemon. */
    public static boolean isEmpty(ItemStack cube) {
        return inventoryIsEmpty(encoded(cube, INVENTORY)) && pokemonIsEmpty(encoded(cube, POKEMON_STORAGE));
    }

    /** The component as the NBT its own codec writes, or null when the cube does not carry it. */
    private static Tag encoded(ItemStack stack, ResourceLocation id) {
        Optional<DataComponentType<?>> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(id);
        if (type.isEmpty()) {
            return null;
        }
        return encode(stack, type.get());
    }

    private static <T> Tag encode(ItemStack stack, DataComponentType<T> type) {
        T value = stack.get(type);
        if (value == null) {
            return null;
        }
        DataResult<Tag> result = type.codecOrThrow().encodeStart(NbtOps.INSTANCE, value);
        // A value that cannot be read is not proof of an empty cube.
        return result.result().orElseGet(EmptyZygardeCubeIngredient::unreadable);
    }

    private static CompoundTag unreadable() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("unreadable", true);
        return tag;
    }

    /** {@code {tag: {Items: [...]}, count: n}}: no cell in {@code Items}, nothing else in {@code tag}, a known slot count. */
    static boolean inventoryIsEmpty(Tag inventory) {
        if (inventory == null) {
            return true;
        }
        if (!(inventory instanceof CompoundTag storage)) {
            return false;
        }
        for (String key : storage.getAllKeys()) {
            if (!key.equals("tag") && !key.equals("count")) {
                return false;
            }
        }
        if (storage.contains("count") && storage.getInt("count") != 0 && storage.getInt("count") != CUBE_SLOTS) {
            return false;
        }
        if (!storage.contains("tag")) {
            return true;
        }
        if (!(storage.get("tag") instanceof CompoundTag content)) {
            return false;
        }
        for (String key : content.getAllKeys()) {
            if (!key.equals("Items")) {
                return false;
            }
            if (!(content.get("Items") instanceof ListTag items) || !items.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** {@code {tag: {...}}}: empty when the tag has nothing in it. */
    static boolean pokemonIsEmpty(Tag pokemon) {
        if (pokemon == null) {
            return true;
        }
        if (!(pokemon instanceof CompoundTag storage)) {
            return false;
        }
        for (String key : storage.getAllKeys()) {
            if (!key.equals("tag") || !(storage.get("tag") instanceof CompoundTag content) || !content.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Stream<ItemStack> getItems() {
        return BuiltInRegistries.ITEM.getOptional(CUBE).map(item -> Stream.of(new ItemStack(item)))
                .orElseGet(Stream::empty);
    }

    /** Not simple: which stack matches depends on its components, so the ingredient is tested, not looked up by item. */
    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return FmIngredients.EMPTY_ZYGARDE_CUBE.get();
    }
}
